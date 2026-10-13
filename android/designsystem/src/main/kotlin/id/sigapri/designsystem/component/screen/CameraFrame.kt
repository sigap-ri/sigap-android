package id.sigapri.designsystem.component.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.component.core.IconButton
import id.sigapri.designsystem.component.incident.stripes
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapComponentColors
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/**
 * Bingkai layar kamera mode foto (ui_kits/android/capture.jsx `CameraScreen`, foto saja — Keputusan tambahan #2):
 * pratinjau [preview] penuh layar, bar atas (tutup · "Lokasi & waktu ikut tersimpan" · lampu kilat), catatan privasi,
 * "Foto N dari 3", lalu galeri · rana 72 dp · ganti kamera. Palet gelap kamera dari [SigapComponentColors].
 */
@Composable
fun CameraFrame(
    photoNumber: Int,
    onClose: () -> Unit,
    onShutter: () -> Unit,
    onGallery: () -> Unit,
    onSwitchCamera: () -> Unit,
    onToggleFlash: () -> Unit,
    modifier: Modifier = Modifier,
    maxPhotos: Int = 3,
    flashOn: Boolean = false,
    shutterEnabled: Boolean = true,
    switchEnabled: Boolean = true,
    preview: @Composable BoxScope.() -> Unit = { CameraPreviewPlaceholder() },
) {
    val fg = SigapComponentColors.CameraForeground
    Box(modifier.fillMaxSize().background(SigapComponentColors.CameraBackground)) {
        preview()
        Column(Modifier.fillMaxSize()) {
            Row(
                Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton("close", stringResource(R.string.sigap_camera_close), onClose, color = fg)
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Row(
                        Modifier
                            .defaultMinSize(minHeight = 28.dp)
                            .background(SigapComponentColors.CameraChip, SigapShapes.full)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon("gps_fixed", size = 14.dp, tint = fg)
                        Text(stringResource(R.string.sigap_camera_location_saved), style = SigapTheme.typography.labelM, color = fg)
                    }
                }
                IconButton(if (flashOn) "flash_on" else "flash_off", stringResource(R.string.sigap_camera_flash), onToggleFlash, color = fg)
            }
            Spacer(Modifier.weight(1f))
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(SigapComponentColors.CameraScrimClear, SigapComponentColors.CameraScrim)))
                    .navigationBarsPadding()
                    .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().background(SigapComponentColors.CameraNote, SigapShapes.md).padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon("privacy_tip", size = 18.dp, tint = fg)
                    Text(stringResource(R.string.sigap_camera_privacy), style = SigapTheme.typography.bodyS, color = fg)
                }
                Box(Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp), contentAlignment = Alignment.Center) {
                    Text(
                        stringResource(R.string.sigap_camera_count, photoNumber, maxPhotos),
                        style = SigapTheme.typography.labelL,
                        color = fg,
                        textAlign = TextAlign.Center,
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    IconButton("photo_library", stringResource(R.string.sigap_camera_gallery), onGallery, color = fg)
                    val shutterLabel = stringResource(R.string.sigap_camera_shutter)
                    Box(
                        Modifier
                            .size(72.dp)
                            .alpha(if (shutterEnabled) 1f else 0.5f)
                            .clip(SigapShapes.full)
                            .background(SigapComponentColors.CameraShutterFill)
                            .border(4.dp, fg, SigapShapes.full)
                            .semantics { contentDescription = shutterLabel }
                            .clickable(enabled = shutterEnabled, role = Role.Button, onClick = onShutter),
                        contentAlignment = Alignment.Center,
                    ) { Box(Modifier.size(54.dp).background(fg, SigapShapes.full)) }
                    IconButton("cameraswitch", stringResource(R.string.sigap_camera_switch), onSwitchCamera, enabled = switchEnabled, color = fg)
                }
            }
        }
    }
}

/** Placeholder pratinjau (capture.jsx): garis diagonal 14 px + ikon kamera 44 + "Pratinjau kamera". */
@Composable
fun BoxScope.CameraPreviewPlaceholder() {
    Column(
        Modifier
            .matchParentSize()
            .drawBehind { stripes(SigapComponentColors.CameraSurface, SigapComponentColors.CameraSurfaceRaised, 14.dp) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Icon("photo_camera", size = 44.dp, tint = SigapComponentColors.CameraMuted)
        Text(stringResource(R.string.sigap_camera_preview), style = SigapTheme.typography.bodyS, color = SigapComponentColors.CameraMuted)
    }
}

@SigapPreviews
@Composable
private fun CameraFramePreview() = SigapPreviewSurface {
    Box(Modifier.size(width = 360.dp, height = 720.dp)) {
        CameraFrame(photoNumber = 2, onClose = {}, onShutter = {}, onGallery = {}, onSwitchCamera = {}, onToggleFlash = {})
    }
}
