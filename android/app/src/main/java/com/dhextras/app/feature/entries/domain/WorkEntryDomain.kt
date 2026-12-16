package com.dhextras.app.feature.entries.domain

import com.dhextras.app.core.domain.AppClock
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.core.domain.WorkDatePolicy
import com.dhextras.app.core.domain.WorkEntry
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.YearMonth

data class SaveWorkEntryOutcome(
    val entry: WorkEntry,
    val savedOffline: Boolean,
    val previousEntry: WorkEntry?,
)

interface WorkerEntryRepository {
    fun observeEntries(
        userId: String,
        entryType: EntryType,
        yearMonth: YearMonth,
    ): Flow<List<WorkEntry>>

    fun observePendingCount(userId: String): Flow<Int>

    suspend fun findEntryByDate(
        userId: String,
        entryType: EntryType,
        workDate: LocalDate,
    ): WorkEntry?

    suspend fun hasAnyEntryOnDate(userId: String, workDate: LocalDate): Boolean

    suspend fun refreshMonth(
        userId: String,
        entryType: EntryType,
        yearMonth: YearMonth,
    ): AppResult<Unit>

    suspend fun saveEntry(
        user: UserProfile,
        entryType: EntryType,
        workDate: LocalDate,
        lots: List<LotCode>,
    ): AppResult<SaveWorkEntryOutcome>

    suspend fun deleteEntry(
        user: UserProfile,
        entry: WorkEntry,
    ): AppResult<WorkEntry>

    suspend fun restoreEntry(
        user: UserProfile,
        entry: WorkEntry,
    ): AppResult<WorkEntry>

    suspend fun syncPending(userId: String): AppResult<Int>

    suspend fun clearOtherUsersLocalData(activeUserId: String)

    suspend fun clearAllLocalData()
}

class SaveWorkerEntryUseCase(
    private val repository: WorkerEntryRepository,
    private val clock: AppClock,
) {
    suspend operator fun invoke(
        user: UserProfile,
        entryType: EntryType,
        workDate: LocalDate,
        rawLots: List<String>,
    ): AppResult<SaveWorkEntryOutcome> {
        val dateError = WorkDatePolicy.validateMutableDate(
            workDate = workDate,
            role = user.role,
            today = clock.today(),
        )
        if (dateError != null) {
            return AppResult.Failure(dateError)
        }
        val parsedLots = when (val result = LotCode.parseList(rawLots)) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> return result
        }
        return repository.saveEntry(
            user = user,
            entryType = entryType,
            workDate = workDate,
            lots = parsedLots,
        )
    }
}

class DeleteWorkerEntryUseCase(
    private val repository: WorkerEntryRepository,
    private val clock: AppClock,
) {
    suspend operator fun invoke(
        user: UserProfile,
        entry: WorkEntry,
    ): AppResult<WorkEntry> {
        if (entry.userId != user.id) {
            return AppResult.Failure(AppError.Forbidden)
        }
        val dateError = WorkDatePolicy.validateMutableDate(
            workDate = entry.workDate,
            role = user.role,
            today = clock.today(),
        )
        if (dateError != null) {
            return AppResult.Failure(dateError)
        }
        return repository.deleteEntry(user, entry)
    }
}
