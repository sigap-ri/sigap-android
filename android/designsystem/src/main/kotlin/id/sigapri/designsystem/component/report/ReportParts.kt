package id.sigapri.designsystem.component.report

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.component.dashedBorder
import id.sigapri.designsystem.component.incident.MediaKind
import id.sigapri.designsystem.component.incident.stripes
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapMotion
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import kotlin.math.roundToInt

enum class AccuracySource { Gps, Network }

/** Chip akurasi lokasi (components/report/AccuracyChip.jsx): "Akurasi ±N m"; ≤ 25 m dianggap baik (navy). */
@Composable
fun AccuracyChip(meters: Int?, modifier: Modifier = Modifier, label: String? = null, source: AccuracySource = AccuracySource.Gps) {
    val c = SigapTheme.colors
    val good = meters != null && meters <= 25
    val icon = when {
        source == AccuracySource.Network -> "cell_tower"
        good -> "gps_fixed"
        else -> "gps_not_fixed"
    }
    val fg = if (good) c.navy800 else c.ink2
    Row(
        modifier
            .defaultMinSize(minHeight = 26.dp)
            .background(if (good) c.navy50 else c.white, SigapShapes.full)
            .border(1.dp, if (good) c.navy100 else c.lineStrong, SigapShapes.full)
            .padding(start = 7.dp, end = 10.dp, top = 2.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, size = 16.dp, tint = fg)
        Text(label ?: stringResource(R.string.sigap_accuracy, meters ?: 0), style = SigapTheme.typography.labelM.copy(fontWeight = FontWeight.Bold), color = fg)
    }
}

/**
 * "Darurat jiwa? Hubungi 112" (components/report/EmergencyCallout.jsx) — selalu terlihat di form. [onCall] membuka
 * dialer (ACTION_DIAL), bukan panggilan langsung. Ukuran 13 sp sesuai sumber.
 */
@Composable
fun EmergencyCallout(onCall: () -> Unit, modifier: Modifier = Modifier, number: String = "112") {
    val c = SigapTheme.colors
    val question = stringResource(R.string.sigap_emergency_question)
    val call = stringResource(R.string.sigap_emergency_call, number)
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(SigapShapes.sm)
            .clickable(role = Role.Button, onClick = onCall)
            .padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon("call", size = 16.dp, filled = true, tint = c.navy800)
        Text(
            buildAnnotatedString {
                append("$question ")
                withStyle(SpanStyle(color = c.navy800, fontWeight = FontWeight.ExtraBold, textDecoration = TextDecoration.Underline)) { append(call) }
            },
            style = SigapTheme.typography.bodyM.copy(fontSize = 13.sp, lineHeight = 18.sp),
            color = c.ink2,
        )
    }
}

/**
 * Ubin tambah media (components/report/MediaAddTile.jsx). Default disesuaikan ke foto saja ("Tambah foto" /
 * "Maks 3 foto" dari report-form.jsx) — copy video ditunda ke fase 2 (Keputusan tambahan, resolusi #2).
 */
@Composable
fun MediaAddTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.sigap_media_add_label),
    hint: String? = stringResource(R.string.sigap_media_add_hint),
    size: androidx.compose.ui.unit.Dp = 104.dp,
    enabled: Boolean = true,
) {
    val c = SigapTheme.colors
    val fg = if (enabled) c.navy800 else c.inkDisabled
    Column(
        modifier
            .defaultMinSize(minWidth = size, minHeight = size)
            .clip(SigapShapes.md)
            .background(c.white)
            .dashedBorder(1.5.dp, c.lineStrong, SigapShapes.radiusMd)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
    ) {
        Icon("add_a_photo", size = 26.dp, tint = fg)
        Text(label, style = SigapTheme.typography.labelM.copy(fontWeight = FontWeight.Bold), color = fg, textAlign = TextAlign.Center)
        if (hint != null) Text(hint, style = SigapTheme.typography.bodyS.copy(lineHeight = 15.sp), color = c.ink3, textAlign = TextAlign.Center)
    }
}

/** State unggah per file (UploadProgress.jsx `UPLOAD_STATES`). Tidak ada state gagal permanen (Keputusan, resolusi #12). */
enum class UploadState { Waiting, Uploading, Retrying, Done }

/**
 * Baris progres unggah satu file (components/report/UploadProgress.jsx) — status foto terpisah dari status teks.
 */
@Composable
fun UploadProgress(
    name: String,
    modifier: Modifier = Modifier,
    kind: MediaKind = MediaKind.Photo,
    state: UploadState = UploadState.Waiting,
    progress: Float = 0f,
    sizeText: String? = null,
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    val pct = (progress.coerceIn(0f, 1f) * 100).roundToInt()
    val (icon, color, text) = when (state) {
        UploadState.Waiting -> Triple("cloud_off", c.ink3, stringResource(R.string.sigap_upload_waiting))
        UploadState.Uploading -> Triple("cloud_upload", c.navy800, stringResource(R.string.sigap_upload_uploading, pct))
        UploadState.Retrying -> Triple("sync_problem", c.ink2, stringResource(R.string.sigap_upload_retrying))
        UploadState.Done -> Triple("check_circle", c.success, stringResource(R.string.sigap_upload_done))
    }
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), SigapMotion.standard(SigapMotion.durLong), label = "upload")
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .drawBehind { stripes(c.paper2, c.paper3, 6.dp) }
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) { Icon(if (kind == MediaKind.Video) "videocam" else "image", size = 18.dp, tint = c.ink3) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                Text(name, Modifier.padding(end = 8.dp), style = t.labelM.copy(fontWeight = FontWeight.Bold), color = c.ink1)
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(icon, size = 14.dp, filled = state == UploadState.Done, tint = color)
                    Text(text, style = t.labelM, color = color)
                }
            }
            if (state != UploadState.Done) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(c.paper2)
                        .semantics { progressBarRangeInfo = ProgressBarRangeInfo(pct.toFloat(), 0f..100f) },
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth(animated)
                            .fillMaxHeight()
                            .background(if (state == UploadState.Retrying) c.ink3 else c.navy800, RoundedCornerShape(2.dp)),
                    )
                }
            }
            if (sizeText != null) Text(sizeText, style = t.bodyS, color = c.ink3)
        }
    }
}

/** Hasil pencocokan laporan: tergabung ke kejadian yang ada, atau membentuk kejadian baru. */
enum class ReportOutcome { Merged, New }

/**
 * Pelacak status teks laporan (components/report/ReportStatusTrack.jsx): Menunggu jaringan → Terkirim →
 * Sedang dicocokkan → Tergabung | Kejadian baru. [step] 0–3.
 * Penyimpangan tercatat (docs/visual-diff.md): bila satu kata label tidak muat di kolomnya (skala font besar), empat
 * kolom akan memotong kata — pelacak lalu tampil vertikal (titik + label per baris) dengan urutan dan gaya yang sama.
 */
@Composable
fun ReportStatusTrack(modifier: Modifier = Modifier, step: Int = 0, outcome: ReportOutcome = ReportOutcome.Merged) {
    val c = SigapTheme.colors
    val labels = listOf(
        stringResource(R.string.sigap_track_waiting),
        stringResource(R.string.sigap_track_sent),
        stringResource(R.string.sigap_track_matching),
        stringResource(if (outcome == ReportOutcome.New) R.string.sigap_track_new else R.string.sigap_track_merged),
    )
    val last = labels.lastIndex
    val s = step.coerceIn(0, last)
    val fill by animateFloatAsState(s.toFloat() / last, SigapMotion.standard(SigapMotion.durLong), label = "track")
    val description = stringResource(R.string.sigap_track_description, labels[s])
    fun done(i: Int) = i < s || (i == last && s == last)
    fun labelColor(i: Int) = when {
        i == s -> c.ink1
        i < s -> c.ink2
        else -> c.ink3
    }
    val bodyS = SigapTheme.typography.bodyS
    val labelStyle = { i: Int -> bodyS.copy(lineHeight = 15.sp, fontWeight = if (i == s) FontWeight.Bold else FontWeight.Normal) }
    val measurer = rememberTextMeasurer()
    val gapPx = with(LocalDensity.current) { 4.dp.roundToPx() }
    BoxWithConstraints(modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = description }) {
        val columnPx = constraints.maxWidth / labels.size - gapPx
        val longestWordPx = labels.flatMap { it.split(' ') }
            .maxOf { measurer.measure(it, labelStyle(s), softWrap = false).size.width }
        if (longestWordPx > columnPx) {
            Column(Modifier.fillMaxWidth()) {
                labels.forEachIndexed { i, label ->
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        TrackNode(done(i), i == s && !done(i))
                        Text(label, style = labelStyle(i), color = labelColor(i))
                    }
                    if (i < last) {
                        Box(Modifier.padding(start = 9.dp).width(2.dp).height(12.dp).background(if (i < s) c.navy800 else c.line))
                    }
                }
            }
        } else {
            val w = maxWidth
            // Garis penghubung: dari pusat kolom pertama (12,5%) sepanjang 75%.
            Box(Modifier.offset(x = w * 0.125f, y = 9.dp).width(w * 0.75f).height(2.dp).background(c.line))
            Box(Modifier.offset(x = w * 0.125f, y = 9.dp).width(w * 0.75f * fill).height(2.dp).background(c.navy800))
            Row(Modifier.fillMaxWidth()) {
                labels.forEachIndexed { i, label ->
                    Column(
                        Modifier.weight(1f).padding(horizontal = 2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TrackNode(done(i), i == s && !done(i))
                        Text(label, style = labelStyle(i), color = labelColor(i), textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
}

/** Titik pelacak 20 dp: selesai = isi navy + centang; saat ini = cincin 2 dp + titik 8; berikutnya = cincin 1,5. */
@Composable
private fun TrackNode(done: Boolean, current: Boolean) {
    val c = SigapTheme.colors
    Box(
        Modifier
            .size(20.dp)
            .background(if (done) c.navy800 else c.white, SigapShapes.full)
            .then(
                when {
                    done -> Modifier
                    current -> Modifier.border(2.dp, c.navy800, SigapShapes.full)
                    else -> Modifier.border(1.5.dp, c.lineStrong, SigapShapes.full)
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (done) {
            Icon("check", size = 14.dp, weight = 600, tint = c.onAction)
        } else if (current) {
            Box(Modifier.size(8.dp).background(c.navy800, SigapShapes.full))
        }
    }
}

@SigapPreviews
@Composable
private fun ReportPartsPreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AccuracyChip(15)
            AccuracyChip(40)
        }
        EmergencyCallout(onCall = {})
        MediaAddTile(onClick = {})
        UploadProgress("Foto 1", state = UploadState.Uploading, progress = 0.64f, sizeText = "410 dari 640 KB")
        UploadProgress("Foto 2", state = UploadState.Retrying, progress = 0.3f)
        UploadProgress("Foto 3", state = UploadState.Done)
        ReportStatusTrack(step = 2)
        ReportStatusTrack(step = 3, outcome = ReportOutcome.New)
    }
}
