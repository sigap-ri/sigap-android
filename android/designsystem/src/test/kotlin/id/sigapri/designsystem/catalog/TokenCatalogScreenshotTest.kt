package id.sigapri.designsystem.catalog

import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.sigapri.designsystem.testing.SnapVariant
import id.sigapri.designsystem.testing.snap
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Katalog token Tahap 1 di tiga varian wajib (terang, gelap, fontScale 1,3). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xxhdpi")
class TokenCatalogScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = "w360dp-h2000dp-xxhdpi")
    fun warnaTerang() = compose.snap("token_warna", SnapVariant.Light) { CatalogColors() }

    @Test
    @Config(qualifiers = "w360dp-h2000dp-xxhdpi")
    fun warnaGelap() = compose.snap("token_warna", SnapVariant.Dark) { CatalogColors() }

    @Test
    fun tipografiTerang() = compose.snap("token_tipografi", SnapVariant.Light) { CatalogTypography() }

    @Test
    fun tipografiGelap() = compose.snap("token_tipografi", SnapVariant.Dark) { CatalogTypography() }

    @Test
    @Config(qualifiers = "w360dp-h1100dp-xxhdpi")
    fun tipografiFont13() = compose.snap("token_tipografi", SnapVariant.Font13) { CatalogTypography() }

    @Test
    fun spacingRadiusElevasiIkonTerang() = compose.snap("token_bentuk", SnapVariant.Light) { BentukDanIkon() }

    @Test
    fun spacingRadiusElevasiIkonGelap() = compose.snap("token_bentuk", SnapVariant.Dark) { BentukDanIkon() }

    @Test
    fun spacingRadiusElevasiIkonFont13() = compose.snap("token_bentuk", SnapVariant.Font13) { BentukDanIkon() }
}

@androidx.compose.runtime.Composable
private fun BentukDanIkon() {
    androidx.compose.foundation.layout.Column(
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(id.sigapri.designsystem.theme.SigapDimens.space6),
    ) {
        CatalogSpacing()
        CatalogRadius()
        CatalogElevation()
        CatalogIcons()
    }
}
