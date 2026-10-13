package id.sigapri.designsystem.component.incident

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/** Inisial dari nama tampilan (ReportItem.jsx/CommentItem.jsx): huruf pertama tiap kata, maks 2, fallback "W". */
internal fun initialsOf(name: String?): String =
    (name ?: "W").replace(Regex("[^A-Za-z ]"), "").split(' ').filter { it.isNotEmpty() }
        .joinToString("") { it.first().toString() }.take(2).uppercase().ifEmpty { "W" }

/**
 * Satu laporan warga di Detail (components/incident/ReportItem.jsx). Menampilkan dua waktu bila laporan terlambat
 * terkirim: "Dilaporkan 14.05 · terkirim 16.40" dengan ikon `schedule_send`. Tombol bendera = lapor penyalahgunaan.
 */
@Composable
fun ReportItem(
    name: String,
    text: String,
    reportedAt: String,
    modifier: Modifier = Modifier,
    distance: String? = null,
    sentAt: String? = null,
    media: String? = null,
    onReport: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    val delayed = sentAt != null && sentAt != reportedAt
    val sep = stringResource(R.string.sigap_meta_separator)
    Row(modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier.defaultMinSize(36.dp, 36.dp).background(c.paper2, SigapShapes.full).padding(2.dp).clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) { Text(initialsOf(name), style = t.titleS.copy(fontSize = 13.sp), color = c.ink2) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = c.ink1)) { append(name) }
                    if (distance != null) withStyle(SpanStyle(color = c.ink3, fontSize = 12.sp)) { append(sep + distance) }
                },
                style = t.bodyM,
            )
            Text(text, style = t.bodyM, color = c.ink1)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (delayed) Icon("schedule_send", size = 14.dp, tint = c.ink3)
                Text(
                    if (delayed) stringResource(R.string.sigap_reported_sent, reportedAt, sentAt) else stringResource(R.string.sigap_reported_at, reportedAt),
                    style = t.bodyS,
                    color = c.ink3,
                )
                if (media != null) Text(sep + media, style = t.bodyS, color = c.ink3)
            }
        }
        if (onReport != null) {
            val cd = stringResource(R.string.sigap_report_abuse_on_report, name)
            Box(
                Modifier
                    .offset(x = 10.dp, y = (-6).dp)
                    .size(48.dp)
                    .clip(SigapShapes.full)
                    .semantics { contentDescription = cd }
                    .clickable(role = Role.Button, onClick = onReport),
                contentAlignment = Alignment.Center,
            ) { Icon("flag", size = 18.dp, tint = c.ink3) }
        }
    }
}

/**
 * Komentar di diskusi kejadian (components/incident/CommentItem.jsx) — konteks, BUKAN laporan: tidak menambah jumlah
 * laporan dan tidak memengaruhi status. Komentar instansi memakai avatar navy + badge Resmi dan selalu di atas.
 */
@Composable
fun CommentItem(
    text: String,
    time: String,
    modifier: Modifier = Modifier,
    name: String? = null,
    agency: String? = null,
    distance: String? = null,
    helpfulCount: Int = 0,
    helpful: Boolean = false,
    onHelpful: (() -> Unit)? = null,
    onReport: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    val sep = stringResource(R.string.sigap_meta_separator)
    Row(modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(
            Modifier
                .defaultMinSize(32.dp, 32.dp)
                .background(if (agency != null) c.navy800 else c.paper2, SigapShapes.full)
                .padding(2.dp)
                .clearAndSetSemantics { },
            contentAlignment = Alignment.Center,
        ) {
            if (agency != null) {
                Icon("account_balance", size = 18.dp, filled = true, tint = c.onAction)
            } else {
                Text(initialsOf(name), style = t.labelM.copy(fontWeight = FontWeight.Bold), color = c.ink2)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (agency != null) {
                OfficialBadge(agency, size = OfficialBadgeSize.Sm)
            } else {
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = c.ink1)) { append(name.orEmpty()) }
                        if (distance != null) withStyle(SpanStyle(color = c.ink3, fontSize = 12.sp)) { append(sep + distance) }
                    },
                    style = t.bodyM,
                )
            }
            Text(text, style = t.bodyM, color = c.ink1)
            Row(Modifier.offset(x = (-8).dp), verticalAlignment = Alignment.CenterVertically) {
                FlowRow(
                    Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                val fg = if (helpful) c.navy800 else c.ink3
                Row(
                    Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(SigapShapes.full)
                        .toggleable(value = helpful, role = Role.Checkbox, enabled = onHelpful != null, onValueChange = { onHelpful?.invoke() })
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon("thumb_up", size = 16.dp, filled = helpful, tint = fg)
                    Text(
                        if (helpfulCount > 0) stringResource(R.string.sigap_helpful_count, helpfulCount) else stringResource(R.string.sigap_helpful),
                        style = t.labelM.copy(fontWeight = if (helpful) FontWeight.Bold else FontWeight.SemiBold),
                        color = fg,
                    )
                }
                Text(time, Modifier.padding(start = 8.dp), style = t.bodyS, color = c.ink3)
                }
                if (onReport != null) {
                    val cd = stringResource(R.string.sigap_report_abuse_on_comment, agency ?: name.orEmpty())
                    Box(
                        Modifier
                            .offset(x = 8.dp)
                            .size(48.dp)
                            .clip(SigapShapes.full)
                            .semantics { contentDescription = cd }
                            .clickable(role = Role.Button, onClick = onReport),
                        contentAlignment = Alignment.Center,
                    ) { Icon("flag", size = 16.dp, tint = c.ink3) }
                }
            }
        }
    }
}

@SigapPreviews
@Composable
private fun ReportItemPreview() = SigapPreviewSurface {
    Column(Modifier.padding(horizontal = 16.dp)) {
        ReportItem(
            name = "Rina S.", distance = "250 m dari lokasi",
            text = "Air masuk rumah RT 04, setinggi lutut. Arus deras di gang.",
            reportedAt = "14.05", sentAt = "16.40", media = "2 foto", onReport = {},
        )
        CommentItem(agency = "BPBD DKI Jakarta", text = "Posko GOR Jatinegara buka 24 jam.", time = "16.40")
        CommentItem(
            name = "Sari W.", distance = "600 m dari lokasi",
            text = "Jalur alternatif lewat Jl. Otista masih bisa dilewati motor.",
            time = "17.02", helpfulCount = 12, helpful = true, onHelpful = {}, onReport = {},
        )
    }
}
