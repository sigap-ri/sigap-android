package id.sigapri.designsystem.component.alerts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.component.forms.Switch
import id.sigapri.designsystem.component.incident.CategoryGlyph
import id.sigapri.designsystem.component.incident.OfficialBadge
import id.sigapri.designsystem.component.incident.OfficialBadgeSize
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/**
 * Satu notifikasi (components/alerts/NotificationItem.jsx). Isi hanya fakta mekanis atau kutipan resmi — tidak
 * pernah ringkasan AI. Belum dibaca = latar putih, judul 800, titik navy.
 */
@Composable
fun NotificationItem(
    title: String,
    modifier: Modifier = Modifier,
    category: CategoryKey? = null,
    status: StatusKey = StatusKey.Active,
    icon: String = "notifications",
    body: String? = null,
    time: String? = null,
    context: String? = null,
    agency: String? = null,
    unread: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    val unreadLabel = stringResource(R.string.sigap_unread)
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 72.dp)
            .background(if (unread) c.white else Color.Transparent)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (category != null) {
            CategoryGlyph(category, status = status, size = 40.dp)
        } else {
            Box(Modifier.size(40.dp).background(c.navy100, SigapShapes.full), contentAlignment = Alignment.Center) {
                Icon(icon, size = 22.dp, filled = icon == "account_balance", tint = c.navy800)
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            if (context != null) Text(context, style = t.labelM, color = c.ink3)
            if (agency != null) OfficialBadge(agency, Modifier.padding(bottom = 2.dp), size = OfficialBadgeSize.Sm)
            Text(title, style = t.titleS.copy(fontWeight = if (unread) FontWeight.ExtraBold else FontWeight.Bold), color = c.ink1)
            // Klip 3 baris disengaja (sumber: -webkit-line-clamp: 3).
            if (body != null) Text(body, style = t.bodyM, color = c.ink2, maxLines = 3, overflow = TextOverflow.Ellipsis)
            if (time != null) Text(time, Modifier.padding(top = 1.dp), style = t.bodyS, color = c.ink3)
        }
        if (unread) {
            Box(
                Modifier
                    .padding(top = 6.dp)
                    .size(10.dp)
                    .background(c.navy800, SigapShapes.full)
                    .semantics { contentDescription = unreadLabel },
            )
        }
    }
}

enum class WatchAreaKind(val icon: String) { Current("my_location"), Home("home"), Work("work"), Other("location_on") }

/**
 * Satu Area Pantau (components/alerts/WatchAreaItem.jsx): ketuk baris = ubah, sakelar = nyala/mati notifikasi.
 * Notifikasi dihitung server dari lingkaran ini — tanpa pelacakan latar belakang.
 */
@Composable
fun WatchAreaItem(
    name: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    kind: WatchAreaKind = WatchAreaKind.Home,
    address: String? = null,
    radiusText: String? = null,
    activeCount: Int? = null,
    note: String? = null,
    onEdit: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    val sep = stringResource(R.string.sigap_meta_separator)
    Row(modifier.fillMaxWidth().padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .defaultMinSize(minHeight = 72.dp)
                .then(if (onEdit != null) Modifier.clickable(role = Role.Button, onClick = onEdit) else Modifier)
                .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).background(if (enabled) c.navy100 else c.paper2, SigapShapes.full),
                contentAlignment = Alignment.Center,
            ) { Icon(kind.icon, size = 22.dp, filled = kind != WatchAreaKind.Current, tint = if (enabled) c.navy800 else c.ink3) }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    buildAnnotatedString {
                        append(name)
                        if (radiusText != null) withStyle(SpanStyle(fontWeight = FontWeight.Normal, color = c.ink3)) { append(sep + radiusText) }
                    },
                    style = t.titleS,
                    color = c.ink1,
                )
                if (address != null) Text(address, style = t.bodyS, color = c.ink3, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (activeCount != null) {
                    Text(
                        if (activeCount > 0) stringResource(R.string.sigap_area_active, activeCount) else stringResource(R.string.sigap_area_none),
                        style = t.bodyS.copy(fontWeight = if (activeCount > 0) FontWeight.SemiBold else FontWeight.Normal),
                        color = if (activeCount > 0) c.ink1 else c.ink3,
                    )
                }
                if (note != null) Text(note, style = t.bodyS, color = c.ink3)
            }
        }
        Switch(enabled, onToggle)
    }
}

@SigapPreviews
@Composable
private fun AlertsPreview() = SigapPreviewSurface {
    Column {
        NotificationItem(
            title = "Banjir 400 m dari Rumah", body = "11 laporan warga di Jl. Bidara Raya.", time = "17.02",
            context = "Area Pantau · Rumah", category = CategoryKey.Flood, unread = true, onClick = {},
        )
        NotificationItem(
            title = "Update resmi", body = "Posko pengungsian dibuka di GOR Jatinegara.", time = "16.40",
            icon = "account_balance", agency = "BPBD DKI Jakarta", onClick = {},
        )
        WatchAreaItem(
            name = "Rumah", enabled = true, onToggle = {}, address = "Jl. Bidara Raya No. 12, Bidara Cina",
            radiusText = "1 km", activeCount = 2, note = "Diperbarui 16.52 saat aplikasi dibuka", onEdit = {},
        )
        WatchAreaItem(name = "Kantor", kind = WatchAreaKind.Work, enabled = false, onToggle = {}, radiusText = "500 m", note = "Notifikasi mati")
    }
}
