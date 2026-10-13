package id.sigapri.designsystem.component.incident

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

enum class OfficialBadgeSize { Sm, Md }

/**
 * Badge "Resmi · [Instansi]" (components/incident/OfficialBadge.jsx) — sumber kepercayaan tertinggi; hanya untuk
 * informasi instansi. Ikon `account_balance` (CLAUDE.md » Keputusan tambahan, resolusi #3).
 */
@Composable
fun OfficialBadge(agency: String, modifier: Modifier = Modifier, size: OfficialBadgeSize = OfficialBadgeSize.Md) {
    val c = SigapTheme.colors
    val sm = size == OfficialBadgeSize.Sm
    Row(
        modifier
            .defaultMinSize(minHeight = if (sm) 22.dp else 26.dp)
            .background(c.navy800, SigapShapes.full)
            .padding(start = if (sm) 6.dp else 7.dp, end = if (sm) 8.dp else 10.dp, top = 2.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon("account_balance", size = if (sm) 14.dp else 16.dp, filled = true, tint = c.onAction)
        Text(
            stringResource(R.string.sigap_official_badge, agency),
            style = SigapTheme.typography.labelM.copy(fontWeight = FontWeight.Bold),
            color = c.onAction,
        )
    }
}

@SigapPreviews
@Composable
private fun OfficialBadgePreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OfficialBadge("BPBD DKI Jakarta")
        OfficialBadge("Damkar Jakarta Timur", size = OfficialBadgeSize.Sm)
    }
}
