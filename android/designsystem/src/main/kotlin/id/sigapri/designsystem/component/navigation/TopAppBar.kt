package id.sigapri.designsystem.component.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.component.core.IconButton
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapTheme

/** Aksi di kanan top app bar (maksimal dua). */
@Immutable
data class TopAppBarAction(val icon: String, val label: String, val onClick: () -> Unit)

/**
 * Top app bar 64 dp (components/navigation/TopAppBar.jsx). Judul title-l 18/24 800. Tanpa [onBack] ada ruang 12 dp.
 * Penyimpangan tercatat: tinggi minimum (bukan tetap) dan judul boleh 2 baris pada skala font besar (Keputusan #13).
 */
@Composable
fun TopAppBar(
    title: String?,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    navIcon: String = "arrow_back",
    navLabel: String = stringResource(R.string.sigap_back),
    actions: List<TopAppBarAction> = emptyList(),
    background: Color = SigapTheme.colors.surfaceApp,
    divider: Boolean = false,
) {
    val c = SigapTheme.colors
    val line = c.line
    Row(
        modifier
            .fillMaxWidth()
            .background(background)
            .drawBehind {
                if (divider) drawLine(line, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx())
            }
            .defaultMinSize(minHeight = 64.dp)
            .padding(horizontal = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) IconButton(navIcon, navLabel, onBack, color = c.ink1) else Spacer(Modifier.width(12.dp))
        Text(
            title.orEmpty(),
            modifier = Modifier.weight(1f).semantics { heading() },
            style = SigapTheme.typography.titleL,
            color = c.ink1,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        actions.take(2).forEach { IconButton(it.icon, it.label, it.onClick, color = c.ink1) }
    }
}

@SigapPreviews
@Composable
private fun TopAppBarPreview() = SigapPreviewSurface {
    Column {
        TopAppBar("Laporan Saya")
        TopAppBar(
            "Banjir di Jl. Jatinegara Barat",
            onBack = {},
            actions = listOf(TopAppBarAction("share", "Bagikan") {}, TopAppBarAction("more_vert", "Lainnya") {}),
            divider = true,
        )
    }
}
