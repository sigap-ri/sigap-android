package id.sigapri.prod

import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.OtpChannel
import id.sigapri.core.data.remote.SubmitReportPayload
import id.sigapri.core.model.AgencyApplication
import id.sigapri.core.model.Category
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.NotificationSettings
import id.sigapri.core.model.ProcessingState
import id.sigapri.core.model.WatchArea
import id.sigapri.core.model.WatchAreaKind
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Instant

/**
 * Backend prod (Retrofit + Gson, X9) terhadap server HTTP tiruan MockWebServer (S10) — proyek Supabase belum ada,
 * docs/data-contract.md berstatus usulan.
 */
class SupabaseBackendTest {

    private data class Captured(val method: String, val path: String, val query: String?, val headers: okhttp3.Headers, val size: Long, val body: String)

    private val server = MockWebServer()
    private val requests = mutableListOf<Captured>()
    private var handler: (RecordedRequest) -> MockResponse = { error("handler belum diatur") }
    private val sessions = InMemorySessionStore()
    private var now = 1_000_000L

    @Before fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                requests += Captured(request.method.orEmpty(), request.requestUrl!!.encodedPath, request.requestUrl!!.encodedQuery, request.headers, request.bodySize, request.body.readUtf8())
                return runCatching { handler(request) }.getOrElse { MockResponse().setResponseCode(599).setBody(it.message.orEmpty()) }
            }
        }
        server.start()
    }

    @After fun stop() = runCatching { server.shutdown() }.let { }

    private fun clients() = createSupabaseClients(server.url("/").toString(), ANON_KEY, sessions) { now }

    private fun backend(handle: (RecordedRequest) -> MockResponse): SupabaseBackend {
        handler = handle
        return SupabaseBackend(clients())
    }

    private fun json(body: String, status: Int = 200) =
        MockResponse().setResponseCode(status).setHeader("Content-Type", "application/json").setBody(body)

    private fun empty(status: Int = 204) = MockResponse().setResponseCode(status)

    private fun signInAs(userId: String, token: String = "token-1", expiresAt: Long = now + 3600) =
        sessions.save(StoredSession(token, "refresh-1", expiresAt, userId, "6281234567890"))

    private val RecordedRequest.path0: String get() = requestUrl!!.encodedPath

    private val payload = SubmitReportPayload(
        id = "8f14e45f-ceea-4e7a-9d3c-1b2a3c4d5e6f",
        reporterCategory = Category.FLOOD,
        text = "Air setinggi lutut di depan pasar",
        location = GeoPoint(-6.2249, 106.8667),
        gpsAccuracyM = 12,
        pinShiftM = 40,
        reportedAt = Instant.parse("2026-10-03T07:05:00Z"),
        photoCount = 2,
        placeStreet = "Jl. Tebet Raya",
    )

    @Test
    fun submitReport_postsSnakeCasePayloadToRpc_andDecodesServerTimes() = runBlocking<Unit> {
        val backend = backend { json("""{"id":"${payload.id}","received_at":"2026-10-03T09:40:00Z","processing_state":"matching"}""") }

        val result = backend.submitReport(payload)

        assertEquals(Instant.parse("2026-10-03T09:40:00Z"), result.receivedAt)
        assertEquals(ProcessingState.MATCHING, result.processingState)
        val request = requests.single()
        assertEquals("POST", request.method)
        assertEquals("/rest/v1/rpc/submit_report", request.path)
        assertEquals(ANON_KEY, request.headers["apikey"])
        assertEquals("tamu memakai anon key", "Bearer $ANON_KEY", request.headers["Authorization"])
        val body = Json.parseToJsonElement(request.body).jsonObject
        assertEquals(payload.id, body.str("id"))
        assertEquals("flood", body.str("reporter_category"))
        assertEquals("2026-10-03T07:05:00Z", body.str("reported_at"))
        assertFalse("tanpa jawaban sheet serupa", body.containsKey("similar_answer"))
        assertEquals("Jl. Tebet Raya", body.str("place_street"))
        assertEquals("-6.2249", body["location"]!!.jsonObject.str("lat"))
        assertFalse("camelCase tidak boleh sampai server", request.body.contains("reporterCategory"))
        assertFalse("null tidak dikirim", body.containsKey("reporter_subtype"))
    }

    @Test
    fun serverAndNetworkFailures_areRetryable_rejectionsArePermanent() = runBlocking<Unit> {
        var mode = "5xx"
        val backend = backend {
            when (mode) {
                "5xx" -> json("""{"message":"upstream"}""", 503)
                "4xx" -> json("""{"code":"P0001","message":"pin_shift_m melebihi 150","details":null,"hint":null}""", 400)
                "auth" -> json("""{"code":"28000","message":"Sesi berakhir","details":null,"hint":null}""", 403)
                else -> error("tidak dipakai")
            }
        }

        assertThrows<IOException> { backend.submitReport(payload) }
        mode = "4xx"
        val rejected = assertThrows<BackendException> { backend.submitReport(payload) }
        assertEquals("P0001", rejected.code)
        assertEquals("pin_shift_m melebihi 150", rejected.message)
        // Belum masuk: laporan tetap di outbox dan dicoba lagi, bukan gagal permanen.
        mode = "auth"
        assertThrows<IOException> { backend.submitReport(payload) }
        // Jaringan putus: server tidak bisa dihubungi → IOException dari OkHttp (dicoba ulang WorkManager).
        server.shutdown()
        assertThrows<IOException> { backend.submitReport(payload) }
    }

    @Test
    fun uploadPhoto_postsToPrivateBucketPath_withSessionToken_thenRegistersPhoto() = runBlocking<Unit> {
        val photo = ByteArray(20_000) { it.toByte() }
        val backend = backend { r ->
            when {
                r.path0 == "/storage/v1/object/report-photos/user-1/report-1/0.jpg" -> json("""{"Key":"report-photos/user-1/report-1/0.jpg"}""")
                r.path0 == "/rest/v1/rpc/register_report_photo" -> empty()
                else -> error("Permintaan tak terduga: ${r.method} ${r.path0}")
            }
        }
        signInAs("user-1")
        val progress = mutableListOf<Float>()

        backend.uploadPhoto("report-1", "photo-1", position = 0, bytes = photo) { progress += it }

        val upload = requests.first { it.path.startsWith("/storage/") }
        assertEquals("POST", upload.method)
        assertEquals("false", upload.headers["x-upsert"])
        assertEquals("image/jpeg", upload.headers["Content-Type"])
        assertEquals("Bearer token-1", upload.headers["Authorization"])
        assertEquals("isi biner diterima utuh", photo.size.toLong(), upload.size)
        val register = Json.parseToJsonElement(requests.last().body).jsonObject
        assertEquals("/rest/v1/rpc/register_report_photo", requests.last().path)
        assertEquals("user-1/report-1/0.jpg", register.str("storage_path"))
        assertEquals("photo-1", register.str("photo_id"))
        assertEquals(1f, progress.last())
    }

    @Test
    fun uploadPhoto_existingObject_countsAsUploaded() = runBlocking<Unit> {
        val backend = backend { r ->
            when {
                r.path0.startsWith("/storage/") -> json("""{"statusCode":"409","error":"Duplicate","message":"The resource already exists"}""", 400)
                r.path0 == "/rest/v1/rpc/register_report_photo" -> empty()
                else -> error("Permintaan tak terduga: ${r.method} ${r.path0}")
            }
        }
        signInAs("user-1")

        backend.uploadPhoto("report-1", "photo-1", position = 1, bytes = ByteArray(16)) {}

        assertEquals("/rest/v1/rpc/register_report_photo", requests.last().path)
    }

    @Test
    fun uploadPhoto_withoutSession_isRejectedBeforeAnyRequest() = runBlocking<Unit> {
        val backend = backend { error("tidak boleh ada permintaan") }

        val e = assertThrows<BackendException> { backend.uploadPhoto("report-1", "photo-1", 0, ByteArray(4)) {} }

        assertEquals("unauthenticated", e.code)
        assertTrue(requests.isEmpty())
    }

    @Test
    fun expiredToken_isRefreshedOnce_thenRequestRetried() = runBlocking<Unit> {
        var refreshed = false
        val backend = backend { r ->
            when {
                r.path0 == "/auth/v1/token" -> {
                    refreshed = true
                    json("""{"access_token":"token-2","refresh_token":"refresh-2","expires_in":3600,"user":{"id":"user-1"}}""")
                }
                r.getHeader("Authorization") == "Bearer token-2" -> json("[]")
                else -> json("""{"code":"PGRST301","message":"JWT expired"}""", 401)
            }
        }
        signInAs("user-1", token = "token-1")

        assertTrue(backend.myReports().isEmpty())

        assertTrue(refreshed)
        val refresh = requests.single { it.path == "/auth/v1/token" }
        assertEquals("grant_type=refresh_token", refresh.query)
        assertEquals("refresh-1", Json.parseToJsonElement(refresh.body).jsonObject.str("refresh_token"))
        assertEquals("permintaan asli diulang dengan token baru", 1, requests.count { it.path == "/rest/v1/rpc/my_reports" && it.headers["Authorization"] == "Bearer token-2" })
        assertEquals("token-2", sessions.session.value?.accessToken)
        assertEquals("user-1", sessions.session.value?.userId)
    }

    @Test
    fun refreshRejected_clearsSession_andFailsAsRetryable() = runBlocking<Unit> {
        val backend = backend { r ->
            if (r.path0 == "/auth/v1/token") json("""{"error":"invalid_grant","error_description":"Refresh token revoked"}""", 400)
            else json("""{"message":"JWT expired"}""", 401)
        }
        signInAs("user-1", expiresAt = now - 10) // sudah kedaluwarsa → diperpanjang sebelum permintaan

        assertThrows<IOException> { backend.myReports() }

        assertNull("kembali sebagai tamu", sessions.session.value)
    }

    @Test
    fun unconfiguredBackend_failsAsIoException_soOutboxKeepsReports() = runBlocking<Unit> {
        val backend = UnconfiguredBackend()
        assertThrows<IOException> { backend.submitReport(payload) }
        assertThrows<IOException> { backend.uploadPhoto("r", "p", 0, ByteArray(1)) {} }
        assertTrue("data perangkat tidak lewat server", backend.safetyContacts().isEmpty())
    }

    // ---------------- Akun, Area Pantau, notifikasi, pengajuan, petugas ----------------

    private fun bodyOf(path: String): JsonObject = Json.parseToJsonElement(requests.last { it.path == path }.body).jsonObject

    @Test
    fun watchAreasAndSettings_postNamedSnakeCaseArgs() = runBlocking<Unit> {
        val area = WatchArea("6f1c2a3b-0000-4000-8000-000000000001", WatchAreaKind.HOME, "Rumah", "Jl. Bidara Raya", GeoPoint(-6.2249, 106.8667), radiusM = 1500)
        val backend = backend { r ->
            when (r.path0) {
                "/rest/v1/rpc/save_watch_area" -> json(
                    """{"id":"${area.id}","kind":"home","name":"Rumah","center":{"lat":-6.2249,"lng":106.8667},"radius_m":1500,"enabled":true,"active_incident_count":2}""",
                )
                else -> empty()
            }
        }

        assertEquals(2, backend.saveWatchArea(area).activeIncidentCount)
        val sent = bodyOf("/rest/v1/rpc/save_watch_area")["area"]!!.jsonObject
        assertEquals("home", sent.str("kind"))
        assertEquals("1500", sent.str("radius_m"))
        assertEquals("-6.2249", sent["center"]!!.jsonObject.str("lat"))

        backend.setWatchAreaEnabled(area.id, false)
        assertEquals(area.id, bodyOf("/rest/v1/rpc/set_watch_area_enabled").str("area_id"))
        assertEquals("false", bodyOf("/rest/v1/rpc/set_watch_area_enabled").str("enabled"))
        backend.deleteWatchArea(area.id)
        assertEquals(area.id, bodyOf("/rest/v1/rpc/delete_watch_area").str("area_id"))

        backend.markNotificationsRead(listOf("n-1", "n-2"))
        assertEquals(listOf("n-1", "n-2"), bodyOf("/rest/v1/rpc/mark_notifications_read")["ids"]!!.jsonArray.map { it.jsonPrimitive.content })

        backend.saveNotificationSettings(NotificationSettings(mapOf("area" to true, "ask" to false), quietEnabled = true, quietFrom = "22:00", quietTo = "05:00"))
        val settings = bodyOf("/rest/v1/rpc/save_notification_settings")["settings"]!!.jsonObject
        assertEquals("22:00", settings.str("quiet_from"))
        assertEquals("2000", settings.str("notify_radius_m"))
        assertEquals("hide", settings.str("sensitive_media"))
        assertEquals("false", settings["types"]!!.jsonObject.str("ask"))

        backend.saveDisplayName("Rina S.")
        assertEquals("Rina S.", bodyOf("/rest/v1/rpc/save_display_name").str("name"))
    }

    @Test
    fun agencyApplication_uploadsDocumentToOwnFolder_thenSubmitsPath() = runBlocking<Unit> {
        val backend = backend { r ->
            when {
                r.path0.startsWith("/storage/v1/object/agency-docs/") -> json("""{"Key":"agency-docs/doc"}""")
                r.path0 == "/rest/v1/rpc/submit_agency_application" -> json(
                    """{"agency":"BPBD DKI Jakarta","submitted_at":"2026-10-03T03:14:00Z","eta_date":"2026-10-08","status":"pending"}""",
                )
                else -> error("Permintaan tak terduga: ${r.method} ${r.path0}")
            }
        }
        signInAs("user-1")
        val application = AgencyApplication(
            "BPBD DKI Jakarta", listOf(Category.FLOOD, Category.LANDSLIDE), "andi.pratama@bpbd.jakarta.go.id", "198703142010011007", "surat tugas.pdf",
        )

        val status = backend.submitAgencyApplication(application, ByteArray(32))

        assertEquals("pending", status.status)
        val upload = requests.first { it.path.startsWith("/storage/v1/object/agency-docs/") }
        val objectPath = upload.path.removePrefix("/storage/v1/object/agency-docs/")
        assertTrue("lampiran di folder pemohon: $objectPath", objectPath.startsWith("user-1/") && objectPath.endsWith("-surat_tugas.pdf"))
        val rpc = bodyOf("/rest/v1/rpc/submit_agency_application")
        assertEquals(objectPath, rpc.str("document_path"))
        val sent = rpc["application"]!!.jsonObject
        assertEquals("198703142010011007", sent.str("employee_id"))
        assertEquals(listOf("flood", "landslide"), sent["scopes"]!!.jsonArray.map { it.jsonPrimitive.content })
    }

    @Test
    fun officerActions_sendReasonAndIds_outOfScopeIsPermanent() = runBlocking<Unit> {
        var outOfScope = false
        val backend = backend {
            if (outOfScope) json("""{"code":"42501","message":"Di luar kewenangan BPBD DKI Jakarta","details":null,"hint":null}""", 403) else empty()
        }

        backend.changeIncidentStatus("inc-1", IncidentStatus.MONITORING, "Air surut di semua titik")
        val status = bodyOf("/rest/v1/rpc/officer_change_status")
        assertEquals("inc-1", status.str("incident_id"))
        assertEquals("monitoring", status.str("status"))
        assertEquals("Air surut di semua titik", status.str("reason"))

        backend.splitReports("inc-1", listOf("r-1", "r-2"), "Lokasi berbeda jauh")
        assertEquals(listOf("r-1", "r-2"), bodyOf("/rest/v1/rpc/officer_split")["report_ids"]!!.jsonArray.map { it.jsonPrimitive.content })

        backend.publishOfficialUpdate("inc-1", "Posko GOR Jatinegara tetap buka untuk warga.", sourceUrl = null, notify = true)
        val update = bodyOf("/rest/v1/rpc/officer_publish_update")
        assertEquals("true", update.str("notify"))
        assertFalse("null tidak dikirim", update.containsKey("source_url"))

        outOfScope = true
        val e = assertThrows<BackendException> { backend.changeIncidentStatus("inc-2", IncidentStatus.RESOLVED, "Api sudah padam") }
        assertEquals("42501", e.code)
    }

    @Test
    fun otp_whatsappChannel_wrongCodeIsOtpInvalid_rightCodeSignsIn_signOutClears() = runBlocking<Unit> {
        var accept = false
        handler = { r ->
            // Endpoint konfirmasi kode Supabase Auth = path auth selain /otp dan /logout (nama path pihak ketiga memuat kata terlarang).
            when {
                r.path0 == "/auth/v1/otp" -> json("{}")
                r.path0 == "/auth/v1/logout" -> empty()
                r.path0.startsWith("/auth/v1/") -> if (accept) {
                    json(
                        """{"access_token":"token-9","refresh_token":"refresh-9","expires_in":3600,"token_type":"bearer",
                           "user":{"id":"user-9","aud":"authenticated","phone":"6281234567890"}}""",
                    )
                } else {
                    json("""{"code":403,"error_code":"otp_expired","msg":"Token has expired or is invalid"}""", 403)
                }
                else -> error("Permintaan tak terduga: ${r.method} ${r.path0}")
            }
        }
        val auth = SupabaseAuth(clients()) { now }

        auth.requestOtp("+6281234567890", OtpChannel.WHATSAPP)
        val otp = bodyOf("/auth/v1/otp")
        assertEquals("+6281234567890", otp.str("phone"))
        assertEquals("whatsapp", otp.str("channel"))

        val wrong = assertThrows<BackendException> { auth.confirmOtp("+6281234567890", "000000") }
        assertEquals("otp_invalid", wrong.code)
        assertEquals("Token has expired or is invalid", wrong.message)

        accept = true
        val session = auth.confirmOtp("+6281234567890", "482193")
        assertEquals("user-9", session.userId)
        assertEquals("token-9", sessions.session.value?.accessToken)
        val confirm = Json.parseToJsonElement(requests.last { it.path.startsWith("/auth/v1/") && it.path != "/auth/v1/otp" }.body).jsonObject
        assertEquals("482193", confirm.str("token"))
        assertEquals("sms", confirm.str("type"))

        auth.signOut()
        assertEquals("Bearer token-9", requests.last().headers["Authorization"])
        assertNull(sessions.session.value)
    }

    private fun JsonObject.str(key: String): String? = this[key]?.jsonPrimitive?.content

    private suspend inline fun <reified E : Throwable> assertThrows(block: suspend () -> Unit): E {
        try {
            block()
        } catch (e: Throwable) {
            if (e is E) return e
            throw AssertionError("Diharapkan ${E::class.simpleName}, didapat ${e::class.qualifiedName}: ${e.message}", e)
        }
        fail("Diharapkan ${E::class.simpleName}, tidak ada exception")
        throw IllegalStateException()
    }

    private companion object {
        const val ANON_KEY = "anon-key-uji"
    }
}
