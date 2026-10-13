package id.sigapri.core

import androidx.test.ext.junit.runners.AndroidJUnit4
import id.sigapri.core.data.fake.FakeAuth
import id.sigapri.core.data.fake.FakeBackend
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.OtpChannel
import id.sigapri.core.data.remote.WatchAreaRules
import id.sigapri.core.model.ActorType
import id.sigapri.core.model.AgencyApplication
import id.sigapri.core.model.Category
import id.sigapri.core.model.ChangeKind
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.WatchArea
import id.sigapri.core.model.WatchAreaKind
import id.sigapri.core.platform.NetworkCondition
import id.sigapri.core.testing.MemorySessionStore
import id.sigapri.core.testing.FakeClock
import id.sigapri.core.testing.RepoFixtureSource
import id.sigapri.core.testing.SequentialIds
import id.sigapri.core.platform.NetworkSimulator
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

/**
 * Aturan Tahap 6 di server palsu: masuk OTP (000000 = kode salah), batas Area Pantau (maks 5, 500 m–3 km), email
 * instansi `.go.id`, dan mode petugas (kewenangan kategori + wilayah, alasan wajib, setiap aksi masuk Riwayat perubahan).
 */
@RunWith(AndroidJUnit4::class)
class AccountAndOfficerTest {
    private val clock = FakeClock()
    private val network = NetworkSimulator()
    private val backend = FakeBackend(RepoFixtureSource(), clock, network)
    private fun id(slug: String) = backend.incidentIdBySlug(slug) ?: error(slug)

    private suspend fun expectCode(code: String, block: suspend () -> Unit) {
        try {
            block()
            fail("harus ditolak: $code")
        } catch (e: BackendException) {
            assertEquals(code, e.code)
        }
    }

    // ---------------- Masuk OTP ----------------

    @Test
    fun otp000000DitolakKodeLainMasuk() = runTest {
        val store = MemorySessionStore()
        val auth = FakeAuth(network, store, SequentialIds())
        auth.requestOtp("+6281234567890", OtpChannel.WHATSAPP)
        assertEquals(listOf("+6281234567890" to OtpChannel.WHATSAPP), auth.requested)
        expectCode("otp_invalid") { auth.confirmOtp("+6281234567890", FakeAuth.WRONG_CODE) }
        expectCode("otp_invalid") { auth.confirmOtp("+6281234567890", "4821") }
        assertNull(auth.session.value)
        val s = auth.confirmOtp("+6281234567890", "482193")
        assertEquals(s, auth.session.value)
        assertEquals(s, store.load())
        auth.signOut()
        assertNull(auth.session.value)
        assertNull(store.load())
    }

    @Test
    fun otpTanpaJaringanGagalSebagaiJaringan() = runTest {
        val auth = FakeAuth(network, MemorySessionStore(), SequentialIds())
        network.set(NetworkCondition.OFFLINE)
        try {
            auth.requestOtp("+6281234567890")
            fail("harus gagal jaringan")
        } catch (_: IOException) {
        }
    }

    // ---------------- Area Pantau ----------------

    private fun area(n: Int, radius: Int = WatchAreaRules.DEFAULT_RADIUS_M) =
        WatchArea("area-uji-$n", WatchAreaKind.OTHER, "Area $n", center = backend.userLocation, radiusM = radius)

    @Test
    fun areaPantauMaksimal5DanRadius500mSampai3km() = runTest {
        val start = backend.watchAreas().size
        expectCode("radius_invalid") { backend.saveWatchArea(area(0, radius = 400)) }
        expectCode("radius_invalid") { backend.saveWatchArea(area(0, radius = 3_500)) }
        expectCode("name_required") { backend.saveWatchArea(area(0).copy(name = "  ")) }
        (start until WatchAreaRules.MAX_AREAS).forEach { backend.saveWatchArea(area(it)) }
        assertEquals(WatchAreaRules.MAX_AREAS, backend.watchAreas().size)
        expectCode("too_many_areas") { backend.saveWatchArea(area(99)) }
        // Mengubah area yang sudah ada tetap boleh saat penuh.
        val edited = backend.saveWatchArea(area(start, radius = WatchAreaRules.MAX_RADIUS_M))
        assertEquals(WatchAreaRules.MAX_RADIUS_M, edited.radiusM)
        backend.deleteWatchArea(edited.id)
        assertEquals(WatchAreaRules.MAX_AREAS - 1, backend.watchAreas().size)
    }

    @Test
    fun pengajuanInstansiWajibEmailGoId() = runTest {
        val app = AgencyApplication("BPBD DKI Jakarta", listOf(Category.FLOOD), "andi@bpbd.jakarta.id", "198703142010011007", "surat-tugas.pdf")
        expectCode("email_invalid") { backend.submitAgencyApplication(app) }
        expectCode("scope_required") { backend.submitAgencyApplication(app.copy(email = "andi.pratama@bpbd.jakarta.go.id", scopes = emptyList())) }
        assertNull(backend.agencyApplication())
        val status = backend.submitAgencyApplication(app.copy(email = "andi.pratama@bpbd.jakarta.go.id"))
        assertEquals("pending", status.status)
        assertEquals(status, backend.agencyApplication())
    }

    // ---------------- Mode petugas ----------------

    @Test
    fun wargaTidakBisaMemakaiAksiPetugas() = runTest {
        backend.officerRole = null
        expectCode("not_officer") { backend.changeIncidentStatus(id("flood-jatinegara"), IncidentStatus.MONITORING, "Air surut di semua titik") }
        expectCode("not_officer") { backend.publishOfficialUpdate(id("flood-jatinegara"), "Posko GOR Jatinegara tetap buka malam ini.", null, notify = false) }
    }

    @Test
    fun kewenanganKategoriDanWilayah() = runTest {
        val fire = backend.incident(id("fire-palmeriam"))!!
        val flood = backend.incident(id("flood-jatinegara"))!!
        // BPBD: banjir/longsor/lainnya — kebakaran di luar kewenangan (officer-scope); wilayah Jakarta Timur & Pusat.
        assertTrue(FakeBackend.OFFICER_BPBD.canChangeStatus(flood))
        assertFalse(FakeBackend.OFFICER_BPBD.canChangeStatus(fire))
        val kemanggisan = backend.incident(id("flood-kemanggisan"))!!
        assertFalse("banjir di Jakarta Barat di luar wilayah", FakeBackend.OFFICER_BPBD.canChangeStatus(kemanggisan))
        // Damkar Jakarta Timur: kebakaran DI Jakarta Timur saja.
        assertTrue(FakeBackend.OFFICER_DAMKAR.canChangeStatus(fire))
        assertFalse(FakeBackend.OFFICER_DAMKAR.canChangeStatus(fire.copy(areaLong = "Grogol, Grogol Petamburan, Jakarta Barat")))
        assertFalse(FakeBackend.OFFICER_DAMKAR.canChangeStatus(flood))
        // Server menolak juga, walau UI disembunyikan.
        backend.officerRole = FakeBackend.OFFICER_BPBD
        expectCode("out_of_scope") { backend.changeIncidentStatus(fire.id, IncidentStatus.MONITORING, "Api sudah padam total") }
        assertEquals(fire.status, backend.incident(fire.id)!!.status)
        val fireReports = backend.incidentDetail(fire.id)!!.reports.take(1).map { it.id }
        expectCode("out_of_scope") { backend.splitReports(fire.id, fireReports, "Lokasi berbeda jauh") }
        // Update resmi tetap boleh di luar kewenangan (detail-screen.jsx: "Kamu masih bisa menulis update resmi").
        backend.publishOfficialUpdate(fire.id, "BPBD menyiapkan tenda darurat untuk warga terdampak.", null, notify = false)
        assertEquals("BPBD DKI Jakarta", backend.incidentDetail(fire.id)!!.officialUpdates.first().agency)
    }

    @Test
    fun ubahStatusWajibAlasanDanMasukRiwayatPerubahan() = runTest {
        backend.officerRole = FakeBackend.OFFICER_BPBD
        val flood = id("flood-jatinegara")
        expectCode("reason_required") { backend.changeIncidentStatus(flood, IncidentStatus.MONITORING, " ok ") }
        backend.changeIncidentStatus(flood, IncidentStatus.MONITORING, "Air surut di semua titik pantau")
        assertEquals(IncidentStatus.MONITORING, backend.incident(flood)!!.status)
        val d = backend.incidentDetail(flood)!!
        val entry = d.changes.first()
        assertEquals(ChangeKind.STATUS, entry.kind)
        assertEquals(ActorType.AGENCY, entry.actorType)
        assertTrue(entry.official)
        assertEquals("BPBD DKI Jakarta · Andi P.", entry.actorDisplay)
        assertEquals("Status diubah Berlangsung → Mereda", entry.action)
        assertEquals("Air surut di semua titik pantau", entry.reason)
        assertEquals("Status diubah menjadi Mereda. Alasan: Air surut di semua titik pantau.", d.officialUpdates.first().body)
        expectCode("status_invalid") { backend.changeIncidentStatus(flood, IncidentStatus.MONITORING, "Masih sama seperti tadi") }
    }

    @Test
    fun updateResmiMinimal20KarakterDanTercatat() = runTest {
        backend.officerRole = FakeBackend.OFFICER_BPBD
        val flood = id("flood-jatinegara")
        expectCode("update_invalid") { backend.publishOfficialUpdate(flood, "Terlalu pendek", null, notify = true) }
        backend.publishOfficialUpdate(flood, "Posko GOR Jatinegara tetap buka untuk warga.", "https://bpbd.jakarta.go.id", notify = true)
        val d = backend.incidentDetail(flood)!!
        assertEquals("Posko GOR Jatinegara tetap buka untuk warga.", d.officialUpdates.first().body)
        assertEquals("BPBD DKI Jakarta", d.officialUpdates.first().agency)
        assertEquals(ChangeKind.UPDATE, d.changes.first().kind)
        assertEquals("Update resmi diterbitkan dan dikirim ke warga sekitar", d.changes.first().action)
    }

    @Test
    fun pisahkanLaporanMembuatKejadianBaruDanTercatatDiKeduanya() = runTest {
        backend.officerRole = FakeBackend.OFFICER_BPBD
        val flood = id("flood-jatinegara")
        val before = backend.incident(flood)!!
        val moved = backend.incidentDetail(flood)!!.reports.take(2).map { it.id }
        expectCode("reason_required") { backend.splitReports(flood, moved, "") }
        expectCode("reports_required") { backend.splitReports(flood, emptyList(), "Lokasi berbeda jauh") }
        backend.splitReports(flood, moved, "Lokasi berbeda jauh dari titik pusat")
        val after = backend.incidentDetail(flood)!!
        assertTrue(after.reports.none { it.id in moved })
        assertEquals(before.reportCount - 2, backend.incident(flood)!!.reportCount)
        assertEquals(ChangeKind.SPLIT, after.changes.first().kind)
        assertEquals("2 laporan dipisahkan menjadi kejadian baru", after.changes.first().action)
        assertEquals("Lokasi berbeda jauh dari titik pusat", after.changes.first().reason)
        val created = backend.nearbyIncidents(before.center, 5_000, includeResolved = true).single { it.id.startsWith("split-") }
        assertEquals(2, created.reportCount)
        // 2 laporan < 3 akun → kejadian baru belum terkonfirmasi.
        assertEquals(IncidentStatus.SINGLE_REPORT, created.status)
        assertNull("kejadian baru tanpa ringkasan AI lama", created.aiSummary)
        assertEquals(moved.toSet(), backend.incidentDetail(created.id)!!.reports.map { it.id }.toSet())
        assertEquals(ChangeKind.SPLIT, backend.incidentDetail(created.id)!!.changes.single().kind)
    }
}
