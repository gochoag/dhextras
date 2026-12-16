package com.dhextras.app.feature.entries.data

import com.dhextras.app.core.data.local.WorkEntryLocalDataSource
import com.dhextras.app.core.data.network.ApiClient
import com.dhextras.app.core.data.network.InMemorySessionStore
import com.dhextras.app.core.data.sync.SyncScheduler
import com.dhextras.app.core.domain.AppClock
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.AuthSession
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.SyncState
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.core.domain.UserRole
import com.dhextras.app.core.domain.WorkEntry
import com.dhextras.app.feature.auth.data.DefaultAuthRepository
import com.dhextras.app.feature.entries.domain.DeleteWorkerEntryUseCase
import com.dhextras.app.feature.entries.domain.SaveWorkerEntryUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class InMemoryWorkEntryLocalDataSource : WorkEntryLocalDataSource {
    private val rows = MutableStateFlow<List<WorkEntry>>(emptyList())

    override fun observeVisibleMonth(
        userId: String,
        entryType: EntryType,
        yearMonth: YearMonth,
    ): Flow<List<WorkEntry>> = rows.map { list ->
        list.filter {
            it.userId == userId &&
                it.entryType == entryType &&
                YearMonth.from(it.workDate) == yearMonth &&
                it.syncState != SyncState.PENDING_DELETE
        }.sortedByDescending { it.workDate }
    }

    override fun observePendingCount(userId: String): Flow<Int> = rows.map { list ->
        list.count { it.userId == userId && it.syncState != SyncState.SYNCED }
    }

    override suspend fun findByDate(
        userId: String,
        entryType: EntryType,
        workDate: LocalDate,
    ): WorkEntry? = rows.value.firstOrNull {
        it.userId == userId && it.entryType == entryType && it.workDate == workDate
    }

    override suspend fun hasActiveEntryOnDate(userId: String, workDate: LocalDate): Boolean =
        rows.value.any {
            it.userId == userId &&
                it.workDate == workDate &&
                it.syncState != SyncState.PENDING_DELETE
        }

    override suspend fun listPending(userId: String): List<WorkEntry> =
        rows.value.filter { it.userId == userId && it.syncState != SyncState.SYNCED }

    override suspend fun upsert(entry: WorkEntry) {
        val updated = rows.value.filterNot {
            it.localId == entry.localId ||
                (it.userId == entry.userId && it.entryType == entry.entryType && it.workDate == entry.workDate)
        } + entry
        rows.value = updated
    }

    override suspend fun deleteByLocalId(localId: String) {
        rows.value = rows.value.filterNot { it.localId == localId }
    }

    override suspend fun replaceSyncedMonth(
        userId: String,
        entryType: EntryType,
        yearMonth: YearMonth,
        serverEntries: List<WorkEntry>,
    ) {
        val pendingDates = rows.value
            .filter {
                it.userId == userId &&
                    it.entryType == entryType &&
                    YearMonth.from(it.workDate) == yearMonth &&
                    it.syncState != SyncState.SYNCED
            }
            .map { it.workDate }
            .toSet()

        val kept = rows.value.filterNot {
            it.userId == userId &&
                it.entryType == entryType &&
                YearMonth.from(it.workDate) == yearMonth &&
                it.syncState == SyncState.SYNCED
        }
        val toAdd = serverEntries.filterNot { it.workDate in pendingDates }
        rows.value = kept + toAdd
    }

    override suspend fun clearOtherUsers(activeUserId: String) {
        rows.value = rows.value.filter { it.userId == activeUserId }
    }

    override suspend fun clearAll() {
        rows.value = emptyList()
    }
}

class FakeSyncScheduler : SyncScheduler {
    var scheduleCalls: Int = 0
    override fun scheduleSync() {
        scheduleCalls++
    }
}

class FixedClock(
    private val date: LocalDate = LocalDate.of(2026, 12, 15),
    private val millis: Long = 1_797_300_000_000L,
) : AppClock {
    override fun today(): LocalDate = date
    override fun nowEpochMillis(): Long = millis
}

class OfflineWorkEntryRepositoryTest {

    private lateinit var server: MockWebServer
    private lateinit var localDataSource: InMemoryWorkEntryLocalDataSource
    private lateinit var syncScheduler: FakeSyncScheduler
    private lateinit var sessionStore: InMemorySessionStore

    private val worker = UserProfile(
        id = "u-worker",
        fullName = "Luis Gomez",
        username = "lgomez",
        role = UserRole.WORKER,
    )

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
        localDataSource = InMemoryWorkEntryLocalDataSource()
        syncScheduler = FakeSyncScheduler()
        sessionStore = InMemorySessionStore(
            AuthSession("tok-a", "tok-r", worker),
        )
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun buildRepo(baseUrl: String = server.url("/").toString()): OfflineWorkEntryRepository {
        val client = ApiClient(
            baseUrl = baseUrl,
            sessionStore = sessionStore,
            ioDispatcher = Dispatchers.IO,
        )
        return OfflineWorkEntryRepository(
            localDataSource = localDataSource,
            apiClient = client,
            syncScheduler = syncScheduler,
            clock = FixedClock(),
        )
    }

    private fun lots(vararg codes: String): List<LotCode> =
        (LotCode.parseList(codes.toList()) as AppResult.Success).value

    private fun workEntry(
        localId: String,
        remoteId: String?,
        userId: String = worker.id,
        type: EntryType = EntryType.HOURS,
        date: LocalDate = LocalDate.of(2026, 12, 15),
        lotCodes: List<LotCode> = lots("A10"),
        syncState: SyncState = SyncState.SYNCED,
    ) = WorkEntry(
        localId = localId,
        remoteId = remoteId,
        userId = userId,
        workerFullName = worker.fullName,
        workerUsername = worker.username,
        entryType = type,
        workDate = date,
        lots = lotCodes,
        syncState = syncState,
        updatedAtMillis = 1000L,
    )

    @Test
    fun saveEntryOnlinePersistsSyncedRowWithRemoteId() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{
                    "created":true,
                    "entry":{
                        "id":"srv-1","userId":"u-worker","workerFullName":"Luis Gomez","workerUsername":"lgomez",
                        "entryType":"hours","workDate":"2026-12-15","lots":["A10","B20"],
                        "literalFormat":"15/12/2026 LOTE A10 y B20","createdAt":"2026-12-15T12:00:00Z","updatedAt":"2026-12-15T12:00:00Z"
                    }
                }""",
            ),
        )

        val repo = buildRepo()
        val outcome = repo.saveEntry(worker, EntryType.HOURS, LocalDate.of(2026, 12, 15), lots("A10", "B20"))
        assertTrue(outcome is AppResult.Success)
        val saved = (outcome as AppResult.Success).value
        assertFalse(saved.savedOffline)
        assertEquals("srv-1", saved.entry.remoteId)
        assertEquals(SyncState.SYNCED, saved.entry.syncState)
        assertEquals(0, syncScheduler.scheduleCalls)
        assertEquals(0, repo.observePendingCount(worker.id).first())
    }

    @Test
    fun saveEntryOfflineQueuesPendingUploadAndSchedulesSync() = runBlocking {
        server.enqueue(MockResponse().setResponseCode(503).setBody("""{"error":{"code":"SERVICE_UNAVAILABLE"}}"""))

        val repo = buildRepo()
        val outcome = repo.saveEntry(worker, EntryType.HOURS, LocalDate.of(2026, 12, 15), lots("C2"))
        assertTrue(outcome is AppResult.Success)
        val saved = (outcome as AppResult.Success).value
        assertTrue(saved.savedOffline)
        assertEquals(SyncState.PENDING_UPLOAD, saved.entry.syncState)
        assertEquals(1, syncScheduler.scheduleCalls)
        assertEquals(1, repo.observePendingCount(worker.id).first())
        assertTrue(repo.hasAnyEntryOnDate(worker.id, LocalDate.of(2026, 12, 15)))
    }

    @Test
    fun saveEntryRevertsLocalWriteForBothNewAndExistingEntriesOnPermanentRejection() = runBlocking {
        val repo = buildRepo()

        // New entry permanently rejected -> removed locally
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"error":{"code":"PAST_MONTH_LOCKED"}}"""))
        val newResult = repo.saveEntry(worker, EntryType.HOURS, LocalDate.of(2026, 11, 20), lots("D12"))
        assertEquals(AppResult.Failure(AppError.PastMonthLocked), newResult)
        assertNull(repo.findEntryByDate(worker.id, EntryType.HOURS, LocalDate.of(2026, 11, 20)))

        // Existing synced entry edit permanently rejected -> original lots restored
        val existing = workEntry(
            localId = "loc-existing",
            remoteId = "srv-existing",
            date = LocalDate.of(2026, 12, 12),
            lotCodes = lots("A1"),
            syncState = SyncState.SYNCED,
        )
        localDataSource.upsert(existing)
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"error":{"code":"PAST_MONTH_LOCKED"}}"""))

        val editResult = repo.saveEntry(worker, EntryType.HOURS, LocalDate.of(2026, 12, 12), lots("Z99"))
        assertEquals(AppResult.Failure(AppError.PastMonthLocked), editResult)
        val reverted = repo.findEntryByDate(worker.id, EntryType.HOURS, LocalDate.of(2026, 12, 12))
        assertNotNull(reverted)
        assertEquals(listOf("A1"), reverted!!.lots.map { it.value })
        assertEquals(SyncState.SYNCED, reverted.syncState)
        assertEquals(0, repo.observePendingCount(worker.id).first())
    }

    @Test
    fun deleteEntryHandlesLocalOnly404AndPermanentRejectionRollback() = runBlocking {
        val repo = buildRepo()

        // Local-only draft (remoteId == null) deletes without HTTP call
        val localOnly = workEntry(localId = "loc-only", remoteId = null, syncState = SyncState.PENDING_UPLOAD)
        localDataSource.upsert(localOnly)
        assertTrue(repo.deleteEntry(worker, localOnly) is AppResult.Success)
        assertEquals(0, server.requestCount)
        assertNull(repo.findEntryByDate(worker.id, EntryType.HOURS, localOnly.workDate))

        // Remote 404 NotFound deletes local row cleanly
        val missingRemote = workEntry(localId = "loc-404", remoteId = "srv-gone", date = LocalDate.of(2026, 12, 10))
        localDataSource.upsert(missingRemote)
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"error":{"code":"NOT_FOUND"}}"""))
        assertTrue(repo.deleteEntry(worker, missingRemote) is AppResult.Success)
        assertNull(repo.findEntryByDate(worker.id, EntryType.HOURS, missingRemote.workDate))

        // Permanent 403 rejection restores visible SYNCED row
        val locked = workEntry(localId = "loc-locked", remoteId = "srv-locked", date = LocalDate.of(2026, 12, 11))
        localDataSource.upsert(locked)
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"error":{"code":"PAST_MONTH_LOCKED"}}"""))
        assertEquals(AppResult.Failure(AppError.PastMonthLocked), repo.deleteEntry(worker, locked))
        val restored = repo.findEntryByDate(worker.id, EntryType.HOURS, locked.workDate)
        assertNotNull(restored)
        assertEquals(SyncState.SYNCED, restored!!.syncState)
    }

    @Test
    fun syncPendingExecutesDeletesBeforeUploadsAndTransitionsUploadedRowToSynced() = runBlocking {
        val pendingDelete = workEntry(
            localId = "loc-del",
            remoteId = "srv-del-1",
            type = EntryType.DAYS,
            date = LocalDate.of(2026, 12, 14),
            lotCodes = lots("B4"),
            syncState = SyncState.PENDING_DELETE,
        )
        val pendingUpload = workEntry(
            localId = "loc-up",
            remoteId = null,
            type = EntryType.HOURS,
            date = LocalDate.of(2026, 12, 15),
            lotCodes = lots("C2"),
            syncState = SyncState.PENDING_UPLOAD,
        )
        localDataSource.upsert(pendingUpload)
        localDataSource.upsert(pendingDelete)

        server.enqueue(MockResponse().setResponseCode(204))
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{
                    "created":true,
                    "entry":{
                        "id":"srv-new-2","userId":"u-worker","workerFullName":"Luis Gomez","workerUsername":"lgomez",
                        "entryType":"hours","workDate":"2026-12-15","lots":["C2"],
                        "literalFormat":"15/12/2026 LOTE C2","createdAt":"2026-12-15T12:00:00Z","updatedAt":"2026-12-15T12:00:00Z"
                    }
                }""",
            ),
        )

        val repo = buildRepo()
        val syncResult = repo.syncPending(worker.id)
        assertEquals(AppResult.Success(2), syncResult)
        assertEquals(0, repo.observePendingCount(worker.id).first())

        val firstReq = server.takeRequest()
        val secondReq = server.takeRequest()
        assertEquals("DELETE", firstReq.method)
        assertEquals("/api/v1/work-entries/srv-del-1", firstReq.path)
        assertEquals("PUT", secondReq.method)
        assertEquals("/api/v1/work-entries", secondReq.path)

        val uploaded = repo.findEntryByDate(worker.id, EntryType.HOURS, LocalDate.of(2026, 12, 15))
        assertNotNull(uploaded)
        assertEquals("srv-new-2", uploaded!!.remoteId)
        assertEquals(SyncState.SYNCED, uploaded.syncState)
    }

    @Test
    fun syncPendingClearsStuckUploadsOnPermanentRejectionForBothNewAndExistingRows() = runBlocking {
        val newPending = workEntry(
            localId = "loc-new-rej",
            remoteId = null,
            date = LocalDate.of(2026, 11, 28),
            lotCodes = lots("A1"),
            syncState = SyncState.PENDING_UPLOAD,
        )
        val existingEditedPending = workEntry(
            localId = "loc-old-rej",
            remoteId = "srv-old-9",
            date = LocalDate.of(2026, 11, 29),
            lotCodes = lots("B2"),
            syncState = SyncState.PENDING_UPLOAD,
        )
        localDataSource.upsert(newPending)
        localDataSource.upsert(existingEditedPending)

        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"error":{"code":"PAST_MONTH_LOCKED"}}"""))
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"error":{"code":"PAST_MONTH_LOCKED"}}"""))

        val repo = buildRepo()
        val res = repo.syncPending(worker.id)
        assertTrue(res is AppResult.Success)
        assertEquals(0, repo.observePendingCount(worker.id).first())
        assertNull(repo.findEntryByDate(worker.id, EntryType.HOURS, LocalDate.of(2026, 11, 28)))
        assertNull(repo.findEntryByDate(worker.id, EntryType.HOURS, LocalDate.of(2026, 11, 29)))
    }

    @Test
    fun syncPendingHandlesDelete404PermanentDeleteRejectionTransientErrorAndAuthAbort() = runBlocking {
        val repo = buildRepo()

        // 1. Delete 404 drops row; permanent 403 delete restores SYNCED
        val del404 = workEntry("d1", "srv-404", date = LocalDate.of(2026, 12, 1), syncState = SyncState.PENDING_DELETE)
        val del403 = workEntry("d2", "srv-403", date = LocalDate.of(2026, 12, 2), syncState = SyncState.PENDING_DELETE)
        localDataSource.upsert(del404)
        localDataSource.upsert(del403)
        server.enqueue(MockResponse().setResponseCode(404).setBody("""{"error":{"code":"NOT_FOUND"}}"""))
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"error":{"code":"PAST_MONTH_LOCKED"}}"""))
        assertEquals(AppResult.Success(1), repo.syncPending(worker.id))
        assertNull(localDataSource.findByDate(worker.id, EntryType.HOURS, LocalDate.of(2026, 12, 1)))
        assertEquals(
            SyncState.SYNCED,
            localDataSource.findByDate(worker.id, EntryType.HOURS, LocalDate.of(2026, 12, 2))?.syncState,
        )

        // 2. Transient 503 returns Failure and keeps item pending
        val transientUp = workEntry("u1", null, date = LocalDate.of(2026, 12, 3), syncState = SyncState.PENDING_UPLOAD)
        localDataSource.upsert(transientUp)
        server.enqueue(MockResponse().setResponseCode(503).setBody("""{"error":{"code":"SERVICE_UNAVAILABLE"}}"""))
        assertEquals(AppResult.Failure(AppError.ServerUnavailable), repo.syncPending(worker.id))
        assertEquals(1, repo.observePendingCount(worker.id).first())

        // 3. 403 ACCOUNT_DISABLED aborts immediately without processing remaining items
        val secondPending = workEntry("u2", null, date = LocalDate.of(2026, 12, 4), syncState = SyncState.PENDING_UPLOAD)
        localDataSource.upsert(secondPending)
        val countBefore = server.requestCount
        server.enqueue(MockResponse().setResponseCode(403).setBody("""{"error":{"code":"ACCOUNT_DISABLED"}}"""))
        assertEquals(AppResult.Failure(AppError.AccountDisabled), repo.syncPending(worker.id))
        assertEquals(countBefore + 1, server.requestCount)
    }

    @Test
    fun restoreEntrySavesAndReturnsRestoredRecord() = runBlocking {
        val deleted = workEntry("loc-r", "srv-r", date = LocalDate.of(2026, 12, 13), lotCodes = lots("E5"))
        server.enqueue(
            MockResponse().setResponseCode(201).setBody(
                """{
                    "created":true,
                    "entry":{
                        "id":"srv-r2","userId":"u-worker","workerFullName":"Luis Gomez","workerUsername":"lgomez",
                        "entryType":"hours","workDate":"2026-12-13","lots":["E5"],
                        "literalFormat":"13/12/2026 LOTE E5","createdAt":"2026-12-13T10:00:00Z","updatedAt":"2026-12-13T10:00:00Z"
                    }
                }""",
            ),
        )

        val repo = buildRepo()
        val restored = repo.restoreEntry(worker, deleted)
        assertTrue(restored is AppResult.Success)
        assertEquals("srv-r2", (restored as AppResult.Success).value.remoteId)
        assertNotNull(repo.findEntryByDate(worker.id, EntryType.HOURS, LocalDate.of(2026, 12, 13)))
    }

    @Test
    fun refreshMonthPreservesUnsyncedLocalEditsForSameDate() = runBlocking {
        val localPending = workEntry(
            localId = "loc-pending",
            remoteId = "srv-10",
            date = LocalDate.of(2026, 12, 15),
            lotCodes = lots("A10", "C99"),
            syncState = SyncState.PENDING_UPLOAD,
        )
        localDataSource.upsert(localPending)

        server.enqueue(MockResponse().setResponseCode(503).setBody("""{"error":{"code":"SERVICE_UNAVAILABLE"}}"""))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{
                    "items":[
                        {
                            "id":"srv-10","userId":"u-worker","workerFullName":"Luis Gomez","workerUsername":"lgomez",
                            "entryType":"hours","workDate":"2026-12-15","lots":["A10"],
                            "literalFormat":"15/12/2026 LOTE A10","createdAt":"2026-12-15T10:00:00Z","updatedAt":"2026-12-15T10:00:00Z"
                        },
                        {
                            "id":"srv-11","userId":"u-worker","workerFullName":"Luis Gomez","workerUsername":"lgomez",
                            "entryType":"hours","workDate":"2026-12-12","lots":["D1"],
                            "literalFormat":"12/12/2026 LOTE D1","createdAt":"2026-12-12T10:00:00Z","updatedAt":"2026-12-12T10:00:00Z"
                        }
                    ],
                    "total":2,"limit":100,"offset":0,"hasMore":false
                }""",
            ),
        )

        val repo = buildRepo()
        val refresh = repo.refreshMonth(worker.id, EntryType.HOURS, YearMonth.of(2026, 12))
        assertTrue(refresh is AppResult.Success)

        val entries = repo.observeEntries(worker.id, EntryType.HOURS, YearMonth.of(2026, 12)).first()
        assertEquals(2, entries.size)
        val dec15 = entries.first { it.workDate == LocalDate.of(2026, 12, 15) }
        assertEquals(listOf("A10", "C99"), dec15.lots.map { it.value })
        assertEquals(SyncState.PENDING_UPLOAD, dec15.syncState)
    }

    @Test
    fun authRepositoryPurgesForeignUserCacheAfterRemoteInvalidationAndWipesCacheOnLogout() = runBlocking {
        // Seed User A data, then simulate remote session invalidation clearing SessionStore only
        localDataSource.upsert(workEntry("row-user-a", "srv-a", userId = worker.id, date = LocalDate.of(2026, 12, 15)))
        val client = ApiClient(server.url("/").toString(), sessionStore, ioDispatcher = Dispatchers.IO)
        val repo = OfflineWorkEntryRepository(localDataSource, client, syncScheduler, FixedClock())
        val authRepo = DefaultAuthRepository(client, sessionStore, repo)

        authRepo.clearSessionLocally()
        assertNull(sessionStore.read())

        // User B logs in: User A's cached data MUST be purged even though previousUserId was null
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{
                    "accessToken":"tok-2",
                    "refreshToken":"ref-2",
                    "expiresIn":900,
                    "user":{"id":"u-other","fullName":"Maria Rios","username":"mrios","role":"worker"}
                }""",
            ),
        )
        val loginRes = authRepo.login("mrios", "password123")
        assertTrue(loginRes is AppResult.Success)
        assertNull(localDataSource.findByDate(worker.id, EntryType.HOURS, LocalDate.of(2026, 12, 15)))

        // Seed data for User B, then logout offline -> User B's data MUST be wiped
        localDataSource.upsert(workEntry("row-user-b", "srv-b", userId = "u-other", date = LocalDate.of(2026, 12, 15)))
        assertNotNull(localDataSource.findByDate("u-other", EntryType.HOURS, LocalDate.of(2026, 12, 15)))
        server.enqueue(MockResponse().setResponseCode(503))

        val logoutRes = authRepo.logout(allDevices = false)
        assertTrue(logoutRes is AppResult.Success)
        assertNull(sessionStore.read())
        assertNull(authRepo.currentUser.value)
        assertNull(localDataSource.findByDate("u-other", EntryType.HOURS, LocalDate.of(2026, 12, 15)))
    }

    @Test
    fun workerUseCasesEnforceDatePoliciesAndIdorIsolation() = runBlocking {
        val repo = buildRepo()
        val clock = FixedClock(LocalDate.of(2026, 12, 15))
        val saveUseCase = SaveWorkerEntryUseCase(repo, clock)
        val deleteUseCase = DeleteWorkerEntryUseCase(repo, clock)

        // Past month and future date blocked before hitting network
        assertEquals(
            AppResult.Failure(AppError.PastMonthLocked),
            saveUseCase(worker, EntryType.HOURS, LocalDate.of(2026, 11, 30), listOf("A1")),
        )
        assertEquals(
            AppResult.Failure(AppError.FutureDateNotAllowed),
            saveUseCase(worker, EntryType.HOURS, LocalDate.of(2026, 12, 16), listOf("A1")),
        )
        assertEquals(0, server.requestCount)

        // IDOR protection on DeleteWorkerEntryUseCase
        val foreignEntry = workEntry("f1", "srv-f1", userId = "other-worker", date = LocalDate.of(2026, 12, 15))
        assertEquals(AppResult.Failure(AppError.Forbidden), deleteUseCase(worker, foreignEntry))

        // Past month protection on DeleteWorkerEntryUseCase
        val pastOwnEntry = workEntry("p1", "srv-p1", userId = worker.id, date = LocalDate.of(2026, 11, 20))
        assertEquals(AppResult.Failure(AppError.PastMonthLocked), deleteUseCase(worker, pastOwnEntry))
        assertEquals(0, server.requestCount)
    }
}
