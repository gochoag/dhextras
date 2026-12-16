package com.dhextras.app.feature.admin.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dhextras.app.core.data.network.ConnectivityMonitor
import com.dhextras.app.core.domain.AdminEntriesFilter
import com.dhextras.app.core.domain.AppClock
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.SyncBadgeStatus
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.core.domain.UserRole
import com.dhextras.app.core.domain.WorkDatePolicy
import com.dhextras.app.core.domain.WorkEntry
import com.dhextras.app.core.domain.WorkerSummary
import com.dhextras.app.feature.admin.domain.AdminRepository
import com.dhextras.app.feature.admin.domain.AdminSaveEntryUseCase
import com.dhextras.app.feature.admin.domain.CreateWorkerUseCase
import com.dhextras.app.feature.admin.domain.ResetWorkerPasswordUseCase
import com.dhextras.app.feature.auth.domain.LogoutUseCase
import com.dhextras.app.feature.entries.presentation.GuidedEditorReducer
import com.dhextras.app.feature.entries.presentation.GuidedEditorState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

enum class AdminTab {
    ENTRIES,
    WORKERS,
    ACCOUNT,
}

sealed interface AdminSnackbarMessage {
    data object EntrySaved : AdminSnackbarMessage
    data object EntryDeleted : AdminSnackbarMessage
    data object EntryRestored : AdminSnackbarMessage
    data object WorkerCreated : AdminSnackbarMessage
    data object PasswordReset : AdminSnackbarMessage
    data class ErrorNotice(val error: AppError) : AdminSnackbarMessage
}

data class AdminSnackbarState(
    val message: AdminSnackbarMessage,
    val deletedEntryForUndo: WorkEntry? = null,
)

data class CreateWorkerDialogState(
    val fullName: String = "",
    val username: String = "",
    val password: String = "",
    val isSubmitting: Boolean = false,
    val error: AppError? = null,
)

data class ResetPasswordDialogState(
    val worker: WorkerSummary,
    val newPassword: String = "",
    val isSubmitting: Boolean = false,
    val error: AppError? = null,
)

data class AdminUiState(
    val adminUser: UserProfile,
    val activeTab: AdminTab = AdminTab.ENTRIES,
    val tabBackStack: List<AdminTab> = emptyList(),
    val openedEntriesFromWorkerDirectory: Boolean = false,
    val selectedMonth: YearMonth,
    val selectedWorkerId: String? = null,
    val selectedEntryType: EntryType? = null,
    val lotQuery: String = "",
    val workerSearchQuery: String = "",
    val entries: List<WorkEntry> = emptyList(),
    val workers: List<WorkerSummary> = emptyList(),
    val isLoadingEntries: Boolean = false,
    val isLoadingWorkers: Boolean = false,
    val isOnline: Boolean = true,
    val lastNetworkError: AppError? = null,
    val editorState: GuidedEditorState? = null,
    val editorExternalError: AppError? = null,
    val pendingDeleteEntry: WorkEntry? = null,
    val createWorkerDialog: CreateWorkerDialogState? = null,
    val resetPasswordDialog: ResetPasswordDialogState? = null,
    val showLogoutDialog: Boolean = false,
    val snackbar: AdminSnackbarState? = null,
) {
    val selectedWorker: WorkerSummary?
        get() = selectedWorkerId?.let { id -> workers.firstOrNull { it.id == id } }

    val filteredWorkers: List<WorkerSummary>
        get() {
            val query = workerSearchQuery.trim()
            if (query.isEmpty()) return workers
            return workers.filter {
                it.fullName.contains(query, ignoreCase = true) ||
                    it.username.contains(query, ignoreCase = true)
            }
        }

    val canNavigateBack: Boolean
        get() = (activeTab == AdminTab.ENTRIES && (openedEntriesFromWorkerDirectory || selectedWorkerId != null)) ||
            tabBackStack.isNotEmpty() ||
            activeTab != AdminTab.ENTRIES

    val syncBadgeStatus: SyncBadgeStatus
        get() = when {
            !isOnline -> SyncBadgeStatus.OFFLINE
            lastNetworkError != null && lastNetworkError != AppError.NoInternet -> SyncBadgeStatus.ERROR
            else -> SyncBadgeStatus.SYNCED
        }
}

class AdminViewModel(
    private val adminUser: UserProfile,
    private val adminRepository: AdminRepository,
    private val createWorkerUseCase: CreateWorkerUseCase,
    private val resetWorkerPasswordUseCase: ResetWorkerPasswordUseCase,
    private val adminSaveEntryUseCase: AdminSaveEntryUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val connectivityMonitor: ConnectivityMonitor,
    private val clock: AppClock,
) : ViewModel() {

    private var snackbarJob: Job? = null
    private var lotSearchJob: Job? = null

    private val _uiState = MutableStateFlow(
        AdminUiState(
            adminUser = adminUser,
            selectedMonth = YearMonth.from(clock.today()),
            isOnline = connectivityMonitor.isOnline.value,
        ),
    )
    val uiState: StateFlow<AdminUiState> = _uiState.asStateFlow()

    init {
        observeConnectivity()
        loadAll()
    }

    fun today(): LocalDate = clock.today()

    private fun observeConnectivity() {
        viewModelScope.launch {
            var wasOnline = connectivityMonitor.isOnline.value
            connectivityMonitor.isOnline.collect { online ->
                _uiState.update { state ->
                    state.copy(
                        isOnline = online,
                        lastNetworkError = if (online) state.lastNetworkError else null,
                    )
                }
                if (online && !wasOnline) {
                    loadAll()
                }
                wasOnline = online
            }
        }
    }

    fun loadAll() {
        loadWorkers()
        loadEntries()
    }

    fun selectTab(tab: AdminTab) {
        val current = _uiState.value
        val nextStack = when {
            tab == AdminTab.ENTRIES -> emptyList()
            tab == current.activeTab -> current.tabBackStack
            else -> current.tabBackStack.filterNot { it == tab || it == current.activeTab } + current.activeTab
        }
        applyTabSelection(
            tab = tab,
            nextStack = nextStack,
            openedFromWorkers = false,
        )
    }

    fun navigateBack(): Boolean {
        val current = _uiState.value
        if (current.activeTab == AdminTab.ENTRIES && current.openedEntriesFromWorkerDirectory) {
            _uiState.update {
                it.copy(
                    activeTab = AdminTab.WORKERS,
                    selectedWorkerId = null,
                    openedEntriesFromWorkerDirectory = false,
                )
            }
            loadWorkers()
            return true
        }
        if (current.activeTab == AdminTab.ENTRIES && current.selectedWorkerId != null) {
            selectWorkerFilter(null)
            return true
        }
        if (current.tabBackStack.isNotEmpty()) {
            val previousTab = current.tabBackStack.last()
            applyTabSelection(
                tab = previousTab,
                nextStack = current.tabBackStack.dropLast(1),
                openedFromWorkers = false,
            )
            return true
        }
        if (current.activeTab != AdminTab.ENTRIES) {
            applyTabSelection(
                tab = AdminTab.ENTRIES,
                nextStack = emptyList(),
                openedFromWorkers = false,
            )
            return true
        }
        return false
    }

    private fun applyTabSelection(
        tab: AdminTab,
        nextStack: List<AdminTab>,
        openedFromWorkers: Boolean,
    ) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                tabBackStack = nextStack,
                openedEntriesFromWorkerDirectory = openedFromWorkers,
            )
        }
        when (tab) {
            AdminTab.ENTRIES -> loadEntries()
            AdminTab.WORKERS -> loadWorkers()
            AdminTab.ACCOUNT -> Unit
        }
    }

    fun loadWorkers() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingWorkers = true) }
            when (val result = adminRepository.listWorkers()) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            workers = result.value,
                            isLoadingWorkers = false,
                            lastNetworkError = null,
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoadingWorkers = false,
                            lastNetworkError = if (result.error == AppError.NoInternet) null else result.error,
                        )
                    }
                }
            }
        }
    }

    fun loadEntries() {
        val state = _uiState.value
        val filter = AdminEntriesFilter(
            workerId = state.selectedWorkerId,
            entryType = state.selectedEntryType,
            yearMonth = state.selectedMonth,
            lotQuery = state.lotQuery,
        )
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingEntries = true) }
            when (val result = adminRepository.listEntries(filter)) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            entries = result.value,
                            isLoadingEntries = false,
                            lastNetworkError = null,
                        )
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isLoadingEntries = false,
                            lastNetworkError = if (result.error == AppError.NoInternet) null else result.error,
                        )
                    }
                }
            }
        }
    }

    fun selectWorkerFilter(workerId: String?) {
        _uiState.update { state ->
            val clearingDrillDown =
                workerId == null &&
                    state.activeTab == AdminTab.ENTRIES &&
                    state.openedEntriesFromWorkerDirectory
            state.copy(
                selectedWorkerId = workerId,
                openedEntriesFromWorkerDirectory = if (workerId == null) false else state.openedEntriesFromWorkerDirectory,
                tabBackStack = if (clearingDrillDown) emptyList() else state.tabBackStack,
            )
        }
        loadEntries()
    }

    fun viewWorkerEntries(worker: WorkerSummary) {
        _uiState.update {
            it.copy(
                activeTab = AdminTab.ENTRIES,
                selectedWorkerId = worker.id,
                openedEntriesFromWorkerDirectory = true,
            )
        }
        loadEntries()
    }

    fun selectEntryTypeFilter(entryType: EntryType?) {
        _uiState.update { it.copy(selectedEntryType = entryType) }
        loadEntries()
    }

    fun onLotQueryChange(query: String) {
        _uiState.update { it.copy(lotQuery = query) }
        lotSearchJob?.cancel()
        lotSearchJob = viewModelScope.launch {
            delay(220L)
            loadEntries()
        }
    }

    fun onWorkerSearchChange(query: String) {
        _uiState.update { it.copy(workerSearchQuery = query) }
    }

    fun previousMonth() {
        _uiState.update { it.copy(selectedMonth = it.selectedMonth.minusMonths(1)) }
        loadEntries()
    }

    fun nextMonth() {
        val current = _uiState.value.selectedMonth
        val today = clock.today()
        if (!WorkDatePolicy.canNavigateNextMonth(current, today)) return
        val next = current.plusMonths(1)
        if (!WorkDatePolicy.isMonthAllowed(next, today)) return
        _uiState.update { it.copy(selectedMonth = next) }
        loadEntries()
    }

    fun openAddEntryEditor() {
        val state = _uiState.value
        val activeWorker = state.selectedWorker ?: state.workers.firstOrNull()
        val initialType = state.selectedEntryType ?: EntryType.HOURS
        val today = clock.today()
        val defaultDate = if (WorkDatePolicy.isCurrentMonth(state.selectedMonth, today)) {
            today
        } else {
            state.selectedMonth.atEndOfMonth()
        }
        _uiState.update {
            it.copy(
                editorExternalError = null,
                editorState = GuidedEditorState(
                    entryType = initialType,
                    workDate = defaultDate,
                    isEditingExistingDate = false,
                    targetWorkerId = activeWorker?.id,
                    targetWorkerName = activeWorker?.fullName,
                    allowWorkerSelection = state.selectedWorker == null,
                    allowTypeSelection = true,
                ),
            )
        }
    }

    fun openEditEntryEditor(entry: WorkEntry) {
        _uiState.update {
            it.copy(
                editorExternalError = null,
                editorState = GuidedEditorState(
                    entryType = entry.entryType,
                    workDate = entry.workDate,
                    isEditingExistingDate = true,
                    selectedLots = entry.lots,
                    targetWorkerId = entry.userId,
                    targetWorkerName = entry.workerFullName,
                    allowWorkerSelection = false,
                    allowTypeSelection = false,
                ),
            )
        }
    }

    fun closeEditor() {
        _uiState.update { it.copy(editorState = null, editorExternalError = null) }
    }

    fun toggleEditorDateDrawer() {
        updateEditor { it.copy(isDateDrawerOpen = !it.isDateDrawerOpen) }
    }

    fun onEditorSelectDate(date: LocalDate) {
        val today = clock.today()
        val error = WorkDatePolicy.validateMutableDate(date, UserRole.SUPERADMIN, today)
        if (error != null) {
            _uiState.update { it.copy(editorExternalError = error) }
            return
        }
        val state = _uiState.value
        val editor = state.editorState ?: return
        val matching = state.entries.firstOrNull {
            it.userId == editor.targetWorkerId &&
                it.entryType == editor.entryType &&
                it.workDate == date
        }
        _uiState.update {
            it.copy(
                editorExternalError = null,
                editorState = editor.copy(
                    workDate = date,
                    isDateDrawerOpen = false,
                    isEditingExistingDate = matching != null,
                    selectedLots = matching?.lots ?: editor.selectedLots,
                ),
            )
        }
    }

    fun onEditorSelectWorker(worker: WorkerSummary) {
        updateEditor {
            it.copy(
                targetWorkerId = worker.id,
                targetWorkerName = worker.fullName,
            )
        }
    }

    fun onEditorSelectEntryType(entryType: EntryType) {
        updateEditor { it.copy(entryType = entryType) }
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
                val result = adminSaveEntryUseCase(
                    targetWorkerId = updatedEditor.targetWorkerId,
                    entryType = updatedEditor.entryType,
                    workDate = updatedEditor.workDate,
                    rawLots = lotsToSave.map { it.value },
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(
                            editorState = null,
                            editorExternalError = null,
                            selectedMonth = YearMonth.from(updatedEditor.workDate),
                        )
                    }
                    showSnackbar(AdminSnackbarMessage.EntrySaved)
                    loadAll()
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
        val remoteId = target.remoteId ?: return
        _uiState.update { it.copy(pendingDeleteEntry = null) }
        viewModelScope.launch {
            when (val result = adminRepository.deleteEntry(remoteId)) {
                is AppResult.Success -> {
                    showSnackbar(AdminSnackbarMessage.EntryDeleted, deletedEntryForUndo = target)
                    loadAll()
                }
                is AppResult.Failure -> {
                    showSnackbar(AdminSnackbarMessage.ErrorNotice(result.error))
                }
            }
        }
    }

    fun undoDeleteEntry() {
        val deleted = _uiState.value.snackbar?.deletedEntryForUndo ?: return
        dismissSnackbar()
        viewModelScope.launch {
            when (
                val result = adminRepository.upsertWorkerEntry(
                    targetWorkerId = deleted.userId,
                    entryType = deleted.entryType,
                    workDate = deleted.workDate,
                    lots = deleted.lots,
                )
            ) {
                is AppResult.Success -> {
                    showSnackbar(AdminSnackbarMessage.EntryRestored)
                    loadAll()
                }
                is AppResult.Failure -> {
                    showSnackbar(AdminSnackbarMessage.ErrorNotice(result.error))
                }
            }
        }
    }

    fun openCreateWorkerDialog() {
        _uiState.update { it.copy(createWorkerDialog = CreateWorkerDialogState()) }
    }

    fun dismissCreateWorkerDialog() {
        _uiState.update { it.copy(createWorkerDialog = null) }
    }

    fun onCreateWorkerFullNameChange(value: String) {
        _uiState.update { state ->
            state.copy(createWorkerDialog = state.createWorkerDialog?.copy(fullName = value, error = null))
        }
    }

    fun onCreateWorkerUsernameChange(value: String) {
        _uiState.update { state ->
            state.copy(createWorkerDialog = state.createWorkerDialog?.copy(username = value, error = null))
        }
    }

    fun onCreateWorkerPasswordChange(value: String) {
        _uiState.update { state ->
            state.copy(createWorkerDialog = state.createWorkerDialog?.copy(password = value, error = null))
        }
    }

    fun submitCreateWorker() {
        val dialog = _uiState.value.createWorkerDialog ?: return
        if (dialog.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(createWorkerDialog = dialog.copy(isSubmitting = true, error = null)) }
            when (
                val result = createWorkerUseCase(
                    fullName = dialog.fullName,
                    username = dialog.username,
                    password = dialog.password,
                )
            ) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(createWorkerDialog = null) }
                    showSnackbar(AdminSnackbarMessage.WorkerCreated)
                    loadWorkers()
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(createWorkerDialog = dialog.copy(isSubmitting = false, error = result.error))
                    }
                }
            }
        }
    }

    fun openResetPasswordDialog(worker: WorkerSummary) {
        _uiState.update { it.copy(resetPasswordDialog = ResetPasswordDialogState(worker = worker)) }
    }

    fun dismissResetPasswordDialog() {
        _uiState.update { it.copy(resetPasswordDialog = null) }
    }

    fun onResetPasswordChange(value: String) {
        _uiState.update { state ->
            state.copy(resetPasswordDialog = state.resetPasswordDialog?.copy(newPassword = value, error = null))
        }
    }

    fun submitResetPassword() {
        val dialog = _uiState.value.resetPasswordDialog ?: return
        if (dialog.isSubmitting) return
        viewModelScope.launch {
            _uiState.update { it.copy(resetPasswordDialog = dialog.copy(isSubmitting = true, error = null)) }
            when (val result = resetWorkerPasswordUseCase(dialog.worker.id, dialog.newPassword)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(resetPasswordDialog = null) }
                    showSnackbar(AdminSnackbarMessage.PasswordReset)
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(resetPasswordDialog = dialog.copy(isSubmitting = false, error = result.error))
                    }
                }
            }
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
        message: AdminSnackbarMessage,
        deletedEntryForUndo: WorkEntry? = null,
    ) {
        snackbarJob?.cancel()
        _uiState.update { it.copy(snackbar = AdminSnackbarState(message, deletedEntryForUndo)) }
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
