package id.sigapri.designsystem.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.clearAndSetSemantics
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapTheme

/**
 * Latar peta ilustratif (map-view.jsx `MapCanvas`) untuk preview dan screenshot test, di mana MapLibre tidak bisa
 * dirender (Robolectric). Aplikasi memakai peta MapLibre + OpenFreeMap; posisi pin di keduanya dihitung dengan
 * [MapProjection] yang sama. [muted] = data offline: CSS `grayscale(.8) opacity(.7)` seperti prototipe.
 * Label jalan prototipe (9–9,5 px, di bawah minimum 12 sp) tidak digambar.
 */
@Composable
fun StaticMapSurface(modifier: Modifier = Modifier, muted: Boolean = false) {
    val c = SigapTheme.colors
    val palette = remember(c, muted) {
        val land = c.mapLand
        fun m(color: Color) = if (muted) mutedMapColor(color, land) else color
        StaticPalette(m(land), m(c.mapBlock), m(c.mapPark), m(c.mapWater), m(c.mapRoad), m(c.mapRoadCasing))
    }
    val paths = remember { StaticPaths() }
    Canvas(modifier.fillMaxSize().clearAndSetSemantics { }) {
        val sx = size.width / VIEW_W
        val sy = size.height / VIEW_H
        drawRect(palette.land)
        // Pola blok 34×30 dengan kotak 28×24 radius 3 (pattern `sg-blk`).
        withTransform({ scale(sx, sy, pivot = Offset.Zero) }) {
            var y = 0f
            while (y < VIEW_H) {
                var x = 0f
                while (x < VIEW_W) {
                    drawRoundRect(palette.block, Offset(x + 3f, y + 3f), Size(28f, 24f), CornerRadius(3f))
                    x += 34f
                }
                y += 30f
            }
            paths.parks.forEach { drawPath(it, palette.park) }
            drawPath(paths.river, palette.water, style = Stroke(16f))
            paths.minor.forEach { drawPath(it, palette.road, style = Stroke(4.5f)) }
            paths.major.forEach { drawPath(it, palette.casing, style = Stroke(13f)) }
            paths.major.forEach { drawPath(it, palette.road, style = Stroke(10.5f)) }
        }
    }
}

private const val VIEW_W = 360f
private const val VIEW_H = 800f

private data class StaticPalette(val land: Color, val block: Color, val park: Color, val water: Color, val road: Color, val casing: Color)

/** Path SVG map-view.jsx (viewBox 360×800). */
private class StaticPaths {
    private fun p(d: String): Path = PathParser().parsePathString(d).toPath()
    val major = listOf(
        "M168 0 C160 110 180 190 150 280 C128 350 112 460 96 800",
        "M262 0 C266 160 286 330 300 480 C308 600 312 700 316 800",
        "M0 236 C100 226 200 250 360 240",
        "M0 108 C120 118 240 94 360 102",
    ).map(::p)
    val minor = listOf(
        "M40 0 C44 200 36 400 30 800", "M0 380 C120 372 240 368 360 356", "M0 520 C120 510 240 500 360 470",
        "M100 108 L112 236", "M224 240 L232 368", "M0 300 L150 290", "M300 236 L360 232", "M60 380 L50 520",
        "M330 0 L346 800", "M210 108 L206 0",
    ).map(::p)
    val parks = listOf("M296 118 L352 116 L354 176 L300 180Z", "M60 560 L140 550 L150 630 L70 640Z").map(::p)
    val river = p("M222 0 C212 90 248 140 214 200 C182 256 128 262 142 334 C156 404 214 420 188 506 C164 586 104 628 122 800")
}

/**
 * Warna peta offline: CSS `grayscale(0.8)` (Filter Effects, matriks luminans 0.2126/0.7152/0.0722) lalu `opacity(0.7)`
 * di atas `--map-land` — sama dengan tools/map-style/gen-styles.mjs untuk style MapLibre offline.
 */
fun mutedMapColor(color: Color, land: Color, amount: Float = 0.8f, opacity: Float = 0.7f): Color {
    val k = 1f - amount
    val r = color.red; val g = color.green; val b = color.blue
    val r2 = (0.2126f + 0.7874f * k) * r + (0.7152f - 0.7152f * k) * g + (0.0722f - 0.0722f * k) * b
    val g2 = (0.2126f - 0.2126f * k) * r + (0.7152f + 0.2848f * k) * g + (0.0722f - 0.0722f * k) * b
    val b2 = (0.2126f - 0.2126f * k) * r + (0.7152f - 0.7152f * k) * g + (0.0722f + 0.9278f * k) * b
    return Color(
        red = (opacity * r2 + (1 - opacity) * land.red).coerceIn(0f, 1f),
        green = (opacity * g2 + (1 - opacity) * land.green).coerceIn(0f, 1f),
        blue = (opacity * b2 + (1 - opacity) * land.blue).coerceIn(0f, 1f),
    )
}

@SigapPreviews
@Composable
private fun StaticMapSurfacePreview() = SigapPreviewSurface { StaticMapSurface() }
