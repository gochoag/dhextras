package com.dhextras.app.core.data.local

import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.SyncState
import com.dhextras.app.core.domain.WorkEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class RoomWorkEntryLocalDataSourceTest {

    private fun lots(vararg codes: String): List<LotCode> =
        (LotCode.parseList(codes.toList()) as AppResult.Success).value

    private fun entry(
        localId: String,
        userId: String = "u1",
        type: EntryType = EntryType.HOURS,
        date: LocalDate = LocalDate.of(2026, 12, 10),
        lotCodes: List<LotCode> = lots("A10"),
        syncState: SyncState = SyncState.SYNCED,
    ) = WorkEntry(
        localId = localId,
        remoteId = localId,
        userId = userId,
        workerFullName = "Worker One",
        workerUsername = "worker1",
        entryType = type,
        workDate = date,
        lots = lotCodes,
        syncState = syncState,
        updatedAtMillis = 5000L,
    )

    @Test
    fun entityMapperRoundTripsValidRowsAndRejectsCorruptedRows() {
        val original = entry("loc-1", lotCodes = lots("D12", "A2", "B4"), syncState = SyncState.PENDING_UPLOAD)
        val roundTripped = original.toEntity().toDomain()
        assertEquals(original, roundTripped)

        val badType = original.toEntity().copy(entryType = "unknown")
        assertNull(badType.toDomain())

        val badDate = original.toEntity().copy(workDate = "2026-99-99")
        assertNull(badDate.toDomain())

        val badLots = original.toEntity().copy(lotsCsv = "A00")
        assertNull(badLots.toDomain())
    }

    @Test
    fun roomLocalDataSourceAtomicMonthReplacePreservesPendingAndPurgesOtherUsers() = runBlocking {
        val dao = FakeWorkEntryDao()
        val dataSource = RoomWorkEntryLocalDataSource(dao)

        // Seed synced row for dec 5, pending row for dec 10, another user's row for dec 10, and nov row
        dataSource.upsert(entry("e-old-synced", userId = "u1", date = LocalDate.of(2026, 12, 5), lotCodes = lots("A1")))
        dataSource.upsert(
            entry(
                "e-local-pending",
                userId = "u1",
                date = LocalDate.of(2026, 12, 10),
                lotCodes = lots("C99"),
                syncState = SyncState.PENDING_UPLOAD,
            ),
        )
        dataSource.upsert(entry("e-nov", userId = "u1", date = LocalDate.of(2026, 11, 20), lotCodes = lots("B2")))
        dataSource.upsert(entry("e-user2", userId = "u2", date = LocalDate.of(2026, 12, 10), lotCodes = lots("D1")))

        // Server returns updated dec 10 (must NOT overwrite local pending) and new dec 12; dec 5 was deleted on server
        dataSource.replaceSyncedMonth(
            userId = "u1",
            entryType = EntryType.HOURS,
            yearMonth = YearMonth.of(2026, 12),
            serverEntries = listOf(
                entry("srv-10", userId = "u1", date = LocalDate.of(2026, 12, 10), lotCodes = lots("A10")),
                entry("srv-12", userId = "u1", date = LocalDate.of(2026, 12, 12), lotCodes = lots("E5")),
            ),
        )

        val decVisible = dataSource.observeVisibleMonth("u1", EntryType.HOURS, YearMonth.of(2026, 12)).first()
        assertEquals(2, decVisible.size)
        assertEquals(LocalDate.of(2026, 12, 12), decVisible[0].workDate)
        assertEquals(listOf("E5"), decVisible[0].lots.map { it.value })
        assertEquals(LocalDate.of(2026, 12, 10), decVisible[1].workDate)
        assertEquals(listOf("C99"), decVisible[1].lots.map { it.value })
        assertEquals(SyncState.PENDING_UPLOAD, decVisible[1].syncState)

        // November entry untouched
        assertEquals(1, dataSource.observeVisibleMonth("u1", EntryType.HOURS, YearMonth.of(2026, 11)).first().size)
        assertTrue(dataSource.hasActiveEntryOnDate("u2", LocalDate.of(2026, 12, 10)))

        // clearOtherUsers removes u2 while keeping u1
        dataSource.clearOtherUsers("u1")
        assertFalse(dataSource.hasActiveEntryOnDate("u2", LocalDate.of(2026, 12, 10)))
        assertTrue(dataSource.hasActiveEntryOnDate("u1", LocalDate.of(2026, 12, 10)))
    }
}

private class FakeWorkEntryDao : WorkEntryDao {
    private val store = MutableStateFlow<List<WorkEntryEntity>>(emptyList())

    override fun observeVisibleMonth(
        userId: String,
        entryType: String,
        startDateIso: String,
        endExclusiveDateIso: String,
    ): Flow<List<WorkEntryEntity>> = store.map { rows ->
        rows.filter {
            it.userId == userId &&
                it.entryType == entryType &&
                it.workDate >= startDateIso &&
                it.workDate < endExclusiveDateIso &&
                it.syncState != "PENDING_DELETE"
        }.sortedByDescending { it.workDate }
    }

    override fun observePendingCount(userId: String): Flow<Int> = store.map { rows ->
        rows.count { it.userId == userId && it.syncState != "SYNCED" }
    }

    override suspend fun findByCompositeKey(userId: String, entryType: String, workDateIso: String): WorkEntryEntity? =
        store.value.firstOrNull {
            it.userId == userId && it.entryType == entryType && it.workDate == workDateIso
        }

    override suspend fun findByLocalId(localId: String): WorkEntryEntity? =
        store.value.firstOrNull { it.localId == localId }

    override suspend fun countActiveEntriesOnDate(userId: String, workDateIso: String): Int =
        store.value.count {
            it.userId == userId && it.workDate == workDateIso && it.syncState != "PENDING_DELETE"
        }

    override suspend fun listPending(userId: String): List<WorkEntryEntity> =
        store.value.filter { it.userId == userId && it.syncState != "SYNCED" }

    override suspend fun listAllInMonth(
        userId: String,
        entryType: String,
        startDateIso: String,
        endExclusiveDateIso: String,
    ): List<WorkEntryEntity> = store.value.filter {
        it.userId == userId &&
            it.entryType == entryType &&
            it.workDate >= startDateIso &&
            it.workDate < endExclusiveDateIso
    }

    override suspend fun upsert(entity: WorkEntryEntity) {
        store.value = store.value.filterNot {
            it.localId == entity.localId ||
                (it.userId == entity.userId && it.entryType == entity.entryType && it.workDate == entity.workDate)
        } + entity
    }

    override suspend fun deleteByLocalId(localId: String) {
        store.value = store.value.filterNot { it.localId == localId }
    }

    override suspend fun deleteSyncedInMonth(
        userId: String,
        entryType: String,
        startDateIso: String,
        endExclusiveDateIso: String,
    ) {
        store.value = store.value.filterNot {
            it.userId == userId &&
                it.entryType == entryType &&
                it.workDate >= startDateIso &&
                it.workDate < endExclusiveDateIso &&
                it.syncState == "SYNCED"
        }
    }

    override suspend fun deleteOtherUsers(activeUserId: String) {
        store.value = store.value.filter { it.userId == activeUserId }
    }

    override suspend fun deleteAll() {
        store.value = emptyList()
    }
}
