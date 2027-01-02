package id.sigapri.core.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerFactory
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import id.sigapri.core.data.local.OutboxDao
import id.sigapri.core.data.local.OutboxReportEntity
import id.sigapri.core.data.remote.BackendException
import id.sigapri.core.data.remote.ReportBackend
import id.sigapri.core.data.remote.SubmitReportPayload
import id.sigapri.core.media.PhotoProcessor
import id.sigapri.core.model.CategoryAdjustment
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.PhotoUploadState
import id.sigapri.core.model.ReportModeration
import id.sigapri.core.model.SigapJson
import java.io.File
import java.io.IOException
import java.time.Instant
import java.util.concurrent.TimeUnit

/*
 * Sinkronisasi outbox lewat WorkManager (CLAUDE.md » Offline-first):
 *  - report-text-{id}: kirim teks dulu, idempoten dengan id klien; tidak menunggu foto.
 *  - report-photo-{photoId}: satu job per foto (EXIF diperiksa ulang), status per file.
 *  - report-status-{id}: ambil hasil pencocokan (matching → merged | new_incident) dengan backoff.
 * Semua job memakai constraint jaringan + backoff eksponensial. Tidak ada polling di foreground.
 */

/** Dependensi worker (dibuat sekali, disuntik lewat [SigapWorkerFactory]). */
class OutboxWorkerDeps(
    val dao: OutboxDao,
    val backend: ReportBackend,
    val scheduler: OutboxScheduler,
)

class SendReportWorker(context: Context, params: WorkerParameters, private val deps: OutboxWorkerDeps) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getString(KEY_REPORT_ID) ?: return Result.failure()
        val row = deps.dao.get(id) ?: return Result.success()
        val report = row.report
        if (report.receivedAt == null) {
            try {
                val result = deps.backend.submitReport(report.toPayload(photoCount = row.photos.size))
                deps.dao.markSent(id, result.receivedAt.toEpochMilli(), result.processingState.toSyncState())
            } catch (e: IOException) {
                deps.dao.markAttemptFailed(id, e.message)
                return Result.retry()
            } catch (e: BackendException) {
                deps.dao.markAttemptFailed(id, e.code)
                deps.dao.setAdjustment(id, SigapJson.encodeToString(CategoryAdjustment.serializer(), CategoryAdjustment(REJECTED_TITLE, e.message)))
                return Result.failure()
            }
        }
        // Teks sudah terkirim: foto & status berjalan terpisah (foto gagal tidak membatalkan teks).
        deps.dao.photosOf(id).filter { it.state != PhotoUploadState.DONE }.forEach {
            deps.scheduler.enqueuePhoto(it.id, wifiOnly = report.wifiOnlyMedia, bytes = it.bytesTotal ?: 0)
        }
        deps.scheduler.enqueueStatus(id)
        return Result.success()
    }
}

class UploadPhotoWorker(context: Context, params: WorkerParameters, private val deps: OutboxWorkerDeps) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val photoId = inputData.getString(KEY_PHOTO_ID) ?: return Result.failure()
        val photo = deps.dao.photo(photoId) ?: return Result.success()
        if (photo.state == PhotoUploadState.DONE) return Result.success()
        val report = deps.dao.get(photo.reportId)?.report ?: return Result.success()
        // Teks harus sudah diterima server dulu (urutan kirim); bila belum, tunggu job teks.
        if (report.receivedAt == null) return Result.retry()
        val file = File(photo.localPath)
        if (!file.exists()) {
            // File lokal hilang (mis. dibersihkan sistem): baris dihapus agar tidak mengulang selamanya (api-gaps G9).
            deps.dao.deletePhoto(photoId)
            return Result.success()
        }
        if (PhotoProcessor.hasSensitiveExif(file)) {
            val clean = File(file.parentFile, file.nameWithoutExtension + "-clean.jpg")
            PhotoProcessor().process(file, clean)
            clean.copyTo(file, overwrite = true)
            clean.delete()
        }
        val bytes = file.readBytes()
        return try {
            deps.dao.updatePhoto(photoId, PhotoUploadState.UPLOADING, 0f, 0)
            deps.backend.uploadPhoto(report.id, photoId, photo.position, bytes) { p ->
                deps.dao.updatePhoto(photoId, PhotoUploadState.UPLOADING, p, (bytes.size * p).toLong())
            }
            deps.dao.updatePhoto(photoId, PhotoUploadState.DONE, 1f, bytes.size.toLong())
            // Salinan lokal tidak dibutuhkan lagi setelah server menerima foto.
            file.delete()
            Result.success()
        } catch (e: IOException) {
            deps.dao.markPhotoRetrying(photoId)
            Result.retry()
        } catch (e: BackendException) {
            // Foto tidak punya state gagal permanen (CLAUDE.md » Keputusan tambahan #12): selalu dicoba lagi dengan backoff.
            deps.dao.markPhotoRetrying(photoId)
            Result.retry()
        }
    }
}

class ReportStatusWorker(context: Context, params: WorkerParameters, private val deps: OutboxWorkerDeps) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val id = inputData.getString(KEY_REPORT_ID) ?: return Result.failure()
        val report = deps.dao.get(id)?.report ?: return Result.success()
        if (report.syncState.isFinal) return Result.success()
        return try {
            val status = deps.backend.reportStatus(listOf(id)).firstOrNull() ?: return Result.retry()
            val state = status.processingState.toSyncState()
            deps.dao.updateStatus(
                id = id,
                state = state,
                incidentId = status.incidentId,
                incidentTitle = status.incidentTitle,
                canonicalCategory = status.canonicalCategory,
                outcomeDetail = status.outcomeDetail,
                moderationJson = status.moderation?.let { SigapJson.encodeToString(ReportModeration.serializer(), it) },
                adjustmentJson = status.adjustment?.let { SigapJson.encodeToString(CategoryAdjustment.serializer(), it) },
            )
            // "Alamat dilengkapi otomatis saat laporan terkirim" (report-form.jsx, form offline).
            if (status.placeStreet != null || status.placeArea != null) deps.dao.fillPlace(id, status.placeStreet, status.placeArea)
            if (state.isFinal) Result.success() else Result.retry()
        } catch (e: IOException) {
            Result.retry()
        } catch (e: BackendException) {
            Result.retry()
        }
    }
}

internal fun OutboxReportEntity.toPayload(photoCount: Int) = SubmitReportPayload(
    id = id,
    reporterCategory = reporterCategory,
    reporterSubtype = reporterSubtype,
    text = text,
    location = GeoPoint(lat, lng),
    gpsAccuracyM = accuracyM,
    pinShiftM = pinShiftM,
    isAnonymous = anonymous,
    reportedAt = Instant.ofEpochMilli(reportedAt),
    photoCount = photoCount,
    placeStreet = placeStreet,
)

/** Catatan di kartu "Laporan Saya" saat server menolak laporan; isinya alasan dari server. Bukan dari design. */
const val REJECTED_TITLE = "Laporan tidak bisa dikirim"

const val KEY_REPORT_ID = "report_id"
const val KEY_PHOTO_ID = "photo_id"
const val TAG_OUTBOX = "sigap-outbox"

/** Foto di bawah ambang ini tetap dikirim lewat data seluler walau "Wi-Fi saja" aktif (settings.jsx; resolusi #8). */
const val WIFI_ONLY_THRESHOLD_BYTES: Long = 1_000_000

/** Menjadwalkan job outbox sebagai unique work (satu job per laporan/foto). */
open class OutboxScheduler(private val workManager: () -> WorkManager) {

    private val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    open fun enqueueSend(reportId: String) {
        workManager().enqueueUniqueWork(
            "report-text-$reportId",
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<SendReportWorker>()
                .setInputData(workDataOf(KEY_REPORT_ID to reportId))
                .setConstraints(network)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                .addTag(TAG_OUTBOX)
                .build(),
        )
    }

    open fun enqueuePhoto(photoId: String, wifiOnly: Boolean, bytes: Long) {
        val constraints = if (wifiOnly && bytes >= WIFI_ONLY_THRESHOLD_BYTES) {
            Constraints.Builder().setRequiredNetworkType(NetworkType.UNMETERED).build()
        } else {
            network
        }
        workManager().enqueueUniqueWork(
            "report-photo-$photoId",
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<UploadPhotoWorker>()
                .setInputData(workDataOf(KEY_PHOTO_ID to photoId))
                .setConstraints(constraints)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
                .addTag(TAG_OUTBOX)
                .build(),
        )
    }

    open fun cancelPhoto(photoId: String) {
        workManager().cancelUniqueWork("report-photo-$photoId")
    }

    open fun enqueueStatus(reportId: String) {
        workManager().enqueueUniqueWork(
            "report-status-$reportId",
            ExistingWorkPolicy.KEEP,
            OneTimeWorkRequestBuilder<ReportStatusWorker>()
                .setInputData(workDataOf(KEY_REPORT_ID to reportId))
                .setConstraints(network)
                .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 15, TimeUnit.SECONDS)
                .addTag(TAG_OUTBOX)
                .build(),
        )
    }

    /**
     * Rekonsiliasi saat aplikasi mulai / jaringan kembali: jadwalkan ulang semua baris yang belum selesai
     * (menutup celah bila proses mati di antara insert dan enqueue).
     */
    suspend fun reconcile(dao: OutboxDao, replace: Boolean = false) {
        dao.unfinished().forEach { r ->
            if (r.receivedAt == null) {
                if (replace) workManager().cancelUniqueWork("report-text-${r.id}")
                enqueueSend(r.id)
            } else {
                enqueueStatus(r.id)
            }
        }
        dao.unfinishedPhotos().forEach { p ->
            val report = dao.get(p.reportId)?.report ?: return@forEach
            if (report.receivedAt != null) {
                if (replace) workManager().cancelUniqueWork("report-photo-${p.id}")
                enqueuePhoto(p.id, report.wifiOnlyMedia, p.bytesTotal ?: 0)
            }
        }
    }
}

/** Membuat worker outbox dengan dependensinya (dipasang di Configuration aplikasi). */
class SigapWorkerFactory(private val deps: () -> OutboxWorkerDeps) : WorkerFactory() {
    override fun createWorker(appContext: Context, workerClassName: String, workerParameters: WorkerParameters): ListenableWorker? =
        when (workerClassName) {
            SendReportWorker::class.java.name -> SendReportWorker(appContext, workerParameters, deps())
            UploadPhotoWorker::class.java.name -> UploadPhotoWorker(appContext, workerParameters, deps())
            ReportStatusWorker::class.java.name -> ReportStatusWorker(appContext, workerParameters, deps())
            else -> null
        }
}
