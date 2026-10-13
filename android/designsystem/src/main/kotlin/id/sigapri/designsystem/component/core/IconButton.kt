package id.sigapri.designsystem.component.core

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapElevation
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.designsystem.theme.sigapShadow

/** Varian IconButton (components/core/IconButton.jsx `ICONBTN_VARIANTS`). `Surface` untuk kontrol di atas peta. */
enum class IconButtonVariant { Standard, Filled, Tonal, Outlined, Surface }

/** Badge IconButton: angka, atau titik tanpa angka. */
sealed interface IconBadge {
    data class Count(val value: Int) : IconBadge
    data object Dot : IconBadge
}

/**
 * Tombol ikon bulat 48×48 dp (components/core/IconButton.jsx) — aksi app bar, kontrol peta, toggle ringkas.
 * [label] wajib: menjadi contentDescription.
 * Penyimpangan tercatat: teks badge 12 sp (sumber 10 px melanggar minimum 12 di design/readme.md).
 */
@Composable
fun IconButton(
    icon: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: IconButtonVariant = IconButtonVariant.Standard,
    selected: Boolean = false,
    enabled: Boolean = true,
    badge: IconBadge? = null,
    color: Color? = null,
) {
    val c = SigapTheme.colors
    val (bg, fg, bd) = when (variant) {
        IconButtonVariant.Standard -> Triple(Color.Transparent, c.ink2, Color.Transparent)
        IconButtonVariant.Filled -> Triple(c.navy800, c.onAction, c.navy800)
        IconButtonVariant.Tonal -> Triple(c.navy100, c.navy800, c.navy100)
        IconButtonVariant.Outlined -> Triple(c.white, c.navy800, c.lineStrong)
        IconButtonVariant.Surface -> Triple(c.white, c.ink1, c.white)
    }
    val content = if (!enabled) c.inkDisabled else color ?: fg
    Box(
        modifier = modifier
            .size(48.dp)
            .then(if (variant == IconButtonVariant.Surface) Modifier.sigapShadow(SigapElevation.E2, SigapShapes.full) else Modifier)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides content) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(SigapShapes.full)
                    .background(bg)
                    .border(1.dp, bd, SigapShapes.full)
                    .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, size = 24.dp, filled = selected, tint = content) }
        }
        if (badge != null) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-6).dp, y = 6.dp)
                    .defaultMinSize(minWidth = 16.dp, minHeight = 16.dp)
                    .background(c.navy800, SigapShapes.full)
                    .border(1.5.dp, c.white, SigapShapes.full)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (badge is IconBadge.Count) {
                    Text(
                        badge.value.toString(),
                        style = SigapTheme.typography.labelM.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold),
                        color = c.onAction,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@SigapPreviews
@Composable
private fun IconButtonPreview() = SigapPreviewSurface {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton("arrow_back", "Kembali", {})
        IconButton("notifications", "Notifikasi", {}, variant = IconButtonVariant.Surface, badge = IconBadge.Count(3))
        IconButton("my_location", "Lokasi saya", {}, variant = IconButtonVariant.Surface)
        IconButton("add", "Tambah", {}, variant = IconButtonVariant.Filled)
        IconButton("close", "Tutup", {}, variant = IconButtonVariant.Tonal, badge = IconBadge.Dot)
        IconButton("share", "Bagikan", {}, variant = IconButtonVariant.Outlined, enabled = false)
    }
}
