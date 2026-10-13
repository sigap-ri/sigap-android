package id.sigapri.designsystem.component.screen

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.component.dashedBorder
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/** Bagian dokumen (docs.jsx `DocSection`): judul `title-m` + subjudul `body-s` ink-3, isi berjarak 12. */
@Composable
fun DocSection(title: String, modifier: Modifier = Modifier, sub: String? = null, content: @Composable () -> Unit) {
    val c = SigapTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.titleM, color = c.ink1)
            if (sub != null) Text(sub, style = SigapTheme.typography.bodyS, color = c.ink3)
        }
        content()
    }
}

/** Butir berikon (docs.jsx `DocPoint`; juga butir izin di permissions.jsx dengan jarak 14): ikon 22 + `title-s` + `body-m`. */
@Composable
fun DocPoint(
    icon: String,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    tint: Color = SigapTheme.colors.navy800,
    gap: Dp = 12.dp,
) {
    val c = SigapTheme.colors
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(gap)) {
        Icon(icon, size = 22.dp, tint = tint)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = SigapTheme.typography.titleS, color = c.ink1)
            if (body != null) Text(body, style = SigapTheme.typography.bodyM, color = c.ink2)
        }
    }
}

/** Catatan dokumen (docs.jsx `DocNote`): ikon 18 navy + `body-s` ink-1 di atas paper-2, radius 12, padding 12/14. */
@Composable
fun DocNote(text: String, modifier: Modifier = Modifier, icon: String = "info") {
    val c = SigapTheme.colors
    Row(
        modifier.fillMaxWidth().background(c.paper2, SigapShapes.md).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(icon, size = 18.dp, tint = c.navy800)
        Text(text, Modifier.weight(1f), style = SigapTheme.typography.bodyS, color = c.ink1)
    }
}

/** Satu tanya-jawab [Accordion]. */
data class FaqItem(val q: String, val a: String)

/**
 * Akordeon tanya-jawab (docs.jsx `Accordion`): kartu putih border radius 16, baris tinggi minimum 56, satu terbuka
 * (default yang pertama), ikon `expand_more` / `expand_less` 22.
 */
@Composable
fun Accordion(items: List<FaqItem>, modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    var open by rememberSaveable { mutableIntStateOf(0) }
    Column(
        modifier
            .fillMaxWidth()
            .background(c.white, SigapShapes.lg)
            .border(1.dp, c.line, SigapShapes.lg),
    ) {
        items.forEachIndexed { i, it ->
            if (i > 0) SettingsDivider()
            val expanded = open == i
            Row(
                Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .clickable(role = Role.Button) { open = if (expanded) -1 else i }
                    // Keadaan terbuka/tertutup diumumkan TalkBack lewat aksi expand/collapse bawaan.
                    .semantics { if (expanded) collapse { open = -1; true } else expand { open = i; true } }
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(it.q, Modifier.weight(1f), style = SigapTheme.typography.titleS, color = c.ink1)
                Icon(if (expanded) "expand_less" else "expand_more", size = 22.dp, tint = c.ink3)
            }
            if (expanded) {
                Text(it.a, Modifier.padding(start = 14.dp, end = 14.dp, bottom = 16.dp), style = SigapTheme.typography.bodyM, color = c.ink2)
            }
        }
    }
}

/**
 * Daftar berikon kecil (permissions.jsx `PermissionDeniedScreen` "Tetap bisa dipakai" / "Tidak tersedia"):
 * judul `title-s` ink-2, butir ikon 18 + `body-m` ink-1.
 */
@Composable
fun IconList(title: String, items: List<String>, icon: String, tint: Color, modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.titleS, color = c.ink2)
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items.forEach { t ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(icon, size = 18.dp, tint = tint)
                    Text(t, Modifier.weight(1f), style = SigapTheme.typography.bodyM, color = c.ink1)
                }
            }
        }
    }
}

/** Jenis sumber informasi (docs.jsx "Tiga sumber informasi"). */
enum class SourceKind { Official, Ai, Citizen }

/**
 * Kartu sumber informasi (docs.jsx `HelpScreen` sources): Resmi = latar `surface-official` + garis `border-official`;
 * AI = garis putus-putus `border-ai`; warga = garis `line`. Radius 16, padding 14, jarak 8.
 */
@Composable
fun SourceCard(kind: SourceKind, title: String, body: String, modifier: Modifier = Modifier, head: @Composable () -> Unit) {
    val c = SigapTheme.colors
    val base = modifier.fillMaxWidth()
    val framed = when (kind) {
        SourceKind.Official -> base.background(c.surfaceOfficial, SigapShapes.lg).border(1.dp, c.borderOfficial, SigapShapes.lg)
        SourceKind.Ai -> base.background(c.white, SigapShapes.lg).dashedBorder(1.dp, c.borderAi, SigapShapes.radiusLg)
        SourceKind.Citizen -> base.background(c.white, SigapShapes.lg).border(1.dp, c.line, SigapShapes.lg)
    }
    Column(framed.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        head()
        Text(title, style = SigapTheme.typography.titleS, color = c.ink1)
        Text(body, style = SigapTheme.typography.bodyM, color = c.ink2)
    }
}

@SigapPreviews
@Composable
private fun DocPartsPreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        DocSection("Alur satu laporan", sub = "Status dibedakan lewat gaya pin.") {
            DocPoint("edit_note", "1. Kamu melapor", body = "Laporan disimpan di HP dulu.")
        }
        DocNote("SIGAP RI tidak mengirim petugas. Untuk keadaan yang mengancam nyawa, hubungi 112.", icon = "call")
        Accordion(listOf(FaqItem("Apakah lokasi saya dilacak?", "Tidak di latar belakang.")))
        IconList("Tetap bisa dipakai", listOf("Laporan berisi teks"), "check_circle", SigapTheme.colors.success)
    }
}
