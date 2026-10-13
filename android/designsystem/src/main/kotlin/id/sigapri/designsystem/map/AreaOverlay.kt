package id.sigapri.designsystem.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.component.alerts.WatchAreaKind
import id.sigapri.designsystem.component.screen.UserDot
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapElevation
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.designsystem.theme.sigapShadow

/** Satu lingkaran Area Pantau di layar (posisi & jari-jari sudah diproyeksikan). */
@Immutable
data class AreaCircleUi(
    val id: String,
    val kind: WatchAreaKind,
    val name: String,
    val x: Dp,
    val y: Dp,
    val radius: Dp,
    val enabled: Boolean,
    val selected: Boolean = false,
)

/** Menaruh elemen dengan pusatnya di ([x], [y]) parent tanpa mengetahui ukurannya lebih dulu. */
fun Modifier.centeredAt(x: Dp, y: Dp): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    layout(constraints.maxWidth, constraints.maxHeight) { p.place(x.roundToPx() - p.width / 2, y.roundToPx() - p.height / 2) }
}

/**
 * Lingkaran + label Area Pantau di atas peta (watch-areas.jsx `AreaCircle`): isi navy 8% (terpilih 15%), garis navy-600
 * 1,5 (terpilih 2); "Lokasi saat ini" dan area bernotifikasi mati bergaris putus-putus, area mati abu. Label chip 28 dp
 * dengan ikon jenis area (filled kecuali lokasi saat ini); area saat ini menampilkan titik pengguna dan label 28 dp di
 * bawahnya. Dekoratif — daftar area di bawah peta yang dibacakan pembaca layar.
 */
@Composable
fun AreaCircles(areas: List<AreaCircleUi>, newAreaName: String, modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    val fillOff = c.ink3.copy(alpha = 0.08f)
    val lineOff = c.ink3
    val line = c.navy600
    Box(modifier.fillMaxSize().clearAndSetSemantics { }) {
        Canvas(Modifier.fillMaxSize()) {
            areas.forEach { a ->
                val center = Offset(a.x.toPx(), a.y.toPx())
                val r = a.radius.toPx()
                val off = !a.enabled
                val dashed = off || a.kind == WatchAreaKind.Current
                drawCircle(if (off) fillOff else c.navy800.copy(alpha = if (a.selected) 0.15f else 0.08f), r, center)
                drawCircle(
                    if (off) lineOff else line,
                    r,
                    center,
                    style = Stroke(
                        width = (if (a.selected) 2.dp else 1.5.dp).toPx(),
                        pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx())) else null,
                    ),
                )
            }
        }
        areas.filter { it.kind == WatchAreaKind.Current }.forEach { a -> UserDot(Modifier.centeredAt(a.x, a.y)) }
        areas.forEach { a ->
            val current = a.kind == WatchAreaKind.Current
            val fg = when {
                a.selected -> c.onAction
                !a.enabled -> c.ink3
                else -> c.navy800
            }
            Row(
                Modifier
                    .centeredAt(a.x, a.y + if (current) 28.dp else 0.dp)
                    .defaultMinSize(minHeight = 28.dp)
                    .sigapShadow(SigapElevation.E2, SigapShapes.full)
                    .background(if (a.selected) c.navy800 else c.white, SigapShapes.full)
                    .padding(start = 6.dp, end = 10.dp, top = 2.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(a.kind.icon, size = 16.dp, filled = !current, tint = fg)
                Text(a.name.ifBlank { newAreaName }, style = SigapTheme.typography.labelM, color = fg, maxLines = 1)
            }
        }
    }
}

@SigapPreviews
@Composable
private fun AreaCirclesPreview() = SigapPreviewSurface {
    Box(Modifier.size(width = 360.dp, height = 260.dp).background(SigapTheme.colors.mapLand)) {
        AreaCircles(
            listOf(
                AreaCircleUi("c", WatchAreaKind.Current, "Lokasi saat ini", 160.dp, 140.dp, 66.dp, enabled = true),
                AreaCircleUi("h", WatchAreaKind.Home, "Rumah", 250.dp, 80.dp, 66.dp, enabled = true, selected = true),
            ),
            newAreaName = "Area baru",
        )
    }
}
