package id.sigapri.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.theme.generated.SigapTokenTable

private fun radius(token: String): Dp = SigapTokenTable.dimensionsDp.getValue(token).dp

/**
 * Radius dari design/tokens/spacing.css. Pemakaian (design/readme.md): tombol & chip pill, kartu 16, media 12,
 * snackbar 8, bottom sheet 28 (atas), FAB 16; xs 4 untuk tag.
 */
object SigapShapes {
    /** `--radius-xs` 4 dp */
    val radiusXs: Dp = radius("--radius-xs")
    /** `--radius-sm` 8 dp */
    val radiusSm: Dp = radius("--radius-sm")
    /** `--radius-md` 12 dp */
    val radiusMd: Dp = radius("--radius-md")
    /** `--radius-lg` 16 dp */
    val radiusLg: Dp = radius("--radius-lg")
    /** `--radius-xl` 28 dp */
    val radiusXl: Dp = radius("--radius-xl")

    val xs: RoundedCornerShape = RoundedCornerShape(radiusXs)
    val sm: RoundedCornerShape = RoundedCornerShape(radiusSm)
    val md: RoundedCornerShape = RoundedCornerShape(radiusMd)
    val lg: RoundedCornerShape = RoundedCornerShape(radiusLg)
    val xl: RoundedCornerShape = RoundedCornerShape(radiusXl)

    /** `--radius-full` (999 px di CSS) = pill. */
    val full: RoundedCornerShape = RoundedCornerShape(percent = 50)

    /** Bottom sheet: sudut atas 28. */
    val sheetTop: RoundedCornerShape =
        RoundedCornerShape(topStart = radiusXl, topEnd = radiusXl, bottomStart = 0.dp, bottomEnd = 0.dp)

    internal val material: Shapes = Shapes(extraSmall = xs, small = sm, medium = md, large = lg, extraLarge = xl)
}
