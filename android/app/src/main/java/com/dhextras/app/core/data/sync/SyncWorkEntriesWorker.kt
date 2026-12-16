package com.dhextras.app.core.data.sync

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.dhextras.app.DhExtrasApplication
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import java.util.concurrent.TimeUnit

interface SyncScheduler {
    fun scheduleSync()
}

class WorkManagerSyncScheduler(
    private val context: Context,
) : SyncScheduler {
    override fun scheduleSync() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val request = OneTimeWorkRequestBuilder<SyncWorkEntriesWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    private companion object {
        const val UNIQUE_WORK_NAME = "dhextras_sync_pending_entries"
    }
}

class SyncWorkEntriesWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? DhExtrasApplication ?: return Result.success()
        val container = app.container
        val user = container.authRepository.restoreSession() ?: return Result.success()
        return when (val outcome = container.workerEntryRepository.syncPending(user.id)) {
            is AppResult.Success -> Result.success()
            is AppResult.Failure -> when (outcome.error) {
                AppError.NoInternet, AppError.ServerUnavailable, is AppError.RateLimited -> Result.retry()
                else -> Result.success()
            }
        }
    }
}
