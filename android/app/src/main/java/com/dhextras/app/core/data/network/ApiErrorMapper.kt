package com.dhextras.app.core.data.network

import com.dhextras.app.core.domain.AppError
import kotlinx.serialization.json.Json
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object ApiErrorMapper {
    private val json = Json { ignoreUnknownKeys = true }

    fun fromHttp(statusCode: Int, responseBody: String?): AppError {
        val envelope = responseBody
            ?.takeIf { it.isNotBlank() }
            ?.let { runCatching { json.decodeFromString<ErrorEnvelopeDto>(it) }.getOrNull() }
        val code = envelope?.error?.code
        val retryAfter = envelope?.error?.details?.retryAfterSeconds

        return when (code) {
            "INVALID_CREDENTIALS" -> AppError.InvalidCredentials
            "ACCOUNT_DISABLED" -> AppError.AccountDisabled
            "UNAUTHORIZED", "INVALID_REFRESH_TOKEN" -> AppError.SessionExpired
            "PAST_MONTH_LOCKED" -> AppError.PastMonthLocked
            "FUTURE_DATE_NOT_ALLOWED" -> AppError.FutureDateNotAllowed
            "INVALID_LOT_CODE" -> AppError.InvalidLotCode
            "DUPLICATE_USERNAME" -> AppError.DuplicateUsername
            "NOT_FOUND" -> AppError.NotFound
            "FORBIDDEN" -> AppError.Forbidden
            "RATE_LIMITED" -> AppError.RateLimited(retryAfter)
            "SERVICE_UNAVAILABLE" -> AppError.ServerUnavailable
            else -> when (statusCode) {
                401 -> AppError.SessionExpired
                403 -> AppError.Forbidden
                404 -> AppError.NotFound
                409 -> AppError.DuplicateUsername
                429 -> AppError.RateLimited(retryAfter)
                in 500..599 -> AppError.ServerUnavailable
                else -> AppError.Unexpected
            }
        }
    }

    fun fromException(error: Throwable): AppError = when (error) {
        is UnknownHostException -> AppError.NoInternet
        is ConnectException, is SocketTimeoutException -> AppError.ServerUnavailable
        is IOException -> AppError.NoInternet
        else -> AppError.Unexpected
    }
}
