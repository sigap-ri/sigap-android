package id.sigapri.designsystem.component.incident

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.component.dashedBorder
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.model.colors
import id.sigapri.designsystem.model.label
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapComponentColors
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/** Thumbnail bukti di kartu feed: jenis + apakah sensitif. */
@Immutable
data class FeedMedia(val kind: MediaKind = MediaKind.Photo, val sensitive: Boolean = false)

/**
 * Kartu kejadian untuk Feed (components/incident/IncidentFeedCard.jsx) — satu kartu per KEJADIAN: cuplikan ringkasan
 * AI (maks 3 baris), thumbnail bukti (maks 3 + "+N"), dan dua aksi warga (konfirmasi, komentar). Konfirmasi hanya
 * aktif dalam radius ([confirmEnabled]). Chip "Belum sejalan" bergaris putus-putus untuk penanda inkonsistensi.
 */
@Composable
fun IncidentFeedCard(
    category: CategoryKey,
    title: String,
    modifier: Modifier = Modifier,
    status: StatusKey = StatusKey.Active,
    statusMeta: String? = null,
    area: String? = null,
    distance: String? = null,
    age: String? = null,
    reports: Int? = null,
    confirmations: Int? = null,
    comments: Int = 0,
    official: String? = null,
    summary: String? = null,
    summaryUpdated: String? = null,
    media: List<FeedMedia> = emptyList(),
    inconsistent: Boolean = false,
    confirmed: Boolean = false,
    confirmEnabled: Boolean = true,
    showComments: Boolean = true,
    onOpen: (() -> Unit)? = null,
    onConfirm: (() -> Unit)? = null,
    onComment: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    val sep = stringResource(R.string.sigap_meta_separator)
    val line = c.line
    Column(
        modifier
            .fillMaxWidth()
            .clip(SigapShapes.lg)
            .background(c.surfaceCard)
            .border(1.dp, c.line, SigapShapes.lg),
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .then(if (onOpen != null) Modifier.clickable(role = Role.Button, onClick = onOpen) else Modifier)
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CategoryGlyph(category, status = status, size = 36.dp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(category.label, style = t.labelM.copy(fontWeight = FontWeight.Bold), color = category.colors.ink)
                    Text(title, style = t.titleM, color = c.ink1)
                    val meta = listOfNotNull(area, distance, age)
                    if (meta.isNotEmpty()) Text(meta.joinToString(sep), style = t.bodyS, color = c.ink3)
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                StatusChip(status = status, meta = statusMeta)
                if (official != null) OfficialBadge(official, size = OfficialBadgeSize.Sm)
                if (inconsistent) {
                    Row(
                        Modifier
                            .defaultMinSize(minHeight = 22.dp)
                            .background(c.white, SigapShapes.full)
                            .dashedBorder(1.dp, c.lineStrong, 11.dp)
                            .padding(start = 6.dp, end = 8.dp, top = 2.dp, bottom = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon("help", size = 14.dp, tint = c.ink2)
                        Text(stringResource(R.string.sigap_feed_inconsistent), style = t.labelM, color = c.ink2)
                    }
                }
            }
            if (summary != null) {
                Column(
                    Modifier.fillMaxWidth().background(c.paper, SigapShapes.md).padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        AILabel()
                        if (summaryUpdated != null) Text(summaryUpdated, style = t.bodyS, color = c.ink3)
                    }
                    // Klip 3 baris disengaja (sumber: -webkit-line-clamp: 3); ringkasan lengkap ada di Detail.
                    Text(summary, style = t.bodyM, color = c.ink1, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
            if (media.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    media.take(3).forEach { m ->
                        Box(
                            Modifier
                                .weight(1f)
                                .height(72.dp)
                                .clip(SigapShapes.sm)
                                .drawBehind {
                                    if (m.sensitive) stripes(SigapComponentColors.SensitiveStripeA, SigapComponentColors.SensitiveStripeB, 8.dp)
                                    else stripes(c.paper2, c.paper3, 8.dp)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                when {
                                    m.sensitive -> "visibility_off"
                                    m.kind == MediaKind.Video -> "play_circle"
                                    else -> "image"
                                },
                                size = 20.dp,
                                tint = if (m.sensitive) SigapComponentColors.OnOverlay else c.ink3,
                            )
                        }
                    }
                    if (media.size > 3) {
                        Box(
                            Modifier.size(width = 52.dp, height = 72.dp).background(c.paper2, SigapShapes.sm),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                stringResource(R.string.sigap_feed_more_media, media.size - 3),
                                style = t.labelM.copy(fontWeight = FontWeight.Bold),
                                color = c.ink2,
                            )
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon("groups", size = 16.dp, tint = c.ink2)
                Text(
                    listOfNotNull(
                        reports?.let { stringResource(R.string.sigap_reports_count, it) },
                        confirmations?.let { stringResource(R.string.sigap_confirmations_near, it) },
                    ).joinToString(sep),
                    style = t.bodyS,
                    color = c.ink2,
                )
            }
        }
        val confirmFg = if (confirmed) c.navy800 else c.ink2
        FeedActions(
            divider = line,
            confirm = {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .background(if (confirmed) c.navy50 else androidx.compose.ui.graphics.Color.Transparent)
                        .toggleable(value = confirmed, enabled = confirmEnabled && onConfirm != null, role = Role.Switch, onValueChange = { onConfirm?.invoke() })
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(if (confirmed) "check" else "visibility", size = 18.dp, tint = confirmFg)
                    Text(
                        stringResource(if (confirmed) R.string.sigap_feed_confirmed else R.string.sigap_feed_confirm),
                        style = t.titleS,
                        color = confirmFg,
                    )
                }
            },
            comment = if (!showComments) null else {
                {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .then(if (onComment != null) Modifier.clickable(role = Role.Button, onClick = onComment) else Modifier)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon("chat_bubble", size = 18.dp, tint = c.ink2)
                        Text(
                            if (comments > 0) stringResource(R.string.sigap_feed_comment_count, comments) else stringResource(R.string.sigap_feed_comment),
                            style = t.titleS,
                            color = c.ink2,
                        )
                    }
                }
            },
        )
    }
}

/**
 * Dua aksi kartu feed dengan garis pemisah (IncidentFeedCard.jsx): berdampingan sama lebar bila label keduanya muat,
 * menumpuk penuh lebar bila tidak (skala font besar) — tambahan untuk mencegah label patah, docs/visual-diff.md.
 */
@Composable
private fun FeedActions(
    divider: androidx.compose.ui.graphics.Color,
    confirm: @Composable () -> Unit,
    comment: (@Composable () -> Unit)?,
) {
    val rule: @Composable () -> Unit = { Box(Modifier.background(divider)) }
    val contents = if (comment != null) listOf(confirm, comment, rule) else listOf(confirm)
    Layout(
        contents = contents,
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                drawLine(divider, androidx.compose.ui.geometry.Offset(0f, 0.5f), androidx.compose.ui.geometry.Offset(size.width, 0.5f), 1.dp.toPx())
            },
    ) { groups, constraints ->
        val width = constraints.maxWidth
        val top = 1.dp.roundToPx()
        val line = 1.dp.roundToPx()
        if (groups.size == 1) {
            val p = groups[0].first().measure(Constraints.fixedWidth(width))
            return@Layout layout(width, top + p.height) { p.place(0, top) }
        }
        val (a, b) = groups[0].first() to groups[1].first()
        val ruleM = groups[2].first()
        val half = (width - line) / 2
        val sideBySide = a.maxIntrinsicWidth(constraints.maxHeight) <= half && b.maxIntrinsicWidth(constraints.maxHeight) <= half
        if (sideBySide) {
            val h = maxOf(a.minIntrinsicHeight(half), b.minIntrinsicHeight(width - half - line))
            val pa = a.measure(Constraints.fixed(half, h))
            val pb = b.measure(Constraints.fixed(width - half - line, h))
            val pr = ruleM.measure(Constraints.fixed(line, h))
            layout(width, top + h) {
                pa.place(0, top)
                pr.place(half, top)
                pb.place(half + line, top)
            }
        } else {
            val pa = a.measure(Constraints.fixedWidth(width))
            val pb = b.measure(Constraints.fixedWidth(width))
            val pr = ruleM.measure(Constraints.fixed(width, line))
            layout(width, top + pa.height + line + pb.height) {
                pa.place(0, top)
                pr.place(0, top + pa.height)
                pb.place(0, top + pa.height + line)
            }
        }
    }
}

@SigapPreviews
@Composable
private fun IncidentFeedCardPreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp)) {
        IncidentFeedCard(
            category = CategoryKey.Flood, title = "Banjir di Jl. Jatinegara Barat", area = "Kampung Melayu",
            distance = "350 m", age = "25 mnt lalu", reports = 23, confirmations = 18, comments = 7,
            official = "BPBD DKI Jakarta", inconsistent = true,
            summary = "Genangan 50–70 cm di Jl. Jatinegara Barat sejak 13.40. Warga melaporkan arus deras di dekat Kampung Melayu dan air masuk ke rumah RT 04.",
            summaryUpdated = "diperbarui 6 menit lalu",
            media = listOf(FeedMedia(), FeedMedia(MediaKind.Video), FeedMedia(sensitive = true), FeedMedia()),
            onOpen = {}, onConfirm = {}, onComment = {},
        )
    }
}
