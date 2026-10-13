package id.sigapri.designsystem.component.report

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.component.feedback.SystemNote
import id.sigapri.designsystem.component.feedback.SystemNoteKind
import id.sigapri.designsystem.component.incident.CategoryGlyph
import id.sigapri.designsystem.component.incident.MediaKind
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.label
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/** Data satu baris unggah di [MyReportCard] (props UploadProgress). */
@Immutable
data class UploadItem(
    val name: String,
    val kind: MediaKind = MediaKind.Photo,
    val state: UploadState = UploadState.Waiting,
    val progress: Float = 0f,
    val sizeText: String? = null,
)

/** Catatan "Kategori disesuaikan sistem" yang menempel di kartu laporan terkait. */
@Immutable
data class CategoryAdjustment(val title: String, val body: String? = null, val time: String? = null)

/** Keadaan moderasi laporan milik sendiri: disembunyikan sementara, atau dihapus (bisa banding sekali). */
@Immutable
data class ReportModeration(
    val time: String? = null,
    val due: String? = null,
    val removed: Boolean = false,
    val reason: String? = null,
    val appealed: Boolean = false,
)

/**
 * Kartu satu laporan di "Laporan Saya" (components/report/MyReportCard.jsx): pelacak status teks, baris unggah per
 * file (terpisah dari teks), hasil penggabungan, catatan penyesuaian kategori, dan keadaan moderasi.
 * Kategori yang ditampilkan adalah pilihan PELAPOR; penyesuaian sistem tampil sebagai [SystemNote].
 */
@Composable
fun MyReportCard(
    category: CategoryKey,
    place: String,
    reportedAt: String,
    modifier: Modifier = Modifier,
    text: String? = null,
    sentAt: String? = null,
    step: Int = 0,
    outcome: ReportOutcome = ReportOutcome.Merged,
    incidentTitle: String? = null,
    outcomeDetail: String? = null,
    media: List<UploadItem> = emptyList(),
    adjustment: CategoryAdjustment? = null,
    onDisputeCategory: (() -> Unit)? = null,
    moderation: ReportModeration? = null,
    onModerationInfo: (() -> Unit)? = null,
    onAppeal: (() -> Unit)? = null,
    highlight: Boolean = false,
    onOpenIncident: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    val sep = stringResource(R.string.sigap_meta_separator)
    val meta = if (sentAt != null) stringResource(R.string.sigap_reported_sent, reportedAt, sentAt) else stringResource(R.string.sigap_reported_at, reportedAt)
    val line = c.line
    Column(
        modifier
            .fillMaxWidth()
            .background(c.white, SigapShapes.lg)
            .border(1.dp, if (highlight) c.navy200 else c.line, SigapShapes.lg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            CategoryGlyph(category, size = 32.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(category.label + sep + place, style = t.titleS, color = c.ink1)
                Text(meta, style = t.bodyS, color = c.ink3)
            }
        }
        // Klip 2 baris disengaja (sumber: -webkit-line-clamp: 2).
        if (text != null) Text(text, style = t.bodyM, color = c.ink2, maxLines = 2, overflow = TextOverflow.Ellipsis)
        ReportStatusTrack(step = step, outcome = outcome)
        if (moderation != null) {
            if (moderation.removed) {
                val reason = moderation.reason?.let { stringResource(R.string.sigap_mod_reason, it) }.orEmpty()
                SystemNote(
                    kind = SystemNoteKind.Moderation,
                    title = stringResource(if (moderation.appealed) R.string.sigap_mod_removed_appealed else R.string.sigap_mod_removed),
                    body = reason + stringResource(if (moderation.appealed) R.string.sigap_mod_appeal_review else R.string.sigap_mod_appeal_hint),
                    time = moderation.time,
                    actionLabel = if (moderation.appealed) null else stringResource(R.string.sigap_mod_appeal_action),
                    onAction = onAppeal,
                )
            } else {
                SystemNote(
                    kind = SystemNoteKind.Moderation,
                    title = stringResource(R.string.sigap_mod_hidden_title),
                    body = stringResource(R.string.sigap_mod_hidden_body, moderation.due ?: stringResource(R.string.sigap_mod_default_due)),
                    time = moderation.time,
                    actionLabel = stringResource(R.string.sigap_mod_why),
                    onAction = onModerationInfo,
                )
            }
        }
        if (adjustment != null) {
            SystemNote(
                kind = SystemNoteKind.Adjustment,
                title = adjustment.title,
                body = adjustment.body,
                time = adjustment.time,
                actionLabel = stringResource(R.string.sigap_adjust_dispute),
                onAction = onDisputeCategory,
            )
        }
        if (step == 3) {
            Column(
                Modifier.fillMaxWidth().background(c.paper, SigapShapes.md).padding(start = 12.dp, top = 12.dp, end = 4.dp, bottom = 4.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(Modifier.padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(if (outcome == ReportOutcome.New) "add_location" else "call_merge", size = 18.dp, tint = c.navy800)
                    Text(
                        buildAnnotatedString {
                            append(stringResource(if (outcome == ReportOutcome.New) R.string.sigap_outcome_new else R.string.sigap_outcome_merged) + " ")
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("“" + incidentTitle.orEmpty() + "”") }
                        },
                        style = t.bodyM,
                        color = c.ink1,
                    )
                }
                if (outcomeDetail != null) Text(outcomeDetail, Modifier.padding(start = 26.dp), style = t.bodyS, color = c.ink3)
                if (onOpenIncident != null) {
                    Row(
                        Modifier
                            .padding(start = 18.dp)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(SigapShapes.sm)
                            .clickable(role = Role.Button, onClick = onOpenIncident)
                            .padding(horizontal = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(stringResource(R.string.sigap_open_incident), style = t.titleS, color = c.navy800)
                        Icon("chevron_right", size = 20.dp, tint = c.navy800)
                    }
                }
            }
        }
        if (media.isNotEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
                    .padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(stringResource(R.string.sigap_media_section), style = t.labelM.copy(fontWeight = FontWeight.Bold), color = c.ink3)
                media.forEach { UploadProgress(it.name, kind = it.kind, state = it.state, progress = it.progress, sizeText = it.sizeText) }
            }
        }
    }
}

@SigapPreviews
@Composable
private fun MyReportCardPreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        MyReportCard(
            CategoryKey.Flood, "Jl. Kemanggisan Raya", "17.12", step = 0,
            text = "Air setinggi lutut di depan pasar, motor tidak bisa lewat.",
            media = listOf(UploadItem("Foto 1"), UploadItem("Foto 2", state = UploadState.Uploading, progress = 0.64f, sizeText = "410 dari 640 KB")),
            highlight = true,
        )
        MyReportCard(
            CategoryKey.Other, "Jl. Kemanggisan Ilir", "14.05", sentAt = "14.20", step = 3,
            incidentTitle = "Banjir Jalan Kemanggisan Raya", outcomeDetail = "Bersama 14 laporan warga lain",
            adjustment = CategoryAdjustment(
                "Kategori disesuaikan menjadi Banjir",
                "Kamu memilih Lainnya. Lokasi dan isi laporan lebih cocok dengan kejadian banjir di sekitarnya.",
                "17.14",
            ),
            onDisputeCategory = {}, onOpenIncident = {},
        )
    }
}
