package id.sigapri.feature.reports

import android.content.Context
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.ModerationState
import id.sigapri.core.model.OwnReport
import id.sigapri.core.model.PhotoUploadState
import id.sigapri.core.model.ReportSyncState
import id.sigapri.designsystem.model.CategoryAdjustment
import id.sigapri.designsystem.model.ReportModeration
import id.sigapri.designsystem.model.ReportOutcome
import id.sigapri.designsystem.model.UploadItem
import id.sigapri.designsystem.model.UploadState
import id.sigapri.designsystem.view.MyReportCardData
import id.sigapri.feature.report.coordsText
import id.sigapri.ui.key
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * Data kartu "Laporan Saya" untuk satu laporan outbox (padanan `OwnReportCard` Compose). Kategori yang tampil =
 * pilihan PELAPOR; penyesuaian sistem tampil sebagai catatan. Semua foto terunggah → satu baris ringkas "N foto" (V84).
 */
fun Context.ownReportCard(report: OwnReport, now: Instant, highlight: Boolean = report.syncState == ReportSyncState.QUEUED): MyReportCardData {
    val reportedAt = SigapFormat.dayClock(report.reportedAt, now)
    val sentAt = report.receivedAt?.let { if (sameDay(it, report.reportedAt)) SigapFormat.clock(it) else SigapFormat.dayClock(it, now) }
    val photos = report.photos
    val collapse = photos.isNotEmpty() && photos.all { it.state == PhotoUploadState.DONE }
    val media = if (collapse) {
        listOf(UploadItem(getString(R.string.reports_photos_done, photos.size), state = UploadState.Done))
    } else {
        photos.map { p ->
            val state = when (p.state) {
                PhotoUploadState.WAITING -> UploadState.Waiting
                PhotoUploadState.UPLOADING -> UploadState.Uploading
                PhotoUploadState.RETRYING -> UploadState.Retrying
                PhotoUploadState.DONE -> UploadState.Done
            }
            val total = p.bytesTotal?.let(::kb)
            val size = when {
                total == null -> null
                p.state == PhotoUploadState.UPLOADING -> getString(R.string.reports_size_progress, kb(p.bytesUploaded ?: 0), total)
                else -> getString(R.string.reports_size_kb, total)
            }
            UploadItem(p.name, state = state, progress = p.progress, sizeText = size)
        }
    }
    val moderation = report.moderation?.let { m ->
        when (m.state) {
            ModerationState.HIDDEN_PENDING -> ReportModeration(
                time = m.at?.let { SigapFormat.dayClock(it, now) },
                due = m.dueAt?.let { SigapFormat.dayClock(it, now) },
            )
            ModerationState.REMOVED -> ReportModeration(
                time = m.at?.let { SigapFormat.dayClock(it, now) },
                removed = true,
                reason = m.reason,
                appealed = m.appealed,
            )
            ModerationState.VISIBLE, ModerationState.RESTORED -> null
        }
    }
    return MyReportCardData(
        category = report.reporterCategory.key,
        place = report.placeStreet ?: coordsText(report.location),
        reportedAt = reportedAt,
        text = report.text.ifBlank { null },
        sentAt = sentAt,
        step = report.syncState.step,
        outcome = if (report.syncState == ReportSyncState.NEW_INCIDENT) ReportOutcome.New else ReportOutcome.Merged,
        incidentTitle = report.incidentTitle,
        outcomeDetail = report.outcomeDetail,
        media = media,
        adjustment = report.adjustment?.let { CategoryAdjustment(it.title, it.body, it.at?.let(SigapFormat::clock)) },
        moderation = moderation,
        highlight = highlight,
        canOpenIncident = report.incidentId != null,
        canDispute = report.incidentId != null,
    )
}

private fun kb(bytes: Long): Int = (bytes / 1024.0).roundToInt()

private fun sameDay(a: Instant, b: Instant, zone: ZoneId = SigapFormat.WIB): Boolean = a.atZone(zone).toLocalDate() == b.atZone(zone).toLocalDate()

/** Langkah pelacak status teks: queued 0 → sent 1 → matching 2 → merged | new_incident 3 (ReportStatusTrack). */
val ReportSyncState.step: Int
    get() = when (this) {
        ReportSyncState.QUEUED -> 0
        ReportSyncState.SENT -> 1
        ReportSyncState.MATCHING -> 2
        ReportSyncState.MERGED, ReportSyncState.NEW_INCIDENT -> 3
    }
