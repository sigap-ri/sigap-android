package id.sigapri.core

import androidx.exifinterface.media.ExifInterface
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.data.local.CachedIncidentEntity
import id.sigapri.core.data.local.OutboxReportEntity
import id.sigapri.core.data.repository.IncidentRepository
import id.sigapri.core.media.PhotoProcessor
import id.sigapri.core.model.Category
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.SigapJson
import id.sigapri.core.platform.NetworkCondition
import id.sigapri.core.testing.OutboxEnv
import id.sigapri.core.work.OutboxScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DataLayerTest {
    private val env = OutboxEnv()

    @After fun tearDown() = env.close()

    @Test
    fun exifDihapusSaatFotoDiproses() {
        val src = env.jpeg("exif.jpg", 3000, 2000)
        ExifInterface(src.path).apply {
            setAttribute(ExifInterface.TAG_GPS_LATITUDE, "6/1,13/1,29/1")
            setAttribute(ExifInterface.TAG_GPS_LATITUDE_REF, "S")
            setAttribute(ExifInterface.TAG_GPS_LONGITUDE, "106/1,52/1,0/1")
            setAttribute(ExifInterface.TAG_MAKE, "SIGAP")
            setAttribute(ExifInterface.TAG_MODEL, "Uji")
            setAttribute(ExifInterface.TAG_DATETIME, "2026:09:26 14:05:00")
            saveAttributes()
        }
        assertTrue("prasyarat: sumber membawa EXIF sensitif", PhotoProcessor.hasSensitiveExif(src))

        val out = File(env.context.cacheDir, "exif-out.jpg")
        val size = PhotoProcessor().process(src, out)
        assertTrue(size > 0)
        assertFalse("EXIF GPS/merek/model/waktu terhapus", PhotoProcessor.hasSensitiveExif(out))
        val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(out.path, opts)
        assertTrue("sisi terpanjang ≤ 2048", maxOf(opts.outWidth, opts.outHeight) <= 2048)
    }

    @Test
    fun fixtureTerbaca_danWaktuDigeserKeSekarang() = runTest {
        val near = env.backend.nearbyIncidents(env.backend.userLocation, 5_000, includeResolved = true)
        assertTrue(near.size >= 6)
        val flood = near.first { it.slug == "flood-jatinegara" }
        assertEquals(IncidentStatus.ACTIVE, flood.status)
        assertEquals(23, flood.reportCount)
        val age = Duration.between(flood.lastReportAt, env.clock.now)
        assertTrue("laporan terakhir ±38 menit sebelum 'sekarang', bukan tanggal fixture: $age", age in Duration.ofMinutes(30)..Duration.ofMinutes(45))
        val detail = env.backend.incidentDetail(flood.id)!!
        assertEquals("BPBD DKI Jakarta", detail.guidance?.agency)
        assertTrue("hanya instansi rilis 1", detail.officialUpdates.all { it.agency == "BPBD DKI Jakarta" || it.agency == "Damkar Jakarta Timur" })
        assertTrue(detail.comments.first().agency != null)
        // Laporan Saya fixture: kategori pelapor ≠ kanonik untuk laporan yang disesuaikan sistem.
        val adjusted = env.backend.myReports().first { it.adjustment != null }
        assertEquals(Category.OTHER, adjusted.reporterCategory)
        assertEquals(Category.FLOOD, adjusted.canonicalCategory)
        // Notifikasi: copy warga memakai "kejadian".
        assertTrue(env.backend.notifications().none { it.title.contains("Incident") })
    }

    @Test
    fun cacheKejadian_tetapTampilSaatOffline_denganWaktuSinkronTerakhir() = runTest {
        val repo = IncidentRepository(env.backend, env.db.incidentCache(), env.db.syncMeta(), env.clock)
        assertTrue(repo.refresh(env.backend.userLocation).isSuccess)
        val synced = repo.observeLastSync().first()
        assertEquals(env.clock.now, synced)
        val cached = repo.observeIncidents().first()
        assertTrue(cached.isNotEmpty())

        env.network.set(NetworkCondition.OFFLINE)
        env.clock.advance(Duration.ofHours(1))
        assertTrue(repo.refresh(env.backend.userLocation).isFailure)
        assertEquals("data cache tetap ada", cached.size, repo.observeIncidents().first().size)
        assertEquals("waktu sinkron terakhir tidak berubah", synced, repo.observeLastSync().first())
    }

    @Test
    fun cacheKejadian_yangTidakDikembalikanServerLagi_dibuang_kecualiDiLuarJangkauan() = runTest {
        val dao = env.db.incidentCache()
        val repo = IncidentRepository(env.backend, dao, env.db.syncMeta(), env.clock)
        val here = env.backend.userLocation
        assertTrue(repo.refresh(here, radiusM = 5_000).isSuccess)
        val template = repo.observeIncidents().first().first()
        // Pin yang sudah digabung server (di dalam radius) dan kejadian dari notifikasi yang jauh (di luar radius).
        val merged = template.copy(id = "sudah-digabung", center = Geo.offset(here, 90.0, 800.0))
        val far = template.copy(id = "dari-notifikasi", center = Geo.offset(here, 90.0, 20_000.0))
        dao.upsertAll(listOf(merged, far).map { CachedIncidentEntity(it.id, SigapJson.encodeToString(Incident.serializer(), it), null, 0) })

        assertTrue(repo.refresh(here, radiusM = 5_000).isSuccess)

        val ids = repo.observeIncidents().first().map { it.id }
        assertFalse("pin ganda dibuang (tinjauan teknis A1)", "sudah-digabung" in ids)
        assertTrue("kejadian di luar jangkauan tetap disimpan", "dari-notifikasi" in ids)
        assertTrue(template.id in ids)
    }

    @Test
    fun detailDariNotifikasi_dimuatWalauDiLuarRadiusCache() = runTest {
        val repo = IncidentRepository(env.backend, env.db.incidentCache(), env.db.syncMeta(), env.clock)
        val merged = env.backend.notifications().first { it.title.startsWith("Kejadian ini telah digabung") }
        assertTrue(repo.refreshDetail(merged.incidentId!!).isSuccess)
        val loaded = repo.observeIncident(merged.incidentId).first()
        assertNotNull(loaded)
        assertEquals("Genangan Jl. Kemanggisan Ilir", loaded!!.detail?.mergedFrom?.title)
    }

    @Test
    fun scheduler_jobUnikDenganConstraintJaringan_danWifiUntukFotoBesar() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        WorkManagerTestInitHelper.initializeTestWorkManager(
            context,
            Configuration.Builder().setExecutor(SynchronousExecutor()).setWorkerFactory(env.factory).build(),
        )
        val wm = WorkManager.getInstance(context)
        val scheduler = OutboxScheduler { wm }
        scheduler.enqueueSend("r-1")
        scheduler.enqueueSend("r-1") // KEEP: tetap satu job
        scheduler.enqueuePhoto("p-besar", wifiOnly = true, bytes = 2_000_000)
        scheduler.enqueuePhoto("p-kecil", wifiOnly = true, bytes = 400_000)

        val text = wm.getWorkInfosForUniqueWork("report-text-r-1").get()
        assertEquals(1, text.size)
        assertEquals(NetworkType.CONNECTED, text.single().constraints.requiredNetworkType)
        assertEquals(NetworkType.UNMETERED, wm.getWorkInfosForUniqueWork("report-photo-p-besar").get().single().constraints.requiredNetworkType)
        assertEquals("foto < 1 MB tetap lewat data seluler", NetworkType.CONNECTED, wm.getWorkInfosForUniqueWork("report-photo-p-kecil").get().single().constraints.requiredNetworkType)
    }

    @Test
    fun rekonsiliasi_menjadwalkanUlangBarisYangBelumTerkirim() = runTest {
        // Simulasi proses mati di antara insert dan enqueue: baris ada, job belum terjadwal.
        env.dao.insertReportWithPhotos(
            OutboxReportEntity(
                id = "orphan", reporterCategory = Category.FLOOD, reporterSubtype = null, text = "x", lat = 0.0, lng = 0.0,
                accuracyM = null, pinShiftM = 0, anonymous = false, wifiOnlyMedia = false, reportedAt = 0,
            ),
            emptyList(),
        )
        env.scheduler.reconcile(env.dao)
        assertTrue("report-text-orphan" in env.enqueued)
    }
}
