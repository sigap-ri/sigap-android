package id.sigapri.designsystem.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.tween
import androidx.compose.runtime.staticCompositionLocalOf
import id.sigapri.designsystem.theme.generated.SigapTokenTable

/** Motion M3 standard tanpa bounce (design/tokens/spacing.css, guidelines/motion.html). */
object SigapMotion {
    /** `--dur-short` 150 ms — perubahan state */
    val durShort: Int = SigapTokenTable.durationsMs.getValue("--dur-short")
    /** `--dur-medium` 250 ms — pin terpilih, indikator nav */
    val durMedium: Int = SigapTokenTable.durationsMs.getValue("--dur-medium")
    /** `--dur-long` 350 ms — sheet */
    val durLong: Int = SigapTokenTable.durationsMs.getValue("--dur-long")
    /** `--ease-standard` cubic-bezier(.2,0,0,1) */
    val easeStandard: Easing = SigapTokenTable.easings.getValue("--ease-standard").let { CubicBezierEasing(it[0], it[1], it[2], it[3]) }
    /** `--state-pressed` 0.12 — state layer saat ditekan */
    val statePressed: Float = SigapTokenTable.numbers.getValue("--state-pressed")
    /** `--state-hover` 0.08 */
    val stateHover: Float = SigapTokenTable.numbers.getValue("--state-hover")

    fun <T> standard(durationMillis: Int = durShort): FiniteAnimationSpec<T> = tween(durationMillis, easing = easeStandard)
}

/**
 * Paksa mode kurangi-gerak (true) atau ikuti sistem (null). Dipakai uji screenshot agar animasi tak berujung
 * (Skeleton) tidak membuat hasil tidak deterministik.
 */
val LocalReduceMotion = staticCompositionLocalOf<Boolean?> { null }
