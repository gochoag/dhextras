package com.dhextras.app

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dhextras.app.core.data.reminder.ReminderNotificationHelper
import com.dhextras.app.core.domain.UserRole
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
            val loginViewModel = remember { container.createLoginViewModel() }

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
                    AdminShellScreen(viewModel = adminViewModel)
                }
                else -> {
                    val workerViewModel = remember(user.id) {
                        container.createWorkerViewModel(user)
                    }
                    WorkerShellScreen(viewModel = workerViewModel)
                }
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
