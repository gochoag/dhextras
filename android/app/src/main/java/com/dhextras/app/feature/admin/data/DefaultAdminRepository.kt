package com.dhextras.app.feature.admin.data

import com.dhextras.app.core.data.network.ApiClient
import com.dhextras.app.core.domain.AdminEntriesFilter
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.WorkEntry
import com.dhextras.app.core.domain.WorkerSummary
import com.dhextras.app.feature.admin.domain.AdminRepository
import java.time.LocalDate

class DefaultAdminRepository(
    private val apiClient: ApiClient,
) : AdminRepository {

    override suspend fun listEntries(filter: AdminEntriesFilter): AppResult<List<WorkEntry>> =
        apiClient.listAdminEntries(filter)

    override suspend fun listWorkers(search: String): AppResult<List<WorkerSummary>> =
        apiClient.listWorkers(search)

    override suspend fun createWorker(
        fullName: String,
        username: String,
        password: String,
    ): AppResult<WorkerSummary> =
        apiClient.createWorker(fullName, username, password)

    override suspend fun resetWorkerPassword(
        workerId: String,
        newPassword: String,
    ): AppResult<Unit> =
        apiClient.resetWorkerPassword(workerId, newPassword)

    override suspend fun upsertWorkerEntry(
        targetWorkerId: String,
        entryType: EntryType,
        workDate: LocalDate,
        lots: List<LotCode>,
    ): AppResult<WorkEntry> =
        apiClient.upsertWorkEntry(
            targetUserId = targetWorkerId,
            entryType = entryType,
            workDate = workDate,
            lots = lots,
        )

    override suspend fun deleteEntry(entryId: String): AppResult<Unit> =
        apiClient.deleteWorkEntry(entryId)
}
