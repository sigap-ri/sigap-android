package id.sigapri.designsystem.component.incident

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import id.sigapri.designsystem.R
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.colors
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapComponentColors
import id.sigapri.designsystem.theme.SigapElevation
import id.sigapri.designsystem.theme.SigapMotion
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.designsystem.theme.sigapShadow

/**
 * Penanda kelompok kejadian yang bertumpuk (components/incident/ClusterPin.jsx): lingkaran navy berisi jumlah dan
 * hingga tiga titik kategori. Aturan: kelompokkan bila jarak pusat pin < 48 dp; maksimal ±12 pin per layar 360 dp.
 * Kotak 56×56 dp, titik tengah di pusat — pakai [id.sigapri.designsystem.map.centerAt].
 */
@Composable
fun ClusterPin(
    count: Int,
    modifier: Modifier = Modifier,
    categories: List<CategoryKey> = emptyList(),
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val scale by animateFloatAsState(if (selected) 1.1f else 1f, SigapMotion.standard(SigapMotion.durMedium), label = "clusterScale")
    val description = stringResource(R.string.sigap_cluster_description, count)
    Box(
        modifier
            .zIndex(2f)
            .size(56.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .semantics { contentDescription = description }
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .size(48.dp)
                .sigapShadow(SigapElevation.E2, SigapShapes.full)
                .background(c.navy800, SigapShapes.full)
                .border(2.5.dp, c.pinRing, SigapShapes.full),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp, Alignment.CenterVertically),
        ) {
            Text(
                count.toString(),
                style = SigapTheme.typography.titleM.copy(fontWeight = FontWeight.ExtraBold, lineHeight = 18.sp),
                color = c.onAction,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                categories.take(3).forEach { k ->
                    Box(
                        Modifier
                            .size(6.dp)
                            .border(1.dp, SigapComponentColors.ClusterDotRing, SigapShapes.full)
                            .background(k.colors.color, SigapShapes.full),
                    )
                }
            }
        }
        PinCaption(stringResource(R.string.sigap_cluster_caption, count), Modifier.align(Alignment.TopCenter).offset(y = 54.dp))
    }
}

@SigapPreviews
@Composable
private fun ClusterPinPreview() = SigapPreviewSurface {
    Box(Modifier.background(SigapTheme.colors.mapLand).padding(start = 32.dp, end = 32.dp, top = 16.dp, bottom = 40.dp)) {
        ClusterPin(4, categories = listOf(CategoryKey.Flood, CategoryKey.Road, CategoryKey.Fire))
    }
}
