package id.sigapri.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.lightColorScheme

/**
 * ColorScheme Material 3 yang disusun MANUAL dari token (CLAUDE.md: jangan dihitung otomatis). Semua slot diisi
 * eksplisit — karena itu builder terang dipakai untuk kedua tema (tidak ada default yang tersisa); nilainya
 * berasal dari [SigapColors] terang atau gelap. Diuji `M3SlotsTest` (tidak ada ungu bawaan Material).
 * Komponen SIGAP membaca [SigapColors] langsung; skema ini untuk komponen Material yang terpakai tidak langsung.
 * Pemetaan: docs/frontend-plan.md §1.1.
 */
internal fun sigapColorScheme(c: SigapColors): ColorScheme = lightColorScheme(
    primary = c.actionPrimary,
    onPrimary = c.onAction,
    primaryContainer = c.actionTonal,
    onPrimaryContainer = c.navy800,
    inversePrimary = c.navy200,
    secondary = c.navy700,
    onSecondary = c.onAction,
    secondaryContainer = c.navy100,
    onSecondaryContainer = c.navy800,
    tertiary = c.navy600,
    onTertiary = c.onAction,
    tertiaryContainer = c.navy50,
    onTertiaryContainer = c.navy800,
    background = c.surfaceApp,
    onBackground = c.textPrimary,
    surface = c.surfaceCard,
    onSurface = c.textPrimary,
    surfaceVariant = c.paper2,
    onSurfaceVariant = c.textSecondary,
    surfaceTint = c.surfaceCard,
    inverseSurface = c.surfaceInverse,
    inverseOnSurface = c.textOnInverse,
    error = c.error,
    onError = c.onAction,
    errorContainer = c.errorSoft,
    onErrorContainer = c.error,
    outline = c.lineStrong,
    outlineVariant = c.line,
    scrim = c.scrim,
    surfaceBright = c.surfaceCard,
    surfaceContainer = c.paper2,
    surfaceContainerHigh = c.paper2,
    surfaceContainerHighest = c.paper3,
    surfaceContainerLow = c.paper,
    surfaceContainerLowest = c.white,
    surfaceDim = c.paper2,
    primaryFixed = c.navy100,
    primaryFixedDim = c.navy200,
    onPrimaryFixed = c.navy800,
    onPrimaryFixedVariant = c.navy700,
    secondaryFixed = c.navy100,
    secondaryFixedDim = c.navy200,
    onSecondaryFixed = c.navy800,
    onSecondaryFixedVariant = c.navy700,
    tertiaryFixed = c.navy50,
    tertiaryFixedDim = c.navy100,
    onTertiaryFixed = c.navy800,
    onTertiaryFixedVariant = c.navy700,
)
