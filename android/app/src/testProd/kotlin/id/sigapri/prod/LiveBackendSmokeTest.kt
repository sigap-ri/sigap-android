package id.sigapri.prod

import android.graphics.Bitmap
import android.graphics.Color
import id.sigapri.core.data.remote.OtpChannel
import id.sigapri.core.data.remote.SubmitReportPayload
import id.sigapri.core.model.Category
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.ProcessingState
import id.sigapri.core.model.WatchArea
import id.sigapri.core.model.WatchAreaKind
import id.sigapri.prod.api.IncidentApi
import id.sigapri.prod.api.OfficerApi
import id.sigapri.prod.api.ReportApi
import id.sigapri.prod.api.TusUploader
import id.sigapri.prod.api.UserApi
import id.sigapri.prod.auth.RestAuth
import id.sigapri.prod.auth.SessionManager
import id.sigapri.prod.net.ApiClient
import id.sigapri.prod.net.ApiRequest
import id.sigapri.prod.net.HttpTransport
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.http.HttpMethod
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.Instant
import java.util.UUID
import kotlin.random.Random

/**
 * Uji asap B11: klien REST varian prod — kode yang sama dengan aplikasi — terhadap backend NestJS lokal sungguhan
 * (repo SIGAPRI_BE). Dilewati kecuali diminta:
 *
 *   SIGAPRI_BE : npm run dev:reset > .data/dev-local.log      (kode OTP driver dev dibaca dari log ini)
 *   SIGAPRI_FE : .\scripts\gw.ps1 :app:testProdDebugUnitTest --tests "*LiveBackendSmokeTest*" -Psigap.liveApi=http://localhost:3000
 *
 * Log dicari di folder saudara `../SIGAPRI_BE`; lokasi lain lewat `-Psigap.liveOtpLog=<path>`.
 * Mengubah data contoh lokal (laporan, komentar, update resmi); `npm run dev:reset` mengembalikannya.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiveBackendSmokeTest {
    private val baseUrl = System.getProperty("sigap.liveApi").orEmpty()
    private val otpLog = File(System.getProperty("sigap.liveOtpLog") ?: "${System.getProperty("sigap.repoRoot")}/../SIGAPRI_BE/.data/dev-local.log")

    @Before
    fun onlyWhenRequested() = assumeTrue("Set -Psigap.liveApi=<url backend lokal> untuk uji asap", baseUrl.isNotBlank())

    /** Satu "HP": susunan objek sama dengan ProdModule. */
    private inner class Device {
        val transport = HttpTransport(baseUrl, OkHttp.create())
        val sessions = SessionManager(transport, MemoryTokenStore(null))
        val api = ApiClient(transport, sessions)
        val auth = RestAuth(transport, api, sessions, deviceName = "Uji asap")
        val incidents = IncidentApi(api)
        val reports = ReportApi(api, TusUploader(api))
        val users = UserApi(api)
        val officer = OfficerApi(api)

        suspend fun signIn(phone: String) {
            val logStart = otpLog.length()
            auth.requestOtp(phone, OtpChannel.SMS)
            auth.confirmOtp(phone, awaitOtp(phone, logStart))
        }
    }

    @Test
    fun citizenAndOfficerFlows_againstRealBackend() = runBlocking<Unit> {
        val phone = "+62813" + Random.nextInt(10_000_000, 99_999_999)
        val citizen = Device()
        citizen.signIn(phone)
        assertEquals(phone, citizen.users.profile().phone)

        // Beranda & Detail (data contoh backend lokal, Jakarta).
        val nearby = citizen.incidents.nearbyIncidents(JAKARTA, 10_000)
        val target = nearby.first { it.status != IncidentStatus.RESOLVED && it.canonicalCategory != Category.OTHER }
        assertNotNull(citizen.incidents.incidentDetail(target.id))

        // Kirim laporan dari outbox (idempoten) + foto lewat tus → digabung atau kejadian baru.
        val payload = SubmitReportPayload(
            id = UUID.randomUUID().toString(),
            reporterCategory = target.canonicalCategory,
            text = "Uji asap: masih terjadi di lokasi ini",
            location = target.center,
            gpsAccuracyM = 10,
            reportedAt = Instant.now(),
            photoCount = 1,
        )
        val first = citizen.reports.submitReport(payload)
        assertEquals("kirim ulang = baris yang sama", first.receivedAt, citizen.reports.submitReport(payload).receivedAt)
        val photoId = UUID.randomUUID().toString()
        citizen.reports.uploadPhoto(payload.id, photoId, 0, jpeg()) {}
        val status = citizen.reports.reportStatus(listOf(payload.id)).single()
        assertTrue(status.processingState in setOf(ProcessingState.MERGED, ProcessingState.NEW_INCIDENT))
        val incidentId = requireNotNull(status.incidentId) { "laporan tidak tertaut ke kejadian" }
        assertTrue("foto tampil di Detail", citizen.incidents.incidentDetail(incidentId)!!.media.any { it.id == photoId })
        assertEquals(200, citizen.transport.execute(ApiRequest(HttpMethod.Get, "/v1/photos/$photoId")).status)
        assertTrue(citizen.reports.myReports().any { it.id == payload.id })

        // Aksi warga di kejadian lain.
        val other = nearby.first { it.id != incidentId && it.status != IncidentStatus.RESOLVED && it.commentsOpen }
        citizen.incidents.corroborate(other.id, other.center)
        citizen.incidents.setFollowing(other.id, true)
        val comment = citizen.incidents.postComment(other.id, "Uji asap: jalan masih bisa dilewati motor", anonymous = true, at = other.center)
        assertEquals("Uji asap: jalan masih bisa dilewati motor", comment.text)

        // Profil, Area Pantau, notifikasi, pencarian, token push.
        citizen.users.saveDisplayName("Uji Asap")
        val area = citizen.users.saveWatchArea(WatchArea(UUID.randomUUID().toString(), WatchAreaKind.HOME, "Rumah", null, target.center, radiusM = 1_000))
        assertTrue(citizen.users.watchAreas().any { it.id == area.id })
        citizen.users.setWatchAreaEnabled(area.id, false)
        citizen.users.saveNotificationSettings(citizen.users.notificationSettings().copy(quietEnabled = false))
        citizen.users.markNotificationsRead(citizen.users.notifications().map { it.id })
        citizen.users.searchPlaces("jatinegara", target.center)
        citizen.users.savePushToken("uji-asap-${UUID.randomUUID()}")
        assertNull(citizen.users.agencyApplication())

        // Perpanjang sesi (V3): token baru dipakai, token lama tidak.
        val oldAccess = citizen.sessions.accessToken()!!
        assertTrue(citizen.sessions.refresh(oldAccess))
        assertNotEquals(oldAccess, citizen.sessions.accessToken())
        assertEquals(401, citizen.transport.execute(ApiRequest(HttpMethod.Get, "/v1/me"), bearer = oldAccess).status)
        citizen.users.profile()

        // Mode petugas (akun contoh BPBD DKI Jakarta dari seed backend).
        val officer = Device()
        officer.signIn(OFFICER_PHONE)
        assertNotNull(officer.users.profile().officer)
        officer.officer.publishOfficialUpdate(target.id, "Uji asap: petugas sedang memantau lokasi ini.", sourceUrl = null, notify = false)
        assertTrue(citizen.incidents.incidentDetail(target.id)!!.officialUpdates.any { it.body.startsWith("Uji asap") })
        officer.auth.signOut()

        // Hapus akun (V30): sesi berakhir, data akun tidak bisa diambil lagi.
        citizen.auth.deleteAccount()
        assertNull(citizen.auth.session.value)
        assertThrows<IOException> { citizen.users.profile() }
    }

    /** Kode OTP driver dev: baris "[DEV] kode OTP untuk +62813****1234 (sms): 123456" yang muncul setelah [from]. */
    private suspend fun awaitOtp(phone: String, from: Long): String = withTimeout(10_000) {
        val pattern = Regex("""kode OTP untuk \S+${phone.takeLast(4)} \(sms\): (\d{6})""")
        var code: String? = null
        while (code == null) {
            code = pattern.findAll(logFrom(from)).lastOrNull()?.groupValues?.get(1)
            if (code == null) delay(100)
        }
        code
    }

    private fun logFrom(offset: Long): String {
        val bytes = otpLog.takeIf { it.exists() }?.readBytes() ?: return ""
        return if (bytes.size > offset) bytes.copyOfRange(offset.toInt(), bytes.size).decodeToString() else ""
    }

    private fun jpeg(): ByteArray {
        val bitmap = Bitmap.createBitmap(64, 48, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(40, 90, 160)) }
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
            out.toByteArray()
        }
    }

    private companion object {
        val JAKARTA = GeoPoint(-6.2250, 106.8650)
        const val OFFICER_PHONE = "+6281200000001"
    }
}
