package com.dhextras.app.feature.auth.data

import com.dhextras.app.core.data.network.ApiClient
import com.dhextras.app.core.data.security.SessionStore
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.AuthSession
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.feature.auth.domain.AuthRepository
import com.dhextras.app.feature.entries.domain.WorkerEntryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DefaultAuthRepository(
    private val apiClient: ApiClient,
    private val sessionStore: SessionStore,
    private val workerEntryRepository: WorkerEntryRepository,
) : AuthRepository {

    private val _currentUser = MutableStateFlow(sessionStore.read()?.user)
    override val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    override suspend fun restoreSession(): UserProfile? {
        val stored = sessionStore.read()?.user
        _currentUser.value = stored
        return stored
    }

    override suspend fun login(username: String, password: String): AppResult<AuthSession> {
        return when (val result = apiClient.login(username, password)) {
            is AppResult.Success -> {
                // Always purge cached entries belonging to any other user, even if the previous
                // session was cleared remotely before this login.
                workerEntryRepository.clearOtherUsersLocalData(result.value.user.id)
                sessionStore.write(result.value)
                _currentUser.value = result.value.user
                result
            }
            is AppResult.Failure -> result
        }
    }

    override suspend fun logout(allDevices: Boolean): AppResult<Unit> {
        // Attempt server-side token revocation, then always clear local session and cache.
        runCatching { apiClient.logout(allDevices) }
        sessionStore.clear()
        workerEntryRepository.clearAllLocalData()
        _currentUser.value = null
        return AppResult.Success(Unit)
    }

    override suspend fun refreshProfile(): AppResult<UserProfile> {
        return when (val result = apiClient.getMe()) {
            is AppResult.Success -> {
                val existing = sessionStore.read()
                if (existing != null) {
                    sessionStore.write(existing.copy(user = result.value))
                }
                _currentUser.value = result.value
                result
            }
            is AppResult.Failure -> result
        }
    }

    override fun clearSessionLocally() {
        sessionStore.clear()
        _currentUser.value = null
    }
}
