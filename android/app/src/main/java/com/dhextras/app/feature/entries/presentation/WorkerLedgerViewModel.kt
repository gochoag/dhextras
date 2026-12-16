package com.dhextras.app.feature.entries.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhextras.app.core.data.local.ReminderSettingsStore
import com.dhextras.app.core.data.network.ConnectivityMonitor
import com.dhextras.app.core.data.reminder.ReminderScheduler
import com.dhextras.app.core.domain.AppClock
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.BossReportFormatter
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.NotebookReportData
import com.dhextras.app.core.domain.ReminderSettings
import com.dhextras.app.core.domain.SyncBadgeStatus
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.core.domain.WorkDatePolicy
import com.dhextras.app.core.domain.WorkEntry
import com.dhextras.app.feature.auth.domain.LogoutUseCase
import com.dhextras.app.feature.entries.domain.DeleteWorkerEntryUseCase
import com.dhextras.app.feature.entries.domain.SaveWorkerEntryUseCase
import com.dhextras.app.feature.entries.domain.WorkerEntryRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

enum class WorkerTab {
    HOURS,
    DAYS,
    ALERTS,
}

sealed interface WorkerSnackbarMessage {
    data object EntrySaved : WorkerSnackbarMessage
    data object EntrySavedOffline : WorkerSnackbarMessage
    data object EntryDeleted : WorkerSnackbarMessage
    data object EntryRestored : WorkerSnackbarMessage
    data object ReportShareFailed : WorkerSnackbarMessage
    data object TestAlertSent : WorkerSnackbarMessage
    data object NotificationPermissionNeeded : WorkerSnackbarMessage
    data class ErrorNotice(val error: AppError) : WorkerSnackbarMessage
}

sealed interface WorkerUndoAction {
    data class RestoreDeleted(val deletedEntry: WorkEntry) : WorkerUndoAction
    data class RevertSave(val savedEntry: WorkEntry, val previousEntry: WorkEntry?) : WorkerUndoAction
}

data class WorkerSnackbarState(
    val message: WorkerSnackbarMessage,
    val undoAction: WorkerUndoAction? = null,
)

data class WorkerLedgerUiState(
    val user: UserProfile,
    val activeTab: WorkerTab = WorkerTab.HOURS,
    val tabBackStack: List<WorkerTab> = emptyList(),
    val hoursMonth: YearMonth,
    val daysMonth: YearMonth,
    val entries: List<WorkEntry> = emptyList(),
    val isRefreshing: Boolean = false,
    val pendingSyncCount: Int = 0,
    val isOnline: Boolean = true,
    val lastSyncError: AppError? = null,
    val editorState: GuidedEditorState? = null,
    val editorExternalError: AppError? = null,
    val pendingDeleteEntry: WorkEntry? = null,
    val bossReportData: NotebookReportData? = null,
    val showLogoutDialog: Boolean = false,
    val reminderSettings: ReminderSettings = ReminderSettings(),
    val snackbar: WorkerSnackbarState? = null,
) {
    val activeEntryType: EntryType
        get() = if (activeTab == WorkerTab.DAYS) EntryType.DAYS else EntryType.HOURS

    val activeMonth: YearMonth
        get() = if (activeTab == WorkerTab.DAYS) daysMonth else hoursMonth

    val canNavigateBack: Boolean
        get() = tabBackStack.isNotEmpty() || activeTab != WorkerTab.HOURS

    val syncBadgeStatus: SyncBadgeStatus
        get() = when {
            !isOnline -> SyncBadgeStatus.OFFLINE
            lastSyncError != null && lastSyncError != AppError.NoInternet -> SyncBadgeStatus.ERROR
            else -> SyncBadgeStatus.SYNCED
        }
}

@OptIn(ExperimentalCoroutinesApi::class)
class WorkerLedgerViewModel(
    private val user: UserProfile,
    private val repository: WorkerEntryRepository,
    private val saveEntryUseCase: SaveWorkerEntryUseCase,
    private val deleteEntryUseCase: DeleteWorkerEntryUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val connectivityMonitor: ConnectivityMonitor,
    private val reminderSettingsStore: ReminderSettingsStore,
    private val reminderScheduler: ReminderScheduler,
    private val clock: AppClock,
) : ViewModel() {

    private val currentMonthFlow = MutableStateFlow(YearMonth.from(clock.today()))
    private val activeTypeFlow = MutableStateFlow(EntryType.HOURS)
    private var snackbarJob: Job? = null

    private val _uiState = MutableStateFlow(
        WorkerLedgerUiState(
            user = user,
            hoursMonth = YearMonth.from(clock.today()),
            daysMonth = YearMonth.from(clock.today()),
            isOnline = connectivityMonitor.isOnline.value,
            reminderSettings = reminderSettingsStore.read(),
        ),
    )
    val uiState: StateFlow<WorkerLedgerUiState> = _uiState.asStateFlow()

    init {
        observeEntries()
        observePendingAndConnectivity()
        observeReminderSettings()
        refreshActiveMonth()
    }

    fun today(): LocalDate = clock.today()

    private fun observeEntries() {
        viewModelScope.launch {
            combine(activeTypeFlow, currentMonthFlow) { type, month -> type to month }
                .flatMapLatest { (type, month) ->
                    repository.observeEntries(user.id, type, month)
                }
                .collect { entries ->
                    _uiState.update { it.copy(entries = entries) }
                }
        }
    }

    private fun observePendingAndConnectivity() {
        viewModelScope.launch {
            repository.observePendingCount(user.id).collect { pending ->
                _uiState.update { it.copy(pendingSyncCount = pending) }
            }
        }
        viewModelScope.launch {
            var wasOnline = connectivityMonitor.isOnline.value
            connectivityMonitor.isOnline.collect { online ->
                _uiState.update { state ->
                    state.copy(
                        isOnline = online,
                        lastSyncError = if (online) state.lastSyncError else null,
                    )
                }
                if (online && !wasOnline) {
                    syncAndRefresh()
                }
                wasOnline = online
            }
        }
    }

    private fun observeReminderSettings() {
        viewModelScope.launch {
            reminderSettingsStore.settings.collect { settings ->
                _uiState.update { it.copy(reminderSettings = settings) }
            }
        }
    }

    fun selectTab(tab: WorkerTab) {
        val current = _uiState.value
        val nextStack = when {
            tab == current.activeTab -> current.tabBackStack
            tab == WorkerTab.HOURS -> emptyList()
            else -> current.tabBackStack.filterNot { it == tab || it == current.activeTab } + current.activeTab
        }
        applyTabSelection(tab, nextStack)
    }

    fun navigateBack(): Boolean {
        val current = _uiState.value
        if (current.bossReportData != null) {
            closeBossReport()
            return true
        }
        if (current.tabBackStack.isNotEmpty()) {
            val previousTab = current.tabBackStack.last()
            applyTabSelection(previousTab, current.tabBackStack.dropLast(1))
            return true
        }
        if (current.activeTab != WorkerTab.HOURS) {
            applyTabSelection(WorkerTab.HOURS, emptyList())
            return true
        }
        return false
    }

    private fun applyTabSelection(tab: WorkerTab, nextStack: List<WorkerTab>) {
        _uiState.update { it.copy(activeTab = tab, tabBackStack = nextStack) }
        when (tab) {
            WorkerTab.HOURS -> {
                activeTypeFlow.value = EntryType.HOURS
                currentMonthFlow.value = _uiState.value.hoursMonth
                refreshActiveMonth()
            }
            WorkerTab.DAYS -> {
                activeTypeFlow.value = EntryType.DAYS
                currentMonthFlow.value = _uiState.value.daysMonth
                refreshActiveMonth()
            }
            WorkerTab.ALERTS -> Unit
        }
    }

    fun previousMonth() {
        val current = _uiState.value
        val nextMonth = current.activeMonth.minusMonths(1)
        updateActiveMonth(nextMonth)
    }

    fun nextMonth() {
        val current = _uiState.value
        val today = clock.today()
        if (!WorkDatePolicy.canNavigateNextMonth(current.activeMonth, today)) return
        val nextMonth = current.activeMonth.plusMonths(1)
        if (!WorkDatePolicy.isMonthAllowed(nextMonth, today)) return
        updateActiveMonth(nextMonth)
    }

    private fun updateActiveMonth(month: YearMonth) {
        _uiState.update { state ->
            if (state.activeTab == WorkerTab.DAYS) {
                state.copy(daysMonth = month)
            } else {
                state.copy(hoursMonth = month)
            }
        }
        currentMonthFlow.value = month
        refreshActiveMonth()
    }

    fun refreshActiveMonth() {
        val state = _uiState.value
        val entryType = state.activeEntryType
        val month = state.activeMonth
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            when (val result = repository.refreshMonth(user.id, entryType, month)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isRefreshing = false, lastSyncError = null) }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isRefreshing = false,
                            lastSyncError = if (result.error == AppError.NoInternet) null else result.error,
                        )
                    }
                }
            }
        }
    }

    fun syncAndRefresh() {
        viewModelScope.launch {
            when (val syncResult = repository.syncPending(user.id)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(lastSyncError = null) }
                    refreshActiveMonth()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            lastSyncError = if (syncResult.error == AppError.NoInternet) null else syncResult.error,
                        )
                    }
                }
            }
        }
    }

    fun openNewEntryEditor() {
        val state = _uiState.value
        val today = clock.today()
        val entryType = state.activeEntryType
        val isShowingCurrentMonth = state.activeMonth == YearMonth.from(today)
        val cachedToday = if (isShowingCurrentMonth) {
            state.entries.firstOrNull { it.entryType == entryType && it.workDate == today }
        } else {
            null
        }

        // Open editor synchronously on the same UI frame (0ms perceived latency)
        _uiState.update {
            it.copy(
                editorExternalError = null,
                editorState = GuidedEditorState(
                    entryType = entryType,
                    workDate = today,
                    isEditingExistingDate = cachedToday != null,
                    selectedLots = cachedToday?.lots.orEmpty(),
                ),
            )
        }

        if (!isShowingCurrentMonth) {
            viewModelScope.launch {
                val existing = repository.findEntryByDate(user.id, entryType, today) ?: return@launch
                _uiState.update { current ->
                    val editor = current.editorState ?: return@update current
                    if (editor.entryType != entryType || editor.workDate != today) return@update current
                    if (editor.selectedLots.isNotEmpty() || editor.draftLetter != null) return@update current
                    current.copy(
                        editorState = editor.copy(
                            isEditingExistingDate = true,
                            selectedLots = existing.lots,
                        ),
                    )
                }
            }
        }
    }

    fun openEditEntryEditor(entry: WorkEntry) {
        val today = clock.today()
        if (!WorkDatePolicy.canMutateDate(entry.workDate, user.role, today)) {
            showSnackbar(WorkerSnackbarMessage.ErrorNotice(AppError.PastMonthLocked))
            return
        }
        _uiState.update {
            it.copy(
                editorExternalError = null,
                editorState = GuidedEditorState(
                    entryType = entry.entryType,
                    workDate = entry.workDate,
                    isEditingExistingDate = true,
                    selectedLots = entry.lots,
                ),
            )
        }
    }

    fun closeEditor() {
        _uiState.update { it.copy(editorState = null, editorExternalError = null) }
    }

    fun toggleEditorDateDrawer() {
        _uiState.update { state ->
            val editor = state.editorState ?: return@update state
            state.copy(editorState = editor.copy(isDateDrawerOpen = !editor.isDateDrawerOpen))
        }
    }

    fun onEditorSelectDate(date: LocalDate) {
        val editor = _uiState.value.editorState ?: return
        val today = clock.today()
        val dateError = WorkDatePolicy.validateMutableDate(date, user.role, today)
        if (dateError != null) {
            _uiState.update { it.copy(editorExternalError = dateError) }
            return
        }
        viewModelScope.launch {
            val existing = repository.findEntryByDate(user.id, editor.entryType, date)
            _uiState.update { state ->
                val currentEditor = state.editorState ?: return@update state
                state.copy(
                    editorExternalError = null,
                    editorState = currentEditor.copy(
                        workDate = date,
                        isDateDrawerOpen = false,
                        isEditingExistingDate = existing != null,
                        selectedLots = existing?.lots.orEmpty(),
                        draftLetter = null,
                        draftDigits = "",
                        lotError = null,
                    ),
                )
            }
        }
    }

    fun onEditorSelectLetter(letter: Char) {
        updateEditor { GuidedEditorReducer.selectLetter(it, letter) }
    }

    fun onEditorClearLetter() {
        updateEditor { GuidedEditorReducer.clearLetter(it) }
    }

    fun onEditorAppendDigit(digit: Char) {
        updateEditor { GuidedEditorReducer.appendDigit(it, digit) }
    }

    fun onEditorEraseDigit() {
        updateEditor { GuidedEditorReducer.eraseDigit(it) }
    }

    fun onEditorCommitLot() {
        updateEditor { GuidedEditorReducer.commitDraftLot(it) }
    }

    fun onEditorRemoveLot(lot: LotCode) {
        updateEditor { GuidedEditorReducer.removeLot(it, lot) }
    }

    fun saveEditorEntry() {
        val currentEditor = _uiState.value.editorState ?: return
        if (currentEditor.isSaving) return
        val (updatedEditor, lotsToSave) = GuidedEditorReducer.prepareForSave(currentEditor)
        if (lotsToSave == null) {
            _uiState.update { it.copy(editorState = updatedEditor) }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    editorState = updatedEditor.copy(isSaving = true),
                    editorExternalError = null,
                )
            }
            when (
                val result = saveEntryUseCase(
                    user = user,
                    entryType = updatedEditor.entryType,
                    workDate = updatedEditor.workDate,
                    rawLots = lotsToSave.map { it.value },
                )
            ) {
                is AppResult.Success -> {
                    val outcome = result.value
                    _uiState.update {
                        it.copy(
                            editorState = null,
                            editorExternalError = null,
                            lastSyncError = if (outcome.savedOffline) it.lastSyncError else null,
                        )
                    }
                    showSnackbar(
                        message = if (outcome.savedOffline) {
                            WorkerSnackbarMessage.EntrySavedOffline
                        } else {
                            WorkerSnackbarMessage.EntrySaved
                        },
                        undoAction = WorkerUndoAction.RevertSave(
                            savedEntry = outcome.entry,
                            previousEntry = outcome.previousEntry,
                        ),
                    )
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            editorState = updatedEditor.copy(isSaving = false),
                            editorExternalError = result.error,
                        )
                    }
                }
            }
        }
    }

    fun requestDeleteEntry(entry: WorkEntry) {
        _uiState.update { it.copy(pendingDeleteEntry = entry) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(pendingDeleteEntry = null) }
    }

    fun confirmDeleteEntry() {
        val target = _uiState.value.pendingDeleteEntry ?: return
        _uiState.update { it.copy(pendingDeleteEntry = null) }
        viewModelScope.launch {
            when (val result = deleteEntryUseCase(user, target)) {
                is AppResult.Success -> {
                    showSnackbar(
                        message = WorkerSnackbarMessage.EntryDeleted,
                        undoAction = WorkerUndoAction.RestoreDeleted(result.value),
                    )
                }
                is AppResult.Failure -> {
                    showSnackbar(WorkerSnackbarMessage.ErrorNotice(result.error))
                }
            }
        }
    }

    fun performUndo() {
        val action = _uiState.value.snackbar?.undoAction ?: return
        dismissSnackbar()
        viewModelScope.launch {
            when (action) {
                is WorkerUndoAction.RestoreDeleted -> {
                    when (val result = repository.restoreEntry(user, action.deletedEntry)) {
                        is AppResult.Success -> showSnackbar(WorkerSnackbarMessage.EntryRestored)
                        is AppResult.Failure -> showSnackbar(WorkerSnackbarMessage.ErrorNotice(result.error))
                    }
                }
                is WorkerUndoAction.RevertSave -> {
                    val previous = action.previousEntry
                    val result = if (previous != null) {
                        repository.restoreEntry(user, previous)
                    } else {
                        repository.deleteEntry(user, action.savedEntry)
                    }
                    when (result) {
                        is AppResult.Success -> showSnackbar(WorkerSnackbarMessage.EntryRestored)
                        is AppResult.Failure -> showSnackbar(WorkerSnackbarMessage.ErrorNotice(result.error))
                    }
                }
            }
        }
    }

    fun openBossReport() {
        val state = _uiState.value
        val report = BossReportFormatter.buildNotebookData(
            entryType = state.activeEntryType,
            yearMonth = state.activeMonth,
            workerFullName = user.fullName,
            entries = state.entries,
        )
        _uiState.update { it.copy(bossReportData = report) }
    }

    fun closeBossReport() {
        _uiState.update { it.copy(bossReportData = null) }
    }

    fun notifyReportShareFailed() {
        showSnackbar(WorkerSnackbarMessage.ReportShareFailed)
    }

    fun setReminderEnabled(enabled: Boolean) {
        val updated = _uiState.value.reminderSettings.copy(enabled = enabled)
        reminderSettingsStore.update(updated)
        reminderScheduler.applySettings(updated)
    }

    fun setReminderHour(hour: Int) {
        val updated = _uiState.value.reminderSettings.copy(hourOfDay = hour)
        reminderSettingsStore.update(updated)
        reminderScheduler.applySettings(updated)
    }

    fun sendTestNotification() {
        val shown = reminderScheduler.showTestNotification()
        if (shown) {
            showSnackbar(WorkerSnackbarMessage.TestAlertSent)
        } else {
            showSnackbar(WorkerSnackbarMessage.NotificationPermissionNeeded)
        }
    }

    fun requestLogout() {
        _uiState.update { it.copy(showLogoutDialog = true) }
    }

    fun dismissLogoutDialog() {
        _uiState.update { it.copy(showLogoutDialog = false) }
    }

    fun confirmLogout() {
        _uiState.update { it.copy(showLogoutDialog = false) }
        viewModelScope.launch {
            reminderScheduler.cancel()
            logoutUseCase(allDevices = false)
        }
    }

    private fun updateEditor(transform: (GuidedEditorState) -> GuidedEditorState) {
        _uiState.update { state ->
            val current = state.editorState ?: return@update state
            state.copy(
                editorState = transform(current),
                editorExternalError = null,
            )
        }
    }

    private fun showSnackbar(
        message: WorkerSnackbarMessage,
        undoAction: WorkerUndoAction? = null,
    ) {
        snackbarJob?.cancel()
        _uiState.update { it.copy(snackbar = WorkerSnackbarState(message, undoAction)) }
        snackbarJob = viewModelScope.launch {
            delay(5200L)
            _uiState.update { it.copy(snackbar = null) }
        }
    }

    private fun dismissSnackbar() {
        snackbarJob?.cancel()
        _uiState.update { it.copy(snackbar = null) }
    }
}
