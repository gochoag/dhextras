package com.dhextras.app.di

import android.content.Context
import android.os.Build
import com.dhextras.app.BuildConfig
import com.dhextras.app.core.data.local.AppDatabase
import com.dhextras.app.core.data.local.ReminderSettingsStore
import com.dhextras.app.core.data.local.RoomWorkEntryLocalDataSource
import com.dhextras.app.core.data.local.SharedPrefsReminderSettingsStore
import com.dhextras.app.core.data.network.AndroidConnectivityMonitor
import com.dhextras.app.core.data.network.ApiClient
import com.dhextras.app.core.data.network.ConnectivityMonitor
import com.dhextras.app.core.data.reminder.AlarmManagerReminderScheduler
import com.dhextras.app.core.data.reminder.ReminderScheduler
import com.dhextras.app.core.data.security.EncryptedSessionStore
import com.dhextras.app.core.data.security.SessionStore
import com.dhextras.app.core.data.sync.SyncScheduler
import com.dhextras.app.core.data.sync.WorkManagerSyncScheduler
import com.dhextras.app.core.data.update.AppUpdateRepository
import com.dhextras.app.core.data.update.GitHubAppUpdateRepository
import com.dhextras.app.core.ui.components.AppUpdateController
import com.dhextras.app.core.domain.AppClock
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.SystemAppClock
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.feature.admin.data.DefaultAdminRepository
import com.dhextras.app.feature.admin.domain.AdminRepository
import com.dhextras.app.feature.admin.domain.AdminSaveEntryUseCase
import com.dhextras.app.feature.admin.domain.CreateWorkerUseCase
import com.dhextras.app.feature.admin.domain.ResetWorkerPasswordUseCase
import com.dhextras.app.feature.admin.presentation.AdminViewModel
import com.dhextras.app.feature.auth.data.DefaultAuthRepository
import com.dhextras.app.feature.auth.domain.AuthRepository
import com.dhextras.app.feature.auth.domain.LoginUseCase
import com.dhextras.app.feature.auth.domain.LogoutUseCase
import com.dhextras.app.feature.auth.presentation.LoginViewModel
import com.dhextras.app.feature.entries.data.OfflineWorkEntryRepository
import com.dhextras.app.feature.entries.domain.DeleteWorkerEntryUseCase
import com.dhextras.app.feature.entries.domain.SaveWorkerEntryUseCase
import com.dhextras.app.feature.entries.domain.WorkerEntryRepository
import com.dhextras.app.feature.entries.presentation.WorkerLedgerViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val clock: AppClock = SystemAppClock()
    val sessionStore: SessionStore = EncryptedSessionStore(appContext)
    val connectivityMonitor: ConnectivityMonitor = AndroidConnectivityMonitor(appContext)
    val reminderSettingsStore: ReminderSettingsStore = SharedPrefsReminderSettingsStore(appContext)
    val reminderScheduler: ReminderScheduler = AlarmManagerReminderScheduler(appContext)
    val syncScheduler: SyncScheduler = WorkManagerSyncScheduler(appContext)
    val appUpdateRepository: AppUpdateRepository = GitHubAppUpdateRepository(appContext)
    val appUpdateController: AppUpdateController = AppUpdateController(
        repository = appUpdateRepository,
        currentVersionCode = BuildConfig.VERSION_CODE,
    )

    private val _sessionInvalidationEvents = MutableSharedFlow<AppError>(extraBufferCapacity = 1)
    val sessionInvalidationEvents: SharedFlow<AppError> = _sessionInvalidationEvents.asSharedFlow()

    private val database: AppDatabase = AppDatabase.build(appContext)
    private val localDataSource = RoomWorkEntryLocalDataSource(database.workEntryDao())

    private val deviceLabel: String = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(100)

    val apiClient: ApiClient = ApiClient(
        baseUrl = BuildConfig.API_BASE_URL,
        sessionStore = sessionStore,
        deviceLabel = deviceLabel,
        onSessionInvalidated = { error ->
            authRepository.clearSessionLocally()
            _sessionInvalidationEvents.tryEmit(error)
        },
    )

    val workerEntryRepository: WorkerEntryRepository = OfflineWorkEntryRepository(
        localDataSource = localDataSource,
        apiClient = apiClient,
        syncScheduler = syncScheduler,
        clock = clock,
    )

    val authRepository: AuthRepository = DefaultAuthRepository(
        apiClient = apiClient,
        sessionStore = sessionStore,
        workerEntryRepository = workerEntryRepository,
    )

    val adminRepository: AdminRepository = DefaultAdminRepository(apiClient)

    val loginUseCase: LoginUseCase = LoginUseCase(authRepository)
    val logoutUseCase: LogoutUseCase = LogoutUseCase(authRepository)
    val saveWorkerEntryUseCase: SaveWorkerEntryUseCase = SaveWorkerEntryUseCase(workerEntryRepository, clock)
    val deleteWorkerEntryUseCase: DeleteWorkerEntryUseCase = DeleteWorkerEntryUseCase(workerEntryRepository, clock)
    val createWorkerUseCase: CreateWorkerUseCase = CreateWorkerUseCase(adminRepository)
    val resetWorkerPasswordUseCase: ResetWorkerPasswordUseCase = ResetWorkerPasswordUseCase(adminRepository)
    val adminSaveEntryUseCase: AdminSaveEntryUseCase = AdminSaveEntryUseCase(adminRepository, clock)

    fun createLoginViewModel(): LoginViewModel = LoginViewModel(loginUseCase)

    fun createWorkerViewModel(user: UserProfile): WorkerLedgerViewModel = WorkerLedgerViewModel(
        user = user,
        repository = workerEntryRepository,
        saveEntryUseCase = saveWorkerEntryUseCase,
        deleteEntryUseCase = deleteWorkerEntryUseCase,
        logoutUseCase = logoutUseCase,
        connectivityMonitor = connectivityMonitor,
        reminderSettingsStore = reminderSettingsStore,
        reminderScheduler = reminderScheduler,
        clock = clock,
    )

    fun createAdminViewModel(user: UserProfile): AdminViewModel = AdminViewModel(
        adminUser = user,
        adminRepository = adminRepository,
        createWorkerUseCase = createWorkerUseCase,
        resetWorkerPasswordUseCase = resetWorkerPasswordUseCase,
        adminSaveEntryUseCase = adminSaveEntryUseCase,
        logoutUseCase = logoutUseCase,
        connectivityMonitor = connectivityMonitor,
        clock = clock,
    )
}
