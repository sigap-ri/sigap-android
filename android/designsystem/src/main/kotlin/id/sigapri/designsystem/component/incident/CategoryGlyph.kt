package id.sigapri.designsystem.component.incident

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.model.colors
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapComponentColors
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Ikon kategori bergaya status untuk daftar (components/incident/CategoryGlyph.jsx). Dekoratif — label kategori
 * selalu ditulis di sebelahnya. Belum terkonfirmasi = outline; Mereda = pudar 50%; Selesai = abu.
 */
@Composable
fun CategoryGlyph(
    category: CategoryKey,
    modifier: Modifier = Modifier,
    status: StatusKey = StatusKey.Active,
    size: Dp = 40.dp,
) {
    val c = category.colors
    val outline = status == StatusKey.SingleReport
    val resolved = status == StatusKey.Resolved
    val borderWidth = max(2, (size.value / 16f).roundToInt()).dp
    val fill = when {
        outline -> SigapTheme.colors.white
        resolved -> SigapTheme.colors.catResolved
        else -> c.color
    }
    val tint = when {
        outline -> c.ink
        resolved -> SigapComponentColors.ResolvedIcon
        else -> c.on
    }
    Box(
        modifier
            .size(size)
            .alpha(if (status == StatusKey.Monitoring) 0.5f else 1f)
            .background(fill, SigapShapes.full)
            .then(if (outline) Modifier.border(borderWidth, c.color, SigapShapes.full) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Icon(category.icon, size = (size.value * 0.55f).roundToInt().dp, filled = true, tint = tint)
    }
}

@SigapPreviews
@Composable
private fun CategoryGlyphPreview() = SigapPreviewSurface {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CategoryKey.entries.forEach { CategoryGlyph(it) }
    }
}
