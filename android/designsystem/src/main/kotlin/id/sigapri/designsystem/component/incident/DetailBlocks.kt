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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.component.dashedBorder
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/**
 * Kartu ringkasan AI (components/incident/AISummaryCard.jsx): putih + border PUTUS-PUTUS (konten otomatis/sementara),
 * label "Ringkasan SIGAP AI", waktu pembaruan, dan penafian "Bisa keliru — utamakan Informasi Resmi".
 * Tidak pernah menjadi imbauan dan tidak pernah masuk push notification.
 */
@Composable
fun AISummaryCard(summary: String, modifier: Modifier = Modifier, updatedText: String? = null, basis: String? = null) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    Column(
        modifier
            .fillMaxWidth()
            .background(c.surfaceAi, SigapShapes.lg)
            .dashedBorder(1.dp, c.borderAi, SigapShapes.radiusLg)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(4.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            AILabel()
            if (updatedText != null) Text(stringResource(R.string.sigap_ai_updated, updatedText), style = t.bodyS, color = c.ink3)
        }
        Text(summary, style = t.bodyM, color = c.ink1)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon("info", size = 16.dp, tint = c.ink3)
            Text(
                if (basis != null) stringResource(R.string.sigap_ai_disclaimer_basis, basis) else stringResource(R.string.sigap_ai_disclaimer),
                style = t.bodyS,
                color = c.ink3,
            )
        }
    }
}

/**
 * Informasi resmi instansi (components/incident/OfficialNotice.jsx): latar navy-50, border navy-100 SOLID, badge
 * "Resmi · [Instansi]", tautan "Lihat sumber". Selalu di bagian terpisah dari laporan warga dan AI.
 */
@Composable
fun OfficialNotice(
    agency: String,
    body: String,
    modifier: Modifier = Modifier,
    time: String? = null,
    title: String? = null,
    sourceLabel: String = stringResource(R.string.sigap_see_source),
    onSource: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    Column(
        modifier
            .fillMaxWidth()
            .background(c.surfaceOfficial, SigapShapes.lg)
            .border(1.dp, c.borderOfficial, SigapShapes.lg)
            .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = if (onSource != null) 4.dp else 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            OfficialBadge(agency, Modifier.weight(1f, fill = false).padding(end = 8.dp))
            if (time != null) Text(time, style = t.bodyS, color = c.ink3, maxLines = 1)
        }
        if (title != null) Text(title, Modifier.semantics { heading() }, style = t.titleS, color = c.ink1)
        Text(body, style = t.bodyM, color = c.ink1)
        if (onSource != null) {
            Row(
                Modifier
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(SigapShapes.sm)
                    .clickable(role = Role.Button, onClick = onSource),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CompositionLocalProvider(LocalContentColor provides c.navy800) {
                    Text(sourceLabel, style = t.titleS, color = c.navy800)
                    Icon("open_in_new", size = 16.dp, tint = c.navy800)
                }
            }
        }
    }
}

enum class GuidanceTone { Official, Neutral }

/**
 * Baris tindakan di atas Detail (components/incident/GuidanceBar.jsx) — HANYA dari imbauan instansi, tidak pernah dari
 * ringkasan AI. Tampilkan hanya bila instansi mengeluarkan imbauan.
 */
@Composable
fun GuidanceBar(
    text: String,
    modifier: Modifier = Modifier,
    source: String? = null,
    icon: String = "priority_high",
    tone: GuidanceTone = GuidanceTone.Official,
) {
    val c = SigapTheme.colors
    val official = tone == GuidanceTone.Official
    val fg = if (official) c.onAction else c.ink1
    Row(
        modifier
            .fillMaxWidth()
            .background(if (official) c.navy800 else c.paper2, SigapShapes.md)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, size = 20.dp, tint = fg)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text, style = SigapTheme.typography.titleS, color = fg)
            if (source != null) Text(source, style = SigapTheme.typography.bodyS, color = if (official) c.navy200 else c.ink3)
        }
    }
}

@SigapPreviews
@Composable
private fun DetailBlocksPreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        GuidanceBar("Hindari Jl. Jatinegara Barat · genangan 50–70 cm", source = "Imbauan BPBD DKI Jakarta · 15.20")
        OfficialNotice(
            agency = "BPBD DKI Jakarta",
            time = "15.20",
            body = "Tim sudah di lokasi. Posko pengungsian dibuka di GOR Jatinegara.",
            onSource = {},
        )
        AISummaryCard(
            summary = "Genangan 50–70 cm di Jl. Jatinegara Barat sejak 13.40. Warga melaporkan arus deras di dekat Kampung Melayu.",
            updatedText = "6 menit lalu",
            basis = "23 laporan warga",
        )
    }
}
