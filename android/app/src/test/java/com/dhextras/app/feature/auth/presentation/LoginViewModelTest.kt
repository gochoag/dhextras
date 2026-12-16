package com.dhextras.app.feature.auth.presentation

import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.AuthSession
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.core.domain.UserRole
import com.dhextras.app.feature.auth.domain.AuthRepository
import com.dhextras.app.feature.auth.domain.LoginUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LoginViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loginRequiresNonEmptyFieldsAndNormalizesUsername() = runTest {
        val repo = StubAuthRepository()
        val vm = LoginViewModel(LoginUseCase(repo))

        vm.submit()
        advanceUntilIdle()
        assertEquals(AppError.LoginFieldsRequired, vm.uiState.value.error)
        assertEquals(0, repo.loginCalls)

        vm.onUsernameChange("  JPEREZ ")
        vm.onPasswordChange("pass1234")
        vm.toggleShowPassword()
        assertTrue(vm.uiState.value.showPassword)

        vm.submit()
        advanceUntilIdle()
        assertEquals(1, repo.loginCalls)
        assertEquals("jperez", repo.lastUsername)
        assertNull(vm.uiState.value.error)
        assertEquals("", vm.uiState.value.password)
        assertFalse(vm.uiState.value.showPassword)
    }

    @Test
    fun loginSurfacesServerErrorAndSessionNoticeClearsPassword() = runTest {
        val repo = StubAuthRepository(nextResult = AppResult.Failure(AppError.InvalidCredentials))
        val vm = LoginViewModel(LoginUseCase(repo))

        vm.onUsernameChange("jperez")
        vm.onPasswordChange("wrongpass")
        vm.submit()
        advanceUntilIdle()
        assertEquals(AppError.InvalidCredentials, vm.uiState.value.error)

        vm.showSessionNotice(AppError.AccountDisabled)
        assertEquals(AppError.AccountDisabled, vm.uiState.value.error)
        assertEquals("", vm.uiState.value.password)
    }
}

private class StubAuthRepository(
    private val nextResult: AppResult<AuthSession> = AppResult.Success(
        AuthSession(
            accessToken = "acc",
            refreshToken = "ref",
            user = UserProfile("u1", "Juan Perez", "jperez", UserRole.WORKER),
        ),
    ),
) : AuthRepository {
    private val _currentUser = MutableStateFlow<UserProfile?>(null)
    override val currentUser: StateFlow<UserProfile?> = _currentUser.asStateFlow()

    var loginCalls: Int = 0
    var lastUsername: String? = null

    override suspend fun restoreSession(): UserProfile? = _currentUser.value

    override suspend fun login(username: String, password: String): AppResult<AuthSession> {
        loginCalls++
        lastUsername = username
        if (nextResult is AppResult.Success) {
            _currentUser.value = nextResult.value.user
        }
        return nextResult
    }

    override suspend fun logout(allDevices: Boolean): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun refreshProfile(): AppResult<UserProfile> = AppResult.Failure(AppError.Unexpected)
    override fun clearSessionLocally() {
        _currentUser.value = null
    }
}
