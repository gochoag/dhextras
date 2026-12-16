package com.dhextras.app.core.data.network

import com.dhextras.app.core.domain.AppError
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class ApiErrorMapperTest {

    @Test
    fun fromHttpMapsKnownBackendErrorCodes() {
        val cases = listOf(
            "INVALID_CREDENTIALS" to AppError.InvalidCredentials,
            "ACCOUNT_DISABLED" to AppError.AccountDisabled,
            "UNAUTHORIZED" to AppError.SessionExpired,
            "INVALID_REFRESH_TOKEN" to AppError.SessionExpired,
            "PAST_MONTH_LOCKED" to AppError.PastMonthLocked,
            "FUTURE_DATE_NOT_ALLOWED" to AppError.FutureDateNotAllowed,
            "INVALID_LOT_CODE" to AppError.InvalidLotCode,
            "DUPLICATE_USERNAME" to AppError.DuplicateUsername,
            "NOT_FOUND" to AppError.NotFound,
            "FORBIDDEN" to AppError.Forbidden,
            "SERVICE_UNAVAILABLE" to AppError.ServerUnavailable,
        )
        for ((code, expected) in cases) {
            val body = """{"error":{"code":"$code","message":"msg"}}"""
            assertEquals(expected, ApiErrorMapper.fromHttp(400, body))
        }
        assertEquals(
            AppError.RateLimited(45),
            ApiErrorMapper.fromHttp(
                429,
                """{"error":{"code":"RATE_LIMITED","details":{"retryAfterSeconds":45}}}""",
            ),
        )
    }

    @Test
    fun fromHttpFallsBackToStatusCodesOnMalformedOrEmptyJson() {
        assertEquals(AppError.SessionExpired, ApiErrorMapper.fromHttp(401, "not-json"))
        assertEquals(AppError.Forbidden, ApiErrorMapper.fromHttp(403, ""))
        assertEquals(AppError.NotFound, ApiErrorMapper.fromHttp(404, null))
        assertEquals(AppError.DuplicateUsername, ApiErrorMapper.fromHttp(409, "{}"))
        assertEquals(AppError.RateLimited(null), ApiErrorMapper.fromHttp(429, ""))
        assertEquals(AppError.ServerUnavailable, ApiErrorMapper.fromHttp(502, "<html>bad gateway</html>"))
        assertEquals(AppError.Unexpected, ApiErrorMapper.fromHttp(418, ""))
    }

    @Test
    fun fromExceptionMapsNetworkAndUnexpectedThrowables() {
        assertEquals(AppError.NoInternet, ApiErrorMapper.fromException(UnknownHostException("offline")))
        assertEquals(AppError.ServerUnavailable, ApiErrorMapper.fromException(ConnectException("refused")))
        assertEquals(AppError.ServerUnavailable, ApiErrorMapper.fromException(SocketTimeoutException("timeout")))
        assertEquals(AppError.NoInternet, ApiErrorMapper.fromException(IOException("reset")))
        assertEquals(AppError.Unexpected, ApiErrorMapper.fromException(IllegalStateException("boom")))
    }
}
