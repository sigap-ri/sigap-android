package id.sigapri.designsystem.component.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapMotion
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/** Batas skala font label bottom navigation (lihat [BottomNav]). */
const val NAV_LABEL_MAX_FONT_SCALE: Float = 1.3f

/** Item bottom navigation. */
@Immutable
data class BottomNavItem(val key: String, @StringRes val labelRes: Int, val icon: String)

/** Empat tujuan default (BottomNav.jsx `DEFAULT_NAV`). Feed adalah pengalih di dalam Beranda, bukan tab kelima. */
val DefaultBottomNavItems: List<BottomNavItem> = listOf(
    BottomNavItem("home", R.string.sigap_nav_home, "map"),
    BottomNavItem("reports", R.string.sigap_nav_reports, "assignment"),
    BottomNavItem("watch", R.string.sigap_nav_watch, "radar"),
    BottomNavItem("profile", R.string.sigap_nav_profile, "person"),
)

/**
 * Bottom navigation 80 dp (components/navigation/BottomNav.jsx): indikator pil 64×32 navy-100, ikon filled saat aktif.
 * Penyimpangan tercatat: tinggi minimum (label boleh 2 baris pada skala font besar).
 */
@Composable
fun BottomNav(
    active: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    items: List<BottomNavItem> = DefaultBottomNavItems,
) {
    val c = SigapTheme.colors
    val line = c.line
    Row(
        modifier
            .fillMaxWidth()
            .background(c.white)
            .drawBehind { drawLine(line, Offset(0f, 0.5f), Offset(size.width, 0.5f), 1.dp.toPx()) }
            .defaultMinSize(minHeight = 80.dp)
            .selectableGroup(),
    ) {
        items.forEach { item ->
            val on = item.key == active
            val indicator by animateColorAsState(if (on) c.navy100 else Color.Transparent, SigapMotion.standard(SigapMotion.durMedium), label = "navIndicator")
            Column(
                Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 80.dp)
                    .selectable(selected = on, role = Role.Tab, onClick = { onChange(item.key) })
                    .padding(top = 12.dp, bottom = 8.dp, start = 2.dp, end = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Box(
                    Modifier.size(width = 64.dp, height = 32.dp).background(indicator, SigapShapes.full),
                    contentAlignment = Alignment.Center,
                ) { Icon(item.icon, size = 24.dp, filled = on, tint = if (on) c.navy800 else c.ink2) }
                // Empat label di kolom 90 dp tidak muat utuh di atas skala 1,3 (mis. "Beranda" 24 sp bold > 86 dp):
                // skala label navigasi dibatasi 1,3 (docs/visual-diff.md). TalkBack tetap membaca label penuh.
                val base = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(base.density, minOf(base.fontScale, NAV_LABEL_MAX_FONT_SCALE))) {
                Text(
                    stringResource(item.labelRes),
                    style = SigapTheme.typography.labelM.copy(fontWeight = if (on) FontWeight.Bold else FontWeight.SemiBold),
                    color = if (on) c.ink1 else c.ink2,
                    textAlign = TextAlign.Center,
                )
                }
            }
        }
    }
}

@SigapPreviews
@Composable
private fun BottomNavPreview() = SigapPreviewSurface { BottomNav(active = "home", onChange = {}, modifier = Modifier.padding(top = 16.dp)) }
