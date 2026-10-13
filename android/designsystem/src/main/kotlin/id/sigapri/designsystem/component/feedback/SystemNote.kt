package id.sigapri.designsystem.component.feedback

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/** Jenis catatan sistem (components/feedback/SystemNote.jsx `SYSTEM_NOTE_KINDS`). */
enum class SystemNoteKind(val icon: String, @StringRes val labelRes: Int) {
    Adjustment("published_with_changes", R.string.sigap_system_adjustment),
    Inconsistency("help", R.string.sigap_system_inconsistency),
    Merge("call_merge", R.string.sigap_system_merge),
    Moderation("visibility_off", R.string.sigap_system_moderation),
}

/**
 * Catatan netral yang menjelaskan keputusan mesin (components/feedback/SystemNote.jsx): kategori disesuaikan,
 * laporan belum sejalan, penggabungan otomatis, atau sedang ditinjau. Tidak pernah merah/amber, dan inkonsistensi
 * tidak pernah ditempel pada laporan satu orang — itu milik kejadian.
 */
@Composable
fun SystemNote(
    title: String,
    modifier: Modifier = Modifier,
    kind: SystemNoteKind = SystemNoteKind.Adjustment,
    body: String? = null,
    time: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val c = SigapTheme.colors
    val t = SigapTheme.typography
    val sep = stringResource(R.string.sigap_meta_separator)
    Column(
        modifier
            .fillMaxWidth()
            .background(c.white, SigapShapes.md)
            .border(1.dp, c.lineStrong, SigapShapes.md)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Icon(kind.icon, size = 20.dp, tint = c.ink2)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    stringResource(R.string.sigap_system_note_header, stringResource(kind.labelRes)) + (time?.let { sep + it } ?: ""),
                    style = t.labelM.copy(fontWeight = FontWeight.Bold),
                    color = c.ink3,
                )
                Text(title, style = t.titleS, color = c.ink1)
                if (body != null) Text(body, style = t.bodyM, color = c.ink2)
            }
        }
        if (actionLabel != null && onAction != null) {
            Row(
                Modifier
                    .padding(start = 20.dp)
                    .defaultMinSize(minHeight = 48.dp)
                    .clip(SigapShapes.sm)
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(actionLabel, style = t.titleS, color = c.navy800)
                Icon("chevron_right", size = 20.dp, tint = c.navy800)
            }
        }
    }
}

@SigapPreviews
@Composable
private fun SystemNotePreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SystemNote(
            title = "Kategori disesuaikan menjadi Banjir",
            body = "Kamu memilih Lainnya. Lokasi dan isi laporan lebih cocok dengan kejadian banjir di sekitarnya.",
            time = "17.14",
            actionLabel = "Kategori ini keliru",
            onAction = {},
        )
        SystemNote(
            kind = SystemNoteKind.Inconsistency,
            title = "Laporan belum sejalan soal lokasi",
            body = "Beberapa laporan menyebut Jl. Jatinegara Barat, sebagian menyebut Kampung Pulo. Petugas sedang meninjau.",
        )
    }
}
