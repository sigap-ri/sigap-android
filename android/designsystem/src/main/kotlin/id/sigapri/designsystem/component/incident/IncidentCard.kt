package id.sigapri.designsystem.component.incident

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.model.colors
import id.sigapri.designsystem.model.label
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

enum class IncidentCardVariant { Row, Card }

/**
 * Ringkasan satu kejadian (components/incident/IncidentCard.jsx) — baris daftar (sheet Beranda, cache offline)
 * atau kartu. Satu item per KEJADIAN, tidak pernah per laporan. Untuk daftar offline, taruh jarak + arah + umur di
 * judul ("Banjir · 800 m ke utara · 2 jam lalu").
 */
@Composable
fun IncidentCard(
    category: CategoryKey,
    title: String,
    modifier: Modifier = Modifier,
    status: StatusKey = StatusKey.Active,
    statusMeta: String? = null,
    subtitle: String? = null,
    reports: Int? = null,
    confirmations: Int? = null,
    official: String? = null,
    variant: IncidentCardVariant = IncidentCardVariant.Row,
    showStatus: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    val reportsText = reports?.let { stringResource(R.string.sigap_reports_count, it) }
    val clickable = if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier
    if (variant == IncidentCardVariant.Card) {
        Column(
            modifier
                .fillMaxWidth()
                .clip(SigapShapes.lg)
                .background(c.surfaceCard)
                .border(1.dp, c.line, SigapShapes.lg)
                .then(clickable)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryGlyph(category, status = status, size = 24.dp)
                Text(category.label, style = t.labelM.copy(fontWeight = FontWeight.Bold), color = category.colors.ink)
                if (showStatus) StatusChip(status = status, meta = statusMeta)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = t.titleM, color = c.ink1)
                if (subtitle != null) Text(subtitle, style = t.bodyM, color = c.ink2)
            }
            if (confirmations != null || reportsText != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon("groups", size = 16.dp, tint = c.ink2)
                    val confirmText = confirmations?.let { stringResource(R.string.sigap_confirmations_near_location, it) }
                    Text(
                        listOfNotNull(confirmText, reportsText).joinToString(stringResource(R.string.sigap_meta_separator)),
                        style = t.bodyS,
                        color = c.ink2,
                    )
                }
            }
            if (official != null) OfficialBadge(official, size = OfficialBadgeSize.Sm)
        }
        return
    }
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 72.dp)
            .then(clickable)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryGlyph(category, status = status, size = 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(title, style = t.titleS, color = c.ink1)
            if (subtitle != null) Text(subtitle, style = t.bodyS, color = c.ink3)
            if (showStatus || reportsText != null || official != null) {
                FlowRow(
                    Modifier.padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (showStatus) StatusChip(status = status, meta = statusMeta)
                    if (reportsText != null) Text(reportsText, style = t.bodyS, color = c.ink3)
                    if (official != null) {
                        Icon(
                            "account_balance",
                            size = 16.dp,
                            filled = true,
                            tint = c.navy800,
                            contentDescription = stringResource(R.string.sigap_official_info_from, official),
                        )
                    }
                }
            }
        }
        Icon("chevron_right", size = 24.dp, tint = c.ink3)
    }
}

@SigapPreviews
@Composable
private fun IncidentCardPreview() = SigapPreviewSurface {
    Column(Modifier.padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        IncidentCard(
            CategoryKey.Flood, "Banjir · Jl. Jatinegara Barat",
            subtitle = "Kampung Melayu · 350 m", reports = 23, official = "BPBD DKI Jakarta", onClick = {},
        )
        IncidentCard(
            CategoryKey.Road, "Jalan tertutup · Jl. Otista Raya",
            status = StatusKey.SingleReport, subtitle = "Bidara Cina · 1,4 km", reports = 1, onClick = {},
        )
        IncidentCard(
            CategoryKey.Fire, "Kebakaran rumah tinggal",
            modifier = Modifier.padding(horizontal = 16.dp),
            variant = IncidentCardVariant.Card, subtitle = "Jl. Tegalan, Palmeriam", confirmations = 8, reports = 9,
            official = "Damkar Jakarta Timur", onClick = {},
        )
    }
}
