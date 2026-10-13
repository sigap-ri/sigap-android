package id.sigapri.designsystem.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.theme.generated.SigapTokenTable

private fun dim(token: String): Dp = SigapTokenTable.dimensionsDp.getValue(token).dp

/** Spacing basis 4 dp dan ukuran tetap dari design/tokens/spacing.css. Tidak ada `--space-7`/`--space-9` di sumber. */
object SigapDimens {
    /** `--space-1` 4 dp */
    val space1: Dp = dim("--space-1")
    /** `--space-2` 8 dp */
    val space2: Dp = dim("--space-2")
    /** `--space-3` 12 dp */
    val space3: Dp = dim("--space-3")
    /** `--space-4` 16 dp */
    val space4: Dp = dim("--space-4")
    /** `--space-5` 20 dp */
    val space5: Dp = dim("--space-5")
    /** `--space-6` 24 dp — jarak antar-section di Detail */
    val space6: Dp = dim("--space-6")
    /** `--space-8` 32 dp */
    val space8: Dp = dim("--space-8")
    /** `--space-10` 40 dp */
    val space10: Dp = dim("--space-10")
    /** `--screen-margin` 16 dp */
    val screenMargin: Dp = dim("--screen-margin")
    /** `--touch-min` 48 dp — target sentuh minimum */
    val touchMin: Dp = dim("--touch-min")
}
