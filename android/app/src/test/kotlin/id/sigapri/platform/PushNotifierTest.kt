package id.sigapri.platform

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.sigapri.core.data.fake.FakeBackend
import id.sigapri.core.model.AppNotification
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.NotificationType
import id.sigapri.core.notifications.PushContent
import id.sigapri.core.notifications.PushContentBuilder
import id.sigapri.core.notifications.PushTarget
import id.sigapri.core.platform.NetworkSimulator
import id.sigapri.ui.main.MainActivity
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.time.Instant

/**
 * Id FLOWS `push` (notifications.jsx `PushShade`): notifikasi sistem Android, bukan layar aplikasi. Setiap notifikasi
 * fixture dikirim lewat [PushNotifier] sungguhan lalu dibaca dari NotificationManager (Robolectric): judul, isi,
 * kanal, tujuan ketuk, aksi area — dan isi push tidak pernah memuat ringkasan SIGAP AI (CLAUDE.md » Aturan produk).
 */
@RunWith(AndroidJUnit4::class)
class PushNotifierTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val shadowManager get() = shadowOf(app.getSystemService(NotificationManager::class.java))
    private val fixtures = File(System.getProperty("sigap.repoRoot") ?: error("sigap.repoRoot tidak diset"), "android/app/src/mock/assets/fixtures")
    private val backend = FakeBackend({ File(fixtures, it).readText() }, { ANCHOR }, NetworkSimulator())
    private val notifications: List<AppNotification> = runBlocking { backend.notifications() }

    private fun grant() = shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
    private fun posted(p: PushContent): Notification = requireNotNull(shadowManager.getNotification(p.notificationId.hashCode())) { "tidak terkirim: ${p.title}" }
    private fun Notification.text(key: String): String? = extras.getCharSequence(key)?.toString()

    @Test
    fun tanpaIzinNotifikasiTidakAdaYangDikirim() {
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        PushNotifier(app).post(PushContentBuilder.build(notifications.first()))
        assertTrue(shadowManager.allNotifications.isEmpty())
    }

    @Test
    fun setiapNotifikasiTampilSesuaiIsiPush() {
        grant()
        val notifier = PushNotifier(app)
        assertTrue(notifications.size >= 5)
        notifications.forEach { notifier.post(PushContentBuilder.build(it)) }
        assertEquals(notifications.size, shadowManager.allNotifications.size)
        notifications.forEach { n ->
            val p = PushContentBuilder.build(n)
            val shown = posted(p)
            assertEquals(PushNotifier.CHANNEL, shown.channelId)
            assertEquals(p.title, shown.text(Notification.EXTRA_TITLE))
            assertEquals(p.text, shown.text(Notification.EXTRA_TEXT))
            assertEquals(p.subText, shown.text(Notification.EXTRA_SUB_TEXT))
            val tap = shadowOf(shown.contentIntent).savedIntent
            assertEquals(MainActivity::class.java.name, tap.component?.className)
            assertEquals(notifier.deepLink(p.target), tap.dataString)
            val actions = shown.actions.orEmpty().map { it.title.toString() }
            if (n.type == NotificationType.AREA_NEW_INCIDENT) assertEquals(listOf("Lihat di peta", "Atur area"), actions) else assertTrue(actions.isEmpty())
        }
    }

    @Test
    fun isiSepertiPushShade() {
        val official = PushContentBuilder.build(notifications.first { it.type == NotificationType.OFFICIAL_UPDATE })
        assertEquals("Resmi · BPBD DKI Jakarta", official.title)
        assertEquals("Banjir di Jl. Jatinegara Barat: Pos Manggarai Siaga 2. Warga bantaran Ciliwung diimbau bersiap mengungsi.", official.text)
        val area = PushContentBuilder.build(notifications.first { it.type == NotificationType.AREA_NEW_INCIDENT })
        assertEquals("Area Pantau: Rumah", area.subText)
        assertEquals("Banjir 400 m dari Rumah", area.title)
        assertTrue(area.withAreaActions)
        assertTrue(area.target is PushTarget.Incident)
    }

    @Test
    fun kejadianSelesaiMembukaDaftarNotifikasi() {
        val n = notifications.first { it.incidentId != null }.copy(status = IncidentStatus.RESOLVED)
        assertEquals(PushTarget.Notifications, PushContentBuilder.build(n).target)
        assertEquals("sigapri://notifications", PushNotifier(app).deepLink(PushTarget.Notifications))
    }

    @Test
    fun pengingatPelaporMembukaSheetMasihTerjadi() {
        // Keputusan tambahan #22: pengingat 3 jam ke pelapor → sheet "Masih terjadi?" versi pelapor di Beranda.
        val base = notifications.first { it.incidentId != null && it.status != IncidentStatus.RESOLVED }
        val n = base.copy(type = NotificationType.MY_REPORT_STILL_HAPPENING, title = "Masih terjadi?", body = "Banjir di Jl. Jatinegara Barat yang kamu laporkan. Bagaimana kondisinya sekarang?")
        val p = PushContentBuilder.build(n)
        assertEquals(PushTarget.StillHappening(base.incidentId!!), p.target)
        assertEquals("sigapri://map?stillHappening=${base.incidentId}&stillReporter=true", PushNotifier(app).deepLink(p.target))
        assertEquals(PushTarget.Notifications, PushContentBuilder.build(n.copy(status = IncidentStatus.RESOLVED)).target)
    }

    @Test
    fun isiPushTidakPernahMemuatRingkasanAi() {
        // Builder hanya menerima AppNotification buatan server — tidak ada jalur data kejadian/ringkasan ke isi push.
        val builds = PushContentBuilder::class.java.declaredMethods.filter { it.name == "build" }
        assertTrue(builds.isNotEmpty() && builds.all { it.parameterTypes.toList() == listOf(AppNotification::class.java) })
        val summaries = runBlocking {
            backend.nearbyIncidents(backend.userLocation, 100_000, includeResolved = true).flatMap { inc ->
                listOfNotNull(inc.aiSummary?.summary, backend.incidentDetail(inc.id)?.aiSummary?.summary)
            }
        }.distinct()
        assertTrue("fixture tanpa ringkasan AI", summaries.isNotEmpty())
        val texts = notifications.map { PushContentBuilder.build(it) }.flatMap { listOfNotNull(it.title, it.text, it.subText) }
        texts.forEach { t ->
            assertFalse("label AI di push: $t", t.contains("SIGAP AI") || t.contains("Ringkasan"))
            summaries.forEach { s -> assertFalse("ringkasan AI di push: $t", t.contains(s) || (t.length >= MIN_OVERLAP && s.contains(t))) }
        }
    }

    private companion object {
        val ANCHOR: Instant = Instant.parse("2026-09-26T10:30:00Z")
        const val MIN_OVERLAP = 20
    }
}
