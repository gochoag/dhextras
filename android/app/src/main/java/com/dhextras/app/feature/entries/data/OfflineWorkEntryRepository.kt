package com.dhextras.app.feature.entries.data

import com.dhextras.app.core.data.local.WorkEntryLocalDataSource
import com.dhextras.app.core.data.network.ApiClient
import com.dhextras.app.core.data.sync.SyncScheduler
import com.dhextras.app.core.domain.AppClock
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.SyncState
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.core.domain.WorkEntry
import com.dhextras.app.feature.entries.domain.SaveWorkEntryOutcome
import com.dhextras.app.feature.entries.domain.WorkerEntryRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

class OfflineWorkEntryRepository(
    private val localDataSource: WorkEntryLocalDataSource,
    private val apiClient: ApiClient,
    private val syncScheduler: SyncScheduler,
    private val clock: AppClock,
) : WorkerEntryRepository {

    override fun observeEntries(
        userId: String,
        entryType: EntryType,
        yearMonth: YearMonth,
    ): Flow<List<WorkEntry>> =
        localDataSource.observeVisibleMonth(userId, entryType, yearMonth)

    override fun observePendingCount(userId: String): Flow<Int> =
        localDataSource.observePendingCount(userId)

    override suspend fun findEntryByDate(
        userId: String,
        entryType: EntryType,
        workDate: LocalDate,
    ): WorkEntry? {
        val found = localDataSource.findByDate(userId, entryType, workDate)
        return found?.takeIf { it.syncState != SyncState.PENDING_DELETE }
    }

    override suspend fun hasAnyEntryOnDate(userId: String, workDate: LocalDate): Boolean =
        localDataSource.hasActiveEntryOnDate(userId, workDate)

    override suspend fun refreshMonth(
        userId: String,
        entryType: EntryType,
        yearMonth: YearMonth,
    ): AppResult<Unit> {
        val syncAttempt = syncPending(userId)
        if (syncAttempt is AppResult.Failure &&
            (syncAttempt.error == AppError.SessionExpired || syncAttempt.error == AppError.AccountDisabled)
        ) {
            return syncAttempt
        }

        return when (
            val remote = apiClient.listWorkEntries(
                entryType = entryType,
                yearMonth = yearMonth,
            )
        ) {
            is AppResult.Success -> {
                localDataSource.replaceSyncedMonth(
                    userId = userId,
                    entryType = entryType,
                    yearMonth = yearMonth,
                    serverEntries = remote.value,
                )
                AppResult.Success(Unit)
            }
            is AppResult.Failure -> remote
        }
    }

    override suspend fun saveEntry(
        user: UserProfile,
        entryType: EntryType,
        workDate: LocalDate,
        lots: List<LotCode>,
    ): AppResult<SaveWorkEntryOutcome> {
        val existing = localDataSource.findByDate(user.id, entryType, workDate)
        val localId = existing?.localId ?: UUID.randomUUID().toString()
        val nowMillis = clock.nowEpochMillis()

        val pendingEntry = WorkEntry(
            localId = localId,
            remoteId = existing?.remoteId,
            userId = user.id,
            workerFullName = user.fullName,
            workerUsername = user.username,
            entryType = entryType,
            workDate = workDate,
            lots = lots,
            syncState = SyncState.PENDING_UPLOAD,
            updatedAtMillis = nowMillis,
        )
        localDataSource.upsert(pendingEntry)

        return when (
            val remote = apiClient.upsertWorkEntry(
                targetUserId = null,
                entryType = entryType,
                workDate = workDate,
                lots = lots,
            )
        ) {
            is AppResult.Success -> {
                val synced = remote.value.copy(
                    localId = localId,
                    syncState = SyncState.SYNCED,
                )
                localDataSource.upsert(synced)
                AppResult.Success(
                    SaveWorkEntryOutcome(
                        entry = synced,
                        savedOffline = false,
                        previousEntry = existing?.takeIf { it.syncState != SyncState.PENDING_DELETE },
                    ),
                )
            }
            is AppResult.Failure -> {
                if (isTransientNetworkError(remote.error)) {
                    syncScheduler.scheduleSync()
                    AppResult.Success(
                        SaveWorkEntryOutcome(
                            entry = pendingEntry,
                            savedOffline = true,
                            previousEntry = existing?.takeIf { it.syncState != SyncState.PENDING_DELETE },
                        ),
                    )
                } else {
                    if (existing != null) {
                        localDataSource.upsert(existing)
                    } else {
                        localDataSource.deleteByLocalId(localId)
                    }
                    remote
                }
            }
        }
    }

    override suspend fun deleteEntry(
        user: UserProfile,
        entry: WorkEntry,
    ): AppResult<WorkEntry> {
        if (entry.remoteId == null) {
            localDataSource.deleteByLocalId(entry.localId)
            return AppResult.Success(entry)
        }

        val pendingDelete = entry.copy(
            syncState = SyncState.PENDING_DELETE,
            updatedAtMillis = clock.nowEpochMillis(),
        )
        localDataSource.upsert(pendingDelete)

        return when (val remote = apiClient.deleteWorkEntry(entry.remoteId)) {
            is AppResult.Success -> {
                localDataSource.deleteByLocalId(entry.localId)
                AppResult.Success(entry)
            }
            is AppResult.Failure -> {
                when {
                    remote.error == AppError.NotFound -> {
                        localDataSource.deleteByLocalId(entry.localId)
                        AppResult.Success(entry)
                    }
                    isTransientNetworkError(remote.error) -> {
                        syncScheduler.scheduleSync()
                        AppResult.Success(entry)
                    }
                    else -> {
                        localDataSource.upsert(entry)
                        remote
                    }
                }
            }
        }
    }

    override suspend fun restoreEntry(
        user: UserProfile,
        entry: WorkEntry,
    ): AppResult<WorkEntry> {
        return when (
            val outcome = saveEntry(
                user = user,
                entryType = entry.entryType,
                workDate = entry.workDate,
                lots = entry.lots,
            )
        ) {
            is AppResult.Success -> AppResult.Success(outcome.value.entry)
            is AppResult.Failure -> outcome
        }
    }

    override suspend fun syncPending(userId: String): AppResult<Int> {
        val pendingItems = localDataSource.listPending(userId)
        if (pendingItems.isEmpty()) {
            return AppResult.Success(0)
        }

        var syncedCount = 0
        var firstTransientError: AppError? = null

        val pendingDeletes = pendingItems.filter { it.syncState == SyncState.PENDING_DELETE }
        for (item in pendingDeletes) {
            val remoteId = item.remoteId
            if (remoteId == null) {
                localDataSource.deleteByLocalId(item.localId)
                syncedCount++
                continue
            }
            when (val res = apiClient.deleteWorkEntry(remoteId)) {
                is AppResult.Success -> {
                    localDataSource.deleteByLocalId(item.localId)
                    syncedCount++
                }
                is AppResult.Failure -> {
                    when {
                        res.error == AppError.NotFound -> {
                            localDataSource.deleteByLocalId(item.localId)
                            syncedCount++
                        }
                        res.error == AppError.SessionExpired || res.error == AppError.AccountDisabled -> {
                            return res
                        }
                        isTransientNetworkError(res.error) -> {
                            if (firstTransientError == null) firstTransientError = res.error
                        }
                        else -> {
                            // Server permanently rejected delete (for example past month locked); restore synced state.
                            localDataSource.upsert(item.copy(syncState = SyncState.SYNCED))
                        }
                    }
                }
            }
        }

        val pendingUploads = pendingItems.filter { it.syncState == SyncState.PENDING_UPLOAD }
        for (item in pendingUploads) {
            when (
                val res = apiClient.upsertWorkEntry(
                    targetUserId = null,
                    entryType = item.entryType,
                    workDate = item.workDate,
                    lots = item.lots,
                )
            ) {
                is AppResult.Success -> {
                    localDataSource.upsert(
                        res.value.copy(
                            localId = item.localId,
                            syncState = SyncState.SYNCED,
                        ),
                    )
                    syncedCount++
                }
                is AppResult.Failure -> {
                    when {
                        res.error == AppError.SessionExpired || res.error == AppError.AccountDisabled -> {
                            return res
                        }
                        isTransientNetworkError(res.error) -> {
                            if (firstTransientError == null) firstTransientError = res.error
                        }
                        else -> {
                            // Server permanently rejected upload (for example past month locked);
                            // drop dirty local row so pending count clears and refreshMonth restores server state.
                            localDataSource.deleteByLocalId(item.localId)
                        }
                    }
                }
            }
        }

        return if (firstTransientError != null) {
            AppResult.Failure(firstTransientError)
        } else {
            AppResult.Success(syncedCount)
        }
    }

    override suspend fun clearOtherUsersLocalData(activeUserId: String) {
        localDataSource.clearOtherUsers(activeUserId)
    }

    override suspend fun clearAllLocalData() {
        localDataSource.clearAll()
    }

    private fun isTransientNetworkError(error: AppError): Boolean =
        error == AppError.NoInternet ||
            error == AppError.ServerUnavailable ||
            error is AppError.RateLimited
}
