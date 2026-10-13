package id.sigapri.designsystem.component.core

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.sigapri.designsystem.component.OverflowAwareText
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/** Varian tombol (components/core/Button.jsx `BTN_VARIANTS`). */
enum class ButtonVariant { Primary, Secondary, Tonal, Text }

/** `md` 48 dp; `lg` 56 dp untuk pilihan di bottom sheet ("Masih terjadi" / "Sudah selesai"). */
enum class ButtonSize { Md, Lg }

/**
 * Tombol pill (components/core/Button.jsx). Satu aksi utama per layar memakai [ButtonVariant.Primary].
 * - Tinggi minimum 48/56 dp; padding samping md 24 (18 bila berikon), lg 28 (22 bila berikon), text 12.
 * - Label 14/16 sp bold, tidak pernah di-ellipsis: boleh membungkus 2 baris pada skala font besar
 *   (guidelines/accessibility.html); bila tetap tidak muat, semantics menandai `LabelOverflow`.
 * - Ditekan = state layer 12% warna isi ([id.sigapri.designsystem.theme.SigapIndication]). Tanpa bayangan.
 * - Jangan pernah berwarna amber/oranye/kuning.
 */
@Composable
fun Button(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant = ButtonVariant.Primary,
    size: ButtonSize = ButtonSize.Md,
    icon: String? = null,
    trailingIcon: String? = null,
    fullWidth: Boolean = false,
    enabled: Boolean = true,
    /** Default 2 (guidelines/accessibility.html). Hanya tombol lebar penuh dengan copy panjang dari design yang boleh 3. */
    maxLines: Int = 2,
    /** Aksi merusak varian teks berwarna `--error` (watch-areas.jsx "Hapus": `color: var(--error)`). */
    danger: Boolean = false,
) {
    val c = SigapTheme.colors
    val (bg, fg, bd) = when {
        !enabled && variant == ButtonVariant.Text -> Triple(Color.Transparent, c.inkDisabled, Color.Transparent)
        !enabled -> Triple(c.paper2, c.inkDisabled, c.paper2)
        danger && variant == ButtonVariant.Text -> Triple(Color.Transparent, c.error, Color.Transparent)
        variant == ButtonVariant.Primary -> Triple(c.actionPrimary, c.onAction, c.actionPrimary)
        variant == ButtonVariant.Secondary -> Triple(c.white, c.navy800, c.navy800)
        variant == ButtonVariant.Tonal -> Triple(c.navy100, c.navy800, c.navy100)
        else -> Triple(Color.Transparent, c.navy800, Color.Transparent)
    }
    val lg = size == ButtonSize.Lg
    val hasIcon = icon != null || trailingIcon != null
    val horizontal = when {
        variant == ButtonVariant.Text -> 12.dp
        lg -> if (hasIcon) 22.dp else 28.dp
        else -> if (hasIcon) 18.dp else 24.dp
    }
    val labelStyle = if (lg) {
        SigapTheme.typography.titleM.copy(lineHeight = 20.sp)
    } else {
        SigapTheme.typography.titleS
    }
    val iconSize = if (lg) 20.dp else 18.dp
    CompositionLocalProvider(LocalContentColor provides fg) {
        Row(
            modifier = modifier
                .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
                .defaultMinSize(minHeight = if (lg) 56.dp else 48.dp)
                .clip(SigapShapes.full)
                .background(bg)
                .border(1.5.dp, bd, SigapShapes.full)
                .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                .padding(PaddingValues(horizontal = horizontal, vertical = 6.dp)),
            horizontalArrangement = Arrangement.spacedBy(if (hasIcon) 7.dp else 8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, size = iconSize, tint = fg)
            OverflowAwareText(label, style = labelStyle, color = fg, maxLines = maxLines)
            if (trailingIcon != null) Icon(trailingIcon, size = iconSize, tint = fg)
        }
    }
}

/**
 * Dua tombol dalam satu baris (tambahan design system — mencegah label terpotong seperti di
 * design/uploads/pasted-*.png). Bila lebar alami keduanya muat, tampil berdampingan: [secondary] selebar isinya,
 * [primary] mengisi sisa. Bila tidak muat, menumpuk penuh lebar dengan [primary] di atas
 * (Button.prompt.md: "…or stack the buttons vertically").
 */
@Composable
fun ButtonRow(
    secondary: @Composable () -> Unit,
    primary: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    gap: androidx.compose.ui.unit.Dp = SigapDimens.space2,
) {
    Layout(contents = listOf(secondary, primary), modifier = modifier) { (secondaryM, primaryM), constraints ->
        val s = secondaryM.first()
        val p = primaryM.first()
        val gapPx = gap.roundToPx()
        val maxW = constraints.maxWidth
        val sNatural = s.maxIntrinsicWidth(constraints.maxHeight)
        val pNatural = p.maxIntrinsicWidth(constraints.maxHeight)
        if (constraints.hasBoundedWidth && sNatural + gapPx + pNatural <= maxW) {
            val sp = s.measure(Constraints(minWidth = sNatural, maxWidth = sNatural))
            val pw = maxW - sNatural - gapPx
            val pp = p.measure(Constraints(minWidth = pw, maxWidth = pw))
            val h = maxOf(sp.height, pp.height)
            layout(maxW, h) {
                sp.placeRelative(0, (h - sp.height) / 2)
                pp.placeRelative(sNatural + gapPx, (h - pp.height) / 2)
            }
        } else {
            val full = Constraints(minWidth = maxW, maxWidth = maxW)
            val pp = p.measure(full)
            val sp = s.measure(full)
            layout(maxW, pp.height + gapPx + sp.height) {
                pp.placeRelative(0, 0)
                sp.placeRelative(0, pp.height + gapPx)
            }
        }
    }
}

@SigapPreviews
@Composable
private fun ButtonPreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button("Saya melihat ini", {}, icon = "visibility", fullWidth = true)
        Button("Ikuti", {}, variant = ButtonVariant.Secondary, icon = "notifications")
        Button("Lihat semua 23 laporan", {}, variant = ButtonVariant.Tonal)
        Button("Lewati", {}, variant = ButtonVariant.Text)
        Button("Masih terjadi", {}, size = ButtonSize.Lg, fullWidth = true)
        Button("Kirim Laporan", {}, enabled = false, fullWidth = true)
        ButtonRow(
            secondary = { Button("Ikuti", {}, variant = ButtonVariant.Secondary, icon = "notifications") },
            primary = { Button("Kamu sudah mengonfirmasi", {}, variant = ButtonVariant.Tonal, icon = "check") },
        )
    }
}
