package com.dhextras.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhextras.app.core.data.reminder.ReminderNotificationHelper
import com.dhextras.app.core.data.update.AppUpdateInstaller
import com.dhextras.app.core.domain.UserRole
import com.dhextras.app.core.ui.components.AppUpdateDialog
import com.dhextras.app.core.ui.components.AppUpdateDialogState
import com.dhextras.app.core.ui.components.ManualCheckFeedback
import com.dhextras.app.core.ui.theme.AppWorld
import com.dhextras.app.core.ui.theme.DhExtrasTheme
import com.dhextras.app.feature.admin.presentation.AdminShellScreen
import com.dhextras.app.feature.auth.presentation.LoginScreen
import com.dhextras.app.feature.entries.presentation.WorkerShellScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dismissReminderNotificationIfRequested(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
        )

        val container = (application as DhExtrasApplication).container

        setContent {
            val currentUser by container.authRepository.currentUser.collectAsStateWithLifecycle()
            val updateUiState by container.appUpdateController.uiState.collectAsStateWithLifecycle()
            val loginViewModel = remember { container.createLoginViewModel() }
            val lifecycleOwner = LocalLifecycleOwner.current
            val context = LocalContext.current

            // Clean up any stale cached APK immediately on cold launch (0 bytes left on phone)
            LaunchedEffect(Unit) {
                container.appUpdateController.cleanupStaleApksAsync()
                container.appUpdateController.checkAutomatically()
            }

            // Re-check on every foreground ON_RESUME (fixes cold-start-only bug) and resume install if permission was just granted
            DisposableEffect(lifecycleOwner, context) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        val canInstall = AppUpdateInstaller.canInstallPackages(context)
                        container.appUpdateController.onPermissionScreenReturned(canInstall)
                        container.appUpdateController.checkAutomatically()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            // Re-check for updates automatically whenever device transitions offline -> online
            LaunchedEffect(Unit) {
                var wasOnline = container.connectivityMonitor.isOnline.value
                container.connectivityMonitor.isOnline.collect { online ->
                    if (online && !wasOnline) {
                        container.appUpdateController.checkAutomatically()
                    }
                    wasOnline = online
                }
            }

            // Launch native Android package installer as soon as APK is verified and permission is granted
            LaunchedEffect(updateUiState.dialogState) {
                val ready = updateUiState.dialogState as? AppUpdateDialogState.ReadyToInstall ?: return@LaunchedEffect
                val launched = AppUpdateInstaller.launchApkInstaller(context, ready.apkFile)
                container.appUpdateController.onInstallerLaunched(launched)
            }

            // Show clear Spanish feedback when user manually taps "Buscar actualización"
            LaunchedEffect(updateUiState.manualFeedback) {
                val feedback = updateUiState.manualFeedback ?: return@LaunchedEffect
                val msgRes = when (feedback) {
                    ManualCheckFeedback.UP_TO_DATE -> R.string.update_up_to_date
                    ManualCheckFeedback.CHECK_FAILED -> R.string.update_check_failed
                }
                Toast.makeText(context, context.getString(msgRes), Toast.LENGTH_SHORT).show()
                container.appUpdateController.consumeManualFeedback()
            }

            LaunchedEffect(Unit) {
                container.sessionInvalidationEvents.collect { error ->
                    loginViewModel.showSessionNotice(error)
                }
            }

            // Update status bar contrast cleanly when switching between Worker daylight & Admin deep slate
            LaunchedEffect(currentUser?.role) {
                if (currentUser?.role == UserRole.SUPERADMIN) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#1B2A38")),
                        navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.WHITE, Color.WHITE),
                    )
                }
            }

            // Schedule exact alarm off the main thread for workers; cancel for logged-out/admin sessions
            LaunchedEffect(currentUser?.id, currentUser?.role) {
                withContext(Dispatchers.IO) {
                    if (currentUser?.role == UserRole.WORKER) {
                        container.reminderScheduler.applySettings(container.reminderSettingsStore.read())
                    } else {
                        container.reminderScheduler.cancel()
                    }
                }
            }

            val user = currentUser
            when {
                user == null -> {
                    DhExtrasTheme(world = AppWorld.HOURS) {
                        LoginScreen(viewModel = loginViewModel)
                    }
                }
                user.role == UserRole.SUPERADMIN -> {
                    val adminViewModel = remember(user.id) {
                        container.createAdminViewModel(user)
                    }
                    AdminShellScreen(
                        viewModel = adminViewModel,
                        isCheckingUpdate = updateUiState.isCheckingManual,
                        onCheckUpdate = container.appUpdateController::checkManually,
                    )
                }
                else -> {
                    val workerViewModel = remember(user.id) {
                        container.createWorkerViewModel(user)
                    }
                    WorkerShellScreen(
                        viewModel = workerViewModel,
                        isCheckingUpdate = updateUiState.isCheckingManual,
                        onCheckUpdate = container.appUpdateController::checkManually,
                    )
                }
            }

            DhExtrasTheme(world = AppWorld.HOURS) {
                AppUpdateDialog(
                    state = updateUiState.dialogState,
                    onStartDownload = {
                        container.appUpdateController.startDownload(
                            canInstallPackages = AppUpdateInstaller.canInstallPackages(context),
                        )
                    },
                    onCancelDownload = container.appUpdateController::cancelDownload,
                    onRequestInstallPermission = {
                        val opened = runCatching {
                            context.startActivity(AppUpdateInstaller.buildUnknownSourcesSettingsIntent(context))
                        }.isSuccess
                        if (!opened) {
                            runCatching {
                                context.startActivity(AppUpdateInstaller.buildAppDetailsFallbackIntent(context))
                            }
                        }
                    },
                    onDismiss = container.appUpdateController::dismiss,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        dismissReminderNotificationIfRequested(intent)
    }

    private fun dismissReminderNotificationIfRequested(intent: Intent?) {
        if (intent?.getBooleanExtra(ReminderNotificationHelper.EXTRA_DISMISS_REMINDER_NOTIFICATION, false) == true) {
            ReminderNotificationHelper.cancelReminderNotification(this)
        }
    }
}
