package id.sigapri.designsystem.theme

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.theme.generated.ShadowLayerToken
import id.sigapri.designsystem.theme.generated.SigapTokenTable

/**
 * Elevasi `--elev-*` (box-shadow berlapis, tint navy). **Hanya** untuk elemen yang melayang di atas peta
 * (design/readme.md, guidelines/elevation.html): E1 chip peta, E2 pin & tombol peta, E3 FAB & snackbar, Sheet.
 * Kartu di atas latar kertas memakai border 1 dp, bukan bayangan.
 */
enum class SigapElevation(internal val token: String) {
    E1("--elev-1"),
    E2("--elev-2"),
    E3("--elev-3"),
    Sheet("--elev-sheet"),
    ;

    internal val layers: List<ShadowLayerToken> get() = SigapTokenTable.shadows.getValue(token)
}

/** Menggambar setiap lapis box-shadow CSS persis (offset, blur, spread, warna) di belakang [shape]. */
fun Modifier.sigapShadow(elevation: SigapElevation, shape: Shape): Modifier =
    elevation.layers.fold(this) { acc, layer ->
        acc.dropShadow(
            shape = shape,
            shadow = Shadow(
                radius = layer.blur.dp,
                color = layer.color,
                spread = layer.spread.dp,
                offset = DpOffset(layer.offsetX.dp, layer.offsetY.dp),
            ),
        )
    }
