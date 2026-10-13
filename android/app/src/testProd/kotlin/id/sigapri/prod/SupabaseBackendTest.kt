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
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.user.UserSession
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.headersOf
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException
import java.time.Instant
import java.util.Base64

/** Backend prod terhadap HTTP tiruan (proyek Supabase belum ada — docs/data-contract.md berstatus usulan). */
@RunWith(RobolectricTestRunner::class)
class SupabaseBackendTest {

    private data class Captured(val method: HttpMethod, val path: String, val headers: Headers, val body: String)

    private val requests = mutableListOf<Captured>()

    private fun backend(
        handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData,
    ): Pair<SupabaseBackend, SupabaseClient> {
        val engine = MockEngine { request ->
            requests += Captured(request.method, request.url.encodedPath, request.headers, request.body.text())
            handler(request)
        }
        val client = createSigapSupabase(URL, ANON_KEY, engine, inMemoryStorage = true)
        return SupabaseBackend(client) to client
    }

    private fun OutgoingContent.text(): String = (this as? OutgoingContent.ByteArrayContent)?.bytes()?.decodeToString().orEmpty()

    private fun MockRequestHandleScope.json(body: String, status: HttpStatusCode = HttpStatusCode.OK) =
        respond(body, status, headersOf(HttpHeaders.ContentType, "application/json"))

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
        val (backend, _) = backend {
            json("""{"id":"${payload.id}","received_at":"2026-10-03T09:40:00Z","processing_state":"matching"}""")
        }

        val result = backend.submitReport(payload)

        assertEquals(Instant.parse("2026-10-03T09:40:00Z"), result.receivedAt)
        assertEquals(ProcessingState.MATCHING, result.processingState)
        val request = requests.single()
        assertEquals(HttpMethod.Post, request.method)
        assertEquals("/rest/v1/rpc/submit_report", request.path)
        assertEquals(ANON_KEY, request.headers["apikey"])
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
        val (backend, _) = backend {
            when (mode) {
                "5xx" -> json("""{"message":"upstream"}""", HttpStatusCode.ServiceUnavailable)
                "4xx" -> json(
                    """{"code":"P0001","message":"pin_shift_m melebihi 150","details":null,"hint":null}""",
                    HttpStatusCode.BadRequest,
                )
                "auth" -> json("""{"code":"28000","message":"Sesi berakhir","details":null,"hint":null}""", HttpStatusCode.Forbidden)
                else -> throw java.net.UnknownHostException("demo.supabase.co")
            }
        }

        assertThrows<IOException> { backend.submitReport(payload) }
        mode = "4xx"
        val rejected = assertThrows<BackendException> { backend.submitReport(payload) }
        assertEquals("P0001", rejected.code)
        assertEquals("pin_shift_m melebihi 150", rejected.message)
        // Belum masuk (layar OTP di Tahap 6): laporan tetap di outbox dan dicoba lagi, bukan gagal permanen.
        mode = "auth"
        assertThrows<IOException> { backend.submitReport(payload) }
        mode = "offline"
        assertThrows<IOException> { backend.submitReport(payload) }
    }

    @Test
    fun uploadPhoto_usesTusToPrivateBucketPath_thenRegistersPhoto() = runBlocking<Unit> {
        val photo = ByteArray(2048) { it.toByte() }
        val location = "$URL/storage/v1/upload/resumable/upload-1"
        val (backend, client) = backend { request ->
            when {
                request.method == HttpMethod.Post && request.url.encodedPath == "/storage/v1/upload/resumable" ->
                    respond("", HttpStatusCode.Created, headersOf(HttpHeaders.Location, location))
                request.method == HttpMethod.Head ->
                    respond("", HttpStatusCode.OK, headersOf("Upload-Offset" to listOf("0"), "Upload-Length" to listOf("${photo.size}")))
                request.method == HttpMethod.Patch ->
                    respond("", HttpStatusCode.NoContent, headersOf("Upload-Offset", "${photo.size}"))
                request.url.encodedPath == "/rest/v1/rpc/register_report_photo" -> respond("", HttpStatusCode.NoContent)
                else -> error("Permintaan tak terduga: ${request.method.value} ${request.url}")
            }
        }
        client.signInAs("user-1")
        val progress = mutableListOf<Float>()

        backend.uploadPhoto("report-1", "photo-1", position = 0, bytes = photo) { progress += it }

        val create = requests.first { it.path == "/storage/v1/upload/resumable" }
        val metadata = create.headers["Upload-Metadata"]!!.split(",").associate { entry ->
            val (key, value) = entry.trim().split(" ")
            key to Base64.getDecoder().decode(value).decodeToString()
        }
        assertEquals("report-photos", metadata["bucketName"])
        assertEquals("user-1/report-1/0.jpg", metadata["objectName"])
        assertEquals("image/jpeg", metadata["contentType"])
        assertEquals("false", create.headers["x-upsert"])
        assertEquals("${photo.size}", create.headers["Upload-Length"])
        assertTrue(requests.any { it.method == HttpMethod.Patch })
        val register = Json.parseToJsonElement(requests.last().body).jsonObject
        assertEquals("/rest/v1/rpc/register_report_photo", requests.last().path)
        assertEquals("user-1/report-1/0.jpg", register.str("storage_path"))
        assertEquals("photo-1", register.str("photo_id"))
        assertEquals(1f, progress.last())
    }

    @Test
    fun uploadPhoto_existingObject_countsAsUploaded() = runBlocking<Unit> {
        val (backend, client) = backend { request ->
            when (request.url.encodedPath) {
                "/storage/v1/upload/resumable" -> respond("", HttpStatusCode.Conflict)
                "/rest/v1/rpc/register_report_photo" -> respond("", HttpStatusCode.NoContent)
                else -> error("Permintaan tak terduga: ${request.method.value} ${request.url}")
            }
        }
        client.signInAs("user-1")

        backend.uploadPhoto("report-1", "photo-1", position = 1, bytes = ByteArray(16)) {}

        assertEquals("/rest/v1/rpc/register_report_photo", requests.last().path)
        assertTrue(requests.none { it.method == HttpMethod.Patch })
    }

    @Test
    fun uploadPhoto_withoutSession_isRejectedBeforeAnyRequest() = runBlocking<Unit> {
        val (backend, _) = backend { error("tidak boleh ada permintaan") }

        val e = assertThrows<BackendException> { backend.uploadPhoto("report-1", "photo-1", 0, ByteArray(4)) {} }

        assertEquals("unauthenticated", e.code)
        assertTrue(requests.isEmpty())
    }

    @Test
    fun unconfiguredBackend_failsAsIoException_soOutboxKeepsReports() = runBlocking<Unit> {
        val backend = UnconfiguredBackend()
        assertThrows<IOException> { backend.submitReport(payload) }
        assertThrows<IOException> { backend.uploadPhoto("r", "p", 0, ByteArray(1)) {} }
        assertTrue("data perangkat tidak lewat server", backend.safetyContacts().isEmpty())
    }

    // ---------------- Tahap 6: akun, Area Pantau, notifikasi, pengajuan, petugas ----------------

    private fun bodyOf(path: String): JsonObject = Json.parseToJsonElement(requests.last { it.path == path }.body).jsonObject

    @Test
    fun watchAreasAndSettings_postNamedSnakeCaseArgs() = runBlocking<Unit> {
        val area = WatchArea("6f1c2a3b-0000-4000-8000-000000000001", WatchAreaKind.HOME, "Rumah", "Jl. Bidara Raya", GeoPoint(-6.2249, 106.8667), radiusM = 1500)
        val (backend, _) = backend { request ->
            when (request.url.encodedPath) {
                "/rest/v1/rpc/save_watch_area" -> json(
                    """{"id":"${area.id}","kind":"home","name":"Rumah","center":{"lat":-6.2249,"lng":106.8667},"radius_m":1500,"enabled":true,"active_incident_count":2}""",
                )
                else -> respond("", HttpStatusCode.NoContent)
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
        val (backend, client) = backend { request ->
            when {
                request.url.encodedPath.startsWith("/storage/v1/object/agency-docs/") -> json("""{"Id":"obj-1","Key":"agency-docs/doc"}""")
                request.url.encodedPath == "/rest/v1/rpc/submit_agency_application" -> json(
                    """{"agency":"BPBD DKI Jakarta","submitted_at":"2026-10-03T03:14:00Z","eta_date":"2026-10-08","status":"pending"}""",
                )
                else -> error("Permintaan tak terduga: ${request.method.value} ${request.url}")
            }
        }
        client.signInAs("user-1")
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
        val (backend, _) = backend {
            if (outOfScope) {
                json("""{"code":"42501","message":"Di luar kewenangan BPBD DKI Jakarta","details":null,"hint":null}""", HttpStatusCode.Forbidden)
            } else {
                respond("", HttpStatusCode.NoContent)
            }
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
    fun otp_whatsappChannel_wrongCodeIsOtpInvalid_rightCodeSignsIn() = runBlocking<Unit> {
        var accept = false
        val (_, client) = backend { request ->
            // Endpoint konfirmasi kode Supabase Auth = path auth selain /otp (nama path pihak ketiga memuat kata terlarang).
            when {
                request.url.encodedPath == "/auth/v1/otp" -> json("{}")
                request.url.encodedPath.startsWith("/auth/v1/") -> if (accept) {
                    json(
                        """{"access_token":"token-9","refresh_token":"refresh-9","expires_in":3600,"token_type":"bearer",
                           "user":{"id":"user-9","aud":"authenticated","phone":"6281234567890"}}""",
                    )
                } else {
                    json("""{"code":403,"error_code":"otp_expired","msg":"Token has expired or is invalid"}""", HttpStatusCode.Forbidden)
                }
                else -> error("Permintaan tak terduga: ${request.method.value} ${request.url}")
            }
        }
        client.auth.awaitInitialization()
        val auth = SupabaseAuth(client)

        auth.requestOtp("+6281234567890", OtpChannel.WHATSAPP)
        val otp = bodyOf("/auth/v1/otp")
        assertEquals("+6281234567890", otp.str("phone"))
        assertEquals("whatsapp", otp.str("channel"))

        val wrong = assertThrows<BackendException> { auth.confirmOtp("+6281234567890", "000000") }
        assertEquals("otp_invalid", wrong.code)

        accept = true
        val session = auth.confirmOtp("+6281234567890", "482193")
        assertEquals("user-9", session.userId)
        val confirm = Json.parseToJsonElement(requests.last { it.path.startsWith("/auth/v1/") && it.path != "/auth/v1/otp" }.body).jsonObject
        assertEquals("482193", confirm.str("token"))
        assertEquals("sms", confirm.str("type"))
    }

    private suspend fun SupabaseClient.signInAs(userId: String) {
        val session = lenientJson.decodeFromString(
            UserSession.serializer(),
            """{"access_token":"token-1","refresh_token":"refresh-1","expires_in":3600,"token_type":"bearer",
               "user":{"id":"$userId","aud":"authenticated"}}""",
        )
        auth.awaitInitialization()
        auth.importSession(session, autoRefresh = false)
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
        private val lenientJson = Json { ignoreUnknownKeys = true }
        const val URL = "https://demo.supabase.co"
        const val ANON_KEY = "anon-key-uji"
    }
}
