package id.sigapri.designsystem.component.screen

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Constraints
import androidx.core.net.toUri
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.component.core.IconBadge
import id.sigapri.designsystem.component.core.IconButton
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapElevation
import id.sigapri.designsystem.theme.SigapLayout
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.designsystem.theme.sigapShadow

/*
 * Helper layar yang dipakai berulang di ui_kits/android (bukan komponen design system bernomor, tetapi susunan lokal
 * yang muncul di beberapa layar). Nilai disalin dari file sumber yang disebut di tiap fungsi.
 */

/**
 * Bilah cari Beranda (home-screen.jsx `SearchBar`): tinggi 56, radius 28, putih. [floating] = di atas peta (bayangan
 * `elev-2`); di Feed (latar kertas) tanpa bayangan — Keputusan tambahan #11.
 */
@Composable
fun SearchBar(
    onSearch: () -> Unit,
    onBell: () -> Unit,
    modifier: Modifier = Modifier,
    unread: Int = 0,
    floating: Boolean = true,
) {
    val c = SigapTheme.colors
    Row(
        modifier
            .padding(start = SigapDimens.space3, end = SigapDimens.space3, top = SigapDimens.space2)
            .fillMaxWidth()
            .height(SigapLayout.searchBarHeight)
            .then(if (floating) Modifier.sigapShadow(SigapElevation.E2, SigapShapes.xl) else Modifier)
            .clip(SigapShapes.xl)
            .background(c.white)
            .padding(horizontal = SigapDimens.space1),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SigapDimens.space1),
    ) {
        Row(
            Modifier
                .weight(1f)
                .heightIn(min = SigapDimens.touchMin)
                .clip(SigapShapes.full)
                .clickable(role = Role.Button, onClick = onSearch)
                .padding(horizontal = SigapDimens.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3),
        ) {
            Icon("search", tint = c.ink2)
            // Petunjuk di dalam tombol: satu baris, ellipsis pada skala font besar (teks lengkap tetap dibaca TalkBack).
            Text(
                stringResource(R.string.sigap_search_placeholder),
                Modifier.weight(1f),
                style = SigapTheme.typography.bodyL,
                color = c.ink3,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        IconButton(
            icon = "notifications",
            label = if (unread > 0) stringResource(R.string.sigap_notifications_unread, unread) else stringResource(R.string.sigap_notifications),
            onClick = onBell,
            badge = if (unread > 0) IconBadge.Count(unread) else null,
            color = c.ink1,
        )
    }
}

enum class HomeMode { Map, Feed }

/**
 * Pengalih Peta/Feed (feed.jsx `HomeToggle`): grup pill putih, opsi aktif navy + ikon terisi. Opsi 40 tinggi di dalam
 * padding 4; area sentuh tiap opsi mencakup padding sehingga ≥ 48 dp. [floating] seperti [SearchBar].
 */
@Composable
fun HomeToggle(mode: HomeMode, onChange: (HomeMode) -> Unit, modifier: Modifier = Modifier, floating: Boolean = true) {
    val c = SigapTheme.colors
    val groupLabel = stringResource(R.string.sigap_home_toggle)
    Row(
        modifier
            .padding(start = SigapDimens.space3, end = SigapDimens.space3, top = SigapDimens.space2)
            .fillMaxWidth()
            .then(if (floating) Modifier.sigapShadow(SigapElevation.E1, SigapShapes.full) else Modifier)
            .clip(SigapShapes.full)
            .background(c.white)
            .semantics { contentDescription = groupLabel }
            .padding(horizontal = SigapDimens.space1 / 2),
    ) {
        ToggleOption(HomeMode.Map, "map", stringResource(R.string.sigap_home_toggle_map), mode, onChange)
        ToggleOption(HomeMode.Feed, "view_agenda", stringResource(R.string.sigap_home_toggle_feed), mode, onChange)
    }
}

@Composable
private fun RowScope.ToggleOption(value: HomeMode, icon: String, label: String, mode: HomeMode, onChange: (HomeMode) -> Unit) {
    val c = SigapTheme.colors
    val on = mode == value
    Box(
        Modifier
            .weight(1f)
            .heightIn(min = SigapDimens.touchMin)
            .clickable(role = Role.Tab, onClick = { onChange(value) })
            .semantics { selected = on }
            .padding(horizontal = SigapDimens.space1 / 2, vertical = SigapDimens.space1),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = SigapLayout.toggleOptionHeight)
                .clip(SigapShapes.full)
                .background(if (on) c.navy800 else Color.Transparent),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            val fg = if (on) c.onAction else c.ink2
            Icon(icon, size = 18.dp, filled = on, tint = fg)
            Text(label, style = if (on) SigapTheme.typography.labelL else SigapTheme.typography.bodyM, color = fg)
        }
    }
}

/**
 * Tombol panah di atas sheet Beranda (home-screen.jsx `SheetGrip`): area 48 dp selebar sheet, ikon 18 `ink-3`.
 * Menumpuk di atas pegangan [id.sigapri.designsystem.component.navigation.BottomSheet].
 */
@Composable
fun SheetGrip(expanded: Boolean, onCycle: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(if (expanded) R.string.sigap_sheet_collapse else R.string.sigap_sheet_expand)
    Box(
        modifier
            .fillMaxWidth()
            .height(SigapDimens.touchMin)
            .clickable(role = Role.Button, onClick = onCycle)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (expanded) "keyboard_arrow_down" else "keyboard_arrow_up", size = 18.dp, tint = SigapTheme.colors.ink3)
    }
}

/** Kepala sheet (states.jsx `SheetHead`, home-screen.jsx): judul `title-m` + keterangan `body-s` (live region). */
@Composable
fun SheetHead(title: String, modifier: Modifier = Modifier, sub: String? = null) {
    Column(
        modifier.padding(start = SigapDimens.space4, end = SigapDimens.space4, top = 2.dp, bottom = SigapDimens.space2),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.titleM, color = SigapTheme.colors.ink1)
        if (sub != null) {
            Text(
                sub,
                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                style = SigapTheme.typography.bodyS,
                color = SigapTheme.colors.ink3,
            )
        }
    }
}

/**
 * Kepala section Detail (detail-screen.jsx `SectionHead`): judul `title-m` kiri, keterangan `body-s` rata kanan
 * sejajar baseline. Pada skala font besar keterangan turun ke bawah judul alih-alih memotong kata ([AdaptiveRow]).
 */
@Composable
fun SectionHead(title: String, modifier: Modifier = Modifier, aside: String? = null) {
    val titleText: @Composable () -> Unit = {
        Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.titleM, color = SigapTheme.colors.ink1)
    }
    if (aside == null) {
        Box(modifier.fillMaxWidth()) { titleText() }
    } else {
        AdaptiveRow(
            content = titleText,
            trailing = { Text(aside, style = SigapTheme.typography.bodyS, color = SigapTheme.colors.ink3, textAlign = TextAlign.End) },
            modifier = modifier.fillMaxWidth(),
            alignment = AdaptiveRowAlignment.Baseline,
        )
    }
}

enum class AdaptiveRowAlignment { Center, Baseline }

/**
 * Konten + elemen samping dalam satu baris bila muat — "muat" diukur dari kata terpanjang konten (min intrinsic),
 * sehingga kata tidak pernah patah di tengah. Bila tidak muat (skala font besar), elemen samping turun ke bawah
 * konten, rata kanan. Konten mengisi sisa lebar; elemen samping selebar isinya.
 */
@Composable
fun AdaptiveRow(
    content: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    gap: androidx.compose.ui.unit.Dp = SigapDimens.space2,
    alignment: AdaptiveRowAlignment = AdaptiveRowAlignment.Center,
) {
    Layout(contents = listOf(content, trailing), modifier = modifier) { (contentM, trailingM), constraints ->
        val c = contentM.first()
        val t = trailingM.first()
        val maxW = if (constraints.hasBoundedWidth) constraints.maxWidth else c.maxIntrinsicWidth(constraints.maxHeight) + t.maxIntrinsicWidth(constraints.maxHeight)
        val gapPx = gap.roundToPx()
        val tW = t.maxIntrinsicWidth(constraints.maxHeight).coerceAtMost(maxW)
        val cMin = c.minIntrinsicWidth(constraints.maxHeight)
        if (tW + gapPx + cMin <= maxW) {
            val tp = t.measure(Constraints(maxWidth = tW))
            val cw = maxW - tW - gapPx
            val cp = c.measure(Constraints(minWidth = cw, maxWidth = cw))
            val (cy, ty) = when (alignment) {
                AdaptiveRowAlignment.Center -> {
                    val h = maxOf(cp.height, tp.height)
                    (h - cp.height) / 2 to (h - tp.height) / 2
                }
                AdaptiveRowAlignment.Baseline -> {
                    val cb = cp[FirstBaseline].takeIf { it != AlignmentLine.Unspecified } ?: cp.height
                    val tb = tp[FirstBaseline].takeIf { it != AlignmentLine.Unspecified } ?: tp.height
                    val shift = cb - tb
                    if (shift >= 0) 0 to shift else -shift to 0
                }
            }
            val h = maxOf(cy + cp.height, ty + tp.height)
            layout(maxW, h) {
                cp.placeRelative(0, cy)
                tp.placeRelative(maxW - tp.width, ty)
            }
        } else {
            val cp = c.measure(Constraints(minWidth = maxW, maxWidth = maxW))
            val tp = t.measure(Constraints(maxWidth = maxW))
            val gapV = (gapPx / 2)
            layout(maxW, cp.height + gapV + tp.height) {
                cp.placeRelative(0, 0)
                tp.placeRelative(maxW - tp.width, cp.height + gapV)
            }
        }
    }
}

/** Baris sinyal Detail (detail-screen.jsx `SignalRow`): ikon 22 navy, bagian tebal + sisa kalimat `body-m`. */
@Composable
fun SignalRow(icon: String, strong: String, rest: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().heightIn(min = SigapDimens.touchMin),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(SigapDimens.space3),
    ) {
        Icon(icon, size = SigapLayout.signalIcon, tint = SigapTheme.colors.navy800)
        Text(boldLead(strong, rest), style = SigapTheme.typography.bodyM, color = SigapTheme.colors.ink1)
    }
}

/** Teks dengan awalan tebal 700 (`<b style={{fontWeight: 700}}>`). */
fun boldLead(strong: String, rest: String): AnnotatedString = buildAnnotatedString {
    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(strong) }
    append(rest)
}

/** Nada [InfoNote]: latar `paper` / `paper-2` / `navy-50` + garis `navy-100`. */
enum class InfoNoteTone { Paper, Paper2, Navy }

/**
 * Catatan berikon (pola berulang di ui_kits/android: info offline home-screen.jsx, catatan feed.jsx, petunjuk & gabungan
 * detail-screen.jsx, safety.jsx): radius 12, ikon 18 `navy-800`, teks `body-s`. Teks `ink-2` pada Paper/Paper2,
 * `ink-1` pada Navy.
 */
@Composable
fun InfoNote(
    icon: String,
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    tone: InfoNoteTone = InfoNoteTone.Paper2,
    contentPadding: PaddingValues = PaddingValues(horizontal = SigapDimens.space3, vertical = 10.dp),
    iconSize: androidx.compose.ui.unit.Dp = 18.dp,
    textColor: Color? = null,
    trailing: (@Composable () -> Unit)? = null,
    below: (@Composable () -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val (bg, border) = when (tone) {
        InfoNoteTone.Paper -> c.paper to Color.Transparent
        InfoNoteTone.Paper2 -> c.paper2 to Color.Transparent
        InfoNoteTone.Navy -> c.navy50 to c.navy100
    }
    Column(
        modifier
            .fillMaxWidth()
            .clip(SigapShapes.md)
            .background(bg)
            .border(1.dp, border, SigapShapes.md)
            .padding(contentPadding),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
            Icon(icon, size = iconSize, tint = c.navy800)
            Text(
                text,
                Modifier.weight(1f),
                style = SigapTheme.typography.bodyS,
                color = textColor ?: if (tone == InfoNoteTone.Navy) c.ink1 else c.ink2,
            )
            trailing?.invoke()
        }
        below?.invoke()
    }
}

/** Overload teks biasa. */
@Composable
fun InfoNote(
    icon: String,
    text: String,
    modifier: Modifier = Modifier,
    tone: InfoNoteTone = InfoNoteTone.Paper2,
    contentPadding: PaddingValues = PaddingValues(horizontal = SigapDimens.space3, vertical = 10.dp),
    textColor: Color? = null,
) = InfoNote(icon, AnnotatedString(text), modifier, tone, contentPadding, textColor = textColor)

/** Tujuan tautan atribusi (map-view.jsx `OsmAttribution` href). */
const val OSM_COPYRIGHT_URL = "https://www.openstreetmap.org/copyright"

/**
 * Atribusi peta wajib (map-view.jsx `OsmAttribution`): "© OpenStreetMap" 12/16 `ink-2` di atas putih 86%, membuka
 * openstreetmap.org/copyright. Chip 24 dp di tengah area sentuh 48 dp.
 */
@Composable
fun OsmAttribution(modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    val context = LocalContext.current
    Box(
        modifier
            .heightIn(min = SigapDimens.touchMin)
            .widthIn(min = SigapDimens.touchMin)
            .clickable(role = Role.Button) {
                runCatching {
                    context.startActivity(
                        Intent(Intent.ACTION_VIEW, OSM_COPYRIGHT_URL.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .heightIn(min = SigapLayout.attributionHeight)
                .clip(SigapShapes.xs)
                .background(c.white.copy(alpha = 0.86f))
                .padding(horizontal = SigapLayout.attributionPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(stringResource(R.string.sigap_osm_attribution), style = SigapTheme.typography.bodyS, color = c.ink2, maxLines = 1)
        }
    }
}

/** Titik lokasi pengguna (map-view.jsx `UserDot`): halo 44 (18%), titik 16 dengan cincin 3 dan bayangan `elev-2`. */
@Composable
fun UserDot(modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    val label = stringResource(R.string.sigap_user_location)
    Box(
        modifier
            .size(SigapLayout.userHalo)
            .clip(SigapShapes.full)
            .background(c.userLocation.copy(alpha = 0.18f))
            .clearAndSetSemantics { contentDescription = label; role = Role.Image },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(SigapLayout.userDot)
                .sigapShadow(SigapElevation.E2, SigapShapes.full)
                .clip(SigapShapes.full)
                .background(c.userLocation)
                .border(SigapLayout.userRing, c.pinRing, SigapShapes.full),
        )
    }
}

@SigapPreviews
@Composable
private fun ScreenPartsPreview() = SigapPreviewSurface {
    Column(Modifier.background(SigapTheme.colors.mapLand).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SearchBar(onSearch = {}, onBell = {}, unread = 3)
        HomeToggle(HomeMode.Map, onChange = {})
        SheetHead("Kejadian di sekitarmu", sub = "5 kejadian dalam 2 km · Kampung Melayu")
        InfoNote("schedule_send", "Kamu tetap bisa melapor. Laporan disimpan di HP dan dikirim otomatis saat sinyal kembali.", Modifier.padding(horizontal = 16.dp), tone = InfoNoteTone.Paper)
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            OsmAttribution()
            UserDot()
        }
    }
}
