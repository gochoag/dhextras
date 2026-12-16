package com.dhextras.app.feature.admin.presentation

import com.dhextras.app.core.data.reminder.WorkManagerReminderScheduler
import com.dhextras.app.core.domain.AdminEntriesFilter
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.SyncState
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.core.domain.UserRole
import com.dhextras.app.core.domain.WorkEntry
import com.dhextras.app.core.domain.WorkerSummary
import com.dhextras.app.feature.admin.domain.AdminRepository
import com.dhextras.app.feature.admin.domain.AdminSaveEntryUseCase
import com.dhextras.app.feature.admin.domain.CreateWorkerUseCase
import com.dhextras.app.feature.admin.domain.ResetWorkerPasswordUseCase
import com.dhextras.app.feature.auth.domain.LogoutUseCase
import com.dhextras.app.feature.entries.data.FixedClock
import com.dhextras.app.feature.entries.presentation.FakeAuthRepository
import com.dhextras.app.feature.entries.presentation.FakeConnectivityMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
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
import java.time.ZoneId
import java.time.ZonedDateTime

@OptIn(ExperimentalCoroutinesApi::class)
class AdminViewModelAndReminderTest {

    private val testDispatcher = StandardTestDispatcher()

    private val adminUser = UserProfile(
        id = "admin-1",
        fullName = "Alex Admin",
        username = "admin",
        role = UserRole.SUPERADMIN,
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun adminSaveEntryUseCaseBlocksMissingWorkerAndFutureDates() = runTest(testDispatcher) {
        val repo = FakeAdminRepository()
        val clock = FixedClock(LocalDate.of(2026, 12, 15))
        val useCase = AdminSaveEntryUseCase(repo, clock)

        assertEquals(
            AppResult.Failure(AppError.MissingTargetWorker),
            useCase(null, EntryType.HOURS, LocalDate.of(2026, 12, 15), listOf("A10")),
        )
        assertEquals(
            AppResult.Failure(AppError.FutureDateNotAllowed),
            useCase("w-1", EntryType.HOURS, LocalDate.of(2026, 12, 16), listOf("A10")),
        )
        assertTrue(
            useCase("w-1", EntryType.DAYS, LocalDate.of(2026, 10, 5), listOf("B4")) is AppResult.Success,
        )
    }

    @Test
    fun adminViewModelCoversFiltersWorkerSearchCreateDuplicateResetPasswordAndDeleteUndo() = runTest(testDispatcher) {
        val repo = FakeAdminRepository()
        val clock = FixedClock(LocalDate.of(2026, 12, 15))
        val vm = AdminViewModel(
            adminUser = adminUser,
            adminRepository = repo,
            createWorkerUseCase = CreateWorkerUseCase(repo),
            resetWorkerPasswordUseCase = ResetWorkerPasswordUseCase(repo),
            adminSaveEntryUseCase = AdminSaveEntryUseCase(repo, clock),
            logoutUseCase = LogoutUseCase(FakeAuthRepository(adminUser)),
            connectivityMonitor = FakeConnectivityMonitor(true),
            clock = clock,
        )
        runCurrent()

        assertEquals(1, vm.uiState.value.workers.size)

        // Top-to-bottom validation + duplicate username rejection
        vm.openCreateWorkerDialog()
        vm.onCreateWorkerFullNameChange("A")
        vm.onCreateWorkerUsernameChange("bad user")
        vm.onCreateWorkerPasswordChange("123")
        vm.submitCreateWorker()
        runCurrent()
        assertEquals(AppError.InvalidFullName, vm.uiState.value.createWorkerDialog?.error)

        vm.onCreateWorkerFullNameChange("Elena Castro")
        vm.submitCreateWorker()
        runCurrent()
        assertEquals(AppError.InvalidUsername, vm.uiState.value.createWorkerDialog?.error)

        vm.onCreateWorkerUsernameChange("projas")
        vm.onCreateWorkerPasswordChange("pass2026")
        vm.submitCreateWorker()
        runCurrent()
        assertEquals(AppError.DuplicateUsername, vm.uiState.value.createWorkerDialog?.error)

        vm.onCreateWorkerUsernameChange("ecastro")
        vm.submitCreateWorker()
        runCurrent()
        assertNull(vm.uiState.value.createWorkerDialog)
        assertEquals(2, vm.uiState.value.workers.size)

        // Worker directory search filter
        vm.onWorkerSearchChange("elena")
        assertEquals(listOf("ecastro"), vm.uiState.value.filteredWorkers.map { it.username })
        vm.onWorkerSearchChange("")
        assertEquals(2, vm.uiState.value.filteredWorkers.size)

        // Reset password validation and success
        val worker = vm.uiState.value.workers.first()
        vm.openResetPasswordDialog(worker)
        vm.onResetPasswordChange("123")
        vm.submitResetPassword()
        runCurrent()
        assertEquals(AppError.InvalidPassword, vm.uiState.value.resetPasswordDialog?.error)

        vm.onResetPasswordChange("newpass2026")
        vm.submitResetPassword()
        runCurrent()
        assertNull(vm.uiState.value.resetPasswordDialog)
        assertEquals("newpass2026", repo.lastResetPassword)

        // Past month entry creation, type filter, debounced lot search, delete + undo
        vm.previousMonth()
        runCurrent()
        assertEquals(YearMonth.of(2026, 11), vm.uiState.value.selectedMonth)

        vm.viewWorkerEntries(worker)
        runCurrent()
        assertEquals(worker.id, vm.uiState.value.selectedWorkerId)
        assertEquals(AdminTab.ENTRIES, vm.uiState.value.activeTab)

        vm.openAddEntryEditor()
        vm.onEditorSelectLetter('D')
        vm.onEditorAppendDigit('1')
        vm.onEditorAppendDigit('2')
        vm.saveEditorEntry()
        runCurrent()
        assertNull(vm.uiState.value.editorState)
        assertEquals(1, vm.uiState.value.entries.size)
        assertEquals(LocalDate.of(2026, 11, 30), vm.uiState.value.entries.first().workDate)

        // Entry type filter
        vm.selectEntryTypeFilter(EntryType.DAYS)
        runCurrent()
        assertEquals(0, vm.uiState.value.entries.size)
        vm.selectEntryTypeFilter(EntryType.HOURS)
        runCurrent()
        assertEquals(1, vm.uiState.value.entries.size)

        // Debounced lot search filter
        vm.onLotQueryChange("Z99")
        advanceTimeBy(250L)
        runCurrent()
        assertEquals(0, vm.uiState.value.entries.size)
        vm.onLotQueryChange("D12")
        advanceTimeBy(250L)
        runCurrent()
        assertEquals(1, vm.uiState.value.entries.size)

        // Delete entry and undo restores it
        val created = vm.uiState.value.entries.first()
        vm.requestDeleteEntry(created)
        vm.confirmDeleteEntry()
        runCurrent()
        assertEquals(0, vm.uiState.value.entries.size)
        assertNotNull(vm.uiState.value.snackbar?.deletedEntryForUndo)

        vm.undoDeleteEntry()
        runCurrent()
        assertEquals(1, vm.uiState.value.entries.size)

        // Cannot navigate past current month
        vm.nextMonth()
        vm.nextMonth()
        runCurrent()
        assertEquals(YearMonth.of(2026, 12), vm.uiState.value.selectedMonth)
    }

    @Test
    fun adminViewModelBackNavigationUnwindsWorkerDrillDownFiltersAndTabStack() = runTest(testDispatcher) {
        val repo = FakeAdminRepository()
        val clock = FixedClock(LocalDate.of(2026, 12, 15))
        val vm = AdminViewModel(
            adminUser = adminUser,
            adminRepository = repo,
            createWorkerUseCase = CreateWorkerUseCase(repo),
            resetWorkerPasswordUseCase = ResetWorkerPasswordUseCase(repo),
            adminSaveEntryUseCase = AdminSaveEntryUseCase(repo, clock),
            logoutUseCase = LogoutUseCase(FakeAuthRepository(adminUser)),
            connectivityMonitor = FakeConnectivityMonitor(true),
            clock = clock,
        )
        runCurrent()

        // Root ENTRIES without filter allows exit
        assertFalse(vm.uiState.value.canNavigateBack)
        assertFalse(vm.navigateBack())

        // Direct worker filter in ENTRIES clears on Back without exiting app
        val worker = vm.uiState.value.workers.first()
        vm.selectWorkerFilter(worker.id)
        runCurrent()
        assertTrue(vm.uiState.value.canNavigateBack)
        assertTrue(vm.navigateBack())
        runCurrent()
        assertNull(vm.uiState.value.selectedWorkerId)
        assertEquals(AdminTab.ENTRIES, vm.uiState.value.activeTab)
        assertFalse(vm.uiState.value.canNavigateBack)

        // WORKERS -> "Ver registros" -> ENTRIES (filtered) -> Back returns to WORKERS -> Back returns to ENTRIES
        vm.selectTab(AdminTab.WORKERS)
        runCurrent()
        vm.viewWorkerEntries(worker)
        runCurrent()
        assertEquals(AdminTab.ENTRIES, vm.uiState.value.activeTab)
        assertEquals(worker.id, vm.uiState.value.selectedWorkerId)
        assertTrue(vm.uiState.value.openedEntriesFromWorkerDirectory)

        assertTrue(vm.navigateBack())
        runCurrent()
        assertEquals(AdminTab.WORKERS, vm.uiState.value.activeTab)
        assertNull(vm.uiState.value.selectedWorkerId)
        assertFalse(vm.uiState.value.openedEntriesFromWorkerDirectory)

        assertTrue(vm.navigateBack())
        runCurrent()
        assertEquals(AdminTab.ENTRIES, vm.uiState.value.activeTab)
        assertFalse(vm.uiState.value.canNavigateBack)

        // Multi-tab history: ENTRIES -> WORKERS -> ACCOUNT -> Back -> WORKERS -> Back -> ENTRIES
        vm.selectTab(AdminTab.WORKERS)
        vm.selectTab(AdminTab.ACCOUNT)
        assertTrue(vm.navigateBack())
        assertEquals(AdminTab.WORKERS, vm.uiState.value.activeTab)
        assertTrue(vm.navigateBack())
        assertEquals(AdminTab.ENTRIES, vm.uiState.value.activeTab)
        assertFalse(vm.navigateBack())

        // Clearing filter via "Ver todos" after worker drill-down resets stale tabBackStack
        vm.selectTab(AdminTab.WORKERS)
        vm.viewWorkerEntries(worker)
        runCurrent()
        vm.selectWorkerFilter(null)
        runCurrent()
        assertEquals(AdminTab.ENTRIES, vm.uiState.value.activeTab)
        assertNull(vm.uiState.value.selectedWorkerId)
        assertFalse(vm.uiState.value.openedEntriesFromWorkerDirectory)
        assertTrue(vm.uiState.value.tabBackStack.isEmpty())
        assertFalse(vm.uiState.value.canNavigateBack)
        assertFalse(vm.navigateBack())

        // Same invariant from deeper history: ENTRIES -> ACCOUNT -> WORKERS -> viewWorkerEntries -> Ver todos
        vm.selectTab(AdminTab.ACCOUNT)
        vm.selectTab(AdminTab.WORKERS)
        vm.viewWorkerEntries(worker)
        runCurrent()
        vm.selectWorkerFilter(null)
        runCurrent()
        assertEquals(AdminTab.ENTRIES, vm.uiState.value.activeTab)
        assertTrue(vm.uiState.value.tabBackStack.isEmpty())
        assertFalse(vm.uiState.value.canNavigateBack)
        assertFalse(vm.navigateBack())

        // Tapping ENTRIES bottom tab while in worker drill-down clears stale tabBackStack cleanly
        vm.selectTab(AdminTab.ACCOUNT)
        vm.selectTab(AdminTab.WORKERS)
        vm.viewWorkerEntries(worker)
        runCurrent()
        vm.selectTab(AdminTab.ENTRIES)
        runCurrent()
        assertFalse(vm.uiState.value.openedEntriesFromWorkerDirectory)
        assertTrue(vm.uiState.value.tabBackStack.isEmpty())
        assertTrue(vm.navigateBack()) // clears selectedWorkerId
        runCurrent()
        assertNull(vm.uiState.value.selectedWorkerId)
        assertFalse(vm.uiState.value.canNavigateBack)
        assertFalse(vm.navigateBack()) // exits cleanly without stale stack jump
    }

    @Test
    fun reminderDelayComputesSameDayBeforeTargetHourAndNextDayAfter() {
        val zone = ZoneId.of("America/Lima")
        val beforeTarget = ZonedDateTime.of(2026, 12, 15, 17, 30, 0, 0, zone)
        val delaySameDay = WorkManagerReminderScheduler.computeDelayUntilNextHourMillis(19, beforeTarget)
        assertEquals(90L * 60L * 1000L, delaySameDay)

        val afterTarget = ZonedDateTime.of(2026, 12, 15, 19, 0, 0, 0, zone)
        val delayNextDay = WorkManagerReminderScheduler.computeDelayUntilNextHourMillis(19, afterTarget)
        assertEquals(24L * 60L * 60L * 1000L, delayNextDay)
        assertTrue(delayNextDay > delaySameDay)
    }
}

private class FakeAdminRepository : AdminRepository {
    val workers = mutableListOf(
        WorkerSummary(
            id = "w-1",
            fullName = "Pedro Rojas",
            username = "projas",
            role = UserRole.WORKER,
            isActive = true,
            hoursEntryCount = 2,
            daysEntryCount = 1,
            createdAt = "2026-12-01T10:00:00Z",
        ),
    )
    val savedEntries = mutableListOf<WorkEntry>()
    var lastResetPassword: String? = null

    override suspend fun listEntries(filter: AdminEntriesFilter): AppResult<List<WorkEntry>> {
        val q = filter.lotQuery.trim().uppercase()
        val filtered = savedEntries.filter { entry ->
            (filter.workerId == null || entry.userId == filter.workerId) &&
                (filter.entryType == null || entry.entryType == filter.entryType) &&
                YearMonth.from(entry.workDate) == filter.yearMonth &&
                (q.isEmpty() || entry.lots.any { it.value.contains(q) })
        }
        return AppResult.Success(filtered)
    }

    override suspend fun listWorkers(search: String): AppResult<List<WorkerSummary>> =
        AppResult.Success(workers.toList())

    override suspend fun createWorker(
        fullName: String,
        username: String,
        password: String,
    ): AppResult<WorkerSummary> {
        if (workers.any { it.username == username }) {
            return AppResult.Failure(AppError.DuplicateUsername)
        }
        val created = WorkerSummary(
            id = "w-${workers.size + 1}",
            fullName = fullName,
            username = username,
            role = UserRole.WORKER,
            isActive = true,
            hoursEntryCount = 0,
            daysEntryCount = 0,
            createdAt = "2026-12-15T10:00:00Z",
        )
        workers.add(created)
        return AppResult.Success(created)
    }

    override suspend fun resetWorkerPassword(workerId: String, newPassword: String): AppResult<Unit> {
        lastResetPassword = newPassword
        return AppResult.Success(Unit)
    }

    override suspend fun upsertWorkerEntry(
        targetWorkerId: String,
        entryType: EntryType,
        workDate: LocalDate,
        lots: List<LotCode>,
    ): AppResult<WorkEntry> {
        val owner = workers.first { it.id == targetWorkerId }
        val entry = WorkEntry(
            localId = "e-${savedEntries.size + 1}",
            remoteId = "e-${savedEntries.size + 1}",
            userId = owner.id,
            workerFullName = owner.fullName,
            workerUsername = owner.username,
            entryType = entryType,
            workDate = workDate,
            lots = lots,
            syncState = SyncState.SYNCED,
            updatedAtMillis = 1000L,
        )
        savedEntries.removeAll { it.userId == targetWorkerId && it.entryType == entryType && it.workDate == workDate }
        savedEntries.add(entry)
        return AppResult.Success(entry)
    }

    override suspend fun deleteEntry(entryId: String): AppResult<Unit> {
        savedEntries.removeAll { it.remoteId == entryId }
        return AppResult.Success(Unit)
    }
}
