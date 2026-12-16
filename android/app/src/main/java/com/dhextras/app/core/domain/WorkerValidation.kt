package com.dhextras.app.core.domain

import java.util.Locale

data class ValidatedNewWorker(
    val fullName: String,
    val username: String,
    val password: String,
)

object WorkerValidation {
    private val USERNAME_REGEX = Regex("^[a-z0-9._-]{3,40}$")
    private val WHITESPACE_REGEX = Regex("\\s+")

    fun normalizeFullName(raw: String): AppResult<String> {
        val cleaned = raw.trim().replace(WHITESPACE_REGEX, " ")
        if (cleaned.length !in 3..120) {
            return AppResult.Failure(AppError.InvalidFullName)
        }
        return AppResult.Success(cleaned)
    }

    fun normalizeUsername(raw: String): AppResult<String> {
        val normalized = raw.trim().lowercase(Locale.ROOT)
        if (!USERNAME_REGEX.matches(normalized)) {
            return AppResult.Failure(AppError.InvalidUsername)
        }
        return AppResult.Success(normalized)
    }

    fun validatePassword(raw: String): AppResult<String> {
        if (raw.length !in 6..128) {
            return AppResult.Failure(AppError.InvalidPassword)
        }
        return AppResult.Success(raw)
    }

    fun validateNewWorkerTopToBottom(
        fullName: String,
        username: String,
        password: String,
    ): AppResult<ValidatedNewWorker> {
        val validName = when (val result = normalizeFullName(fullName)) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> return result
        }
        val validUsername = when (val result = normalizeUsername(username)) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> return result
        }
        val validPassword = when (val result = validatePassword(password)) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> return result
        }
        return AppResult.Success(
            ValidatedNewWorker(
                fullName = validName,
                username = validUsername,
                password = validPassword,
            ),
        )
    }
}
