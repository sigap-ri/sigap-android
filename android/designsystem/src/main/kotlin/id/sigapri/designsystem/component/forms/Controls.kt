package id.sigapri.designsystem.component.forms

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapComponentColors
import id.sigapri.designsystem.theme.SigapElevation
import id.sigapri.designsystem.theme.SigapMotion
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.designsystem.theme.sigapShadow
import kotlin.math.roundToInt

/**
 * Sakelar (components/forms/Switch.jsx): track 52×32, thumb 16 (mati) → 24 + centang (nyala), animasi 250 ms.
 * Tanpa [label]: sakelar polos 48×48. Dengan label: baris penuh tinggi minimum 56 dp, seluruh baris dapat disentuh.
 */
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    description: String? = null,
    enabled: Boolean = true,
) {
    val c = SigapTheme.colors
    val toggle = Modifier.toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
    if (label == null) {
        Box(modifier.defaultMinSize(48.dp, 48.dp).clip(SigapShapes.full).then(toggle), contentAlignment = Alignment.Center) {
            SwitchTrack(checked, enabled)
        }
        return
    }
    Row(
        modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).then(toggle).padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = SigapTheme.typography.titleS, color = c.ink1)
            if (description != null) Text(description, style = SigapTheme.typography.bodyS, color = c.ink3)
        }
        SwitchTrack(checked, enabled)
    }
}

@Composable
private fun SwitchTrack(on: Boolean, enabled: Boolean) {
    val c = SigapTheme.colors
    val spec = SigapMotion.standard<androidx.compose.ui.unit.Dp>(SigapMotion.durMedium)
    val thumb by animateDpAsState(if (on) 24.dp else 16.dp, spec, label = "thumbSize")
    val left by animateDpAsState(if (on) 22.dp else 6.dp, spec, label = "thumbLeft")
    val track by animateColorAsState(if (on) c.navy800 else c.paper2, SigapMotion.standard(SigapMotion.durMedium), label = "track")
    Box(
        Modifier
            .size(width = 52.dp, height = 32.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .background(track, SigapShapes.full)
            .border(2.dp, if (on) c.navy800 else c.lineStrong, SigapShapes.full),
    ) {
        // Posisi `left` di CSS diukur dari tepi luar track (termasuk border 2 dp).
        Box(
            Modifier
                .offset { IntOffset((left - 2.dp).roundToPx(), 0) }
                .align(Alignment.CenterStart)
                .size(thumb)
                .background(if (on) c.onAction else c.ink3, SigapShapes.full),
            contentAlignment = Alignment.Center,
        ) { if (on) Icon("check", size = 16.dp, weight = 600, tint = c.navy800) }
    }
}

/** Tanda pada slider: nilai + label (mis. 500 → "500 m"). */
@Immutable
data class SliderMark(val value: Float, val label: String)

/**
 * Slider (components/forms/Slider.jsx) untuk rentang angka, mis. radius Area Pantau 500 m–3 km langkah 500.
 * Area sentuh 48 dp, rail 4 dp, thumb 20 dp dengan halo putih 4 dp + E1. Nilai dibulatkan ke [step].
 */
@Composable
fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    min: Float = 0f,
    max: Float = 100f,
    step: Float = 1f,
    marks: List<SliderMark> = emptyList(),
    format: (Float) -> String = { it.roundToInt().toString() },
) {
    val c = SigapTheme.colors
    fun snap(v: Float): Float = (((v.coerceIn(min, max) - min) / step).roundToInt() * step + min).coerceIn(min, max)
    val fraction = ((value - min) / (max - min)).coerceIn(0f, 1f)
    val shown = format(value)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (label != null) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, style = SigapTheme.typography.titleS, color = c.ink1)
                Text(shown, style = SigapTheme.typography.titleS.copy(fontWeight = FontWeight.ExtraBold), color = c.navy800)
            }
        }
        BoxWithConstraints(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp)
                .height(48.dp)
                .semantics {
                    if (label != null) contentDescription = label
                    stateDescription = shown
                    progressBarRangeInfo = ProgressBarRangeInfo(value, min..max, steps = ((max - min) / step).roundToInt() - 1)
                    setProgress { target -> onValueChange(snap(target)); true }
                },
        ) {
            val widthPx = constraints.maxWidth.toFloat()
            val width = maxWidth
            Box(
                Modifier
                    .matchParentSize()
                    .pointerInput(min, max, step, widthPx) {
                        detectTapGestures { onValueChange(snap(min + it.x / widthPx * (max - min))) }
                    }
                    .pointerInput(min, max, step, widthPx) {
                        detectHorizontalDragGestures { change, _ -> onValueChange(snap(min + change.position.x / widthPx * (max - min))) }
                    },
            )
            Box(Modifier.offset(y = 22.dp).fillMaxWidth().height(4.dp).background(c.navy100, SigapShapes.full))
            Box(Modifier.offset(y = 22.dp).width(width * fraction).height(4.dp).background(c.navy800, SigapShapes.full))
            marks.forEach { m ->
                val p = ((m.value - min) / (max - min)).coerceIn(0f, 1f)
                Box(
                    Modifier
                        .offset(x = width * p - 2.dp, y = 22.dp)
                        .size(4.dp)
                        .background(if (m.value <= value) SigapComponentColors.SliderTickOnTrack else c.navy600, SigapShapes.full),
                )
            }
            // Thumb 20 dp navy + halo putih 4 dp di luarnya (CSS: box-shadow 0 0 0 4px white, elev-1) = 28 dp.
            Box(
                Modifier
                    .offset(x = width * fraction - 14.dp, y = 10.dp)
                    .size(28.dp)
                    .sigapShadow(SigapElevation.E1, SigapShapes.full)
                    .background(c.white, SigapShapes.full)
                    .padding(4.dp)
                    .background(c.navy800, SigapShapes.full),
            )
        }
        if (marks.isNotEmpty()) {
            val bodyS = SigapTheme.typography.bodyS
            // Label tanda diposisikan seperti sumber (0% → geser 10%, 100% → geser 90%, lainnya di tengah).
            // Tambahan: label yang akan bertabrakan pada skala font besar disembunyikan; label pertama & terakhir
            // diutamakan (docs/visual-diff.md).
            Layout(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                content = {
                    marks.forEach { m ->
                        val current = m.value == value
                        Text(
                            m.label,
                            style = bodyS.copy(fontWeight = if (current) FontWeight.Bold else FontWeight.Normal),
                            color = if (current) c.ink1 else c.ink3,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                },
            ) { measurables, constraints ->
                val width = constraints.maxWidth
                val placeables = measurables.map { it.measure(Constraints()) }
                val xs = marks.mapIndexed { i, m ->
                    val p = ((m.value - min) / (max - min)).coerceIn(0f, 1f)
                    val anchor = when (p) { 0f -> 0.1f; 1f -> 0.9f; else -> 0.5f }
                    (width * p).roundToInt() - (placeables[i].width * anchor).roundToInt()
                }
                val gap = 8.dp.roundToPx()
                val order = (listOf(0, marks.lastIndex) + (1 until marks.lastIndex)).distinct()
                val accepted = mutableListOf<Int>()
                order.forEach { i ->
                    val l = xs[i]
                    val r = xs[i] + placeables[i].width
                    if (accepted.none { j -> l < xs[j] + placeables[j].width + gap && r + gap > xs[j] }) accepted += i
                }
                val height = placeables.maxOfOrNull { it.height } ?: 0
                layout(width, height) { accepted.forEach { i -> placeables[i].place(xs[i], 0) } }
            }
        }
    }
}

/**
 * Opsi radio (components/forms/RadioOption.jsx): baris kartu tinggi minimum 56, terpilih = border navy 1,5 + latar
 * navy-50; nonaktif = opasitas 0,55. Slot [trailing] opsional (mis. glyph kategori).
 */
@Composable
fun RadioOption(
    label: String,
    selected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    trailing: (@Composable () -> Unit)? = null,
) {
    val c = SigapTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .alpha(if (enabled) 1f else 0.55f)
            .clip(SigapShapes.md)
            .background(if (selected) c.navy50 else c.white)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) c.navy800 else c.line, SigapShapes.md)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(20.dp).border(2.dp, if (selected) c.navy800 else c.ink3, SigapShapes.full),
            contentAlignment = Alignment.Center,
        ) { if (selected) Box(Modifier.size(10.dp).background(c.navy800, SigapShapes.full)) }
        // Label + trailing dalam FlowRow: bila tidak muat berdampingan, trailing turun ke bawah label
        // (mencegah label patah di tengah kata pada skala font besar).
        FlowRow(
            Modifier.weight(1f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(6.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.padding(end = if (trailing != null) 8.dp else 0.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(label, style = SigapTheme.typography.titleS, color = c.ink1)
                if (description != null) Text(description, style = SigapTheme.typography.bodyS, color = c.ink2)
            }
            trailing?.invoke()
        }
    }
}

@SigapPreviews
@Composable
private fun ControlsPreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Switch(true, {}, label = "Unggah hanya via Wi-Fi")
        Switch(false, {}, label = "Tampilkan sebagai Anonim")
        Slider(
            1000f, {}, label = "Radius", min = 500f, max = 3000f, step = 500f,
            marks = listOf(SliderMark(500f, "500 m"), SliderMark(3000f, "3 km")),
            format = { v -> if (v < 1000f) "${v.roundToInt()} m" else (v / 1000f).toString().removeSuffix(".0").replace('.', ',') + " km" },
        )
        RadioOption("Berlangsung", selected = true, onSelect = {})
        RadioOption("Mereda", selected = false, onSelect = {})
    }
}

