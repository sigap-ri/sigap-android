package id.sigapri.designsystem.component.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapElevation
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.designsystem.theme.sigapShadow

/** FAB "Lapor" (components/navigation/Fab.jsx): 56 dp, radius 16, navy, E3. Tetap aktif saat loading/error. */
@Composable
fun Fab(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.sigap_fab_report),
    icon: String = "add_location_alt",
    extended: Boolean = true,
) {
    val c = SigapTheme.colors
    CompositionLocalProvider(LocalContentColor provides c.onAction) {
        Row(
            modifier
                .defaultMinSize(minWidth = 56.dp, minHeight = 56.dp)
                .sigapShadow(SigapElevation.E3, SigapShapes.lg)
                .clip(SigapShapes.lg)
                .background(c.navy800)
                .semantics { contentDescription = label }
                .clickable(role = Role.Button, onClick = onClick)
                .padding(start = if (extended) 18.dp else 16.dp, end = if (extended) 22.dp else 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, size = 24.dp, tint = c.onAction)
            if (extended) Text(label, style = SigapTheme.typography.titleM.copy(lineHeight = 20.sp), color = c.onAction)
        }
    }
}

@SigapPreviews
@Composable
private fun FabPreview() = SigapPreviewSurface {
    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Fab(onClick = {})
        Fab(onClick = {}, extended = false)
    }
}
