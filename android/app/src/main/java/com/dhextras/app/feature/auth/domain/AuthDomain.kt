package com.dhextras.app.feature.auth.domain

import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.AuthSession
import com.dhextras.app.core.domain.UserProfile
import kotlinx.coroutines.flow.StateFlow

interface AuthRepository {
    val currentUser: StateFlow<UserProfile?>

    suspend fun restoreSession(): UserProfile?
    suspend fun login(username: String, password: String): AppResult<AuthSession>
    suspend fun logout(allDevices: Boolean = false): AppResult<Unit>
    suspend fun refreshProfile(): AppResult<UserProfile>
    fun clearSessionLocally()
}

class LoginUseCase(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(username: String, password: String): AppResult<AuthSession> {
        val cleanedUser = username.trim().lowercase()
        if (cleanedUser.isEmpty() || password.isEmpty()) {
            return AppResult.Failure(AppError.LoginFieldsRequired)
        }
        return authRepository.login(cleanedUser, password)
    }
}

class LogoutUseCase(
    private val authRepository: AuthRepository,
) {
    suspend operator fun invoke(allDevices: Boolean = false): AppResult<Unit> =
        authRepository.logout(allDevices)
}
