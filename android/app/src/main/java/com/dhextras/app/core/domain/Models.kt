package com.dhextras.app.core.domain

import java.time.LocalDate
import java.time.YearMonth

enum class UserRole(val apiValue: String) {
    WORKER("worker"),
    SUPERADMIN("superadmin");

    companion object {
        fun fromApiValue(raw: String): UserRole? =
            entries.firstOrNull { it.apiValue.equals(raw.trim(), ignoreCase = true) }
    }
}

data class UserProfile(
    val id: String,
    val fullName: String,
    val username: String,
    val role: UserRole,
)

data class AuthSession(
    val accessToken: String,
    val refreshToken: String,
    val user: UserProfile,
)

enum class EntryType(val apiValue: String) {
    HOURS("hours"),
    DAYS("days");

    companion object {
        fun fromApiValue(raw: String): EntryType? =
            entries.firstOrNull { it.apiValue.equals(raw.trim(), ignoreCase = true) }
    }
}

enum class SyncState {
    SYNCED,
    PENDING_UPLOAD,
    PENDING_DELETE,
}

enum class SyncBadgeStatus {
    SYNCED,
    OFFLINE,
    ERROR,
}

data class WorkEntry(
    val localId: String,
    val remoteId: String?,
    val userId: String,
    val workerFullName: String,
    val workerUsername: String,
    val entryType: EntryType,
    val workDate: LocalDate,
    val lots: List<LotCode>,
    val syncState: SyncState,
    val updatedAtMillis: Long,
) {
    val literalFormat: String
        get() = LotCode.formatEntryLiteral(workDate, lots)
}

data class WorkerSummary(
    val id: String,
    val fullName: String,
    val username: String,
    val role: UserRole,
    val isActive: Boolean,
    val hoursEntryCount: Int,
    val daysEntryCount: Int,
    val createdAt: String,
)

data class AdminEntriesFilter(
    val workerId: String? = null,
    val entryType: EntryType? = null,
    val yearMonth: YearMonth,
    val lotQuery: String = "",
)

data class ReminderSettings(
    val enabled: Boolean = true,
    val hourOfDay: Int = 19,
) {
    companion object {
        val ALLOWED_HOURS: List<Int> = listOf(18, 19, 20, 21)
    }
}
