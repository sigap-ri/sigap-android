package id.sigapri.designsystem.component.official

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/**
 * Bar mode petugas (components/official/OfficerModeBar.jsx) — hanya untuk akun instansi.
 * Copy "akun instansi resmi" menggantikan kata terlarang di sumber (CLAUDE.md » Penggantian copy).
 */
@Composable
fun OfficerModeBar(agency: String, modifier: Modifier = Modifier, officer: String? = null) {
    val c = SigapTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .background(c.navy800)
            .defaultMinSize(minHeight = 52.dp)
            .semantics { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon("shield_person", size = 22.dp, filled = true, tint = c.onAction)
        Column {
            Text(stringResource(R.string.sigap_officer_mode, agency), style = SigapTheme.typography.titleS, color = c.onAction)
            if (officer != null) Text(stringResource(R.string.sigap_officer_signed_in, officer), style = SigapTheme.typography.bodyS, color = c.navy200)
        }
    }
}

/** Jenis entri riwayat perubahan (AuditItem.jsx `AUDIT_ICONS`). */
enum class AuditKind(val icon: String) {
    Status("swap_vert"), Update("campaign"), Merge("call_merge"), Split("call_split"), Create("add_location"),
}

/**
 * Satu entri "Riwayat perubahan" (components/official/AuditItem.jsx): aksi, alasan, aktor, waktu. Setiap perubahan
 * status dan update resmi wajib mencatat aktor dan alasan; transisi otomatis tampil dengan aktor sistem.
 */
@Composable
fun AuditItem(
    actor: String,
    action: String,
    modifier: Modifier = Modifier,
    kind: AuditKind? = AuditKind.Status,
    official: Boolean = false,
    reason: String? = null,
    time: String? = null,
    last: Boolean = false,
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    val sep = stringResource(R.string.sigap_meta_separator)
    Row(modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(28.dp).background(if (official) c.navy800 else c.paper2, SigapShapes.full), contentAlignment = Alignment.Center) {
                Icon(kind?.icon ?: "history", size = 16.dp, tint = if (official) c.onAction else c.ink2)
            }
            if (!last) {
                Box(
                    Modifier
                        .padding(top = 2.dp)
                        .width(2.dp)
                        .weight(1f)
                        .defaultMinSize(minHeight = 12.dp)
                        .background(c.line),
                )
            }
        }
        Column(Modifier.weight(1f).padding(bottom = if (last) 0.dp else 16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(action, style = t.bodyM, color = c.ink1)
            if (reason != null) Text(stringResource(R.string.sigap_audit_reason, reason), style = t.bodyM, color = c.ink2)
            Text(actor + (time?.let { sep + it } ?: ""), style = t.bodyS, color = c.ink3)
        }
    }
}

@SigapPreviews
@Composable
private fun OfficialPreview() = SigapPreviewSurface {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OfficerModeBar("BPBD DKI Jakarta", officer = "Andi P.")
        Column(Modifier.padding(horizontal = 16.dp)) {
            AuditItem(
                actor = "BPBD DKI Jakarta · Andi P.", official = true, kind = AuditKind.Status,
                action = "Status diubah Belum terkonfirmasi → Berlangsung", reason = "Tim sudah di lokasi", time = "13.58",
            )
            AuditItem(actor = "Sistem SIGAP · aturan otomatis", kind = AuditKind.Merge, action = "23 laporan digabung", time = "13.52", last = true)
        }
    }
}
