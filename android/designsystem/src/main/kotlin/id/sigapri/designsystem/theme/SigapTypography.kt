package id.sigapri.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.theme.generated.SigapTokenTable

/** Plus Jakarta Sans — satu-satunya font aplikasi (design/tokens/fonts.css). Empat berat statis 400/600/700/800. */
val PlusJakartaSans: FontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans_regular, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans_semibold, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans_bold, FontWeight.Bold),
    Font(R.font.plus_jakarta_sans_extrabold, FontWeight.ExtraBold),
)

/**
 * Skala teks SIGAP RI dari `--type-*` (design/tokens/typography.css), dalam **sp**.
 * Minimum 12 sp, judul maksimum 22 sp (`headlineL`). `--type-display` (28) sengaja tidak diekspor:
 * hanya untuk poster/cetak (design/readme.md).
 */
@Immutable
class SigapTypography internal constructor(
    /** `--type-headline-l` 800 22/28 — judul layar penuh (onboarding, OTP, izin, sheet keputusan). */
    val headlineL: TextStyle,
    /** `--type-headline-m` 800 20/26 — judul Detail dan dokumen. */
    val headlineM: TextStyle,
    /** `--type-title-l` 800 18/24 — judul top app bar, nama profil, angka statistik. */
    val titleL: TextStyle,
    /** `--type-title-m` 700 16/22 — judul section/kartu. */
    val titleM: TextStyle,
    /** `--type-title-s` 700 14/20 — judul baris, tombol. */
    val titleS: TextStyle,
    /** `--type-body-l` 400 16/24 — isi input (wajib), paragraf ≤ 3 baris. */
    val bodyL: TextStyle,
    /** `--type-body-m` 400 14/20 — teks panjang. */
    val bodyM: TextStyle,
    /** `--type-body-s` 400 12/16 — metadata. */
    val bodyS: TextStyle,
    /** `--type-label-l` 600 14/20 — label. */
    val labelL: TextStyle,
    /** `--type-label-m` 600 12/16 — label kecil, label navigasi. */
    val labelM: TextStyle,
) {
    internal fun all(): Map<String, TextStyle> = mapOf(
        "--type-headline-l" to headlineL, "--type-headline-m" to headlineM,
        "--type-title-l" to titleL, "--type-title-m" to titleM, "--type-title-s" to titleS,
        "--type-body-l" to bodyL, "--type-body-m" to bodyM, "--type-body-s" to bodyS,
        "--type-label-l" to labelL, "--type-label-m" to labelM,
    )
}

private fun styleOf(token: String): TextStyle {
    val t = SigapTokenTable.typeStyles.getValue(token)
    return TextStyle(
        fontFamily = PlusJakartaSans,
        fontWeight = FontWeight(t.weight),
        fontSize = t.sizeSp.sp,
        lineHeight = t.lineHeightSp.sp,
        letterSpacing = 0.sp,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
        platformStyle = PlatformTextStyle(includeFontPadding = false),
    )
}

internal val DefaultSigapTypography: SigapTypography = SigapTypography(
    headlineL = styleOf("--type-headline-l"),
    headlineM = styleOf("--type-headline-m"),
    titleL = styleOf("--type-title-l"),
    titleM = styleOf("--type-title-m"),
    titleS = styleOf("--type-title-s"),
    bodyL = styleOf("--type-body-l"),
    bodyM = styleOf("--type-body-m"),
    bodyS = styleOf("--type-body-s"),
    labelL = styleOf("--type-label-l"),
    labelM = styleOf("--type-label-m"),
)

/** Pemetaan ke slot Material 3. Slot display dialiaskan ke headlineL karena display 28 tidak dipakai di aplikasi. */
internal fun SigapTypography.toMaterial(): Typography = Typography(
    displayLarge = headlineL, displayMedium = headlineL, displaySmall = headlineL,
    headlineLarge = headlineL, headlineMedium = headlineM, headlineSmall = titleL,
    titleLarge = titleL, titleMedium = titleM, titleSmall = titleS,
    bodyLarge = bodyL, bodyMedium = bodyM, bodySmall = bodyS,
    labelLarge = labelL, labelMedium = labelM, labelSmall = labelM,
)
