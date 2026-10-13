package id.sigapri.designsystem.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Penanda di semantics bila sebuah label komponen meluber (tidak muat dan tidak boleh di-ellipsis, mis. label
 * tombol). Uji semantics Tahap 2/8 memastikan tidak ada node dengan penanda ini di fontScale 1,0/1,3/2,0.
 */
val LabelOverflow = SemanticsPropertyKey<Boolean>("SigapLabelOverflow")
var SemanticsPropertyReceiver.labelOverflow by LabelOverflow

/**
 * Teks label yang tidak pernah di-ellipsis: membungkus sampai [maxLines], dan bila tetap tidak muat menandai
 * [LabelOverflow] di semantics (Button.prompt.md: "Labels never truncate — fix the copy, not hide it").
 */
@Composable
internal fun OverflowAwareText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 2,
) {
    var overflow by remember(text) { mutableStateOf(false) }
    Text(
        text = text,
        modifier = modifier.semantics { if (overflow) labelOverflow = true },
        style = style,
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Visible,
        textAlign = TextAlign.Center,
        onTextLayout = { overflow = it.hasVisualOverflow },
    )
}

/** Border putus-putus (CSS `1px dashed`), mengikuti bentuk pill/rounded-rect dengan radius [cornerRadius]. */
internal fun Modifier.dashedBorder(
    width: Dp,
    color: Color,
    cornerRadius: Dp,
    dash: Dp = 3.dp,
    gap: Dp = 3.dp,
): Modifier = drawWithContent {
    drawContent()
    val stroke = width.toPx()
    val radius = cornerRadius.toPx().coerceAtMost(size.minDimension / 2)
    drawRoundRect(
        color = color,
        topLeft = Offset(stroke / 2, stroke / 2),
        size = Size(size.width - stroke, size.height - stroke),
        cornerRadius = CornerRadius(radius, radius),
        style = Stroke(width = stroke, pathEffect = PathEffect.dashPathEffect(floatArrayOf(dash.toPx(), gap.toPx()))),
    )
}
