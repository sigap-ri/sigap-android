package id.sigapri.core.data.repository

import id.sigapri.core.data.local.OutboxDao
import id.sigapri.core.data.local.OutboxPhotoEntity
import id.sigapri.core.data.local.OutboxReportEntity
import id.sigapri.core.data.local.OutboxReportWithPhotos
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.ReportBackend
import id.sigapri.core.model.Category
import id.sigapri.core.model.CategoryAdjustment
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.OtherSubtype
import id.sigapri.core.model.OwnPhoto
import id.sigapri.core.model.OwnReport
import id.sigapri.core.model.PhotoUploadState
import id.sigapri.core.model.ReportModeration
import id.sigapri.core.model.SigapJson
import id.sigapri.core.platform.IdGenerator
import id.sigapri.core.platform.SigapClock
import id.sigapri.core.work.OutboxScheduler
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.File
import java.time.Instant

/** Isi form Lapor saat tombol "Kirim Laporan" ditekan. [photoPaths] = foto yang SUDAH diproses (tanpa EXIF). */
data class ReportDraft(
    val category: Category,
    val subtype: OtherSubtype?,
    val text: String,
    val location: GeoPoint,
    val accuracyM: Int?,
    val pinShiftM: Int,
    val anonymous: Boolean,
    val wifiOnlyMedia: Boolean,
    val photoPaths: List<String> = emptyList(),
    val placeStreet: String? = null,
    val placeArea: String? = null,
)

/** Batas dari keputusan produk (CLAUDE.md » Angka ambang). */
object ReportLimits {
    const val MAX_PHOTOS = 3
    const val MAX_PIN_SHIFT_M = 150
    const val MAX_ACCURACY_M = 100
}

class ReportRepository(
    private val dao: OutboxDao,
    private val scheduler: OutboxScheduler,
    private val clock: SigapClock,
    private val ids: IdGenerator,
    private val reportBackend: ReportBackend,
) {

    /**
     * "Kirim Laporan" — tidak pernah gagal karena jaringan. Laporan + foto ditulis ke outbox dalam satu transaksi
     * SEBELUM apa pun ditampilkan, lalu job kirim dijadwalkan.
     * Mengembalikan id laporan (UUID klien).
     */
    suspend fun submit(draft: ReportDraft): String {
        require(draft.category != Category.OTHER || draft.subtype != null) { "Kategori Lainnya wajib memilih subtipe" }
        require(draft.photoPaths.size <= ReportLimits.MAX_PHOTOS) { "Maksimal ${ReportLimits.MAX_PHOTOS} foto per laporan" }
        require(draft.pinShiftM in 0..ReportLimits.MAX_PIN_SHIFT_M) { "Pin hanya bisa digeser ${ReportLimits.MAX_PIN_SHIFT_M} m" }
        val id = ids.newId()
        val report = OutboxReportEntity(
            id = id,
            reporterCategory = draft.category,
            reporterSubtype = draft.subtype,
            text = draft.text.trim(),
            lat = draft.location.lat,
            lng = draft.location.lng,
            accuracyM = draft.accuracyM,
            pinShiftM = draft.pinShiftM,
            anonymous = draft.anonymous,
            wifiOnlyMedia = draft.wifiOnlyMedia,
            reportedAt = clock.now().toEpochMilli(),
            placeStreet = draft.placeStreet,
            placeArea = draft.placeArea,
        )
        val photos = draft.photoPaths.mapIndexed { i, path ->
            OutboxPhotoEntity(id = ids.newId(), reportId = id, position = i, localPath = path, bytesTotal = File(path).length())
        }
        dao.insertReportWithPhotos(report, photos)
        scheduler.enqueueSend(id)
        return id
    }

    fun observeOwnReports(): Flow<List<OwnReport>> = dao.observeAll().map { rows -> rows.map { it.toOwnReport() } }

    /** Satu laporan sendiri, diperbarui saat worker mengirim teks/foto (layar "Laporan tersimpan"). */
    fun observeOwnReport(id: String): Flow<OwnReport?> = dao.observe(id).map { it?.toOwnReport() }

    /**
     * Ambil status terbaru laporan yang sudah terkirim sekali saat "Laporan Saya" dibuka (bukan polling): hasil
     * moderasi & penyesuaian kategori bisa datang setelah laporan selesai dicocokkan.
     */
    suspend fun refreshStatuses(): Result<Unit> = runCatching {
        val sent = dao.observeAll().first().map { it.report }.filter { it.receivedAt != null }
        if (sent.isEmpty()) return@runCatching
        reportBackend.reportStatus(sent.map { it.id }).forEach { s ->
            dao.updateStatus(
                id = s.id,
                state = s.processingState.toSyncState(),
                incidentId = s.incidentId,
                incidentTitle = s.incidentTitle,
                canonicalCategory = s.canonicalCategory,
                outcomeDetail = s.outcomeDetail,
                moderationJson = s.moderation?.let { SigapJson.encodeToString(ReportModeration.serializer(), it) },
                adjustmentJson = s.adjustment?.let { SigapJson.encodeToString(CategoryAdjustment.serializer(), it) },
            )
            if (s.placeStreet != null || s.placeArea != null) dao.fillPlace(s.id, s.placeStreet, s.placeArea)
        }
    }

    /**
     * Banding laporan yang dihapus moderator — sekali saja (my-reports.jsx). Butuh jaringan; setelah diterima server,
     * catatan moderasi lokal ditandai `appealed` sehingga tombol "Ajukan banding" hilang.
     */
    suspend fun appeal(reportId: String, body: String): Result<Unit> = runCatching {
        reportBackend.submitAppeal(reportId, body.trim())
        val row = dao.get(reportId)?.report ?: return@runCatching
        val current = row.moderationJson?.let { SigapJson.decodeFromString(ReportModeration.serializer(), it) } ?: return@runCatching
        dao.setModeration(reportId, SigapJson.encodeToString(ReportModeration.serializer(), current.copy(appealed = true)))
    }

    /**
     * Hapus satu foto laporan sendiri, di mana pun posisinya: masih antre (cukup lokal), sedang/sudah terunggah (server
     * dulu, baru lokal, supaya foto tidak hilang dari daftar padahal masih tampil ke warga lain).
     */
    suspend fun deletePhoto(photoId: String): Result<Unit> = runCatching {
        val photo = dao.photo(photoId) ?: return@runCatching
        scheduler.cancelPhoto(photoId)
        if (photo.state != PhotoUploadState.WAITING) {
            try {
                reportBackend.deletePhoto(photo.reportId, photoId)
            } catch (e: BackendException) {
                // Unggahannya memang belum sampai, atau sudah dihapus dari perangkat lain.
                if (!e.code.equals("NOT_FOUND", ignoreCase = true)) throw e
            }
        }
        dao.deletePhoto(photoId)
        File(photo.localPath).delete()
    }

    /** Menu debug (mock) & uji: mengganti catatan moderasi laporan lokal. */
    suspend fun setModeration(reportId: String, moderation: ReportModeration?) =
        dao.setModeration(reportId, moderation?.let { SigapJson.encodeToString(ReportModeration.serializer(), it) })

    /** Menu debug (mock): kosongkan "Laporan Saya". */
    suspend fun clearAll() = dao.deleteAll()

    /** Jumlah laporan yang belum diterima server (banner offline Beranda: "1 laporan menunggu dikirim"). */
    fun observePendingCount(): Flow<Int> = dao.observePendingCount()

    /** Mengisi outbox dari laporan milik sendiri di server bila outbox kosong (perangkat baru / data mock). */
    suspend fun importServerReports() {
        if (dao.count() > 0) return
        reportBackend.myReports().forEach { r ->
            val entity = OutboxReportEntity(
                id = r.id,
                reporterCategory = r.reporterCategory,
                reporterSubtype = r.reporterSubtype,
                text = r.text,
                lat = r.location.lat,
                lng = r.location.lng,
                accuracyM = null,
                pinShiftM = 0,
                anonymous = false,
                wifiOnlyMedia = true,
                reportedAt = r.reportedAt.toEpochMilli(),
                receivedAt = r.receivedAt?.toEpochMilli(),
                syncState = r.syncState,
                incidentId = r.incidentId,
                incidentTitle = r.incidentTitle,
                canonicalCategory = r.canonicalCategory,
                outcomeDetail = r.outcomeDetail,
                placeStreet = r.placeStreet,
                placeArea = r.placeArea,
                moderationJson = r.moderation?.let { SigapJson.encodeToString(ReportModeration.serializer(), it) },
                adjustmentJson = r.adjustment?.let { SigapJson.encodeToString(CategoryAdjustment.serializer(), it) },
            )
            val photos = r.photos.map {
                OutboxPhotoEntity(
                    id = it.id, reportId = r.id, position = it.position, localPath = "", bytesTotal = it.bytesTotal,
                    bytesUploaded = it.bytesUploaded ?: 0, state = it.state, progress = it.progress,
                )
            }
            dao.insertReportWithPhotos(entity, photos)
        }
    }
}

internal fun OutboxReportWithPhotos.toOwnReport(): OwnReport = OwnReport(
    id = report.id,
    reporterCategory = report.reporterCategory,
    reporterSubtype = report.reporterSubtype,
    canonicalCategory = report.canonicalCategory,
    text = report.text,
    placeStreet = report.placeStreet,
    placeArea = report.placeArea,
    location = GeoPoint(report.lat, report.lng),
    reportedAt = Instant.ofEpochMilli(report.reportedAt),
    receivedAt = report.receivedAt?.let(Instant::ofEpochMilli),
    syncState = report.syncState,
    incidentId = report.incidentId,
    incidentTitle = report.incidentTitle,
    outcomeDetail = report.outcomeDetail,
    photos = photos.sortedBy { it.position }.map {
        OwnPhoto(
            id = it.id, position = it.position, name = "Foto ${it.position + 1}", state = it.state, progress = it.progress,
            bytesTotal = it.bytesTotal, bytesUploaded = it.bytesUploaded,
        )
    },
    moderation = report.moderationJson?.let { SigapJson.decodeFromString(ReportModeration.serializer(), it) },
    adjustment = report.adjustmentJson?.let { SigapJson.decodeFromString(CategoryAdjustment.serializer(), it) },
)
