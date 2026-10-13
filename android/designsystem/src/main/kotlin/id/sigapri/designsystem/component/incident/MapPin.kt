package id.sigapri.designsystem.component.incident

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import id.sigapri.designsystem.R
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.model.colors
import id.sigapri.designsystem.model.label
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapComponentColors
import id.sigapri.designsystem.theme.SigapElevation
import id.sigapri.designsystem.theme.SigapMotion
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme
import id.sigapri.designsystem.theme.sigapShadow

/** Bentuk tetes pin: sudut kiri-bawah tajam, lalu diputar −45° sehingga sudut itu menjadi ujung (MapPin.jsx). */
private val PinShape = RoundedCornerShape(topStartPercent = 50, topEndPercent = 50, bottomEndPercent = 50, bottomStartPercent = 0)

/**
 * Penanda peta satu kejadian (components/incident/MapPin.jsx). Kotak 48×52 dp; ujung pin di titik (24, 52) —
 * pakai [id.sigapri.designsystem.map.pinTipAt] untuk menaruh ujung tepat di koordinat.
 * - Gaya = status: penuh (Berlangsung), outline + label "Belum terkonfirmasi", pudar 50% (Mereda), abu (Selesai —
 *   hanya di filter Riwayat). Warna + ikon = kategori.
 * - Badge jumlah laporan bila [count] > 1. Caption ([label]) di bawah ujung.
 * - contentDescription: "Kategori[, label][, N laporan]".
 * Penyimpangan tercatat: props `x/y` sumber diganti modifier penempatan overlay.
 */
@Composable
fun MapPin(
    category: CategoryKey,
    modifier: Modifier = Modifier,
    status: StatusKey = StatusKey.Active,
    count: Int? = null,
    label: String? = defaultPinLabel(status),
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val cat = category.colors
    val outline = status == StatusKey.SingleReport
    val resolved = status == StatusKey.Resolved
    val scale by animateFloatAsState(if (selected) 1.15f else 1f, SigapMotion.standard(SigapMotion.durMedium), label = "pinScale")
    val reports = count?.let { stringResource(R.string.sigap_reports_count, it) }
    val description = listOfNotNull(category.label, label, reports).joinToString(", ")
    Box(
        modifier
            .zIndex(if (selected) 3f else 1f)
            .size(width = 48.dp, height = 52.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                transformOrigin = TransformOrigin(0.5f, 1f)
            }
            .semantics { contentDescription = description }
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
    ) {
        Box(Modifier.size(width = 48.dp, height = 52.dp).alpha(if (status == StatusKey.Monitoring) 0.5f else 1f)) {
            Box(
                Modifier
                    .offset(x = 4.dp, y = 2.dp)
                    .size(40.dp)
                    .rotate(-45f)
                    .sigapShadow(if (selected) SigapElevation.E3 else SigapElevation.E2, PinShape)
                    .background(
                        when {
                            outline -> c.white
                            resolved -> c.catResolved
                            else -> cat.color
                        },
                        PinShape,
                    )
                    .border(if (outline) 3.dp else 2.dp, if (outline) cat.color else c.pinRing, PinShape),
            )
            Box(Modifier.offset(x = 12.dp, y = 10.dp).size(24.dp), contentAlignment = Alignment.Center) {
                Icon(
                    category.icon,
                    size = 22.dp,
                    filled = true,
                    tint = when {
                        outline -> cat.ink
                        resolved -> SigapComponentColors.ResolvedIcon
                        else -> cat.on
                    },
                )
            }
        }
        if (count != null && count > 1) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 6.dp, y = (-6).dp)
                    .defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
                    .background(c.navy800, SigapShapes.full)
                    .border(2.dp, c.pinRing, SigapShapes.full)
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    count.toString(),
                    style = SigapTheme.typography.labelM.copy(fontWeight = FontWeight.Bold, lineHeight = 18.sp),
                    color = c.onAction,
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (label != null) {
            PinCaption(label, Modifier.align(Alignment.TopCenter).offset(y = 54.dp))
        }
    }
}

/** Caption pil putih di bawah pin/cluster (MapPin.jsx, ClusterPin.jsx). Lebarnya bebas melampaui kotak pin. */
@Composable
internal fun PinCaption(text: String, modifier: Modifier = Modifier) {
    Box(modifier.wrapContentSize(unbounded = true)) {
        Text(
            text,
            modifier = Modifier
                .sigapShadow(SigapElevation.E1, SigapShapes.full)
                .background(SigapTheme.colors.white, SigapShapes.full)
                .padding(horizontal = 8.dp, vertical = 2.dp),
            style = SigapTheme.typography.labelM,
            color = SigapTheme.colors.ink2,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** Label default sumber: Belum terkonfirmasi diberi tag; status lain tanpa tag kecuali diberikan (mis. "Mereda · 3 jam lalu"). */
@Composable
fun defaultPinLabel(status: StatusKey): String? =
    if (status == StatusKey.SingleReport) stringResource(R.string.sigap_status_single_report) else null

@SigapPreviews
@Composable
private fun MapPinPreview() = SigapPreviewSurface {
    Row(
        Modifier.background(SigapTheme.colors.mapLand).padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(28.dp),
    ) {
        MapPin(CategoryKey.Flood, count = 23)
        MapPin(CategoryKey.Road, status = StatusKey.SingleReport)
        MapPin(CategoryKey.Landslide, status = StatusKey.Monitoring, label = "Mereda · 3 jam lalu")
        MapPin(CategoryKey.Fire, selected = true)
    }
}
