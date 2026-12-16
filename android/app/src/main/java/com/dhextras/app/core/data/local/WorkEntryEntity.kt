package com.dhextras.app.core.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.SyncState
import com.dhextras.app.core.domain.WorkEntry
import java.time.LocalDate

@Entity(
    tableName = "work_entries",
    indices = [
        Index(
            value = ["user_id", "entry_type", "work_date"],
            unique = true,
        ),
        Index(value = ["user_id", "sync_state"]),
    ],
)
data class WorkEntryEntity(
    @PrimaryKey
    @ColumnInfo(name = "local_id")
    val localId: String,
    @ColumnInfo(name = "remote_id")
    val remoteId: String?,
    @ColumnInfo(name = "user_id")
    val userId: String,
    @ColumnInfo(name = "worker_full_name")
    val workerFullName: String,
    @ColumnInfo(name = "worker_username")
    val workerUsername: String,
    @ColumnInfo(name = "entry_type")
    val entryType: String,
    @ColumnInfo(name = "work_date")
    val workDate: String,
    @ColumnInfo(name = "lots_csv")
    val lotsCsv: String,
    @ColumnInfo(name = "sync_state")
    val syncState: String,
    @ColumnInfo(name = "updated_at_millis")
    val updatedAtMillis: Long,
)

fun WorkEntryEntity.toDomain(): WorkEntry? {
    val type = EntryType.fromApiValue(entryType) ?: return null
    val date = runCatching { LocalDate.parse(workDate) }.getOrNull() ?: return null
    val rawLots = lotsCsv.split(",").filter { it.isNotBlank() }
    val parsedLots = when (val result = LotCode.parseList(rawLots)) {
        is AppResult.Success -> result.value
        is AppResult.Failure -> return null
    }
    val parsedSync = runCatching { SyncState.valueOf(syncState) }.getOrElse { SyncState.SYNCED }
    return WorkEntry(
        localId = localId,
        remoteId = remoteId,
        userId = userId,
        workerFullName = workerFullName,
        workerUsername = workerUsername,
        entryType = type,
        workDate = date,
        lots = parsedLots,
        syncState = parsedSync,
        updatedAtMillis = updatedAtMillis,
    )
}

fun WorkEntry.toEntity(): WorkEntryEntity = WorkEntryEntity(
    localId = localId,
    remoteId = remoteId,
    userId = userId,
    workerFullName = workerFullName,
    workerUsername = workerUsername,
    entryType = entryType.apiValue,
    workDate = workDate.toString(),
    lotsCsv = lots.joinToString(separator = ",") { it.value },
    syncState = syncState.name,
    updatedAtMillis = updatedAtMillis,
)
