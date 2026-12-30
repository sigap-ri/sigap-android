package id.sigapri.core

import androidx.test.ext.junit.runners.AndroidJUnit4
import id.sigapri.core.data.geo.Geo
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.IncidentBackend
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.ContentTarget
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.platform.NetworkCondition
import id.sigapri.core.testing.OutboxEnv
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Aksi warga di Detail (Tahap 4) lewat repository + server palsu: konfirmasi hanya ≤ 500 m, komentar tidak menambah
 * jumlah laporan, komentar ditutup ditolak, keadaan pengguna (`viewer`) ikut tersimpan di cache.
 */
@RunWith(AndroidJUnit4::class)
class EngagementTest {
    private val env = OutboxEnv()
    private val repo = id.sigapri.core.data.repository.IncidentRepository(env.backend, env.db.incidentCache(), env.db.syncMeta(), env.clock)
    private val flood get() = env.backend.incidentIdBySlug("flood-jatinegara")!!

    @After fun tearDown() = env.close()

    @Test
    fun konfirmasiDalam500m_tersimpanDanMenambahHitungan() = runTest {
        repo.refreshDetail(flood)
        val before = repo.observeIncident(flood).first()!!.incident.corroborationCount
        assertTrue(repo.setCorroborated(flood, true, env.backend.userLocation).isSuccess)
        val after = repo.observeIncident(flood).first()!!
        assertEquals(before + 1, after.incident.corroborationCount)
        assertTrue(after.detail!!.viewer.corroborated)
    }

    @Test
    fun konfirmasiLebihDari500m_ditolakServer() = runTest {
        val far = Geo.offset(env.backend.userLocation, 180.0, 2_000.0)
        val r = repo.setCorroborated(flood, true, far)
        assertTrue(r.exceptionOrNull() is BackendException)
    }

    @Test
    fun komentarTidakMenambahJumlahLaporan() = runTest {
        repo.refreshDetail(flood)
        val before = repo.observeIncident(flood).first()!!.incident
        val r = repo.postComment(flood, "Pompa sudah jalan, air turun sedikit.", anonymous = true, at = env.backend.userLocation)
        assertTrue(r.isSuccess)
        val after = repo.observeIncident(flood).first()!!
        assertEquals(before.reportCount, after.incident.reportCount)
        assertEquals(before.commentCount + 1, after.incident.commentCount)
        assertEquals("Warga (anonim)", after.detail!!.comments.last().displayName)
    }

    @Test
    fun komentarDitolakSaatDitutupAtauMelanggarAturan() = runTest {
        try {
            env.backend.postComment(flood, "hubungi 0812 3456 7890", anonymous = false, at = null)
            fail("nomor HP harus ditolak")
        } catch (_: BackendException) { }
        env.backend.setCommentsOpen(flood, false)
        val r = repo.postComment(flood, "Masih banjir di gang kami.", anonymous = true, at = null)
        assertTrue(r.exceptionOrNull() is BackendException)
        repo.refreshDetail(flood)
        assertFalse(repo.observeIncident(flood).first()!!.incident.commentsOpen)
    }

    @Test
    fun laporanPenyalahgunaanDanIkutiTercatat_offlineGagalTanpaMengubahData() = runTest {
        assertTrue(repo.flagContent(flood, ContentTarget.COMMENT, "c2", AbuseReason.SPAM, null).isSuccess)
        assertEquals(1, env.backend.flags.size)
        env.network.set(NetworkCondition.OFFLINE)
        assertTrue(repo.setFollowing(flood, true).isFailure)
        env.network.set(NetworkCondition.ONLINE)
        repo.refreshDetail(flood)
        assertFalse(repo.observeIncident(flood).first()!!.detail!!.viewer.following)
    }

    @Test
    fun kejadianYangHilangDariServer_dibuangDariCache_kecualiYangSelesai() = runTest {
        val center = env.backend.userLocation
        repo.refresh(center, 5_000)
        val before = repo.observeIncidents().first()
        val gone = object : IncidentBackend by env.backend {
            override suspend fun nearbyIncidents(center: GeoPoint, radiusM: Int, includeResolved: Boolean) =
                env.backend.nearbyIncidents(center, radiusM, includeResolved).filter { it.id == flood }
        }
        id.sigapri.core.data.repository.IncidentRepository(gone, env.db.incidentCache(), env.db.syncMeta(), env.clock).refresh(center, 5_000)

        val after = repo.observeIncidents().first()
        assertTrue(before.any { it.status != id.sigapri.core.model.IncidentStatus.RESOLVED && it.id != flood })
        assertEquals(before.filter { it.id == flood || it.status == id.sigapri.core.model.IncidentStatus.RESOLVED }.map { it.id }.toSet(), after.map { it.id }.toSet())
    }
}
