package com.dhextras.app.core.data.network

import com.dhextras.app.core.data.security.SessionStore
import com.dhextras.app.core.domain.AppError
import com.dhextras.app.core.domain.AppResult
import com.dhextras.app.core.domain.AuthSession
import com.dhextras.app.core.domain.EntryType
import com.dhextras.app.core.domain.UserProfile
import com.dhextras.app.core.domain.UserRole
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.YearMonth
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

class InMemorySessionStore(
    initial: AuthSession? = null,
) : SessionStore {
    @Volatile
    private var session: AuthSession? = initial

    override fun read(): AuthSession? = session
    override fun write(session: AuthSession) {
        this.session = session
    }
    override fun clear() {
        this.session = null
    }
}

class ApiClientTest {

    private lateinit var server: MockWebServer

    @Before
    fun setUp() {
        server = MockWebServer()
        server.start()
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    private fun sampleSession(
        access: String = "access-old",
        refresh: String = "refresh-old-token-123",
    ) = AuthSession(
        accessToken = access,
        refreshToken = refresh,
        user = UserProfile(
            id = "u-1",
            fullName = "Ana Torres",
            username = "atorres",
            role = UserRole.WORKER,
        ),
    )

    @Test
    fun loginMapsInvalidCredentialsAndRateLimit() = runBlocking {
        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody("""{"error":{"code":"INVALID_CREDENTIALS","message":"Invalid"}}"""),
        )
        server.enqueue(
            MockResponse()
                .setResponseCode(429)
                .setBody("""{"error":{"code":"RATE_LIMITED","message":"Slow down","details":{"retryAfterSeconds":120}}}"""),
        )

        val client = ApiClient(
            baseUrl = server.url("/").toString(),
            sessionStore = InMemorySessionStore(),
            ioDispatcher = Dispatchers.IO,
        )

        assertEquals(AppResult.Failure(AppError.InvalidCredentials), client.login("atorres", "wrong"))
        assertEquals(AppResult.Failure(AppError.RateLimited(120)), client.login("atorres", "wrong2"))
    }

    @Test
    fun concurrent401RequestsTriggerSingleFlightRefreshOnceAndRetry() = runBlocking {
        val refreshCalls = AtomicInteger(0)
        val staleHits = AtomicInteger(0)
        val retriedSuccessHits = AtomicInteger(0)
        val bothArrivedAtStaleMe = CountDownLatch(2)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                return when (request.path) {
                    "/api/v1/auth/me" -> {
                        val auth = request.getHeader("Authorization")
                        if (auth == "Bearer access-new") {
                            retriedSuccessHits.incrementAndGet()
                            MockResponse().setResponseCode(200).setBody(
                                """{"user":{"id":"u-1","fullName":"Ana Torres","username":"atorres","role":"worker"}}""",
                            )
                        } else {
                            staleHits.incrementAndGet()
                            bothArrivedAtStaleMe.countDown()
                            assertTrue(
                                "Both requests must arrive with stale token before refresh runs",
                                bothArrivedAtStaleMe.await(5, TimeUnit.SECONDS),
                            )
                            MockResponse().setResponseCode(401).setBody(
                                """{"error":{"code":"UNAUTHORIZED","message":"Expired"}}""",
                            )
                        }
                    }
                    "/api/v1/auth/refresh" -> {
                        refreshCalls.incrementAndGet()
                        MockResponse().setResponseCode(200).setBody(
                            """{
                                "accessToken":"access-new",
                                "refreshToken":"refresh-rotated-456",
                                "expiresIn":900,
                                "user":{"id":"u-1","fullName":"Ana Torres","username":"atorres","role":"worker"}
                            }""",
                        )
                    }
                    else -> MockResponse().setResponseCode(404)
                }
            }
        }

        val store = InMemorySessionStore(sampleSession())
        val client = ApiClient(
            baseUrl = server.url("/").toString(),
            sessionStore = store,
            ioDispatcher = Dispatchers.IO,
        )

        val results = listOf(
            async(Dispatchers.IO) { client.getMe() },
            async(Dispatchers.IO) { client.getMe() },
        ).awaitAll()

        assertEquals(2, staleHits.get())
        assertEquals(1, refreshCalls.get())
        assertEquals(2, retriedSuccessHits.get())
        assertTrue(results.all { it is AppResult.Success })
        assertEquals("access-new", store.read()?.accessToken)
        assertEquals("refresh-rotated-456", store.read()?.refreshToken)
    }

    @Test
    fun refreshFailureInvalidatesSessionOn401And403ButPreservesSessionOn503() = runBlocking {
        // Case 1: 401 INVALID_REFRESH_TOKEN -> clears session and notifies SessionExpired
        var invalidated: AppError? = null
        server.enqueue(
            MockResponse().setResponseCode(401).setBody("""{"error":{"code":"UNAUTHORIZED"}}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(401).setBody("""{"error":{"code":"INVALID_REFRESH_TOKEN"}}"""),
        )
        val store1 = InMemorySessionStore(sampleSession())
        val client1 = ApiClient(
            baseUrl = server.url("/").toString(),
            sessionStore = store1,
            onSessionInvalidated = { invalidated = it },
            ioDispatcher = Dispatchers.IO,
        )
        assertEquals(AppResult.Failure(AppError.SessionExpired), client1.getMe())
        assertNull(store1.read())
        assertEquals(AppError.SessionExpired, invalidated)

        // Case 2: 403 ACCOUNT_DISABLED on refresh -> clears session and notifies AccountDisabled
        invalidated = null
        server.enqueue(
            MockResponse().setResponseCode(401).setBody("""{"error":{"code":"UNAUTHORIZED"}}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(403).setBody("""{"error":{"code":"ACCOUNT_DISABLED"}}"""),
        )
        val store2 = InMemorySessionStore(sampleSession())
        val client2 = ApiClient(
            baseUrl = server.url("/").toString(),
            sessionStore = store2,
            onSessionInvalidated = { invalidated = it },
            ioDispatcher = Dispatchers.IO,
        )
        assertEquals(AppResult.Failure(AppError.AccountDisabled), client2.getMe())
        assertNull(store2.read())
        assertEquals(AppError.AccountDisabled, invalidated)

        // Case 3: 503 SERVICE_UNAVAILABLE on refresh -> keeps session intact and does not invalidate
        invalidated = null
        server.enqueue(
            MockResponse().setResponseCode(401).setBody("""{"error":{"code":"UNAUTHORIZED"}}"""),
        )
        server.enqueue(
            MockResponse().setResponseCode(503).setBody("""{"error":{"code":"SERVICE_UNAVAILABLE"}}"""),
        )
        val store3 = InMemorySessionStore(sampleSession())
        val client3 = ApiClient(
            baseUrl = server.url("/").toString(),
            sessionStore = store3,
            onSessionInvalidated = { invalidated = it },
            ioDispatcher = Dispatchers.IO,
        )
        assertEquals(AppResult.Failure(AppError.ServerUnavailable), client3.getMe())
        assertNotNull(store3.read())
        assertNull(invalidated)
    }

    @Test
    fun logoutDoesNotTriggerTokenRefreshOn401() = runBlocking {
        val refreshCalls = AtomicInteger(0)
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (request.path == "/api/v1/auth/refresh") {
                    refreshCalls.incrementAndGet()
                }
                return MockResponse().setResponseCode(401).setBody("""{"error":{"code":"UNAUTHORIZED"}}""")
            }
        }
        val client = ApiClient(
            baseUrl = server.url("/").toString(),
            sessionStore = InMemorySessionStore(sampleSession()),
            ioDispatcher = Dispatchers.IO,
        )
        assertEquals(AppResult.Failure(AppError.SessionExpired), client.logout(allDevices = false))
        assertEquals(0, refreshCalls.get())
    }

    @Test
    fun accountDisabledClearsSessionAndNotifiesCallbackWithoutRefreshing() = runBlocking {
        var invalidatedError: AppError? = null
        val refreshCalls = AtomicInteger(0)

        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                if (request.path == "/api/v1/auth/refresh") {
                    refreshCalls.incrementAndGet()
                }
                return MockResponse()
                    .setResponseCode(403)
                    .setBody("""{"error":{"code":"ACCOUNT_DISABLED","message":"Disabled"}}""")
            }
        }

        val store = InMemorySessionStore(sampleSession())
        val client = ApiClient(
            baseUrl = server.url("/").toString(),
            sessionStore = store,
            onSessionInvalidated = { invalidatedError = it },
            ioDispatcher = Dispatchers.IO,
        )

        val result = client.getMe()
        assertEquals(AppResult.Failure(AppError.AccountDisabled), result)
        assertEquals(0, refreshCalls.get())
        assertNull(store.read())
        assertEquals(AppError.AccountDisabled, invalidatedError)
    }

    @Test
    fun listWorkEntriesFollowsPaginationUntilHasMoreIsFalse() = runBlocking {
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{
                    "items":[{
                        "id":"e1","userId":"u-1","workerFullName":"Ana Torres","workerUsername":"atorres",
                        "entryType":"hours","workDate":"2026-12-10","lots":["A1"],
                        "literalFormat":"10/12/2026 LOTE A1","createdAt":"2026-12-10T10:00:00Z","updatedAt":"2026-12-10T10:00:00Z"
                    }],
                    "total":2,"limit":100,"offset":0,"hasMore":true
                }""",
            ),
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """{
                    "items":[{
                        "id":"e2","userId":"u-1","workerFullName":"Ana Torres","workerUsername":"atorres",
                        "entryType":"hours","workDate":"2026-12-11","lots":["B2"],
                        "literalFormat":"11/12/2026 LOTE B2","createdAt":"2026-12-11T10:00:00Z","updatedAt":"2026-12-11T10:00:00Z"
                    }],
                    "total":2,"limit":100,"offset":1,"hasMore":false
                }""",
            ),
        )

        val client = ApiClient(
            baseUrl = server.url("/").toString(),
            sessionStore = InMemorySessionStore(sampleSession()),
            ioDispatcher = Dispatchers.IO,
        )

        val result = client.listWorkEntries(
            entryType = EntryType.HOURS,
            yearMonth = YearMonth.of(2026, 12),
        )
        assertTrue(result is AppResult.Success)
        val items = (result as AppResult.Success).value
        assertEquals(2, items.size)
        assertEquals(listOf("e1", "e2"), items.map { it.remoteId })
    }
}
