package id.sigapri.prod

import com.google.gson.JsonParser
import id.sigapri.core.data.remote.AuthErrors
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.SubmitReportPayload
import id.sigapri.core.model.Category
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.OtherSubtype
import id.sigapri.core.model.ProcessingState
import id.sigapri.core.model.StillHappeningAnswer
import id.sigapri.core.model.WatchArea
import id.sigapri.core.model.WatchAreaKind
import java.io.IOException
import java.time.Instant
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
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test

/** Klien sigap-be (Retrofit + Gson) terhadap server HTTP tiruan; bentuk JSON mengikuti sigap-be/openapi.yaml. */
class SigapBeBackendTest {
    private data class Captured(val call: String, val query: String?, val auth: String?, val body: String)

    private val server = MockWebServer()
    private val requests = java.util.concurrent.CopyOnWriteArrayList<Captured>()
    private var handler: (String) -> MockResponse = { error("handler belum diatur") }
    private val sessions = InMemorySessionStore()
    private val areas = object : AreaStore {
        val saved = mutableMapOf<String, List<WatchArea>>()
        override fun load(userId: String) = saved[userId].orEmpty()
        override fun save(userId: String, areas: List<WatchArea>) { saved[userId] = areas }
    }
    private val nowS = Instant.parse("2026-12-20T03:00:00Z").epochSecond

    @Before fun start() {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val url = request.requestUrl!!
                val call = "${request.method} ${url.encodedPath}"
                requests += Captured(call, url.query, request.getHeader("Authorization"), request.body.readUtf8())
                return runCatching { handler(call) }.getOrElse { MockResponse().setResponseCode(599).setBody(it.message.orEmpty()) }
            }
        }
        server.start()
        signInAs("token-1")
    }

    @After fun stop() { runCatching { server.shutdown() } }

    private fun signInAs(token: String, expiresAt: Long = nowS + 3600) = sessions.save(StoredSession(token, "refresh-1", expiresAt, "user-1", "rina@contoh.id"))
    private fun clients() = createSigapBeClients(server.url("/").toString(), sessions) { nowS }
    private fun backend(handle: (String) -> MockResponse): SigapBeBackend {
        handler = handle
        return SigapBeBackend(clients(), areas, { _, _ -> emptyList() }) { Instant.ofEpochSecond(nowS) }
    }

    private fun ok(data: String, meta: String = """{"page":1,"limit":50,"total":1,"has_next":false}""") = MockResponse().setBody("""{"msg":"OK","data":$data,"meta":$meta}""")
    private fun error(status: Int, code: String, msg: String = "Ditolak") = MockResponse().setResponseCode(status).setBody("""{"msg":"$msg","code":"$code"}""")
    private fun Captured.field(name: String): String? = Regex("name=\"$name\"(?:\r\n[^\r\n]+)*\r\n\r\n([^\r]*)\r\n").find(body)?.groupValues?.get(1)

    @Test
    fun hapusFoto_memanggilEndpointMedia_danPenolakanDiteruskan() = runBlocking {
        backend { ok("null") }.deletePhoto("r1", "m1")
        assertEquals("DELETE /api/reports/r1/media/m1", requests.single().call)
        try {
            backend { error(403, "forbidden") }.deletePhoto("r1", "m2")
            fail("harus ditolak")
        } catch (e: BackendException) {
            assertEquals("forbidden", e.code)
        }
    }

    private val payload = SubmitReportPayload(
        id = "8f14e45f-ceea-4e7a-9d3c-1b2a3c4d5e6f",
        reporterCategory = Category.FLOOD,
        text = "Air setinggi lutut",
        location = GeoPoint(-6.2249, 106.8667),
        gpsAccuracyM = 12,
        reportedAt = Instant.parse("2026-12-20T02:55:00Z"),
        photoCount = 1,
        placeStreet = "Jl. Tebet Raya",
    )

    private fun report(id: String, deskripsi: String, createdAt: String, kejadian: String = "null", kategori: String = "bencana") = """
        {"report_id":"$id","kategori":"$kategori","urgensi":"tinggi","deskripsi":"$deskripsi","alamat":"Jl. Tebet Raya","lat":-6.2249,"lng":106.8667,
        "wilayah":{"wilayah_id":3174,"nama":"Jakarta Selatan"},"thumb_url":null,"media_count":1,"benar_count":2,"tidak_benar_count":0,"my_vote":1,
        "is_diragukan":false,"comment_count":1,"kejadian":$kejadian,"user":{"user_id":null,"nama":"Anonim"},"created_at":"$createdAt",
        "media":[{"media_id":"m1","url":"https://cdn/x.jpg","thumb_url":"https://cdn/x_t.jpg"}]}"""

    private fun kejadian(id: String, status: String, isMarker: Boolean, extra: String = "") = """
        {"kejadian_id":"$id","judul":"Banjir di Tebet","kategori":"bencana","status":"$status","lat":-6.2249,"lng":106.8667,"is_marker":$isMarker,
        "jumlah_laporan":2,"created_at":"2026-12-20T01:00:00.000Z","updated_at":"2026-12-20T02:00:00.000Z","berakhir_at":"2026-12-23T01:00:00.000Z",
        "selesai_at":null,"alamat":null,"wilayah":{"wilayah_id":3174,"nama":"Jakarta Selatan"},"laporan_terakhir_at":"2026-12-20T01:30:00.000Z",
        "comment_count":1,"media_count":1,"konfirmasi_count":3,"my_vote":0$extra}"""

    @Test
    fun submitReport_kirimMultipartSesuaiKontrak() = runBlocking<Unit> {
        val backend = backend { ok("""{"report_id":"${payload.id}","wilayah":{"wilayah_id":3174,"nama":"Jakarta Selatan"},"kejadian":null,"created_at":"2026-12-20T03:00:00.000Z"}""") }

        val result = backend.submitReport(payload)

        assertEquals(Instant.parse("2026-12-20T03:00:00Z"), result.receivedAt)
        val r = requests.single()
        assertEquals("POST /api/reports", r.call)
        assertEquals("Bearer token-1", r.auth)
        assertEquals(payload.id, r.field("report_id"))
        assertEquals("bencana", r.field("kategori"))
        assertEquals("tinggi", r.field("urgensi"))
        assertEquals("Banjir: Air setinggi lutut", r.field("deskripsi"))
        assertEquals("12", r.field("accuracy_m"))
        assertEquals("false", r.field("anonim"))
        // Titik pilihan di peta tanpa GPS tetap memenuhi batas 100 m.
        backend.submitReport(payload.copy(gpsAccuracyM = null, text = ""))
        assertEquals("100", requests.last().field("accuracy_m"))
        assertEquals("Banjir", requests.last().field("deskripsi"))
    }

    @Test
    fun galatSementaraDicobaLagi_penolakanPermanen() = runBlocking<Unit> {
        var response = error(503, "INTERNAL")
        val backend = backend { response.clone() }
        for ((status, code) in listOf(503 to "INTERNAL", 429 to "RATE_LIMITED")) {
            response = error(status, code)
            assertThrows<IOException> { backend.submitReport(payload) }
        }
        response = error(422, "OUTSIDE_JAKARTA", "Sigap RI baru tersedia untuk DKI Jakarta")
        val e = assertThrows<BackendException> { backend.submitReport(payload) }
        assertEquals("OUTSIDE_JAKARTA", e.code)
        assertEquals("Sigap RI baru tersedia untuk DKI Jakarta", e.message)
        response = MockResponse().setBody("<html>portal wifi</html>")
        assertThrows<IOException> { backend.submitReport(payload) }
        server.shutdown()
        assertThrows<IOException> { backend.submitReport(payload) }
    }

    @Test
    fun uploadPhoto_mengirimIdFotoKlien() = runBlocking<Unit> {
        val backend = backend { ok("{}") }
        val progress = mutableListOf<Float>()
        backend.uploadPhoto("r1", "photo-1", 0, ByteArray(20_000) { 65 }) { progress += it }
        assertEquals("POST /api/reports/r1/media", requests.single().call)
        assertEquals("photo-1", requests.single().field("media_id"))
        assertTrue(requests.single().body.contains("A".repeat(20_000)))
        assertEquals(1f, progress.last())
    }

    @Test
    fun token401_diperpanjangSekali_laluDiulang() = runBlocking<Unit> {
        val backend = backend { call ->
            when {
                call == "POST /api/auth/refresh" -> ok("""{"token":"token-2","refresh_token":"refresh-2","expires_in":3600}""")
                requests.last().auth == "Bearer token-2" -> ok("[]")
                else -> error(401, "TOKEN_EXPIRED")
            }
        }
        assertTrue(backend.myReports().isEmpty())
        assertEquals("""{"refresh_token":"refresh-1"}""", requests.single { it.call.endsWith("refresh") }.body)
        assertEquals("token-2", sessions.session.value?.accessToken)
        assertEquals("refresh-2", sessions.session.value?.refreshToken)
        assertEquals("user-1", sessions.session.value?.userId)
    }

    @Test
    fun refreshDitolak_menghapusSesi_tetapiGangguanServerTidak() = runBlocking<Unit> {
        var refreshStatus = 503
        val backend = backend { error(if (it.endsWith("refresh")) refreshStatus else 401, "UNAUTHORIZED") }
        signInAs("token-1", expiresAt = nowS - 10)
        assertThrows<IOException> { backend.myReports() }
        assertNotNull("server sedang gangguan: pengguna tetap masuk", sessions.session.value)
        refreshStatus = 401
        assertThrows<IOException> { backend.myReports() }
        assertNull(sessions.session.value)
    }

    @Test
    fun masukDanDaftar_memetakanGalat() = runBlocking<Unit> {
        sessions.save(null)
        val auth = SigapBeAuth(clients()) { nowS }
        handler = { error(401, "UNAUTHORIZED") }
        assertEquals(AuthErrors.INVALID_CREDENTIALS, assertThrows<BackendException> { auth.signIn("rina@contoh.id", "salah1234") }.code)
        handler = { error(409, "EMAIL_TAKEN") }
        assertEquals(AuthErrors.EMAIL_TAKEN, assertThrows<BackendException> { auth.signUp("Rina", "rina@contoh.id", "rahasia123") }.code)
        handler = { ok("""{"token":"t","refresh_token":"r","expires_in":3600,"user":{"user_id":"u9","nama":"Rina","foto_url":null}}""") }
        assertEquals("u9", auth.signUp("Rina", "rina@contoh.id", "rahasia123").userId)
        val body = JsonParser.parseString(requests.last().body).asJsonObject
        assertEquals("rahasia123", body["confirm_password"].asString)
        assertEquals("tanpa sesi tidak ada Authorization", null, requests.last().auth)
        assertEquals(nowS + 3600, sessions.session.value?.expiresAt)
        // Keluar tetap berhasil walau server mati.
        handler = { error(503, "INTERNAL") }
        auth.signOut()
        assertNull(sessions.session.value)
    }

    @Test
    fun nearbyIncidents_gabungKejadianDanLaporanYangBelumDikelompokkan() = runBlocking<Unit> {
        val backend = backend { call ->
            if (call == "GET /api/map/kejadian") {
                val features = listOf(kejadian("k1", "aktif", true), kejadian("k2", "aktif", false), kejadian("k3", "selesai", true)).joinToString { """{"type":"Feature","properties":$it}""" }
                ok("""{"type":"FeatureCollection","features":[$features]}""")
            } else {
                ok(
                    listOf(
                        report("r1", "Pohon tumbang: menutup jalan", "2026-12-20T02:50:00.000Z"),
                        report("r2", "Banjir", "2026-12-20T02:50:00.000Z", kejadian = """{"kejadian_id":"k1","status":"aktif"}"""),
                        report("r3", "Banjir", "2026-12-01T02:50:00.000Z"),
                    ).toString(),
                )
            }
        }
        val center = GeoPoint(-6.2249, 106.8667)

        val all = backend.nearbyIncidents(center, 2000, includeResolved = true).associateBy { it.id }

        assertEquals(setOf("k1", "k2", "k3", "report:r1"), all.keys)
        assertEquals(IncidentStatus.ACTIVE, all.getValue("k1").status)
        assertEquals(IncidentStatus.SINGLE_REPORT, all.getValue("k2").status)
        assertEquals(IncidentStatus.RESOLVED, all.getValue("k3").status)
        assertEquals(Category.FLOOD, all.getValue("k1").canonicalCategory)
        assertEquals(OtherSubtype.POHON_TUMBANG, all.getValue("report:r1").subtype)
        val bbox = requests.first { it.call == "GET /api/map/kejadian" }.query!!.substringAfter("bbox=").substringBefore("&").split(",").map { it.toDouble() }
        assertTrue("minLng,minLat,maxLng,maxLat", bbox[0] < center.lng && bbox[1] < center.lat && bbox[2] > center.lng && bbox[3] > center.lat)
        assertEquals(setOf("k1", "k2", "report:r1"), backend.nearbyIncidents(center, 2000, includeResolved = false).map { it.id }.toSet())
    }

    @Test
    fun detailKejadian_menggabungKomentarFotoDanRingkasanAi() = runBlocking<Unit> {
        val extra = ""","kronologi":[{"waktu":"08:10","ringkasan":"Air mulai naik","report_ids":["r1","r2"]}],
            "laporan":[{"report_id":"r1","deskripsi":"Banjir: selutut","urgensi":"tinggi","comment_count":1,"user":{"user_id":"u1","nama":"Budi"},
            "media":[{"media_id":"m1","url":"https://cdn/x.jpg","thumb_url":null}],"created_at":"2026-12-20T01:10:00.000Z"}]"""
        val backend = backend { call ->
            when (call) {
                "GET /api/kejadian/k1" -> ok(kejadian("k1", "aktif", true, extra))
                "GET /api/reports/r1/comments" -> ok("""[{"comment_id":"c1","body":"Masih tinggi","parent_id":null,"user":{"user_id":null,"nama":"Anonim"},"created_at":"2026-12-20T02:00:00.000Z"}]""")
                "POST /api/reports/r1/comments" -> ok("""{"comment_id":"c2","comment_count":2}""")
                else -> error(404, "NOT_FOUND")
            }
        }
        val detail = backend.incidentDetail("k1")!!
        assertEquals("08.10 · Air mulai naik", detail.aiSummary?.summary)
        assertEquals(2, detail.aiSummary?.basisReportCount)
        assertEquals("selutut", detail.reports.single().text)
        assertEquals("tanpa thumbnail memakai foto penuh", "https://cdn/x.jpg", detail.media.single().thumbUrl)
        assertEquals("Warga (anonim)", detail.comments.single().displayName)
        assertEquals("c2", backend.postComment("k1", "Sudah surut", anonymous = true, at = null).id)
        assertEquals("""{"body":"Sudah surut","anonim":true}""", requests.last().body)
        assertNull(backend.incidentDetail("hilang"))
        assertNull(backend.incident("report:hilang"))
    }

    @Test
    fun vote_menujuKejadianAtauLaporan() = runBlocking<Unit> {
        val backend = backend { ok("{}") }
        backend.corroborate("report:r1", payload.location)
        backend.answerStillHappening("k1", StillHappeningAnswer.NO)
        assertEquals(listOf("PUT /api/reports/r1/vote" to """{"value":1}""", "PUT /api/kejadian/k1/vote" to """{"value":-1}"""), requests.map { it.call to it.body })
    }

    @Test
    fun reportStatus_membacaHalamanSampaiKetemu() = runBlocking<Unit> {
        fun mine(id: String, kejadian: String) = """{"report_id":"$id","kategori":"bencana","urgensi":"tinggi","deskripsi":"Banjir","alamat":null,"lat":-6.2,"lng":106.8,"created_at":"2026-12-20T01:00:00.000Z","kejadian":$kejadian}"""
        val backend = backend {
            if (requests.last().query!!.contains("page=1")) ok("[${mine("a", "null")}]", """{"has_next":true}""")
            else ok("""[${mine("b", """{"kejadian_id":"k1","judul":"Banjir di Tebet","status":"aktif","jumlah_laporan":3}""")},${mine("c", """{"kejadian_id":"k2","judul":null,"status":"aktif","jumlah_laporan":1}""")}]""", """{"has_next":true}""")
        }
        val status = backend.reportStatus(listOf("a", "b", "c")).associateBy { it.id }
        assertEquals(ProcessingState.MATCHING, status.getValue("a").processingState)
        assertEquals(ProcessingState.MERGED, status.getValue("b").processingState)
        assertEquals("k1", status.getValue("b").incidentId)
        assertEquals(ProcessingState.NEW_INCIDENT, status.getValue("c").processingState)
        assertEquals("berhenti setelah semua ketemu", 2, requests.size)
    }

    @Test
    fun areaPantau_kotaDikirimDulu_ditolakBilaDiLuarJakarta() = runBlocking<Unit> {
        var outside = false
        val backend = backend { call ->
            when {
                call == "GET /api/wilayah/resolve" && outside -> error(422, "OUTSIDE_JAKARTA")
                call == "GET /api/wilayah/resolve" -> ok("""{"wilayah_id":3174,"nama":"Jakarta Selatan"}""")
                else -> ok("{}")
            }
        }
        val area = WatchArea(id = "w1", kind = WatchAreaKind.HOME, name = " Rumah ", center = payload.location, radiusM = 1000, enabled = true)
        assertEquals("Rumah", backend.saveWatchArea(area).name)
        assertEquals("""{"wilayah_ids":[3174]}""", requests.last().body)
        outside = true
        assertThrows<BackendException> { backend.saveWatchArea(area.copy(id = "w2")) }
        assertEquals(listOf("w1"), areas.saved.getValue("user-1").map { it.id })
    }

    private inline fun <reified E : Throwable> assertThrows(block: () -> Unit): E {
        try {
            block()
        } catch (e: Throwable) {
            if (e is E) return e
            throw e
        }
        fail("Seharusnya melempar ${E::class.simpleName}")
        error("tidak tercapai")
    }
}
