package com.dhextras.app.core.ui.components

import com.dhextras.app.core.data.update.AppUpdateRepository
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.AppUpdatePolicy
import com.dhextras.app.core.domain.AvailableAppUpdate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

sealed interface AppUpdateDialogState {
    data object Hidden : AppUpdateDialogState
    data class Available(val update: AvailableAppUpdate) : AppUpdateDialogState
    data class Downloading(val update: AvailableAppUpdate, val progressPercent: Int) : AppUpdateDialogState
    data class NeedsInstallPermission(val update: AvailableAppUpdate, val apkFile: File) : AppUpdateDialogState
    data class ReadyToInstall(val update: AvailableAppUpdate, val apkFile: File) : AppUpdateDialogState
    data class Failed(val update: AvailableAppUpdate, val error: AppError) : AppUpdateDialogState
}

enum class ManualCheckFeedback {
    UP_TO_DATE,
    CHECK_FAILED,
}

data class AppUpdateUiState(
    val dialogState: AppUpdateDialogState = AppUpdateDialogState.Hidden,
    val isCheckingManual: Boolean = false,
    val manualFeedback: ManualCheckFeedback? = null,
)

class AppUpdateController(
    private val repository: AppUpdateRepository,
    private val currentVersionCode: Int,
    private val nowMillisProvider: () -> Long = System::currentTimeMillis,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate),
) {
    private val _uiState = MutableStateFlow(AppUpdateUiState())
    val uiState: StateFlow<AppUpdateUiState> = _uiState.asStateFlow()

    private var lastAutoCheckMillis: Long = 0L
    private var dismissedVersionCode: Int? = null
    private var checkJob: Job? = null
    private var downloadJob: Job? = null

    fun cleanupStaleApksAsync() {
        val current = _uiState.value.dialogState
        // Never delete an APK that is actively downloading or waiting for user install permission/launch
        if (downloadJob?.isActive == true ||
            current is AppUpdateDialogState.Downloading ||
            current is AppUpdateDialogState.NeedsInstallPermission ||
            current is AppUpdateDialogState.ReadyToInstall
        ) {
            return
        }
        scope.launch {
            repository.cleanupStaleApks()
        }
    }

    /**
     * Triggered on cold start, every foreground ON_RESUME, and offline->online reconnect.
     * Stamps lastAutoCheckMillis ONLY on successful checks so offline cold starts immediately
     * recover on reconnect without waiting 5 minutes.
     */
    fun checkAutomatically() {
        val currentDialog = _uiState.value.dialogState
        val isBusy = checkJob?.isActive == true ||
            downloadJob?.isActive == true ||
            currentDialog !is AppUpdateDialogState.Hidden
        val now = nowMillisProvider()
        if (!AppUpdatePolicy.shouldPerformAutomaticCheck(now, lastAutoCheckMillis, isBusy)) {
            return
        }
        runCheck(manual = false)
    }

    fun checkManually() {
        if (checkJob?.isActive == true || downloadJob?.isActive == true) return
        _uiState.update { it.copy(isCheckingManual = true, manualFeedback = null) }
        runCheck(manual = true)
    }

    private fun runCheck(manual: Boolean) {
        checkJob = scope.launch {
            when (val result = repository.checkLatestRelease()) {
                is AppResult.Success -> {
                    lastAutoCheckMillis = nowMillisProvider()
                    val latest = result.value
                    if (latest != null && AppUpdatePolicy.shouldPromptUpdate(
                            remoteVersionCode = latest.versionCode,
                            currentVersionCode = currentVersionCode,
                            dismissedVersionCode = dismissedVersionCode,
                            manualCheck = manual,
                        )
                    ) {
                        _uiState.update {
                            it.copy(
                                dialogState = AppUpdateDialogState.Available(latest),
                                isCheckingManual = false,
                                manualFeedback = null,
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isCheckingManual = false,
                                manualFeedback = if (manual) ManualCheckFeedback.UP_TO_DATE else it.manualFeedback,
                            )
                        }
                    }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(
                            isCheckingManual = false,
                            manualFeedback = if (manual) ManualCheckFeedback.CHECK_FAILED else it.manualFeedback,
                        )
                    }
                }
            }
        }
    }

    fun startDownload(canInstallPackages: Boolean) {
        val update = when (val current = _uiState.value.dialogState) {
            is AppUpdateDialogState.Available -> current.update
            is AppUpdateDialogState.Failed -> current.update
            else -> return
        }
        if (downloadJob?.isActive == true) return

        _uiState.update {
            it.copy(dialogState = AppUpdateDialogState.Downloading(update, progressPercent = 0))
        }

        downloadJob = scope.launch {
            val result = repository.downloadAndVerifyApk(update) { percent ->
                _uiState.update { state ->
                    if (state.dialogState is AppUpdateDialogState.Downloading) {
                        state.copy(dialogState = AppUpdateDialogState.Downloading(update, percent))
                    } else {
                        state
                    }
                }
            }
            when (result) {
                is AppResult.Success -> {
                    val nextState = if (canInstallPackages) {
                        AppUpdateDialogState.ReadyToInstall(update, result.value)
                    } else {
                        AppUpdateDialogState.NeedsInstallPermission(update, result.value)
                    }
                    _uiState.update { it.copy(dialogState = nextState) }
                }
                is AppResult.Failure -> {
                    _uiState.update {
                        it.copy(dialogState = AppUpdateDialogState.Failed(update, result.error))
                    }
                }
            }
        }
    }

    fun cancelDownload() {
        downloadJob?.cancel()
        downloadJob = null
        val current = _uiState.value.dialogState
        if (current is AppUpdateDialogState.Downloading) {
            _uiState.update { it.copy(dialogState = AppUpdateDialogState.Available(current.update)) }
        }
        cleanupStaleApksAsync()
    }

    fun onPermissionScreenReturned(canInstallPackages: Boolean) {
        val current = _uiState.value.dialogState
        if (current is AppUpdateDialogState.NeedsInstallPermission && canInstallPackages) {
            _uiState.update {
                it.copy(dialogState = AppUpdateDialogState.ReadyToInstall(current.update, current.apkFile))
            }
        }
    }

    fun onInstallerLaunched(launched: Boolean) {
        val current = _uiState.value.dialogState
        if (current !is AppUpdateDialogState.ReadyToInstall) return
        if (launched) {
            _uiState.update { it.copy(dialogState = AppUpdateDialogState.Hidden) }
        } else {
            _uiState.update {
                it.copy(dialogState = AppUpdateDialogState.Failed(current.update, AppError.Unexpected))
            }
        }
    }

    fun dismiss() {
        downloadJob?.cancel()
        downloadJob = null
        val versionToRemember = when (val current = _uiState.value.dialogState) {
            is AppUpdateDialogState.Available -> current.update.versionCode
            is AppUpdateDialogState.Failed -> current.update.versionCode
            is AppUpdateDialogState.NeedsInstallPermission -> current.update.versionCode
            else -> null
        }
        if (versionToRemember != null) {
            dismissedVersionCode = versionToRemember
        }
        _uiState.update { it.copy(dialogState = AppUpdateDialogState.Hidden) }
        cleanupStaleApksAsync()
    }

    fun consumeManualFeedback() {
        _uiState.update { it.copy(manualFeedback = null) }
    }
}
