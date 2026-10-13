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
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapElevation
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.designsystem.theme.sigapShadow

enum class OfflineBannerVariant { Bar, Floating }

/**
 * Banner offline (components/feedback/OfflineBanner.jsx): "Offline · data terakhir HH.MM" di atas data cache.
 * Nada menenangkan, bukan menyalahkan. `Floating` melayang di atas peta (radius 12 + E2).
 */
@Composable
fun OfflineBanner(
    lastSync: String,
    modifier: Modifier = Modifier,
    detail: String? = null,
    variant: OfflineBannerVariant = OfflineBannerVariant.Bar,
    onRetry: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val floating = variant == OfflineBannerVariant.Floating
    val shape = if (floating) SigapShapes.md else RectangleShape
    CompositionLocalProvider(LocalContentColor provides c.textOnInverse) {
        Row(
            modifier
                .fillMaxWidth()
                .then(if (floating) Modifier.sigapShadow(SigapElevation.E2, shape) else Modifier)
                .background(c.surfaceInverse, shape)
                .defaultMinSize(minHeight = 48.dp)
                .semantics { liveRegion = LiveRegionMode.Polite }
                .padding(start = 16.dp, end = if (onRetry != null) 4.dp else 16.dp, top = 6.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon("cloud_off", size = 20.dp, tint = c.textOnInverse)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.sigap_offline_last_sync, lastSync), style = SigapTheme.typography.titleS, color = c.textOnInverse)
                if (detail != null) Text(detail, style = SigapTheme.typography.bodyS, color = c.textOnInverseMuted)
            }
            if (onRetry != null) {
                Box(
                    Modifier
                        .defaultMinSize(minHeight = 48.dp, minWidth = 48.dp)
                        .clip(SigapShapes.full)
                        .clickable(role = Role.Button, onClick = onRetry)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(R.string.sigap_retry), style = SigapTheme.typography.titleS, color = c.textOnInverse) }
            }
        }
    }
}

@SigapPreviews
@Composable
private fun OfflineBannerPreview() = SigapPreviewSurface {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OfflineBanner("10.32")
        OfflineBanner("10.32", detail = "Daftar dari cache, diurutkan menurut jarak", onRetry = {})
        OfflineBanner("10.32", Modifier.padding(horizontal = 16.dp), variant = OfflineBannerVariant.Floating)
    }
}
