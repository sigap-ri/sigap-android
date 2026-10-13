package id.sigapri.designsystem.component.brand

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import id.sigapri.designsystem.icon.iconGlyph
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import id.sigapri.designsystem.R
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.LocalLogoColors
import id.sigapri.designsystem.theme.SigapComponentColors
import id.sigapri.designsystem.theme.SigapTheme

enum class LogoVariant { Full, Mark, Wordmark, AppIcon }

// Path logo "Sinyal Siaga" disalin dari components/brand/Logo.jsx (koordinat viewBox 64 × 64).
private const val WAVE_INNER_LEFT = "M16.4 17.6Q12 26 16.4 34.4"
private const val WAVE_OUTER_LEFT = "M8.8 15Q2.8 26 8.8 37.4"
private const val WAVE_INNER_RIGHT = "M47.6 17.6Q52 26 47.6 34.4"
private const val WAVE_OUTER_RIGHT = "M55.2 15Q61.2 26 55.2 37.4"
private const val PIN = "M32 51C28 44 20.4 34 20.4 26A11.6 11.6 0 0 1 43.6 26C43.6 34 36 44 32 51Z M32 21.6a4.4 4.4 0 1 0 0 8.8a4.4 4.4 0 1 0 0-8.8Z"

/** Glyph logo pada viewBox (x, y, w, h) — Logo.jsx `LogoGlyph`. */
@Composable
private fun LogoGlyph(pin: Color, amber: Color, viewBox: FloatArray, width: Dp, height: Dp) {
    val paths = remember {
        listOf(WAVE_INNER_LEFT to 3.2f, WAVE_OUTER_LEFT to 3.6f, WAVE_INNER_RIGHT to 3.2f, WAVE_OUTER_RIGHT to 3.6f)
            .map { (d, w) -> PathParser().parsePathString(d).toPath() to w }
    }
    val pinPath = remember { PathParser().parsePathString(PIN).toPath().apply { fillType = PathFillType.EvenOdd } }
    Canvas(Modifier.size(width, height)) {
        val s = size.width / viewBox[2]
        scale(s, s, pivot = Offset.Zero) {
            translate(-viewBox[0], -viewBox[1]) {
                paths.forEach { (p, w) -> drawPath(p, amber, style = Stroke(width = w, cap = StrokeCap.Round)) }
                drawPath(pinPath, pin)
            }
        }
    }
}

/**
 * Logo SIGAP RI — Konsep C "Sinyal Siaga" (components/brand/Logo.jsx). SATU-SATUNYA tempat amber boleh dipakai.
 * Penyimpangan tercatat: tagline minimum 12 sp (sumber `max(11, h·0,3)`).
 */
@Composable
fun Logo(modifier: Modifier = Modifier, variant: LogoVariant = LogoVariant.Full, onDark: Boolean = false, height: Dp = 32.dp, tagline: Boolean = false) {
    val logo = LocalLogoColors.current
    val amberOnDark = logo.amberOnDark
    val pin = if (onDark) SigapComponentColors.LogoPinOnDark else logo.logoPin
    val amber = if (onDark) amberOnDark else logo.logoAmber
    val brand = stringResource(R.string.sigap_brand)
    val semantics = Modifier.clearAndSetSemantics {
        contentDescription = brand
        role = Role.Image
    }
    if (variant == LogoVariant.AppIcon) {
        Box(
            modifier.then(semantics).size(height).background(logo.logoTile, RoundedCornerShape(height * 0.22f)),
            contentAlignment = Alignment.Center,
        ) { LogoGlyph(logo.logoTileInk, amberOnDark, floatArrayOf(0f, 8f, 64f, 48f), height * 0.74f, height * 0.555f) }
        return
    }
    val mark: @Composable () -> Unit = { LogoGlyph(pin, amber, floatArrayOf(0f, 12f, 64f, 41f), height * 64f / 41f, height) }
    if (variant == LogoVariant.Mark) {
        Box(modifier.then(semantics)) { mark() }
        return
    }
    val density = LocalDensity.current
    val wordSize = with(density) { (height * 0.78f).toSp() }
    val tagSize = with(density) { maxOf(12.dp, height * 0.3f).toSp() }
    Row(modifier.then(semantics), horizontalArrangement = Arrangement.spacedBy(height * 0.3f), verticalAlignment = Alignment.CenterVertically) {
        if (variant == LogoVariant.Full) mark()
        Column(verticalArrangement = Arrangement.spacedBy(height * 0.1f)) {
            Text(
                buildAnnotatedString {
                    append(stringResource(R.string.sigap_brand_main) + " ")
                    withStyle(SpanStyle(color = amber)) { append(stringResource(R.string.sigap_brand_ri)) }
                },
                modifier = Modifier.semantics { iconGlyph = true },
                style = SigapTheme.typography.headlineL.copy(fontSize = wordSize, lineHeight = wordSize, fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.015).em),
                color = pin,
                maxLines = 1,
                softWrap = false,
            )
            if (tagline) {
                Text(
                    stringResource(R.string.sigap_tagline),
                    modifier = Modifier.semantics { iconGlyph = true },
                    style = SigapTheme.typography.bodyS.copy(fontSize = tagSize, lineHeight = tagSize * 1.2f),
                    color = if (onDark) SigapTheme.colors.navy200 else SigapTheme.colors.ink2,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

@SigapPreviews
@Composable
private fun LogoPreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Logo(height = 32.dp, tagline = true)
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Logo(variant = LogoVariant.Mark)
            Logo(variant = LogoVariant.Wordmark, height = 24.dp)
            Logo(variant = LogoVariant.AppIcon, height = 56.dp)
        }
        Box(Modifier.background(SigapTheme.colors.navy900).padding(12.dp)) { Logo(onDark = true, height = 28.dp) }
    }
}
