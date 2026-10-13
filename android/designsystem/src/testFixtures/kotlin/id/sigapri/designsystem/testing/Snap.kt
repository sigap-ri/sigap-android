package id.sigapri.designsystem.testing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import id.sigapri.designsystem.theme.LocalReduceMotion
import id.sigapri.designsystem.theme.SigapTheme

/** Varian tampilan yang wajib untuk setiap komponen/layar: terang, gelap, dan skala font. */
enum class SnapVariant(val suffix: String, val dark: Boolean, val fontScale: Float) {
    Light("terang", false, 1f),
    Dark("gelap", true, 1f),
    Font13("font13", false, 1.3f),
    Font20("font20", false, 2.0f),
    ;
}

const val SNAP_TAG = "sigap-snap"

/** Menyusun [content] di dalam [SigapTheme] sesuai [variant] (tanpa memotret). */
fun ComposeContentTestRule.setSigapContent(variant: SnapVariant, padded: Boolean = true, content: @Composable () -> Unit) {
    setContent {
        val base = LocalDensity.current
        CompositionLocalProvider(
            LocalDensity provides Density(base.density, variant.fontScale),
            LocalReduceMotion provides true,
        ) {
            SigapTheme(darkTheme = variant.dark) {
                Box(
                    Modifier
                        .testTag(SNAP_TAG)
                        .fillMaxWidth()
                        .background(SigapTheme.colors.surfaceApp)
                        .then(if (padded) Modifier.padding(16.dp) else Modifier),
                ) { content() }
            }
        }
    }
}

/** Menyusun lalu merekam/membandingkan PNG di src/test/screenshots (hanya area konten, bukan seluruh jendela). */
fun ComposeContentTestRule.snap(name: String, variant: SnapVariant, padded: Boolean = true, content: @Composable () -> Unit) {
    setSigapContent(variant, padded, content)
    onNodeWithTag(SNAP_TAG).captureRoboImage("src/test/screenshots/${name}_${variant.suffix}.png")
}
