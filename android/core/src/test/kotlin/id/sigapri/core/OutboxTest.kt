package id.sigapri.core

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker.Result
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import id.sigapri.core.data.fake.FakeBackend
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.ReportBackend
import id.sigapri.core.data.remote.SubmitReportPayload
import id.sigapri.core.data.remote.SubmitReportResult
import id.sigapri.core.data.repository.ReportDraft
import id.sigapri.core.model.Category
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.OtherSubtype
import id.sigapri.core.model.PhotoUploadState
import id.sigapri.core.model.ReportSyncState
import id.sigapri.core.platform.NetworkCondition
import id.sigapri.core.testing.OutboxEnv
import id.sigapri.core.work.KEY_REPORT_ID
import id.sigapri.core.work.OutboxWorkerDeps
import id.sigapri.core.work.SendReportWorker
import id.sigapri.core.work.SigapWorkerFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode
import java.time.Duration

/**
 * Uji wajib Tahap 3 (prompts/tahap-3) + aturan offline-first CLAUDE.md:
 *  - submit saat offline → tersimpan QUEUED → terkirim otomatis saat online, tanpa duplikat walau worker diulang;
 *  - foto gagal tidak membatalkan pengiriman teks;
 *  - reported_at tidak berubah setelah terkirim; received_at diisi dari respons.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class OutboxTest {
    private val env = OutboxEnv()

    @After fun tearDown() = env.close()

    private fun draft(photos: List<String> = emptyList(), category: Category = Category.FLOOD, at: GeoPoint = env.backend.userLocation) =
        ReportDraft(
            category = category,
            subtype = if (category == Category.OTHER) OtherSubtype.POHON_TUMBANG else null,
            text = "Air setinggi lutut di depan pasar, motor tidak bisa lewat.",
            location = at,
            accuracyM = 15,
            pinShiftM = 40,
            anonymous = false,
            wifiOnlyMedia = false,
            photoPaths = photos,
        )

    @Test
    fun submitOffline_tersimpanQueued_laluTerkirimSaatOnline_tanpaDuplikat() = runTest {
        env.network.set(NetworkCondition.OFFLINE)
        val id = env.repository.submit(draft(photos = listOf(env.jpeg("a.jpg").path, env.jpeg("b.jpg").path)))

        // Tersimpan di outbox sebelum apa pun dikirim.
        val saved = env.dao.get(id)!!
        assertEquals(ReportSyncState.QUEUED, saved.report.syncState)
        assertNull(saved.report.receivedAt)
        assertEquals(listOf(PhotoUploadState.WAITING, PhotoUploadState.WAITING), saved.photos.map { it.state })
        assertTrue("job kirim dijadwalkan", "report-text-$id" in env.enqueued)
        val reportedAt = saved.report.reportedAt

        // Offline: worker meminta coba ulang, tidak ada yang sampai ke server.
        assertEquals(Result.retry(), env.runSend(id))
        assertEquals(ReportSyncState.QUEUED, env.dao.get(id)!!.report.syncState)
        assertTrue(env.backend.storedReportIds.isEmpty())

        // Online: terkirim, received_at dari respons server.
        env.network.set(NetworkCondition.ONLINE)
        env.clock.advance(Duration.ofMinutes(156)) // "Dilaporkan 14.05 · terkirim 16.40"
        assertEquals(Result.success(), env.runSend(id))
        val sent = env.dao.get(id)!!.report
        assertEquals(ReportSyncState.SENT, sent.syncState)
        assertEquals(env.clock.now.toEpochMilli(), sent.receivedAt)
        assertEquals("reported_at tidak berubah", reportedAt, sent.reportedAt)

        // Worker diulang tiga kali: tetap satu laporan di server, received_at tidak berubah.
        repeat(3) { assertEquals(Result.success(), env.runSend(id)) }
        assertEquals(setOf(id), env.backend.storedReportIds)
        assertEquals(1, env.backend.submitCalls[id])
        assertEquals(sent.receivedAt, env.dao.get(id)!!.report.receivedAt)
        assertEquals(1, env.dao.count())
    }

    @Test
    fun putusSetelahServerMenyimpan_kirimUlangTanpaDuplikat_receivedAtAsliDipertahankan() = runTest {
        val flaky = OutboxEnv(FakeBackend.Config(flakyFailBefore = 0.0, flakyFailAfter = 1.0))
        try {
            val id = flaky.repository.submit(draft())
            flaky.network.set(NetworkCondition.FLAKY)
            val firstAttempt = flaky.clock.now
            assertEquals(Result.retry(), flaky.runSend(id)) // server menyimpan, respons hilang
            assertNull(flaky.dao.get(id)!!.report.receivedAt)

            flaky.network.set(NetworkCondition.ONLINE)
            flaky.clock.advance(Duration.ofMinutes(5))
            repeat(3) { assertEquals(Result.success(), flaky.runSend(id)) }

            assertEquals(setOf(id), flaky.backend.storedReportIds)
            assertEquals(2, flaky.backend.submitCalls[id])
            assertEquals("received_at = waktu server menyimpan pertama kali", firstAttempt.toEpochMilli(), flaky.dao.get(id)!!.report.receivedAt)
        } finally {
            flaky.close()
        }
    }

    @Test
    fun fotoGagal_tidakMembatalkanPengirimanTeks() = runTest {
        val id = env.repository.submit(draft(photos = listOf(env.jpeg("c.jpg").path)))
        assertEquals(Result.success(), env.runSend(id))
        val photoId = env.dao.photosOf(id).single().id
        assertTrue("job foto dijadwalkan setelah teks terkirim", "report-photo-$photoId" in env.enqueued)

        env.network.set(NetworkCondition.OFFLINE)
        assertEquals(Result.retry(), env.runPhoto(photoId))
        assertEquals(PhotoUploadState.RETRYING, env.dao.photo(photoId)!!.state)
        val report = env.dao.get(id)!!.report
        assertEquals("teks tetap terkirim", ReportSyncState.SENT, report.syncState)
        assertNotNull(report.receivedAt)

        env.network.set(NetworkCondition.ONLINE)
        assertEquals(Result.success(), env.runPhoto(photoId))
        assertEquals(PhotoUploadState.DONE, env.dao.photo(photoId)!!.state)
        assertTrue(env.backend.uploadedPhotos.containsKey(id to 0))
    }

    @Test
    fun fotoDitolakServer_tetapDicobaUlang_tanpaStateGagalPermanen() = runTest {
        val rejecting = OutboxEnv(FakeBackend.Config(uploadSteps = 2, photoRejection = "upload_403"))
        try {
            val id = rejecting.repository.submit(draft(photos = listOf(rejecting.jpeg("e.jpg").path)))
            assertEquals(Result.success(), rejecting.runSend(id))
            val photoId = rejecting.dao.photosOf(id).single().id

            // Keputusan tambahan #12: tidak ada state gagal permanen untuk foto.
            assertEquals(Result.retry(), rejecting.runPhoto(photoId))
            assertEquals(PhotoUploadState.RETRYING, rejecting.dao.photo(photoId)!!.state)
            assertEquals(ReportSyncState.SENT, rejecting.dao.get(id)!!.report.syncState)
            assertTrue(rejecting.backend.uploadedPhotos.isEmpty())
        } finally {
            rejecting.close()
        }
    }

    @Test
    fun fotoMenungguTeks_tidakDiunggahSebelumTeksDiterima() = runTest {
        env.network.set(NetworkCondition.OFFLINE)
        val id = env.repository.submit(draft(photos = listOf(env.jpeg("d.jpg").path)))
        env.network.set(NetworkCondition.ONLINE)
        val photoId = env.dao.photosOf(id).single().id
        assertEquals(Result.retry(), env.runPhoto(photoId))
        assertTrue(env.backend.uploadedPhotos.isEmpty())
    }

    @Test
    fun statusPencocokan_matchingLaluTergabungKeKejadianTerdekat() = runTest {
        // Dekat "Banjir di Jl. Jatinegara Barat" (< 300 m dari titik pusat, kategori sama, < 90 menit).
        val incident = env.backend.nearbyIncidents(env.backend.userLocation, 5_000).first { it.slug == "flood-jatinegara" }
        val id = env.repository.submit(draft(at = incident.center))
        env.runSend(id)
        env.clock.advance(Duration.ofSeconds(6))
        assertEquals(Result.retry(), env.runStatus(id))
        assertEquals(ReportSyncState.MATCHING, env.dao.get(id)!!.report.syncState)

        env.clock.advance(Duration.ofSeconds(20))
        assertEquals(Result.success(), env.runStatus(id))
        val done = env.dao.get(id)!!.report
        assertEquals(ReportSyncState.MERGED, done.syncState)
        assertEquals(incident.id, done.incidentId)
        assertEquals(Category.FLOOD, done.canonicalCategory)
        assertEquals("Kategori pelapor tidak ditimpa", Category.FLOOD, done.reporterCategory)
    }

    @Test
    fun kategoriLainnya_tidakPernahDigabungOtomatis() = runTest {
        val near = env.backend.nearbyIncidents(env.backend.userLocation, 5_000).first { it.slug == "other-matraman" }
        val id = env.repository.submit(draft(category = Category.OTHER, at = near.center))
        env.runSend(id)
        env.clock.advance(Duration.ofSeconds(30))
        env.runStatus(id)
        val done = env.dao.get(id)!!.report
        assertEquals(ReportSyncState.NEW_INCIDENT, done.syncState)
        assertFalse(done.incidentId == near.id)
        assertEquals(Category.OTHER, done.reporterCategory)
    }

    @Test
    fun validasiForm_subtipeLainnya_batasFoto_batasGeserPin() = runTest {
        val noSubtype = draft(category = Category.OTHER).copy(subtype = null)
        assertTrue(runCatching { env.repository.submit(noSubtype) }.isFailure)
        val fourPhotos = draft(photos = (1..4).map { env.jpeg("p$it.jpg").path })
        assertTrue(runCatching { env.repository.submit(fourPhotos) }.isFailure)
        assertTrue(runCatching { env.repository.submit(draft().copy(pinShiftM = 151)) }.isFailure)
        assertEquals(0, env.dao.count())
    }

    @Test
    fun laporanSayaDariOutbox_menampilkanDuaWaktuDanStatusFotoTerpisah() = runTest {
        val id = env.repository.submit(draft(photos = listOf(env.jpeg("e.jpg").path)))
        env.clock.advance(Duration.ofMinutes(10))
        env.runSend(id)
        val own = env.repository.observeOwnReports().first().single()
        assertEquals(ReportSyncState.SENT, own.syncState)
        assertNotNull(own.receivedAt)
        assertTrue(own.receivedAt!! > own.reportedAt)
        assertEquals(PhotoUploadState.WAITING, own.photos.single().state)
        assertEquals("Foto 1", own.photos.single().name)
    }

    @Test
    fun hapusFoto_antreCukupLokal_terunggahLewatServer_offlineTidakHilang() = runTest {
        val id = env.repository.submit(draft(photos = listOf(env.jpeg("f.jpg").path, env.jpeg("g.jpg").path)))
        env.runSend(id)
        val (queued, uploaded) = env.dao.photosOf(id).map { it.id }
        assertEquals(Result.success(), env.runPhoto(uploaded))

        // Masih antre: terhapus walau offline, dan job unggahnya dibatalkan.
        env.network.set(NetworkCondition.OFFLINE)
        assertTrue(env.repository.deletePhoto(queued).isSuccess)
        assertFalse("report-photo-$queued" in env.enqueued)

        // Sudah di server: offline = gagal dan foto tetap terdaftar.
        assertTrue(env.repository.deletePhoto(uploaded).isFailure)
        assertEquals(listOf(uploaded), env.dao.photosOf(id).map { it.id })

        env.network.set(NetworkCondition.ONLINE)
        assertTrue(env.repository.deletePhoto(uploaded).isSuccess)
        assertTrue(env.dao.photosOf(id).isEmpty())
        assertTrue(env.backend.uploadedPhotos.isEmpty())
    }

    @Test
    fun laporanDitolakServer_alasannyaTampilDiLaporanSaya() = runTest {
        val id = env.repository.submit(draft())
        val rejecting = object : ReportBackend by env.backend {
            override suspend fun submitReport(payload: SubmitReportPayload): SubmitReportResult =
                throw BackendException("OUTSIDE_JAKARTA", "Sigap RI baru tersedia untuk DKI Jakarta")
        }
        val factory = SigapWorkerFactory { OutboxWorkerDeps(env.dao, rejecting, env.scheduler) }
        val worker = TestListenableWorkerBuilder<SendReportWorker>(env.context).setWorkerFactory(factory).setInputData(workDataOf(KEY_REPORT_ID to id)).build()

        assertEquals(Result.failure(), worker.doWork())

        val own = env.repository.observeOwnReports().first().single()
        assertEquals("Sigap RI baru tersedia untuk DKI Jakarta", own.adjustment?.body)
        assertNull(own.receivedAt)
    }
}
