package id.sigapri.designsystem.component.incident

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapComponentColors
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

enum class MediaKind { Photo, Video }

/** Pola garis diagonal 135° (CSS `repeating-linear-gradient(135deg, a 0 w, b w 2w)`), dipakai placeholder & konten sensitif. */
fun DrawScope.stripes(a: Color, b: Color, band: Dp) {
    val w = band.toPx()
    drawRect(a)
    clipRect {
        val step = w * 2
        var x = -size.height
        while (x < size.width + size.height) {
            // Pita kedua (b) sejajar garis 135°: dari kiri-bawah ke kanan-atas.
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(x + w * 1.4142f, 0f)
                lineTo(x + w * 2.8284f, 0f)
                lineTo(x + w * 2.8284f - size.height, size.height)
                lineTo(x + w * 1.4142f - size.height, size.height)
                close()
            }
            drawPath(path, b)
            x += step * 1.4142f
        }
    }
}

/**
 * Pengaturan Privasi & konten "Selalu tampilkan" foto sensitif (settings.jsx). Default false: konten sensitif tetap
 * tertutup sampai diketuk ("Selalu sembunyikan" / "Tanya setiap kali").
 */
val LocalRevealSensitiveMedia = androidx.compose.runtime.staticCompositionLocalOf { false }

/**
 * Ubin media (components/incident/MediaTile.jsx). Konten sensitif tetap TERTUTUP pola garis gelap (bukan blur) sampai
 * diketuk. Placeholder bergaris bila belum ada gambar ([image] null). Video (fase 2) memakai lencana durasi.
 */
@Composable
fun MediaTile(
    modifier: Modifier = Modifier,
    kind: MediaKind = MediaKind.Photo,
    sensitive: Boolean = false,
    duration: String? = null,
    caption: String? = null,
    width: Dp = 120.dp,
    height: Dp = 120.dp,
    image: (@Composable () -> Unit)? = null,
    onOpen: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val revealByDefault = LocalRevealSensitiveMedia.current
    var revealed by rememberSaveable { mutableStateOf(revealByDefault) }
    val base = modifier.size(width, height).clip(SigapShapes.md)
    if (sensitive && !revealed) {
        val cd = stringResource(R.string.sigap_media_sensitive_cd)
        Column(
            base
                .drawBehind { stripes(SigapComponentColors.SensitiveStripeA, SigapComponentColors.SensitiveStripeB, 10.dp) }
                .semantics { contentDescription = cd }
                .clickable(role = Role.Button) { revealed = true }
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
        ) {
            Icon("visibility_off", size = 22.dp, tint = SigapComponentColors.OnOverlay)
            // Ubin berukuran tetap: pada skala font besar keterangan diklip dengan elipsis (disengaja, tercatat di
            // docs/visual-diff.md); teks lengkap tetap dibacakan lewat contentDescription.
            Text(
                stringResource(R.string.sigap_media_sensitive),
                modifier = Modifier.weight(1f, fill = false),
                style = SigapTheme.typography.labelM,
                color = SigapComponentColors.OnOverlay,
                textAlign = TextAlign.Center,
                overflow = TextOverflow.Ellipsis,
            )
        }
        return
    }
    val cd = caption ?: stringResource(if (kind == MediaKind.Video) R.string.sigap_media_video else R.string.sigap_media_photo)
    Box(
        base
            .then(if (image == null) Modifier.drawBehind { stripes(c.paper2, c.paper3, 10.dp) } else Modifier)
            .semantics { contentDescription = cd }
            .then(if (onOpen != null) Modifier.clickable(role = Role.Button, onClick = onOpen) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        if (image != null) image() else Icon(if (kind == MediaKind.Video) "videocam" else "image", size = 28.dp, tint = c.ink3)
        if (kind == MediaKind.Video) {
            Row(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .background(c.overlayStrong, SigapShapes.xs)
                    .padding(start = 3.dp, end = 6.dp, top = 2.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon("play_arrow", size = 14.dp, filled = true, tint = SigapComponentColors.OnOverlay)
                if (duration != null) {
                    Text(duration, style = SigapTheme.typography.labelM.copy(lineHeight = 15.sp), color = SigapComponentColors.OnOverlay)
                }
            }
        }
        if (caption != null && image == null) {
            Text(
                caption,
                Modifier.align(Alignment.TopStart).fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 6.dp),
                style = SigapTheme.typography.bodyS.copy(lineHeight = 15.sp),
                color = c.ink3,
            )
        }
    }
}

@SigapPreviews
@Composable
private fun MediaTilePreview() = SigapPreviewSurface {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MediaTile(caption = "16.10", width = 100.dp, height = 100.dp, onOpen = {})
        MediaTile(sensitive = true, width = 100.dp, height = 100.dp)
        MediaTile(kind = MediaKind.Video, duration = "0:15", width = 100.dp, height = 100.dp, onOpen = {})
    }
}

