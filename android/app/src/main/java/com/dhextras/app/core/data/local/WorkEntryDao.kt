package com.dhextras.app.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface WorkEntryDao {

    @Query(
        """
        SELECT * FROM work_entries
        WHERE user_id = :userId
          AND entry_type = :entryType
          AND work_date >= :startDateIso
          AND work_date < :endExclusiveDateIso
          AND sync_state != 'PENDING_DELETE'
        ORDER BY work_date DESC
        """,
    )
    fun observeVisibleMonth(
        userId: String,
        entryType: String,
        startDateIso: String,
        endExclusiveDateIso: String,
    ): Flow<List<WorkEntryEntity>>

    @Query(
        """
        SELECT COUNT(*) FROM work_entries
        WHERE user_id = :userId
          AND sync_state != 'SYNCED'
        """,
    )
    fun observePendingCount(userId: String): Flow<Int>

    @Query(
        """
        SELECT * FROM work_entries
        WHERE user_id = :userId
          AND entry_type = :entryType
          AND work_date = :workDateIso
        LIMIT 1
        """,
    )
    suspend fun findByCompositeKey(
        userId: String,
        entryType: String,
        workDateIso: String,
    ): WorkEntryEntity?

    @Query(
        """
        SELECT * FROM work_entries
        WHERE local_id = :localId
        LIMIT 1
        """,
    )
    suspend fun findByLocalId(localId: String): WorkEntryEntity?

    @Query(
        """
        SELECT COUNT(*) FROM work_entries
        WHERE user_id = :userId
          AND work_date = :workDateIso
          AND sync_state != 'PENDING_DELETE'
        """,
    )
    suspend fun countActiveEntriesOnDate(userId: String, workDateIso: String): Int

    @Query(
        """
        SELECT * FROM work_entries
        WHERE user_id = :userId
          AND sync_state != 'SYNCED'
        ORDER BY updated_at_millis ASC
        """,
    )
    suspend fun listPending(userId: String): List<WorkEntryEntity>

    @Query(
        """
        SELECT * FROM work_entries
        WHERE user_id = :userId
          AND entry_type = :entryType
          AND work_date >= :startDateIso
          AND work_date < :endExclusiveDateIso
        """,
    )
    suspend fun listAllInMonth(
        userId: String,
        entryType: String,
        startDateIso: String,
        endExclusiveDateIso: String,
    ): List<WorkEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: WorkEntryEntity)

    @Query("DELETE FROM work_entries WHERE local_id = :localId")
    suspend fun deleteByLocalId(localId: String)

    @Query(
        """
        DELETE FROM work_entries
        WHERE user_id = :userId
          AND entry_type = :entryType
          AND work_date >= :startDateIso
          AND work_date < :endExclusiveDateIso
          AND sync_state = 'SYNCED'
        """,
    )
    suspend fun deleteSyncedInMonth(
        userId: String,
        entryType: String,
        startDateIso: String,
        endExclusiveDateIso: String,
    )

    @Query("DELETE FROM work_entries WHERE user_id != :activeUserId")
    suspend fun deleteOtherUsers(activeUserId: String)

    @Query("DELETE FROM work_entries")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceSyncedMonthAtomic(
        userId: String,
        entryType: String,
        startDateIso: String,
        endExclusiveDateIso: String,
        syncedEntities: List<WorkEntryEntity>,
    ) {
        val existingInMonth = listAllInMonth(userId, entryType, startDateIso, endExclusiveDateIso)
        val pendingDates = existingInMonth
            .filter { it.syncState != "SYNCED" }
            .map { it.workDate }
            .toSet()

        deleteSyncedInMonth(userId, entryType, startDateIso, endExclusiveDateIso)

        for (entity in syncedEntities) {
            if (entity.workDate in pendingDates) {
                continue
            }
            upsert(entity)
        }
    }
}
