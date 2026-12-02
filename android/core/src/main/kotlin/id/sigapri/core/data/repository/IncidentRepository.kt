package id.sigapri.core.data.repository

import id.sigapri.core.data.geo.Geo
import id.sigapri.core.data.local.CachedIncidentEntity
import id.sigapri.core.data.local.IncidentCacheDao
import id.sigapri.core.data.local.SyncKeys
import id.sigapri.core.data.local.SyncMetaDao
import id.sigapri.core.data.local.SyncMetaEntity
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.IncidentBackend
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.Category
import id.sigapri.core.model.Comment
import id.sigapri.core.model.ContentTarget
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentDetail
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.MergeFeedbackReason
import id.sigapri.core.model.SigapJson
import id.sigapri.core.model.StillHappeningAnswer
import id.sigapri.core.platform.SigapClock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.IOException
import java.time.Instant

/** Kejadian + detailnya dari cache (null bila belum pernah dimuat). */
data class IncidentWithDetail(val incident: Incident, val detail: IncidentDetail?)

/**
 * Kejadian di sekitar pengguna. Sumber tampilan SELALU cache Room — peta & daftar tetap tampil saat offline dengan
 * banner "Offline · data terakhir HH.MM" ([observeLastSync]). [refresh] memperbarui cache bila jaringan ada.
 * Status ditampilkan dari data server, tidak dihitung di klien.
 *
 * Aksi warga di Detail (konfirmasi, ikuti, komentar, laporan penyalahgunaan, koreksi) butuh jaringan; setelah
 * berhasil, detail dimuat ulang agar hitungan & keadaan tombol berasal dari server.
 */
class IncidentRepository(
    private val backend: IncidentBackend,
    private val cache: IncidentCacheDao,
    private val meta: SyncMetaDao,
    private val clock: SigapClock,
) {
    fun observeIncidents(): Flow<List<Incident>> =
        cache.observeAll().map { rows -> rows.map { SigapJson.decodeFromString(Incident.serializer(), it.json) } }

    /** Seperti [observeIncidents] beserta detail tersimpan (keadaan konfirmasi pengguna untuk kartu Feed). */
    fun observeIncidentsWithDetail(): Flow<List<IncidentWithDetail>> = cache.observeAll().map { rows ->
        rows.map {
            IncidentWithDetail(
                SigapJson.decodeFromString(Incident.serializer(), it.json),
                it.detailJson?.let { d -> SigapJson.decodeFromString(IncidentDetail.serializer(), d) },
            )
        }
    }

    fun observeLastSync(): Flow<Instant?> =
        meta.observe(SyncKeys.INCIDENTS_LAST_SYNC).map { it?.toLongOrNull()?.let(Instant::ofEpochMilli) }

    fun observeIncident(id: String): Flow<IncidentWithDetail?> = cache.observe(id).map { row ->
        row?.let {
            IncidentWithDetail(
                SigapJson.decodeFromString(Incident.serializer(), it.json),
                it.detailJson?.let { d -> SigapJson.decodeFromString(IncidentDetail.serializer(), d) },
            )
        }
    }

    /**
     * Memuat kejadian sekitar ke cache, lalu membuang kejadian tersimpan yang tidak dikembalikan server lagi
     * ([staleIds]). Gagal jaringan → [Result.failure] dan cache lama tetap dipakai.
     */
    suspend fun refresh(center: GeoPoint, radiusM: Int = DEFAULT_RADIUS_M, includeResolved: Boolean = true): Result<Int> = try {
        val items = backend.nearbyIncidents(center, radiusM, includeResolved)
        val now = clock.now().toEpochMilli()
        cache.upsertAll(items.map { inc -> row(inc, cache.get(inc.id)?.detailJson, now) })
        val stale = staleIds(center, radiusM, includeResolved, items)
        if (stale.isNotEmpty()) cache.deleteIds(stale)
        meta.put(SyncMetaEntity(SyncKeys.INCIDENTS_LAST_SYNC, now.toString()))
        Result.success(items.size)
    } catch (e: IOException) {
        Result.failure(e)
    }

    /**
     * Kejadian tersimpan di dalam jangkauan permintaan yang tidak ada di jawaban server: sudah digabung ke kejadian lain,
     * disembunyikan moderator, atau dipisahkan petugas. Tanpa ini pin lama tertinggal di peta selamanya (tinjauan teknis
     * A1). Kejadian di luar jangkauan (mis. dibuka dari notifikasi) tetap disimpan. Bila server memotong hasil di
     * [NEARBY_LIMIT], jangkauan = jarak kejadian terjauh yang dikembalikan.
     */
    private suspend fun staleIds(center: GeoPoint, radiusM: Int, includeResolved: Boolean, items: List<Incident>): List<String> {
        val returned = items.mapTo(HashSet()) { it.id }
        val reachM = if (items.size >= NEARBY_LIMIT) items.maxOf { Geo.distanceM(center, it.center) } else radiusM.toDouble()
        return cache.all().mapNotNull { row ->
            if (row.id in returned) return@mapNotNull null
            val inc = SigapJson.decodeFromString(Incident.serializer(), row.json)
            val requested = includeResolved || inc.status != IncidentStatus.RESOLVED
            row.id.takeIf { requested && Geo.distanceM(center, inc.center) <= reachM }
        }
    }

    /**
     * Memuat ringkasan + detail satu kejadian ke cache (ringkasan selalu diperbarui: status, hitungan, komentar
     * ditutup). Ringkasan tersimpan tetap tampil bila gagal (layar Detail — error).
     */
    suspend fun refreshDetail(id: String): Result<IncidentDetail> = try {
        val now = clock.now().toEpochMilli()
        backend.incident(id)?.let { inc -> cache.upsertAll(listOf(row(inc, cache.get(inc.id)?.detailJson, now))) }
        val detail = backend.incidentDetail(id) ?: IncidentDetail()
        cache.putDetail(id, SigapJson.encodeToString(IncidentDetail.serializer(), detail), now)
        Result.success(detail)
    } catch (e: IOException) {
        Result.failure(e)
    }

    private fun row(inc: Incident, detailJson: String?, now: Long) =
        CachedIncidentEntity(inc.id, SigapJson.encodeToString(Incident.serializer(), inc), detailJson, now)

    /** Menu debug (mock): kosongkan cache agar state memuat/error Beranda bisa dilihat. */
    suspend fun clearCache() {
        cache.deleteAll()
        meta.delete(SyncKeys.INCIDENTS_LAST_SYNC)
    }

    // ---------------- Aksi warga ----------------

    private suspend inline fun <T> action(incidentId: String, crossinline call: suspend () -> T): Result<T> = try {
        val value = call()
        refreshDetail(incidentId)
        Result.success(value)
    } catch (e: IOException) {
        Result.failure(e)
    } catch (e: BackendException) {
        Result.failure(e)
    }

    suspend fun setCorroborated(incidentId: String, corroborated: Boolean, at: GeoPoint?): Result<Unit> = action(incidentId) {
        if (corroborated) backend.corroborate(incidentId, at ?: throw BackendException("no_location", "Lokasi belum diketahui"))
        else backend.uncorroborate(incidentId)
    }

    suspend fun setFollowing(incidentId: String, following: Boolean): Result<Unit> =
        action(incidentId) { backend.setFollowing(incidentId, following) }

    suspend fun postComment(incidentId: String, body: String, anonymous: Boolean, at: GeoPoint?): Result<Comment> =
        action(incidentId) { backend.postComment(incidentId, body, anonymous, at) }

    suspend fun setHelpful(incidentId: String, commentId: String, helpful: Boolean): Result<Unit> =
        action(incidentId) { backend.setHelpful(commentId, helpful) }

    suspend fun flagContent(incidentId: String, target: ContentTarget, targetId: String, reason: AbuseReason, note: String?): Result<Unit> =
        action(incidentId) { backend.flagContent(target, targetId, reason, note) }

    suspend fun sendMergeFeedback(incidentId: String, reason: MergeFeedbackReason, note: String?): Result<Unit> =
        action(incidentId) { backend.sendMergeFeedback(incidentId, reason, note) }

    suspend fun disputeCategory(incidentId: String, suggested: Category, note: String?): Result<Unit> =
        action(incidentId) { backend.disputeCategory(incidentId, suggested, note) }

    suspend fun answerStillHappening(incidentId: String, answer: StillHappeningAnswer): Result<Unit> =
        action(incidentId) { backend.answerStillHappening(incidentId, answer) }

    companion object {
        /** Radius muat kejadian sekitar (m); daftar Beranda menyaring ≤ 2 km ("N kejadian dalam 2 km"). */
        const val DEFAULT_RADIUS_M = 10_000

        /** Batas jumlah kejadian per jawaban `GET /v1/incidents` (openapi.yaml V6 di repo SIGAPRI_BE, urut jarak). */
        const val NEARBY_LIMIT = 200
    }
}
