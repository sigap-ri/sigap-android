package id.sigapri.designsystem.component.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.R
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonRow
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.forms.RadioOption
import id.sigapri.designsystem.component.forms.TextArea
import id.sigapri.designsystem.component.navigation.ModalBottomSheetHost
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapTheme

/**
 * Sheet pilihan alasan (detail-screen.jsx `ReasonSheet`): judul `title-l`, penjelasan, pilihan radio, catatan
 * opsional ≤ 200 karakter, Batal + tombol konfirmasi (aktif setelah memilih). Dipakai untuk koreksi penggabungan,
 * kategori keliru, dan laporan penyalahgunaan. [onConfirm] menerima indeks pilihan dan catatan.
 */
@Composable
fun BoxScope.ReasonSheet(
    title: String,
    body: String,
    options: List<String>,
    placeholder: String,
    confirmLabel: String,
    onCancel: () -> Unit,
    onConfirm: (option: Int, note: String) -> Unit,
) {
    var selected by rememberSaveable { mutableIntStateOf(-1) }
    var note by rememberSaveable { mutableStateOf("") }
    ModalBottomSheetHost(title = title, onDismiss = onCancel) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .selectableGroup()
                .padding(start = SigapDimens.space5, end = SigapDimens.space5, top = SigapDimens.space1, bottom = SigapDimens.space4),
            verticalArrangement = Arrangement.spacedBy(SigapDimens.space3),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space1)) {
                Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.titleL, color = SigapTheme.colors.ink1)
                Text(body, style = SigapTheme.typography.bodyM, color = SigapTheme.colors.ink2)
            }
            options.forEachIndexed { i, label -> RadioOption(label, selected = selected == i, onSelect = { selected = i }) }
            TextArea(
                value = note,
                onValueChange = { note = it },
                rows = 2,
                maxLength = 200,
                placeholder = placeholder,
                helper = stringResource(R.string.sigap_reason_helper),
            )
            ButtonRow(
                secondary = { Button(stringResource(R.string.sigap_cancel), onClick = onCancel, variant = ButtonVariant.Secondary) },
                primary = { Button(confirmLabel, onClick = { onConfirm(selected, note.trim()) }, fullWidth = true, enabled = selected >= 0) },
            )
        }
    }
}

@SigapPreviews
@Composable
private fun ReasonSheetPreview() = SigapPreviewSurface {
    Box(Modifier.fillMaxSize().padding(top = 120.dp)) {
        ReasonSheet(
            title = "Laporkan penyalahgunaan",
            body = "Laporan ini akan diperiksa moderator. Konten yang melanggar disembunyikan sementara selama pemeriksaan.",
            options = listOf("Tidak benar atau menyesatkan", "Spam atau iklan", "Menampilkan wajah korban atau anak", "Kasar atau menyinggung"),
            placeholder = "Tambahkan keterangan",
            confirmLabel = "Laporkan",
            onCancel = {},
            onConfirm = { _, _ -> },
        )
    }
}
