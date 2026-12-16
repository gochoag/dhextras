package com.dhextras.app.feature.admin.domain

import com.dhextras.app.core.domain.AdminEntriesFilter
import com.dhextras.app.core.domain.AppClock
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.UserRole
import com.dhextras.app.core.domain.WorkDatePolicy
import com.dhextras.app.core.domain.WorkEntry
import com.dhextras.app.core.domain.WorkerSummary
import com.dhextras.app.core.domain.WorkerValidation
import java.time.LocalDate

interface AdminRepository {
    suspend fun listEntries(filter: AdminEntriesFilter): AppResult<List<WorkEntry>>
    suspend fun listWorkers(search: String = ""): AppResult<List<WorkerSummary>>
    suspend fun createWorker(
        fullName: String,
        username: String,
        password: String,
    ): AppResult<WorkerSummary>
    suspend fun resetWorkerPassword(
        workerId: String,
        newPassword: String,
    ): AppResult<Unit>
    suspend fun upsertWorkerEntry(
        targetWorkerId: String,
        entryType: EntryType,
        workDate: LocalDate,
        lots: List<LotCode>,
    ): AppResult<WorkEntry>
    suspend fun deleteEntry(entryId: String): AppResult<Unit>
}

class CreateWorkerUseCase(
    private val adminRepository: AdminRepository,
) {
    suspend operator fun invoke(
        fullName: String,
        username: String,
        password: String,
    ): AppResult<WorkerSummary> {
        val validated = when (
            val result = WorkerValidation.validateNewWorkerTopToBottom(fullName, username, password)
        ) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> return result
        }
        return adminRepository.createWorker(
            fullName = validated.fullName,
            username = validated.username,
            password = validated.password,
        )
    }
}

class ResetWorkerPasswordUseCase(
    private val adminRepository: AdminRepository,
) {
    suspend operator fun invoke(workerId: String, newPassword: String): AppResult<Unit> {
        val validated = when (val result = WorkerValidation.validatePassword(newPassword)) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> return result
        }
        return adminRepository.resetWorkerPassword(workerId, validated)
    }
}

class AdminSaveEntryUseCase(
    private val adminRepository: AdminRepository,
    private val clock: AppClock,
) {
    suspend operator fun invoke(
        targetWorkerId: String?,
        entryType: EntryType,
        workDate: LocalDate,
        rawLots: List<String>,
    ): AppResult<WorkEntry> {
        val workerId = targetWorkerId?.trim().orEmpty()
        if (workerId.isEmpty()) {
            return AppResult.Failure(AppError.MissingTargetWorker)
        }
        val dateError = WorkDatePolicy.validateMutableDate(
            workDate = workDate,
            role = UserRole.SUPERADMIN,
            today = clock.today(),
        )
        if (dateError != null) {
            return AppResult.Failure(dateError)
        }
        val lots = when (val result = LotCode.parseList(rawLots)) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> return result
        }
        return adminRepository.upsertWorkerEntry(
            targetWorkerId = workerId,
            entryType = entryType,
            workDate = workDate,
            lots = lots,
        )
    }
}
