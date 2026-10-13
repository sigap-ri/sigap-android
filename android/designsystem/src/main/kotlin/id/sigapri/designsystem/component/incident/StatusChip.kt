package id.sigapri.designsystem.component.incident

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.component.dashedBorder
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.model.label
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/**
 * Label status kejadian (components/incident/StatusChip.jsx) dengan glyph yang mencerminkan gaya pin:
 * Belum terkonfirmasi (garis putus, titik outline) · Berlangsung (navy, glyph live) · Mereda (kertas, titik pudar)
 * · Selesai (hijau, centang). Konfirmasi warga adalah sinyal, bukan bukti. Tinggi minimum 24 dp — boleh membungkus pada skala
 * font besar (Keputusan #13).
 */
@Composable
fun StatusChip(
    modifier: Modifier = Modifier,
    status: StatusKey = StatusKey.Active,
    meta: String? = null,
    label: String? = null,
) {
    val c = SigapTheme.colors
    val (bg, fg) = when (status) {
        StatusKey.SingleReport -> c.white to c.ink2
        StatusKey.Active -> c.navy800 to c.onAction
        StatusKey.Monitoring -> c.paper2 to c.ink2
        StatusKey.Resolved -> c.successSoft to c.success
    }
    val border: Modifier = when (status) {
        StatusKey.SingleReport -> Modifier.dashedBorder(1.dp, c.lineStrong, 12.dp)
        StatusKey.Active -> Modifier.border(1.dp, c.navy800, SigapShapes.full)
        StatusKey.Monitoring -> Modifier.border(1.dp, c.paper3, SigapShapes.full)
        StatusKey.Resolved -> Modifier.border(1.dp, c.successSoft, SigapShapes.full)
    }
    val sep = stringResource(R.string.sigap_meta_separator)
    Row(
        modifier
            .defaultMinSize(minHeight = 24.dp)
            .background(bg, SigapShapes.full)
            .then(border)
            .padding(horizontal = 10.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusGlyph(status, fg)
        Text((label ?: status.label) + (meta?.let { sep + it } ?: ""), style = SigapTheme.typography.labelM, color = fg)
    }
}

@Composable
private fun StatusGlyph(status: StatusKey, color: Color) {
    when (status) {
        StatusKey.Resolved -> Icon("check", size = 14.dp, weight = 600, tint = color)
        StatusKey.Active -> Image(
            painter = painterResource(R.drawable.ic_live),
            contentDescription = null,
            modifier = Modifier.size(14.dp),
            colorFilter = ColorFilter.tint(color),
        )
        StatusKey.SingleReport -> Box(Modifier.size(8.dp).border(1.5.dp, color, SigapShapes.full))
        StatusKey.Monitoring -> Box(Modifier.size(8.dp).alpha(0.5f).background(color, SigapShapes.full))
    }
}

@SigapPreviews
@Composable
private fun StatusChipPreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusChip(status = StatusKey.SingleReport)
        StatusChip(status = StatusKey.Active)
        StatusChip(status = StatusKey.Monitoring, meta = "diperbarui 3 jam lalu")
        StatusChip(status = StatusKey.Resolved)
    }
}
