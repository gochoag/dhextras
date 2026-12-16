package com.dhextras.app.feature.entries.presentation

import com.dhextras.app.core.data.local.ReminderSettingsStore
import com.dhextras.app.core.data.network.ConnectivityMonitor
import com.dhextras.app.core.data.reminder.ReminderScheduler
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.ReminderSettings
import com.dhextras.app.core.domain.SyncBadgeStatus
import com.dhextras.app.core.domain.SyncState
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.core.domain.UserRole
import com.dhextras.app.core.domain.WorkEntry
import com.dhextras.app.feature.auth.domain.AuthRepository
import com.dhextras.app.feature.auth.domain.LogoutUseCase
import com.dhextras.app.feature.entries.data.FixedClock
import com.dhextras.app.feature.entries.data.InMemoryWorkEntryLocalDataSource
import com.dhextras.app.feature.entries.domain.DeleteWorkerEntryUseCase
import com.dhextras.app.feature.entries.domain.SaveWorkEntryOutcome
import com.dhextras.app.feature.entries.domain.SaveWorkerEntryUseCase
import com.dhextras.app.feature.entries.domain.WorkerEntryRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class GuidedEditorAndViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val worker = UserProfile(
        id = "u-1",
        fullName = "Jorge Paredes",
        username = "jparedes",
        role = UserRole.WORKER,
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
    fun reducerCoversNaturalSingleAndTwoDigitLotsZeroGuardDuplicatesRemoveAndSaveAutoCommit() {
        var state = GuidedEditorState(
            entryType = EntryType.HOURS,
            workDate = LocalDate.of(2026, 12, 15),
        )

        // Empty save rejected
        val (emptySaveState, emptyLots) = GuidedEditorReducer.prepareForSave(state)
        assertEquals(LotBuilderError.EmptyLotsOnSave, emptySaveState.lotError)
        assertNull(emptyLots)

        // Invalid letter (N-tilde) is ignored
        state = GuidedEditorReducer.selectLetter(state, '\u00D1')
        assertNull(state.draftLetter)

        // Letter with zero digits cannot commit or save when selectedLots is empty
        state = GuidedEditorReducer.selectLetter(state, 'B')
        assertEquals(LotBuilderError.IncompleteLot, GuidedEditorReducer.commitDraftLot(state).lotError)
        val (noDigitSave, noDigitLots) = GuidedEditorReducer.prepareForSave(state)
        assertEquals(LotBuilderError.IncompleteLot, noDigitSave.lotError)
        assertNull(noDigitLots)

        // Leading zero is rejected immediately and never appended
        state = GuidedEditorReducer.appendDigit(state, '0')
        assertEquals(LotBuilderError.ZeroNumberNotAllowed, state.lotError)
        assertEquals("", state.draftDigits)

        // Single digit 1..9 is immediately ready (B4) and backspace erases digit then letter
        state = GuidedEditorReducer.appendDigit(state, '4')
        assertNull(state.lotError)
        assertEquals("B4", state.readyDraftLot?.value)
        state = GuidedEditorReducer.eraseDigit(state)
        assertEquals("", state.draftDigits)
        assertEquals('B', state.draftLetter)
        state = GuidedEditorReducer.eraseDigit(state)
        assertNull(state.draftLetter)

        // Commit single-digit lot A5 directly without leading zero
        state = GuidedEditorReducer.selectLetter(state, 'A')
        state = GuidedEditorReducer.appendDigit(state, '5')
        state = GuidedEditorReducer.commitDraftLot(state)
        assertEquals(listOf("A5"), state.selectedLots.map { it.value })
        assertNull(state.draftLetter)

        // Zero IS allowed as second digit (B10)
        state = GuidedEditorReducer.selectLetter(state, 'B')
        state = GuidedEditorReducer.appendDigit(state, '1')
        state = GuidedEditorReducer.appendDigit(state, '0')
        state = GuidedEditorReducer.commitDraftLot(state)
        assertEquals(listOf("A5", "B10"), state.selectedLots.map { it.value })

        // Duplicate rejection on both commit and save
        val dupDraft = state.copy(draftLetter = 'A', draftDigits = "5")
        assertEquals(LotBuilderError.DuplicateLot("A5"), GuidedEditorReducer.commitDraftLot(dupDraft).lotError)
        val (dupSaveState, dupSaveLots) = GuidedEditorReducer.prepareForSave(dupDraft)
        assertEquals(LotBuilderError.DuplicateLot("A5"), dupSaveState.lotError)
        assertNull(dupSaveLots)

        // Auto-commit valid 1-digit draft C7 on save without tapping add-lot first
        val autoCommitDraft = state.copy(draftLetter = 'C', draftDigits = "7")
        val (afterSave, finalLots) = GuidedEditorReducer.prepareForSave(autoCommitDraft)
        assertNull(afterSave.lotError)
        assertEquals(listOf("A5", "B10", "C7"), finalLots?.map { it.value })

        // Remove lot
        val removed = GuidedEditorReducer.removeLot(afterSave, finalLots!!.first())
        assertEquals(listOf("B10", "C7"), removed.selectedLots.map { it.value })
    }

    @Test
    fun reducerHandlesEdgeCasesNoLetterThirdDigitNonDigitClearAndDanglingLetterOnSave() {
        val base = GuidedEditorState(
            entryType = EntryType.HOURS,
            workDate = LocalDate.of(2026, 12, 15),
        )

        // Appending digit with no letter selected is a no-op
        assertEquals(base, GuidedEditorReducer.appendDigit(base, '5'))

        // Committing with no letter yields IncompleteLot
        assertEquals(LotBuilderError.IncompleteLot, GuidedEditorReducer.commitDraftLot(base).lotError)

        // Erasing when already empty keeps state clean without throwing
        val erasedEmpty = GuidedEditorReducer.eraseDigit(base)
        assertNull(erasedEmpty.draftLetter)
        assertEquals("", erasedEmpty.draftDigits)

        // Non-digit character is ignored; 3rd digit is ignored once length == 2
        var building = GuidedEditorReducer.selectLetter(base, 'B')
        building = GuidedEditorReducer.appendDigit(building, 'x')
        assertEquals("", building.draftDigits)
        building = GuidedEditorReducer.appendDigit(building, '1')
        building = GuidedEditorReducer.appendDigit(building, '0')
        building = GuidedEditorReducer.appendDigit(building, '5')
        assertEquals("10", building.draftDigits)
        assertEquals("B10", building.readyDraftLot?.value)

        // clearLetter resets draftLetter, draftDigits, and any prior error
        val withErr = building.copy(lotError = LotBuilderError.ZeroNumberNotAllowed)
        val cleared = GuidedEditorReducer.clearLetter(withErr)
        assertNull(cleared.draftLetter)
        assertEquals("", cleared.draftDigits)
        assertNull(cleared.lotError)

        // Auto-commit valid 2-digit draft C15 on save
        val existingA4 = (LotCode.parse("A4") as AppResult.Success).value
        val twoDigitAutoCommit = base.copy(
            selectedLots = listOf(existingA4),
            draftLetter = 'C',
            draftDigits = "15",
        )
        val (savedTwoDigitState, savedTwoDigitLots) = GuidedEditorReducer.prepareForSave(twoDigitAutoCommit)
        assertNull(savedTwoDigitState.lotError)
        assertEquals(listOf("A4", "C15"), savedTwoDigitLots?.map { it.value })

        // Selected lots present + dangling draftLetter (empty digits) saves existing selectedLots cleanly
        val danglingLetter = base.copy(
            selectedLots = listOf(existingA4),
            draftLetter = 'D',
            draftDigits = "",
        )
        val (danglingState, danglingLots) = GuidedEditorReducer.prepareForSave(danglingLetter)
        assertNull(danglingState.lotError)
        assertEquals(listOf("A4"), danglingLots?.map { it.value })

        // Defensive check: corrupted leading-zero draft ("05") rejected on both commit and save
        val leadingZeroState = base.copy(draftLetter = 'A', draftDigits = "05")
        assertEquals(
            LotBuilderError.ZeroNumberNotAllowed,
            GuidedEditorReducer.commitDraftLot(leadingZeroState).lotError,
        )
        val (zeroSaveState, zeroSaveLots) = GuidedEditorReducer.prepareForSave(leadingZeroState)
        assertEquals(LotBuilderError.ZeroNumberNotAllowed, zeroSaveState.lotError)
        assertNull(zeroSaveLots)

        // Editor back action priority: date drawer -> draft letter -> close editor
        assertEquals(
            EditorBackAction.CLOSE_DATE_DRAWER,
            GuidedEditorReducer.resolveBackAction(base.copy(isDateDrawerOpen = true, draftLetter = 'B', draftDigits = "5")),
        )
        assertEquals(
            EditorBackAction.CLEAR_DRAFT_LETTER,
            GuidedEditorReducer.resolveBackAction(base.copy(isDateDrawerOpen = false, draftLetter = 'B', draftDigits = "5")),
        )
        assertEquals(
            EditorBackAction.CLOSE_EDITOR,
            GuidedEditorReducer.resolveBackAction(base.copy(isDateDrawerOpen = false, draftLetter = null)),
        )
    }

    @Test
    fun workerViewModelBackNavigationUnwindsReportAndDeduplicatedTabStackBeforeExit() = runTest(testDispatcher) {
        val local = InMemoryWorkEntryLocalDataSource()
        val fakeRepo = FakeWorkerEntryRepository(local)
        val clock = FixedClock(LocalDate.of(2026, 12, 15))
        val vm = WorkerLedgerViewModel(
            user = worker,
            repository = fakeRepo,
            saveEntryUseCase = SaveWorkerEntryUseCase(fakeRepo, clock),
            deleteEntryUseCase = DeleteWorkerEntryUseCase(fakeRepo, clock),
            logoutUseCase = LogoutUseCase(FakeAuthRepository(worker)),
            connectivityMonitor = FakeConnectivityMonitor(true),
            reminderSettingsStore = FakeReminderSettingsStore(),
            reminderScheduler = FakeReminderScheduler(),
            clock = clock,
        )
        runCurrent()

        // On root HOURS tab, back exits the app
        assertFalse(vm.uiState.value.canNavigateBack)
        assertFalse(vm.navigateBack())

        // HOURS -> DAYS -> ALERTS -> Back -> DAYS -> Back -> HOURS -> Back (exit)
        vm.selectTab(WorkerTab.DAYS)
        vm.selectTab(WorkerTab.ALERTS)
        assertTrue(vm.uiState.value.canNavigateBack)
        assertTrue(vm.navigateBack())
        assertEquals(WorkerTab.DAYS, vm.uiState.value.activeTab)

        // Boss report overlay takes priority over tab back stack
        vm.openBossReport()
        assertNotNull(vm.uiState.value.bossReportData)
        assertTrue(vm.navigateBack())
        assertNull(vm.uiState.value.bossReportData)
        assertEquals(WorkerTab.DAYS, vm.uiState.value.activeTab)

        assertTrue(vm.navigateBack())
        assertEquals(WorkerTab.HOURS, vm.uiState.value.activeTab)
        assertFalse(vm.uiState.value.canNavigateBack)
        assertFalse(vm.navigateBack())

        // Repeated alternating tabs stay deduplicated and returning to HOURS clears stack
        vm.selectTab(WorkerTab.DAYS)
        vm.selectTab(WorkerTab.ALERTS)
        vm.selectTab(WorkerTab.DAYS)
        assertEquals(listOf(WorkerTab.HOURS, WorkerTab.ALERTS), vm.uiState.value.tabBackStack)
        vm.selectTab(WorkerTab.HOURS)
        assertTrue(vm.uiState.value.tabBackStack.isEmpty())
        assertFalse(vm.uiState.value.canNavigateBack)
    }

    @Test
    fun reducerEnforcesMaxThirtyLotsOnBothCommitAndSave() {
        val thirtyLots = (1..30).map { index ->
            (LotCode.parse("A$index") as AppResult.Success).value
        }
        val fullState = GuidedEditorState(
            entryType = EntryType.HOURS,
            workDate = LocalDate.of(2026, 12, 15),
            selectedLots = thirtyLots,
            draftLetter = 'B',
            draftDigits = "1",
        )

        assertEquals(LotBuilderError.MaxLotsReached, GuidedEditorReducer.commitDraftLot(fullState).lotError)

        val (saveState, saveLots) = GuidedEditorReducer.prepareForSave(fullState)
        assertEquals(LotBuilderError.MaxLotsReached, saveState.lotError)
        assertNull(saveLots)
    }

    @Test
    fun workerViewModelCoversSectionIsolationDateLocksReconnectAndSaveDeleteUndo() = runTest(testDispatcher) {
        val local = InMemoryWorkEntryLocalDataSource()
        val fakeRepo = FakeWorkerEntryRepository(local)
        val connectivity = FakeConnectivityMonitor(initialOnline = true)
        val reminderStore = FakeReminderSettingsStore()
        val reminderScheduler = FakeReminderScheduler()
        val clock = FixedClock(LocalDate.of(2026, 12, 15))

        val vm = WorkerLedgerViewModel(
            user = worker,
            repository = fakeRepo,
            saveEntryUseCase = SaveWorkerEntryUseCase(fakeRepo, clock),
            deleteEntryUseCase = DeleteWorkerEntryUseCase(fakeRepo, clock),
            logoutUseCase = LogoutUseCase(FakeAuthRepository(worker)),
            connectivityMonitor = connectivity,
            reminderSettingsStore = reminderStore,
            reminderScheduler = reminderScheduler,
            clock = clock,
        )
        runCurrent()

        // Cannot go past current month
        vm.nextMonth()
        runCurrent()
        assertEquals(YearMonth.of(2026, 12), vm.uiState.value.hoursMonth)

        // Past month navigation and back
        vm.previousMonth()
        runCurrent()
        assertEquals(YearMonth.of(2026, 11), vm.uiState.value.hoursMonth)
        vm.nextMonth()
        runCurrent()
        assertEquals(YearMonth.of(2026, 12), vm.uiState.value.hoursMonth)

        // Save new entry via editor -> then undo RevertSave deletes newly created entry
        vm.openNewEntryEditor()
        runCurrent()
        // Reject past and future dates inside editor
        vm.onEditorSelectDate(LocalDate.of(2026, 11, 30))
        assertEquals(AppError.PastMonthLocked, vm.uiState.value.editorExternalError)
        vm.onEditorSelectDate(LocalDate.of(2026, 12, 16))
        assertEquals(AppError.FutureDateNotAllowed, vm.uiState.value.editorExternalError)

        vm.onEditorSelectLetter('A')
        vm.onEditorAppendDigit('1')
        vm.onEditorAppendDigit('0')
        vm.saveEditorEntry()
        runCurrent()
        assertEquals(1, vm.uiState.value.entries.size)
        assertTrue(vm.uiState.value.snackbar?.undoAction is WorkerUndoAction.RevertSave)

        vm.performUndo()
        runCurrent()
        assertEquals(0, vm.uiState.value.entries.size)

        // Save entry again, edit it to B20, then undo RevertSave restores A10
        vm.openNewEntryEditor()
        // Editor opens synchronously on the same frame without awaiting Room
        assertNotNull(vm.uiState.value.editorState)
        assertEquals(LocalDate.of(2026, 12, 15), vm.uiState.value.editorState?.workDate)
        runCurrent()
        vm.onEditorSelectLetter('A')
        vm.onEditorAppendDigit('1')
        vm.onEditorAppendDigit('0')
        vm.saveEditorEntry()
        runCurrent()
        val savedEntry = vm.uiState.value.entries.first()

        // Re-opening via openNewEntryEditor synchronously preloads today's existing lots
        vm.openNewEntryEditor()
        assertNotNull(vm.uiState.value.editorState)
        assertTrue(vm.uiState.value.editorState!!.isEditingExistingDate)
        assertEquals(listOf("A10"), vm.uiState.value.editorState!!.selectedLots.map { it.value })
        vm.closeEditor()

        vm.openEditEntryEditor(savedEntry)
        vm.onEditorRemoveLot(savedEntry.lots.first())
        vm.onEditorSelectLetter('B')
        vm.onEditorAppendDigit('2')
        vm.onEditorAppendDigit('0')
        vm.saveEditorEntry()
        runCurrent()
        assertEquals("15/12/2026 LOTE B20", vm.uiState.value.entries.first().literalFormat)

        vm.performUndo()
        runCurrent()
        assertEquals("15/12/2026 LOTE A10", vm.uiState.value.entries.first().literalFormat)

        // Opening boss report builds structured notebook data with "Total: 1"
        vm.openBossReport()
        val report = vm.uiState.value.bossReportData
        assertNotNull(report)
        assertEquals("JORGE PAREDES", report!!.workerNameUpper)
        assertEquals("Total: 1", report.totalLabel)
        vm.closeBossReport()
        assertNull(vm.uiState.value.bossReportData)

        // Past-month edit attempt is rejected cleanly
        val pastEntry = savedEntry.copy(workDate = LocalDate.of(2026, 11, 10))
        vm.openEditEntryEditor(pastEntry)
        assertNull(vm.uiState.value.editorState)
        assertEquals(
            WorkerSnackbarMessage.ErrorNotice(AppError.PastMonthLocked),
            vm.uiState.value.snackbar?.message,
        )

        // Switching to Days shows separate empty ledger
        vm.selectTab(WorkerTab.DAYS)
        runCurrent()
        assertEquals(0, vm.uiState.value.entries.size)

        // Delete entry then undo RestoreDeleted
        vm.selectTab(WorkerTab.HOURS)
        runCurrent()
        val currentEntry = vm.uiState.value.entries.first()
        vm.requestDeleteEntry(currentEntry)
        vm.confirmDeleteEntry()
        runCurrent()
        assertEquals(0, vm.uiState.value.entries.size)
        assertTrue(vm.uiState.value.snackbar?.undoAction is WorkerUndoAction.RestoreDeleted)

        vm.performUndo()
        runCurrent()
        assertEquals(1, vm.uiState.value.entries.size)

        // Snackbar auto-dismisses after 5.2s
        advanceTimeBy(5300L)
        runCurrent()
        assertNull(vm.uiState.value.snackbar)

        // Connectivity offline -> online triggers syncAndRefresh
        val syncCallsBefore = fakeRepo.syncPendingCalls
        connectivity.setOnline(false)
        runCurrent()
        assertEquals(SyncBadgeStatus.OFFLINE, vm.uiState.value.syncBadgeStatus)
        assertFalse(vm.uiState.value.isOnline)

        connectivity.setOnline(true)
        runCurrent()
        assertEquals(SyncBadgeStatus.SYNCED, vm.uiState.value.syncBadgeStatus)
        assertEquals(syncCallsBefore + 1, fakeRepo.syncPendingCalls)
    }
}

class FakeConnectivityMonitor(initialOnline: Boolean) : ConnectivityMonitor {
    private val _isOnline = MutableStateFlow(initialOnline)
    override val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()
    fun setOnline(online: Boolean) {
        _isOnline.value = online
    }
}

class FakeReminderSettingsStore : ReminderSettingsStore {
    private val _settings = MutableStateFlow(ReminderSettings())
    override val settings: StateFlow<ReminderSettings> = _settings.asStateFlow()
    override fun read(): ReminderSettings = _settings.value
    override fun update(settings: ReminderSettings) {
        _settings.value = settings
    }
}

class FakeReminderScheduler : ReminderScheduler {
    var appliedSettings: ReminderSettings? = null
    var cancelled: Boolean = false
    override fun applySettings(settings: ReminderSettings) {
        appliedSettings = settings
    }
    override fun showTestNotification(): Boolean = true
    override fun cancel() {
        cancelled = true
    }
}

class FakeAuthRepository(initialUser: UserProfile?) : AuthRepository {
    private val _currentUser = MutableStateFlow(initialUser)
    override val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()
    override suspend fun restoreSession(): UserProfile? = _currentUser.value
    override suspend fun login(username: String, password: String) = AppResult.Failure(AppError.Unexpected)
    override suspend fun logout(allDevices: Boolean): AppResult<Unit> {
        _currentUser.value = null
        return AppResult.Success(Unit)
    }
    override suspend fun refreshProfile() = AppResult.Failure(AppError.Unexpected)
    override fun clearSessionLocally() {
        _currentUser.value = null
    }
}

class FakeWorkerEntryRepository(
    private val local: InMemoryWorkEntryLocalDataSource,
) : WorkerEntryRepository {
    var syncPendingCalls: Int = 0

    override fun observeEntries(userId: String, entryType: EntryType, yearMonth: YearMonth): Flow<List<WorkEntry>> =
        local.observeVisibleMonth(userId, entryType, yearMonth)

    override fun observePendingCount(userId: String): Flow<Int> = local.observePendingCount(userId)

    override suspend fun findEntryByDate(userId: String, entryType: EntryType, workDate: LocalDate): WorkEntry? =
        local.findByDate(userId, entryType, workDate)

    override suspend fun hasAnyEntryOnDate(userId: String, workDate: LocalDate): Boolean =
        local.hasActiveEntryOnDate(userId, workDate)

    override suspend fun refreshMonth(userId: String, entryType: EntryType, yearMonth: YearMonth): AppResult<Unit> =
        AppResult.Success(Unit)

    override suspend fun saveEntry(
        user: UserProfile,
        entryType: EntryType,
        workDate: LocalDate,
        lots: List<LotCode>,
    ): AppResult<SaveWorkEntryOutcome> {
        val prev = local.findByDate(user.id, entryType, workDate)
        val saved = WorkEntry(
            localId = prev?.localId ?: UUID.randomUUID().toString(),
            remoteId = prev?.remoteId ?: UUID.randomUUID().toString(),
            userId = user.id,
            workerFullName = user.fullName,
            workerUsername = user.username,
            entryType = entryType,
            workDate = workDate,
            lots = lots,
            syncState = SyncState.SYNCED,
            updatedAtMillis = 1000L,
        )
        local.upsert(saved)
        return AppResult.Success(SaveWorkEntryOutcome(saved, savedOffline = false, previousEntry = prev))
    }

    override suspend fun deleteEntry(user: UserProfile, entry: WorkEntry): AppResult<WorkEntry> {
        local.deleteByLocalId(entry.localId)
        return AppResult.Success(entry)
    }

    override suspend fun restoreEntry(user: UserProfile, entry: WorkEntry): AppResult<WorkEntry> {
        local.upsert(entry)
        return AppResult.Success(entry)
    }

    override suspend fun syncPending(userId: String): AppResult<Int> {
        syncPendingCalls++
        return AppResult.Success(0)
    }

    override suspend fun clearOtherUsersLocalData(activeUserId: String) {
        local.clearOtherUsers(activeUserId)
    }

    override suspend fun clearAllLocalData() {
        local.clearAll()
    }
}
