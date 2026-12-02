package id.sigapri.prod

import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.model.GeoPoint
import id.sigapri.prod.api.IncidentApi
import id.sigapri.prod.net.ApiClient
import id.sigapri.prod.net.HttpTransport
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicInteger

/** Aturan status HTTP (satu tempat: `HttpFailures`) dan perpanjangan sesi (`SessionManager` + `ApiClient`). */
class SessionAndErrorsTest {
    private val server = FakeServer()
    private val incidents = IncidentApi(server.api)
    private val here = GeoPoint(-6.2249, 106.8667)

    @Test
    fun serverAndNetworkFailures_areRetryable_rejectionsArePermanentWithServerCode() = runBlocking<Unit> {
        for (status in listOf(500, 503, 408, 429)) {
            server.handler = { apiError(status, "internal") }
            assertThrows<IOException> { incidents.uncorroborate("inc-1") }
        }
        server.handler = { apiError(422, "too_far", "Lokasi kamu lebih dari 500 m dari kejadian.") }
        val rejected = assertThrows<BackendException> { incidents.corroborate("inc-1", here) }
        assertEquals("too_far", rejected.code)
        assertEquals("Lokasi kamu lebih dari 500 m dari kejadian.", rejected.message)

        server.handler = { respond("<html>Bad request</html>", HttpStatusCode.BadRequest) }
        assertEquals("http_400", assertThrows<BackendException> { incidents.uncorroborate("inc-1") }.code)

        server.handler = { throw UnknownHostException("api.sigap.uji") }
        assertThrows<IOException> { incidents.uncorroborate("inc-1") }
    }

    @Test
    fun expiredAccessToken_isRefreshedOnce_forConcurrentRequests_thenEachRequestIsRetried() = runBlocking<Unit> {
        val refreshes = AtomicInteger()
        server.handler = { call ->
            when {
                call.path == "/v1/auth/refresh" -> {
                    refreshes.incrementAndGet()
                    delay(50)
                    json("""{"access_token":"access-2","refresh_token":"refresh-2","expires_in":900}""")
                }
                call.bearer == "access-1" -> apiError(401, "unauthenticated")
                else -> noContent()
            }
        }

        coroutineScope { repeat(3) { n -> launch { incidents.setFollowing("inc-$n", true) } } }

        assertEquals("refresh token sekali pakai: satu perpanjangan untuk semua", 1, refreshes.get())
        assertEquals("refresh-1", server.last("/v1/auth/refresh").json.str("refresh_token"))
        assertEquals("refresh-2", server.store.stored?.refreshToken)
        val retried = server.calls.filter { it.path.endsWith("/follow") && it.bearer == "access-2" }
        assertEquals(3, retried.size)
    }

    @Test
    fun rejectedRefreshToken_endsSession_andRequestStaysRetryableForTheOutbox() = runBlocking<Unit> {
        server.handler = { call -> if (call.path == "/v1/auth/refresh") apiError(401, "refresh_invalid") else apiError(401, "unauthenticated") }

        assertThrows<IOException> { incidents.setFollowing("inc-1", true) }

        assertNull("keluar: pengguna masuk lagi dengan OTP", server.sessions.session.value)
        assertNull(server.store.stored)
        // Belum masuk: tidak ada permintaan sama sekali, tetap IOException (laporan menunggu di outbox).
        val before = server.calls.size
        assertThrows<IOException> { incidents.setFollowing("inc-1", true) }
        assertEquals(before, server.calls.size)
    }

    @Test
    fun refreshFailingOnServer_keepsSession() = runBlocking<Unit> {
        server.handler = { call -> if (call.path == "/v1/auth/refresh") apiError(503, "internal") else apiError(401, "unauthenticated") }

        assertThrows<IOException> { incidents.setFollowing("inc-1", true) }

        assertEquals("server sibuk bukan alasan keluar", "user-1", server.sessions.session.value?.userId)
    }

    @Test
    fun guestReads_sendTokenWhenSignedIn_andFallBackToGuestWhenSessionEnded() = runBlocking<Unit> {
        server.handler = { call ->
            when {
                call.path == "/v1/auth/refresh" -> apiError(401, "refresh_invalid")
                call.bearer != null -> apiError(401, "unauthenticated")
                else -> json("[]")
            }
        }

        assertTrue(incidents.nearbyIncidents(here, 3_000).isEmpty())

        val reads = server.calls.filter { it.path == "/v1/incidents" }
        assertEquals("Bearer access-1", reads.first().headers[HttpHeaders.Authorization])
        assertNull("diulang sebagai tamu", reads.last().headers[HttpHeaders.Authorization])
    }

    @Test
    fun missingBaseUrl_failsAsIoException_withoutAnyRequest() = runBlocking<Unit> {
        val unconfigured = IncidentApi(ApiClient(HttpTransport("", server.engine), server.sessions))

        assertThrows<IOException> { unconfigured.nearbyIncidents(here, 3_000) }
        assertThrows<IOException> { unconfigured.setFollowing("inc-1", true) }
        assertTrue(server.calls.isEmpty())
    }
}
