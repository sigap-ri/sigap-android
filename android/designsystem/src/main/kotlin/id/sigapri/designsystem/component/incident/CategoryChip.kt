package id.sigapri.designsystem.component.incident

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.colors
import id.sigapri.designsystem.model.label
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapComponentColors
import id.sigapri.designsystem.theme.SigapElevation
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.designsystem.theme.sigapShadow

/**
 * Filter chip kategori (components/incident/CategoryChip.jsx) — selalu ikon + label, tidak pernah warna saja.
 * Tampil 36 dp, area sentuh 48 dp. Terpilih = isi navy + teks `on-action` (bukan #FFFFFF; Keputusan #7),
 * titik kategori tetap berwarna dengan cincin putih. [onMap] menambah bayangan E1 (chip melayang di atas peta).
 * Tanpa [category]: chip biasa dengan [icon] opsional (berganti `check` saat terpilih), mis. "Riwayat".
 */
@Composable
fun CategoryChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    category: CategoryKey? = null,
    label: String? = null,
    icon: String? = null,
    onMap: Boolean = false,
    count: Int? = null,
) {
    val c = SigapTheme.colors
    val text = label ?: category?.label.orEmpty()
    val fg = if (selected) c.onAction else c.ink1
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .defaultMinSize(minHeight = 48.dp)
            .toggleable(value = selected, role = Role.Checkbox, onValueChange = { onClick() }, indication = null, interactionSource = interaction),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides fg) {
            Row(
                Modifier
                    .defaultMinSize(minHeight = 36.dp)
                    .then(if (onMap) Modifier.sigapShadow(SigapElevation.E1, SigapShapes.full) else Modifier)
                    .clip(SigapShapes.full)
                    .background(if (selected) c.navy800 else c.white)
                    .indication(interaction, LocalIndication.current)
                    .border(1.dp, if (selected) c.navy800 else c.line, SigapShapes.full)
                    .padding(start = if (category != null) 6.dp else 10.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (category != null) {
                    val cc = category.colors
                    Box(
                        Modifier
                            .size(24.dp)
                            .then(if (selected) Modifier.border(1.5.dp, SigapComponentColors.ChipDotRing, SigapShapes.full) else Modifier)
                            .background(cc.color, SigapShapes.full),
                        contentAlignment = Alignment.Center,
                    ) { Icon(category.icon, size = 16.dp, filled = true, tint = cc.on) }
                } else if (icon != null) {
                    Icon(if (selected) "check" else icon, size = 18.dp, tint = fg)
                }
                Text(text, style = SigapTheme.typography.labelL, color = fg)
                if (count != null) {
                    Text(
                        count.toString(),
                        Modifier.alpha(0.8f),
                        style = SigapTheme.typography.labelL.copy(fontWeight = FontWeight.Normal),
                        color = fg,
                    )
                }
            }
        }
    }
}

@SigapPreviews
@Composable
private fun CategoryChipPreview() = SigapPreviewSurface {
    FlowRow(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CategoryChip(selected = true, onClick = {}, category = CategoryKey.Flood, onMap = true)
        CategoryChip(selected = false, onClick = {}, category = CategoryKey.Fire, onMap = true)
        CategoryChip(selected = false, onClick = {}, category = CategoryKey.Road, count = 2)
        CategoryChip(selected = false, onClick = {}, label = "Riwayat", icon = "history", onMap = true)
        CategoryChip(selected = true, onClick = {}, label = "Riwayat", icon = "history")
    }
}
