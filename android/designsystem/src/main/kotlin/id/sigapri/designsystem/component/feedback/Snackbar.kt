package id.sigapri.designsystem.component.feedback

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapElevation
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.designsystem.theme.sigapShadow

/** Snackbar (components/feedback/Snackbar.jsx): latar `snackbar-bg`, radius 8, E3, aksi opsional (mis. "Ulangi"). */
@Composable
fun Snackbar(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    CompositionLocalProvider(LocalContentColor provides c.snackbarFg) {
        Row(
            modifier
                .fillMaxWidth()
                .sigapShadow(SigapElevation.E3, SigapShapes.sm)
                .background(c.snackbarBg, SigapShapes.sm)
                .defaultMinSize(minHeight = 48.dp)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(
                    start = 16.dp,
                    end = if (actionLabel != null) 4.dp else 16.dp,
                    top = if (actionLabel != null) 4.dp else 12.dp,
                    bottom = if (actionLabel != null) 4.dp else 12.dp,
                ),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(message, Modifier.weight(1f), style = SigapTheme.typography.bodyM, color = c.snackbarFg)
            if (actionLabel != null && onAction != null) {
                Box(
                    Modifier
                        .defaultMinSize(minHeight = 48.dp, minWidth = 48.dp)
                        .clip(SigapShapes.full)
                        .clickable(role = Role.Button, onClick = onAction)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(actionLabel, style = SigapTheme.typography.titleS, color = c.snackbarAction) }
            }
        }
    }
}

@SigapPreviews
@Composable
private fun SnackbarPreview() = SigapPreviewSurface {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Snackbar("Konfirmasi dicatat. Ini sinyal, bukan verifikasi resmi.")
        Snackbar("Jawaban terkirim. Terima kasih.", actionLabel = "Ulangi", onAction = {})
    }
}
