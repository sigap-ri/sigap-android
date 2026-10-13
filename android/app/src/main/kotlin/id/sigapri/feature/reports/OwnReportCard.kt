package id.sigapri.feature.reports

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.ModerationState
import id.sigapri.core.model.OwnReport
import id.sigapri.core.model.PhotoUploadState
import id.sigapri.core.model.ReportSyncState
import id.sigapri.designsystem.component.report.CategoryAdjustment
import id.sigapri.designsystem.component.report.MyReportCard
import id.sigapri.designsystem.component.report.ReportModeration
import id.sigapri.designsystem.component.report.ReportOutcome
import id.sigapri.designsystem.component.report.UploadItem
import id.sigapri.designsystem.component.report.UploadState
import id.sigapri.feature.report.coordsText
import id.sigapri.ui.key
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

/** Langkah pelacak status teks: queued 0 → sent 1 → matching 2 → merged | new_incident 3 (ReportStatusTrack). */
val ReportSyncState.step: Int
    get() = when (this) {
        ReportSyncState.QUEUED -> 0
        ReportSyncState.SENT -> 1
        ReportSyncState.MATCHING -> 2
        ReportSyncState.MERGED, ReportSyncState.NEW_INCIDENT -> 3
    }

/** Aksi kartu laporan sendiri. */
class OwnReportActions(
    val onOpenIncident: (String) -> Unit = {},
    val onDisputeCategory: (String) -> Unit = {},
    val onModerationInfo: () -> Unit = {},
    val onAppeal: (String) -> Unit = {},
)

/**
 * [MyReportCard] untuk satu laporan outbox. Kategori yang tampil = pilihan PELAPOR; penyesuaian sistem tampil sebagai
 * catatan. Foto: satu baris per file (status terpisah dari teks); laporan selesai dengan semua foto terunggah diringkas
 * "N foto" (data-2.js r2).
 */
@Composable
fun OwnReportCard(
    report: OwnReport,
    now: Instant,
    actions: OwnReportActions,
    modifier: Modifier = Modifier,
    highlight: Boolean = report.syncState == ReportSyncState.QUEUED,
) {
    val reportedAt = SigapFormat.dayClock(report.reportedAt, now)
    val sentAt = report.receivedAt?.let {
        if (sameDay(it, report.reportedAt)) SigapFormat.clock(it) else SigapFormat.dayClock(it, now)
    }
    val photos = report.photos
    val collapse = report.syncState.isFinal && photos.size > 1 && photos.all { it.state == PhotoUploadState.DONE }
    val media = if (collapse) {
        listOf(UploadItem(stringResource(R.string.reports_photos_done, photos.size), state = UploadState.Done))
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
                p.state == PhotoUploadState.UPLOADING -> stringResource(R.string.reports_size_progress, kb(p.bytesUploaded ?: 0), total)
                else -> stringResource(R.string.reports_size_kb, total)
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
    val incidentId = report.incidentId
    MyReportCard(
        category = report.reporterCategory.key,
        place = report.placeStreet ?: coordsText(report.location),
        reportedAt = reportedAt,
        modifier = modifier,
        text = report.text.ifBlank { null },
        sentAt = sentAt,
        step = report.syncState.step,
        outcome = if (report.syncState == ReportSyncState.NEW_INCIDENT) ReportOutcome.New else ReportOutcome.Merged,
        incidentTitle = report.incidentTitle,
        outcomeDetail = report.outcomeDetail,
        media = media,
        adjustment = report.adjustment?.let { CategoryAdjustment(it.title, it.body, it.at?.let(SigapFormat::clock)) },
        onDisputeCategory = incidentId?.let { id -> { actions.onDisputeCategory(id) } },
        moderation = moderation,
        onModerationInfo = actions.onModerationInfo,
        onAppeal = { actions.onAppeal(report.id) },
        highlight = highlight,
        onOpenIncident = incidentId?.let { id -> { actions.onOpenIncident(id) } },
    )
}

private fun kb(bytes: Long): Int = (bytes / 1024.0).roundToInt()

private fun sameDay(a: Instant, b: Instant, zone: ZoneId = SigapFormat.WIB): Boolean = a.atZone(zone).toLocalDate() == b.atZone(zone).toLocalDate()
