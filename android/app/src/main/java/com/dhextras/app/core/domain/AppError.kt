package com.dhextras.app.core.domain

sealed interface AppError {
    data object InvalidCredentials : AppError
    data object AccountDisabled : AppError
    data object SessionExpired : AppError
    data object NoInternet : AppError
    data object ServerUnavailable : AppError
    data class RateLimited(val retryAfterSeconds: Int? = null) : AppError
    data object PastMonthLocked : AppError
    data object FutureDateNotAllowed : AppError
    data object InvalidLotCode : AppError
    data object DuplicateUsername : AppError
    data object NotFound : AppError
    data object Forbidden : AppError
    data object InvalidFullName : AppError
    data object InvalidUsername : AppError
    data object InvalidPassword : AppError
    data object LoginFieldsRequired : AppError
    data object EmptyLots : AppError
    data object TooManyLots : AppError
    data object MissingTargetWorker : AppError
    data object Unexpected : AppError
}

sealed interface AppResult<out T> {
    data class Success<T>(val value: T) : AppResult<T>
    data class Failure(val error: AppError) : AppResult<Nothing>
}

inline fun <T, R> AppResult<T>.map(transform: (T) -> R): AppResult<R> =
    when (this) {
        is AppResult.Success -> AppResult.Success(transform(value))
        is AppResult.Failure -> this
    }
