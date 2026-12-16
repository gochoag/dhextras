package com.dhextras.app.core.data.local

import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.SyncState
import com.dhextras.app.core.domain.WorkEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth

interface WorkEntryLocalDataSource {
    fun observeVisibleMonth(
        userId: String,
        entryType: EntryType,
        yearMonth: YearMonth,
    ): Flow<List<WorkEntry>>

    fun observePendingCount(userId: String): Flow<Int>

    suspend fun findByDate(
        userId: String,
        entryType: EntryType,
        workDate: LocalDate,
    ): WorkEntry?

    suspend fun hasActiveEntryOnDate(userId: String, workDate: LocalDate): Boolean

    suspend fun listPending(userId: String): List<WorkEntry>

    suspend fun upsert(entry: WorkEntry)

    suspend fun deleteByLocalId(localId: String)

    suspend fun replaceSyncedMonth(
        userId: String,
        entryType: EntryType,
        yearMonth: YearMonth,
        serverEntries: List<WorkEntry>,
    )

    suspend fun clearOtherUsers(activeUserId: String)

    suspend fun clearAll()
}

class RoomWorkEntryLocalDataSource(
    private val dao: WorkEntryDao,
) : WorkEntryLocalDataSource {

    override fun observeVisibleMonth(
        userId: String,
        entryType: EntryType,
        yearMonth: YearMonth,
    ): Flow<List<WorkEntry>> {
        val start = yearMonth.atDay(1).toString()
        val endExclusive = yearMonth.plusMonths(1).atDay(1).toString()
        return dao.observeVisibleMonth(
            userId = userId,
            entryType = entryType.apiValue,
            startDateIso = start,
            endExclusiveDateIso = endExclusive,
        ).map { list -> list.mapNotNull { it.toDomain() } }
    }

    override fun observePendingCount(userId: String): Flow<Int> =
        dao.observePendingCount(userId)

    override suspend fun findByDate(
        userId: String,
        entryType: EntryType,
        workDate: LocalDate,
    ): WorkEntry? = dao.findByCompositeKey(
        userId = userId,
        entryType = entryType.apiValue,
        workDateIso = workDate.toString(),
    )?.toDomain()

    override suspend fun hasActiveEntryOnDate(userId: String, workDate: LocalDate): Boolean =
        dao.countActiveEntriesOnDate(userId, workDate.toString()) > 0

    override suspend fun listPending(userId: String): List<WorkEntry> =
        dao.listPending(userId).mapNotNull { it.toDomain() }

    override suspend fun upsert(entry: WorkEntry) {
        dao.upsert(entry.toEntity())
    }

    override suspend fun deleteByLocalId(localId: String) {
        dao.deleteByLocalId(localId)
    }

    override suspend fun replaceSyncedMonth(
        userId: String,
        entryType: EntryType,
        yearMonth: YearMonth,
        serverEntries: List<WorkEntry>,
    ) {
        val start = yearMonth.atDay(1).toString()
        val endExclusive = yearMonth.plusMonths(1).atDay(1).toString()
        val syncedEntities = serverEntries.map {
            it.copy(syncState = SyncState.SYNCED).toEntity()
        }
        dao.replaceSyncedMonthAtomic(
            userId = userId,
            entryType = entryType.apiValue,
            startDateIso = start,
            endExclusiveDateIso = endExclusive,
            syncedEntities = syncedEntities,
        )
    }

    override suspend fun clearOtherUsers(activeUserId: String) {
        dao.deleteOtherUsers(activeUserId)
    }

    override suspend fun clearAll() {
        dao.deleteAll()
    }
}
