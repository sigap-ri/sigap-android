package id.sigapri.report

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.ListenableWorker.Result
import id.sigapri.core.data.fake.FakeBackend
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.data.repository.IncidentRepository
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.location.FixedLocationProvider
import id.sigapri.core.location.UserLocation
import id.sigapri.core.media.PhotoStaging
import id.sigapri.core.model.Category
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.OtherSubtype
import id.sigapri.core.model.ReportSyncState
import id.sigapri.core.platform.NetworkCondition
import id.sigapri.core.settings.ReportDefaults
import id.sigapri.core.testing.OutboxEnv
import id.sigapri.core.testing.SequentialIds
import id.sigapri.feature.report.FormEvent
import id.sigapri.feature.report.FormPhoto
import id.sigapri.feature.report.ReportFormViewModel
import java.io.File
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

/**
 * Uji wajib Tahap 5 (prompts/tahap-5): outbox ditulis sebelum layar apa pun, proses mati setelah tersimpan, offline
 * (pin terkunci), pin ≤ 150 m, subtipe Lainnya wajib, maks 3 foto, dan alur lengkap sampai terkirim dalam tiga kondisi
 * jaringan tanpa duplikat. Sheet "Ada laporan serupa" dihapus (Keputusan tambahan #22): server menggabungkan otomatis.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ReportFormViewModelTest {
    private val envs = mutableListOf<OutboxEnv>()

    /** ViewModel dibuat lewat store agar `viewModelScope` dibatalkan sebelum database uji ditutup. */
    private val store = ViewModelStore()
    private var vmSeq = 0

    @Before fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @After fun tearDown() {
        store.clear()
        Dispatchers.resetMain()
        envs.forEach { it.close() }
    }

    private fun <T : ViewModel> provide(create: () -> T): T {
        val factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <V : ViewModel> create(modelClass: Class<V>): V = create() as V
        }
        @Suppress("UNCHECKED_CAST")
        return ViewModelProvider(store, factory)["vm-${vmSeq++}", ViewModel::class.java] as T
    }

    private inner class Harness(val env: OutboxEnv, val location: FixedLocationProvider, val staging: PhotoStaging) {
        val repository = ReportRepository(env.dao, env.scheduler, env.clock, SequentialIds(), env.backend)
        val incidents = IncidentRepository(env.backend, env.db.incidentCache(), env.db.syncMeta(), env.clock)
        val defaults = object : ReportDefaults {
            override val anonDefault = flowOf(true)
            override val wifiOnlyMedia = flowOf(true)
        }

        fun vm(handle: SavedStateHandle = SavedStateHandle()): ReportFormViewModel = provide {
            ReportFormViewModel(
                savedState = handle,
                reports = repository,
                incidents = incidents,
                location = location,
                places = { env.backend.placeAt(it) },
                staging = staging,
                prefs = defaults,
                connectivity = env.network,
                clock = env.clock,
            )
        }
    }

    private fun harness(at: GeoPoint? = null, config: FakeBackend.Config = FakeBackend.Config(uploadSteps = 2)): Harness {
        val env = OutboxEnv(config).also { envs += it }
        val point = at ?: env.backend.userLocation
        val staging = PhotoStaging(File(env.context.filesDir, "outbox-photos"), SequentialIds("00000000-0000-4000-9000-"), env.clock)
        return Harness(env, FixedLocationProvider(UserLocation(point, "Kampung Melayu", 15)), staging)
    }

    /** Titik pusat "Banjir di Jl. Jatinegara Barat" — ada kandidat serupa (≤ 300 m, ≤ 90 mnt). */
    private suspend fun jatinegara(h: Harness): GeoPoint = h.env.backend.incident(h.env.backend.incidentIdBySlug("flood-jatinegara")!!)!!.center

    private suspend fun until(timeout: Duration = 5.seconds, cond: () -> Boolean) = withTimeout(timeout) { while (!cond()) delay(10.milliseconds) }

    private fun handleCopy(h: SavedStateHandle) = SavedStateHandle(h.keys().associateWith { h[it] })

    @Test
    fun kirim_dekatKejadianSerupa_langsungTersimpanTanpaSheet() = runBlocking {
        val base = harness()
        val h = harness(at = jatinegara(base))
        val handle = SavedStateHandle()
        val vm = h.vm(handle)
        vm.submit()
        val event = withTimeout(5.seconds) { vm.events.first() } as FormEvent.Saved

        assertNotNull(h.env.dao.get(event.reportId))
        assertTrue("job kirim dijadwalkan", "report-text-${event.reportId}" in h.env.enqueued)
        assertEquals(event.reportId, handle.get<String>(ReportFormViewModel.KEY_SUBMITTED))
    }

    @Test
    fun prosesMatiSetelahTersimpan_laporanTidakHilang_tanpaDuplikat() = runBlocking {
        val h = harness()
        val handle = SavedStateHandle()
        val vm = h.vm(handle)
        vm.submit()
        val id = (withTimeout(5.seconds) { vm.events.first() } as FormEvent.Saved).reportId

        // Aplikasi ditutup paksa tanpa keadaan tersimpan: laporan tetap di outbox dan tetap dijadwalkan kirim.
        h.vm(SavedStateHandle())
        assertEquals(1, h.env.dao.count())
        assertEquals(ReportSyncState.QUEUED, h.env.dao.get(id)!!.report.syncState)
        assertTrue("report-text-$id" in h.env.enqueued)

        // Proses dipulihkan sebelum pindah layar: langsung ke "Laporan tersimpan" untuk laporan yang sama, tanpa insert ganda.
        val restored = h.vm(handleCopy(handle))
        assertEquals(FormEvent.Saved(id), withTimeout(5.seconds) { restored.events.first() })
        restored.submit() // tidak mengirim ulang
        assertEquals(1, h.env.dao.count())
    }

    @Test
    fun offline_pinTerkunciKeGps_langsungTersimpan() = runBlocking {
        val h = harness()
        h.env.network.set(NetworkCondition.OFFLINE)
        val vm = h.vm()
        val user = h.location.current.value!!.point
        vm.movePin(Geo.offset(user, 45.0, 100.0)) // diabaikan: offline
        assertEquals(0, vm.snapshot().pinShiftM)
        vm.submit()
        val event = withTimeout(5.seconds) { vm.events.first() } as FormEvent.Saved

        val row = h.env.dao.get(event.reportId)!!.report
        assertEquals(user.lat, row.lat, 1e-9)
        assertEquals(user.lng, row.lng, 1e-9)
        assertEquals(0, row.pinShiftM)
        assertEquals(ReportSyncState.QUEUED, row.syncState)
    }

    @Test
    fun pinDibatasi150mDariLokasiPengguna() = runBlocking {
        val h = harness()
        val vm = h.vm()
        val user = h.location.current.value!!.point
        // Ke tenggara, menjauh dari kejadian banjir fixture (supaya tidak ada kandidat serupa).
        vm.movePin(Geo.offset(user, 160.0, 400.0))
        val s = vm.snapshot()
        assertEquals(150, s.pinShiftM)
        assertEquals(150.0, Geo.distanceM(user, s.reportPoint), 1.0)
        vm.submit()
        val event = withTimeout(5.seconds) { vm.events.first() } as FormEvent.Saved
        assertTrue(h.env.dao.get(event.reportId)!!.report.pinShiftM <= 150)
    }

    @Test
    fun kategoriLainnyaWajibSubtipe() = runBlocking {
        val h = harness()
        val vm = h.vm()
        vm.selectCategory(Category.OTHER)
        assertFalse(vm.snapshot().canSubmit)
        vm.submit()
        delay(100.milliseconds)
        assertEquals("tidak tersimpan tanpa subtipe", 0, h.env.dao.count())

        vm.selectSubtype(OtherSubtype.POHON_TUMBANG)
        assertTrue(vm.snapshot().canSubmit)
        vm.submit()
        val event = withTimeout(5.seconds) { vm.events.first() } as FormEvent.Saved
        val row = h.env.dao.get(event.reportId)!!.report
        assertEquals(Category.OTHER, row.reporterCategory)
        assertEquals(OtherSubtype.POHON_TUMBANG, row.reporterSubtype)
    }

    @Test
    fun maksimalTigaFoto_kelebihanDibuang() = runBlocking {
        val h = harness()
        val vm = h.vm()
        val staged = (1..4).map { i -> h.staging.stage(h.env.jpeg("in-$i.jpg")) }.map { FormPhoto(it.path, it.bytes, it.capturedAt) }
        vm.addPhotos(staged)
        until { !File(staged[3].path).exists() }
        assertEquals(3, vm.snapshot().draft.photos.size)
        assertFalse(vm.snapshot().canAddPhoto)
        vm.submit()
        val event = withTimeout(5.seconds) { vm.events.first() } as FormEvent.Saved
        assertEquals(3, h.env.dao.photosOf(event.reportId).size)
    }

    @Test
    fun tigaKondisiJaringan_alurLengkapSampaiTerkirim_tanpaDuplikat() = runBlocking {
        for (condition in listOf(NetworkCondition.ONLINE, NetworkCondition.OFFLINE, NetworkCondition.FLAKY)) {
            // Putus-sambung: respons hilang SETELAH server menyimpan (kasus duplikat paling rawan).
            val h = harness(config = FakeBackend.Config(uploadSteps = 2, flakyFailBefore = 0.0, flakyFailAfter = 1.0))
            h.env.network.set(condition)
            val vm = h.vm()
            vm.addPhotos(listOf(h.staging.stage(h.env.jpeg("c-$condition.jpg"))).map { FormPhoto(it.path, it.bytes, it.capturedAt) })
            vm.submit()
            val id = (withTimeout(5.seconds) { vm.events.first() } as FormEvent.Saved).reportId
            assertEquals("$condition: tersimpan dulu", ReportSyncState.QUEUED, h.env.dao.get(id)!!.report.syncState)

            val first = h.env.runSend(id)
            if (condition == NetworkCondition.ONLINE) {
                assertEquals(Result.success(), first)
            } else {
                assertEquals("$condition: dicoba ulang nanti", Result.retry(), first)
                h.env.network.set(NetworkCondition.ONLINE)
                assertEquals(Result.success(), h.env.runSend(id))
            }
            repeat(2) { h.env.runSend(id) }
            val photoId = h.env.dao.photosOf(id).single().id
            assertEquals(Result.success(), h.env.runPhoto(photoId))

            assertEquals("$condition: satu laporan di server", setOf(id), h.env.backend.storedReportIds)
            assertNotNull(h.env.dao.get(id)!!.report.receivedAt)
            assertTrue(h.env.backend.uploadedPhotos.containsKey(id to 0))
            assertFalse("$condition: salinan foto lokal dihapus setelah terunggah", File(h.env.dao.photo(photoId)!!.localPath).exists())
        }
    }
}
