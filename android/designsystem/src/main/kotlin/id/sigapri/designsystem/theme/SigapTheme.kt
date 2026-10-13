package id.sigapri.designsystem.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf

val LocalSigapColors = staticCompositionLocalOf { LightSigapColors }
val LocalSigapTypography = staticCompositionLocalOf { DefaultSigapTypography }
val LocalSigapDarkTheme = staticCompositionLocalOf { false }
internal val LocalLogoColors = staticCompositionLocalOf { LightLogoColors }

/** Akses token tema dari composable: `SigapTheme.colors.navy800`, `SigapTheme.typography.titleM`, … */
object SigapTheme {
    val colors: SigapColors
        @Composable @ReadOnlyComposable
        get() = LocalSigapColors.current

    val typography: SigapTypography
        @Composable @ReadOnlyComposable
        get() = LocalSigapTypography.current

    /** True bila tema gelap aktif (blok `[data-theme="dark"]`). */
    val isDark: Boolean
        @Composable @ReadOnlyComposable
        get() = LocalSigapDarkTheme.current
}

/**
 * Tema SIGAP RI: warna terang/gelap dari design/tokens/colors.css (gelap dibuat manual dari `[data-theme="dark"]`),
 * Plus Jakarta Sans dalam sp, bentuk, motion, dan state layer 12% ([SigapIndication]) menggantikan ripple.
 */
@Composable
fun SigapTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkSigapColors else LightSigapColors
    val logo = if (darkTheme) DarkLogoColors else LightLogoColors
    val typography = DefaultSigapTypography
    MaterialTheme(
        colorScheme = sigapColorScheme(colors),
        typography = typography.toMaterial(),
        shapes = SigapShapes.material,
    ) {
        // Disediakan DI DALAM MaterialTheme supaya menimpa ripple bawaan Material.
        CompositionLocalProvider(
            LocalSigapColors provides colors,
            LocalSigapTypography provides typography,
            LocalSigapDarkTheme provides darkTheme,
            LocalLogoColors provides logo,
            LocalIndication provides SigapIndication,
            LocalContentColor provides colors.textPrimary,
            LocalTextStyle provides typography.bodyM,
            LocalTextSelectionColors provides TextSelectionColors(
                handleColor = colors.actionPrimary,
                backgroundColor = colors.navy200,
            ),
            content = content,
        )
    }
}
