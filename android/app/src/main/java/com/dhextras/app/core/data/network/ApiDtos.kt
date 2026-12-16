package com.dhextras.app.core.data.network

import com.dhextras.app.core.domain.AuthSession
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.SyncState
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.core.domain.UserRole
import com.dhextras.app.core.domain.WorkEntry
import com.dhextras.app.core.domain.WorkerSummary
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate

@Serializable
data class LoginRequestDto(
    val username: String,
    val password: String,
    val deviceLabel: String? = null,
)

@Serializable
data class RefreshRequestDto(
    val refreshToken: String,
    val deviceLabel: String? = null,
)

@Serializable
data class LogoutRequestDto(
    val refreshToken: String? = null,
    val allDevices: Boolean? = null,
)

@Serializable
data class UserProfileDto(
    val id: String,
    val fullName: String,
    val username: String,
    val role: String,
)

@Serializable
data class AuthSessionResponseDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: Long = 900,
    val user: UserProfileDto,
)

@Serializable
data class MeResponseDto(
    val user: UserProfileDto,
)

@Serializable
data class WorkEntryDto(
    val id: String,
    val userId: String,
    val workerFullName: String,
    val workerUsername: String,
    val entryType: String,
    val workDate: String,
    val lots: List<String>,
    val literalFormat: String = "",
    val createdAt: String = "",
    val updatedAt: String = "",
)

@Serializable
data class ListWorkEntriesResponseDto(
    val items: List<WorkEntryDto>,
    val total: Int,
    val limit: Int,
    val offset: Int,
    val hasMore: Boolean,
)

@Serializable
data class UpsertWorkEntryRequestDto(
    val targetUserId: String? = null,
    val entryType: String,
    val workDate: String,
    val lots: List<String>,
)

@Serializable
data class UpsertWorkEntryResponseDto(
    val entry: WorkEntryDto,
    val created: Boolean,
)

@Serializable
data class WorkerSummaryDto(
    val id: String,
    val fullName: String,
    val username: String,
    val role: String,
    val isActive: Boolean,
    val hoursEntryCount: Int = 0,
    val daysEntryCount: Int = 0,
    val createdAt: String = "",
)

@Serializable
data class ListWorkersResponseDto(
    val items: List<WorkerSummaryDto>,
    val total: Int,
    val limit: Int,
    val offset: Int,
    val hasMore: Boolean,
)

@Serializable
data class CreateWorkerRequestDto(
    val fullName: String,
    val username: String,
    val password: String,
)

@Serializable
data class CreateWorkerResponseDto(
    val worker: WorkerSummaryDto,
)

@Serializable
data class ResetPasswordRequestDto(
    val newPassword: String,
)

@Serializable
data class ResetPasswordResponseDto(
    val updated: Boolean,
    val revokedSessions: Int = 0,
)

@Serializable
data class ErrorEnvelopeDto(
    val error: ErrorDetailDto? = null,
)

@Serializable
data class ErrorDetailDto(
    val code: String? = null,
    val message: String? = null,
    val details: ErrorMetaDto? = null,
)

@Serializable
data class ErrorMetaDto(
    val retryAfterSeconds: Int? = null,
)

fun UserProfileDto.toDomain(): UserProfile? {
    val parsedRole = UserRole.fromApiValue(role) ?: return null
    return UserProfile(
        id = id,
        fullName = fullName,
        username = username,
        role = parsedRole,
    )
}

fun AuthSessionResponseDto.toDomain(): AuthSession? {
    val profile = user.toDomain() ?: return null
    return AuthSession(
        accessToken = accessToken,
        refreshToken = refreshToken,
        user = profile,
    )
}

fun WorkEntryDto.toDomain(localIdOverride: String? = null): WorkEntry? {
    val parsedType = EntryType.fromApiValue(entryType) ?: return null
    val parsedDate = runCatching { LocalDate.parse(workDate) }.getOrNull() ?: return null
    val parsedLots = when (val result = LotCode.parseList(lots)) {
        is com.dhextras.app.core.domain.AppResult.Success -> result.value
        is com.dhextras.app.core.domain.AppResult.Failure -> return null
    }
    val updatedMillis = runCatching { Instant.parse(updatedAt).toEpochMilli() }
        .getOrElse { 0L }
    return WorkEntry(
        localId = localIdOverride ?: id,
        remoteId = id,
        userId = userId,
        workerFullName = workerFullName,
        workerUsername = workerUsername,
        entryType = parsedType,
        workDate = parsedDate,
        lots = parsedLots,
        syncState = SyncState.SYNCED,
        updatedAtMillis = updatedMillis,
    )
}

fun WorkerSummaryDto.toDomain(): WorkerSummary? {
    val parsedRole = UserRole.fromApiValue(role) ?: return null
    return WorkerSummary(
        id = id,
        fullName = fullName,
        username = username,
        role = parsedRole,
        isActive = isActive,
        hoursEntryCount = hoursEntryCount,
        daysEntryCount = daysEntryCount,
        createdAt = createdAt,
    )
}
