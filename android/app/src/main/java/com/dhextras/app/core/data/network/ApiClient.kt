package com.dhextras.app.core.data.network

import com.dhextras.app.core.data.security.SessionStore
import com.dhextras.app.core.domain.AdminEntriesFilter
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.AuthSession
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.LotCode
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.core.domain.WorkEntry
import com.dhextras.app.core.domain.WorkerSummary
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import java.util.concurrent.TimeUnit

class ApiClient(
    private val baseUrl: String,
    private val sessionStore: SessionStore,
    private val deviceLabel: String = "Android",
    private val onSessionInvalidated: (AppError) -> Unit = {},
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(15, TimeUnit.SECONDS)
        .build(),
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = false
        explicitNulls = false
    }
    private val refreshMutex = Mutex()
    private val normalizedBaseUrl = baseUrl.trimEnd('/')

    suspend fun login(username: String, password: String): AppResult<AuthSession> {
        val body = json.encodeToString(
            LoginRequestDto(
                username = username,
                password = password,
                deviceLabel = deviceLabel,
            ),
        ).toRequestBody(JSON_MEDIA_TYPE)
        return executeUnauthenticated(
            Request.Builder()
                .url("$normalizedBaseUrl/api/v1/auth/login")
                .post(body)
                .build(),
        ) { raw ->
            val dto = json.decodeFromString<AuthSessionResponseDto>(raw)
            dto.toDomain()
        }
    }

    suspend fun logout(allDevices: Boolean): AppResult<Unit> {
        val session = sessionStore.read() ?: return AppResult.Success(Unit)
        val body = json.encodeToString(
            LogoutRequestDto(
                refreshToken = if (allDevices) null else session.refreshToken,
                allDevices = allDevices,
            ),
        ).toRequestBody(JSON_MEDIA_TYPE)
        return executeAuthenticated(
            buildRequest = { token ->
                Request.Builder()
                    .url("$normalizedBaseUrl/api/v1/auth/logout")
                    .header("Authorization", "Bearer $token")
                    .post(body)
                    .build()
            },
            allowRefresh = false,
            parse = { Unit },
        )
    }

    suspend fun getMe(): AppResult<UserProfile> {
        return executeAuthenticated(
            buildRequest = { token ->
                Request.Builder()
                    .url("$normalizedBaseUrl/api/v1/auth/me")
                    .header("Authorization", "Bearer $token")
                    .get()
                    .build()
            },
            parse = { raw ->
                json.decodeFromString<MeResponseDto>(raw).user.toDomain()
            },
        )
    }

    suspend fun listWorkEntries(
        entryType: EntryType? = null,
        yearMonth: YearMonth? = null,
        userId: String? = null,
        lotQuery: String? = null,
    ): AppResult<List<WorkEntry>> {
        val collected = mutableListOf<WorkEntry>()
        var offset = 0
        val limit = 100
        var pages = 0

        while (pages < MAX_PAGINATION_PAGES) {
            pages++
            val pageResult = executeAuthenticated(
                buildRequest = { token ->
                    val urlBuilder = "$normalizedBaseUrl/api/v1/work-entries"
                        .toHttpUrl()
                        .newBuilder()
                        .addQueryParameter("limit", limit.toString())
                        .addQueryParameter("offset", offset.toString())
                    if (entryType != null) {
                        urlBuilder.addQueryParameter("entryType", entryType.apiValue)
                    }
                    if (yearMonth != null) {
                        urlBuilder.addQueryParameter("year", yearMonth.year.toString())
                        urlBuilder.addQueryParameter("month", yearMonth.monthValue.toString())
                    }
                    if (!userId.isNullOrBlank()) {
                        urlBuilder.addQueryParameter("userId", userId.trim())
                    }
                    if (!lotQuery.isNullOrBlank()) {
                        urlBuilder.addQueryParameter("lot", lotQuery.trim().uppercase(Locale.ROOT))
                    }
                    Request.Builder()
                        .url(urlBuilder.build())
                        .header("Authorization", "Bearer $token")
                        .get()
                        .build()
                },
                parse = { raw ->
                    json.decodeFromString<ListWorkEntriesResponseDto>(raw)
                },
            )
            when (pageResult) {
                is AppResult.Failure -> return pageResult
                is AppResult.Success -> {
                    val page = pageResult.value
                    page.items.mapNotNullTo(collected) { it.toDomain() }
                    if (!page.hasMore || page.items.isEmpty()) {
                        break
                    }
                    offset += page.items.size
                }
            }
        }
        return AppResult.Success(collected)
    }

    suspend fun listAdminEntries(filter: AdminEntriesFilter): AppResult<List<WorkEntry>> =
        listWorkEntries(
            entryType = filter.entryType,
            yearMonth = filter.yearMonth,
            userId = filter.workerId,
            lotQuery = filter.lotQuery,
        )

    suspend fun upsertWorkEntry(
        targetUserId: String?,
        entryType: EntryType,
        workDate: LocalDate,
        lots: List<LotCode>,
    ): AppResult<WorkEntry> {
        val body = json.encodeToString(
            UpsertWorkEntryRequestDto(
                targetUserId = targetUserId,
                entryType = entryType.apiValue,
                workDate = workDate.toString(),
                lots = lots.map { it.value },
            ),
        ).toRequestBody(JSON_MEDIA_TYPE)
        return executeAuthenticated(
            buildRequest = { token ->
                Request.Builder()
                    .url("$normalizedBaseUrl/api/v1/work-entries")
                    .header("Authorization", "Bearer $token")
                    .put(body)
                    .build()
            },
            parse = { raw ->
                json.decodeFromString<UpsertWorkEntryResponseDto>(raw).entry.toDomain()
            },
        )
    }

    suspend fun deleteWorkEntry(remoteEntryId: String): AppResult<Unit> {
        return executeAuthenticated(
            buildRequest = { token ->
                val url = "$normalizedBaseUrl/api/v1/work-entries"
                    .toHttpUrl()
                    .newBuilder()
                    .addPathSegment(remoteEntryId)
                    .build()
                Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $token")
                    .delete()
                    .build()
            },
            parse = { Unit },
        )
    }

    suspend fun listWorkers(search: String = ""): AppResult<List<WorkerSummary>> {
        val collected = mutableListOf<WorkerSummary>()
        var offset = 0
        val limit = 100
        var pages = 0

        while (pages < MAX_PAGINATION_PAGES) {
            pages++
            val pageResult = executeAuthenticated(
                buildRequest = { token ->
                    val urlBuilder = "$normalizedBaseUrl/api/v1/admin/workers"
                        .toHttpUrl()
                        .newBuilder()
                        .addQueryParameter("limit", limit.toString())
                        .addQueryParameter("offset", offset.toString())
                    if (search.isNotBlank()) {
                        urlBuilder.addQueryParameter("search", search.trim())
                    }
                    Request.Builder()
                        .url(urlBuilder.build())
                        .header("Authorization", "Bearer $token")
                        .get()
                        .build()
                },
                parse = { raw ->
                    json.decodeFromString<ListWorkersResponseDto>(raw)
                },
            )
            when (pageResult) {
                is AppResult.Failure -> return pageResult
                is AppResult.Success -> {
                    val page = pageResult.value
                    page.items.mapNotNullTo(collected) { it.toDomain() }
                    if (!page.hasMore || page.items.isEmpty()) {
                        break
                    }
                    offset += page.items.size
                }
            }
        }
        return AppResult.Success(collected)
    }

    suspend fun createWorker(
        fullName: String,
        username: String,
        password: String,
    ): AppResult<WorkerSummary> {
        val body = json.encodeToString(
            CreateWorkerRequestDto(
                fullName = fullName,
                username = username,
                password = password,
            ),
        ).toRequestBody(JSON_MEDIA_TYPE)
        return executeAuthenticated(
            buildRequest = { token ->
                Request.Builder()
                    .url("$normalizedBaseUrl/api/v1/admin/workers")
                    .header("Authorization", "Bearer $token")
                    .post(body)
                    .build()
            },
            parse = { raw ->
                json.decodeFromString<CreateWorkerResponseDto>(raw).worker.toDomain()
            },
        )
    }

    suspend fun resetWorkerPassword(workerId: String, newPassword: String): AppResult<Unit> {
        val body = json.encodeToString(
            ResetPasswordRequestDto(newPassword = newPassword),
        ).toRequestBody(JSON_MEDIA_TYPE)
        return executeAuthenticated(
            buildRequest = { token ->
                val url = "$normalizedBaseUrl/api/v1/admin/workers"
                    .toHttpUrl()
                    .newBuilder()
                    .addPathSegment(workerId)
                    .addPathSegment("reset-password")
                    .build()
                Request.Builder()
                    .url(url)
                    .header("Authorization", "Bearer $token")
                    .post(body)
                    .build()
            },
            parse = { Unit },
        )
    }

    private suspend fun <T> executeUnauthenticated(
        request: Request,
        parse: (String) -> T?,
    ): AppResult<T> = withContext(ioDispatcher) {
        try {
            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext AppResult.Failure(
                        ApiErrorMapper.fromHttp(response.code, rawBody),
                    )
                }
                val parsed = runCatching { parse(rawBody) }.getOrNull()
                    ?: return@withContext AppResult.Failure(AppError.Unexpected)
                AppResult.Success(parsed)
            }
        } catch (t: Throwable) {
            AppResult.Failure(ApiErrorMapper.fromException(t))
        }
    }

    private suspend fun <T> executeAuthenticated(
        buildRequest: (accessToken: String) -> Request,
        allowRefresh: Boolean = true,
        parse: (String) -> T?,
    ): AppResult<T> = withContext(ioDispatcher) {
        val currentSession = sessionStore.read()
            ?: return@withContext AppResult.Failure(AppError.SessionExpired)

        val firstOutcome = executeRaw(buildRequest(currentSession.accessToken))
        when (firstOutcome) {
            is RawOutcome.NetworkFailure -> return@withContext AppResult.Failure(firstOutcome.error)
            is RawOutcome.HttpResponse -> {
                if (firstOutcome.code in 200..299) {
                    val parsed = runCatching { parse(firstOutcome.body) }.getOrNull()
                        ?: return@withContext AppResult.Failure(AppError.Unexpected)
                    return@withContext AppResult.Success(parsed)
                }
                val mappedError = ApiErrorMapper.fromHttp(firstOutcome.code, firstOutcome.body)
                if (mappedError == AppError.AccountDisabled) {
                    sessionStore.clear()
                    onSessionInvalidated(AppError.AccountDisabled)
                    return@withContext AppResult.Failure(AppError.AccountDisabled)
                }
                if (firstOutcome.code != 401 || !allowRefresh) {
                    return@withContext AppResult.Failure(mappedError)
                }
            }
        }

        val refreshedSession = refreshTokenSingleFlight(currentSession.accessToken)
        val nextToken = when (refreshedSession) {
            is AppResult.Success -> refreshedSession.value.accessToken
            is AppResult.Failure -> return@withContext refreshedSession
        }

        val retryOutcome = executeRaw(buildRequest(nextToken))
        when (retryOutcome) {
            is RawOutcome.NetworkFailure -> AppResult.Failure(retryOutcome.error)
            is RawOutcome.HttpResponse -> {
                if (retryOutcome.code in 200..299) {
                    val parsed = runCatching { parse(retryOutcome.body) }.getOrNull()
                        ?: return@withContext AppResult.Failure(AppError.Unexpected)
                    AppResult.Success(parsed)
                } else {
                    val retryError = ApiErrorMapper.fromHttp(retryOutcome.code, retryOutcome.body)
                    if (retryError == AppError.SessionExpired || retryError == AppError.AccountDisabled) {
                        sessionStore.clear()
                        onSessionInvalidated(retryError)
                    }
                    AppResult.Failure(retryError)
                }
            }
        }
    }

    private suspend fun refreshTokenSingleFlight(failedAccessToken: String): AppResult<AuthSession> {
        return refreshMutex.withLock {
            val latest = sessionStore.read()
                ?: return@withLock AppResult.Failure(AppError.SessionExpired)
            if (latest.accessToken != failedAccessToken) {
                return@withLock AppResult.Success(latest)
            }
            val body: RequestBody = json.encodeToString(
                RefreshRequestDto(
                    refreshToken = latest.refreshToken,
                    deviceLabel = deviceLabel,
                ),
            ).toRequestBody(JSON_MEDIA_TYPE)
            val outcome = executeRaw(
                Request.Builder()
                    .url("$normalizedBaseUrl/api/v1/auth/refresh")
                    .post(body)
                    .build(),
            )
            when (outcome) {
                is RawOutcome.NetworkFailure -> AppResult.Failure(outcome.error)
                is RawOutcome.HttpResponse -> {
                    if (outcome.code in 200..299) {
                        val parsed = runCatching {
                            json.decodeFromString<AuthSessionResponseDto>(outcome.body).toDomain()
                        }.getOrNull()
                        if (parsed != null) {
                            sessionStore.write(parsed)
                            AppResult.Success(parsed)
                        } else {
                            AppResult.Failure(AppError.Unexpected)
                        }
                    } else {
                        val error = ApiErrorMapper.fromHttp(outcome.code, outcome.body)
                        if (error == AppError.SessionExpired || error == AppError.AccountDisabled) {
                            sessionStore.clear()
                            onSessionInvalidated(error)
                        }
                        AppResult.Failure(error)
                    }
                }
            }
        }
    }

    private fun executeRaw(request: Request): RawOutcome {
        return try {
            httpClient.newCall(request).execute().use { response ->
                RawOutcome.HttpResponse(
                    code = response.code,
                    body = response.body?.string().orEmpty(),
                )
            }
        } catch (t: Throwable) {
            RawOutcome.NetworkFailure(ApiErrorMapper.fromException(t))
        }
    }

    private sealed interface RawOutcome {
        data class HttpResponse(val code: Int, val body: String) : RawOutcome
        data class NetworkFailure(val error: AppError) : RawOutcome
    }

    private companion object {
        val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        const val MAX_PAGINATION_PAGES = 20
    }
}
