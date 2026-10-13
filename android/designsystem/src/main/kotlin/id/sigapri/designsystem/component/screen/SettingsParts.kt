package id.sigapri.designsystem.component.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.component.dashedBorder
import id.sigapri.designsystem.icon.Icon
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapShapes
import id.sigapri.designsystem.theme.SigapTheme

/**
 * Kelompok pengaturan (settings.jsx `SettingsGroup`): judul `title-s` ink-2, kartu putih border 1 dp radius 16 dengan
 * padding samping 16, catatan `body-s` ink-3 di bawah. Pemisah antarbaris: [SettingsDivider].
 */
@Composable
fun SettingsGroup(title: String, modifier: Modifier = Modifier, note: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = SigapTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.titleS, color = c.ink2)
        Column(
            Modifier
                .fillMaxWidth()
                .background(c.white, SigapShapes.lg)
                .border(1.dp, c.line, SigapShapes.lg)
                .padding(horizontal = 16.dp),
            content = content,
        )
        if (note != null) Text(note, style = SigapTheme.typography.bodyS, color = c.ink3)
    }
}

/** Garis 1 dp `--line` antarbaris di dalam kartu (settings.jsx `Divider`). */
@Composable
fun SettingsDivider(modifier: Modifier = Modifier, start: Dp = 0.dp) =
    Box(modifier.padding(start = start).fillMaxWidth().height(1.dp).background(SigapTheme.colors.line))

/**
 * Baris profil (profile.jsx `ProfileRow`): ikon 22 navy (error bila [danger]), label `title-s` + nilai `body-s` ink-3,
 * chevron kanan. Tinggi minimum 56, seluruh baris dapat diketuk.
 */
@Composable
fun ProfileRow(
    icon: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    danger: Boolean = false,
    trailing: String? = "chevron_right",
) {
    val c = SigapTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, size = 22.dp, tint = if (danger) c.error else c.navy800)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = SigapTheme.typography.titleS, color = if (danger) c.error else c.ink1)
            if (value != null) Text(value, style = SigapTheme.typography.bodyS, color = c.ink3)
        }
        if (trailing != null) Icon(trailing, size = 22.dp, tint = c.ink3)
    }
}

/** Lingkaran ikon besar (report-saved.jsx 72/36, permissions.jsx 72/36 & 64/32, agency-apply.jsx 64/32). */
@Composable
fun IconBadge(
    icon: String,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    iconSize: Dp = 36.dp,
    background: Color = SigapTheme.colors.navy100,
    tint: Color = SigapTheme.colors.navy800,
    filled: Boolean = false,
    weight: Int = 400,
) {
    Box(modifier.size(size).background(background, SigapShapes.full).clearAndSetSemantics { }, contentAlignment = Alignment.Center) {
        Icon(icon, size = iconSize, filled = filled, weight = weight, tint = tint)
    }
}

/**
 * Kepala langkah (agency-apply.jsx `StepHeader`): bilah kemajuan [total] ruas (tinggi 4, jarak 6), "Langkah N dari M"
 * `label-m` ink-3, judul `headline-m`, isi `body-m` ink-2.
 */
@Composable
fun StepHeader(step: Int, total: Int, stepLabel: String, title: String, modifier: Modifier = Modifier, body: String? = null) {
    val c = SigapTheme.colors
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth().clearAndSetSemantics { }, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            repeat(total) { i ->
                Box(Modifier.weight(1f).height(4.dp).background(if (i <= step) c.navy800 else c.line, SigapShapes.xs))
            }
        }
        Text(stepLabel, style = SigapTheme.typography.labelM, color = c.ink3)
        Text(title, Modifier.semantics { heading() }, style = SigapTheme.typography.headlineM, color = c.ink1)
        if (body != null) Text(body, style = SigapTheme.typography.bodyM, color = c.ink2)
    }
}

/**
 * Baris lampiran (agency-apply.jsx `UploadRow`): garis putus-putus 1,5 radius 12, ikon `upload_file` → `check_circle`
 * (success) setelah terpilih, latar navy-50. Tinggi minimum 72.
 */
@Composable
fun UploadRow(label: String, hint: String, done: Boolean, onPick: () -> Unit, modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 72.dp)
            .clip(SigapShapes.md)
            .background(if (done) c.navy50 else c.white)
            .dashedBorder(1.5.dp, if (done) c.navy200 else c.lineStrong, SigapShapes.radiusMd)
            .clickable(role = Role.Button, onClick = onPick)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (done) "check_circle" else "upload_file", size = 22.dp, filled = done, tint = if (done) c.success else c.navy800)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = SigapTheme.typography.titleS, color = c.ink1)
            Text(hint, style = SigapTheme.typography.bodyS, color = c.ink3)
        }
        if (done) Icon("close", size = 18.dp, tint = c.ink3)
    }
}

/**
 * Laporan mini di ilustrasi onboarding (onboarding.jsx `MiniReport`): inisial 26 dp + teks `body-s`, kartu putih radius 14.
 * Penyimpangan tercatat: border 1 dp alih-alih bayangan `elev-1` (bayangan hanya di atas peta, CLAUDE.md).
 */
@Composable
fun MiniReport(initials: String, text: String, modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
    Row(
        modifier
            .background(c.white, shape)
            .border(1.dp, c.line, shape)
            .padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(26.dp).background(c.paper2, SigapShapes.full), contentAlignment = Alignment.Center) {
            // Inisial 12 sp (sumber 11 px di bawah minimum 12 — Keputusan tambahan #6).
            Text(initials, style = SigapTheme.typography.labelM.copy(fontWeight = FontWeight.Bold), color = c.ink2, maxLines = 1)
        }
        Text(text, style = SigapTheme.typography.bodyS, color = c.ink1, maxLines = 1)
    }
}

/**
 * Baris pilih-banyak (officer.jsx `SplitSheet`): kotak centang 20 radius 4, terpilih = isi navy + latar navy-50.
 * Tinggi minimum 56; garis atas antarbaris lewat [divider].
 */
@Composable
fun CheckRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    body: String? = null,
    divider: Boolean = false,
) {
    val c = SigapTheme.colors
    val line = c.line
    Row(
        modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .drawBehind { if (divider) drawLine(line, Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx()) }
            .background(if (checked) c.navy50 else Color.Transparent)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onCheckedChange)
            .padding(12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .padding(top = 2.dp)
                .size(20.dp)
                .background(if (checked) c.navy800 else Color.Transparent, SigapShapes.xs)
                .border(2.dp, if (checked) c.navy800 else c.ink3, SigapShapes.xs),
            contentAlignment = Alignment.Center,
        ) { if (checked) Icon("check", size = 14.dp, weight = 600, tint = c.onAction) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = SigapTheme.typography.titleS, color = c.ink1)
            if (body != null) Text(body, style = SigapTheme.typography.bodyS, color = c.ink2)
        }
    }
}

/** Kartu angka kontribusi (profile.jsx `stats`): ikon 20, angka `title-l`, label `body-s` ink-2. */
@Composable
fun StatCard(icon: String, value: String, label: String, modifier: Modifier = Modifier) {
    val c = SigapTheme.colors
    Column(
        modifier
            .background(c.white, SigapShapes.lg)
            .border(1.dp, c.line, SigapShapes.lg)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(icon, size = 20.dp, tint = c.navy800)
        Text(value, style = SigapTheme.typography.titleL, color = c.ink1)
        Text(label, style = SigapTheme.typography.bodyS, color = c.ink2)
    }
}

/**
 * Deret [StatCard] sama lebar (profile.jsx, grid 3 kolom). Bila kata terpanjang salah satu kartu tidak muat di
 * kolomnya (skala font besar), kartu menumpuk penuh lebar — kata tidak pernah patah (guidelines/accessibility.html).
 */
@Composable
fun StatRow(modifier: Modifier = Modifier, gap: Dp = 8.dp, content: @Composable () -> Unit) {
    Layout(content, modifier) { items, constraints ->
        val gapPx = gap.roundToPx()
        val maxW = constraints.maxWidth
        if (items.isEmpty()) return@Layout layout(0, 0) {}
        val col = (maxW - gapPx * (items.size - 1)) / items.size
        val fits = constraints.hasBoundedWidth && items.all { it.minIntrinsicWidth(Constraints.Infinity) <= col }
        if (fits) {
            // Tinggi kartu disamakan seperti sel grid.
            val h = items.maxOf { it.maxIntrinsicHeight(col) }
            val placed = items.map { it.measure(Constraints.fixed(col, h)) }
            layout(maxW, h) { placed.forEachIndexed { i, pl -> pl.placeRelative(i * (col + gapPx), 0) } }
        } else {
            val placed = items.map { it.measure(Constraints(minWidth = maxW, maxWidth = maxW)) }
            layout(maxW, placed.sumOf { it.height } + gapPx * (placed.size - 1)) {
                var y = 0
                placed.forEach { pl -> pl.placeRelative(0, y); y += pl.height + gapPx }
            }
        }
    }
}

@SigapPreviews
@Composable
private fun SettingsPartsPreview() = SigapPreviewSurface {
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsGroup("Akun", note = "Berlaku untuk laporan baru.") {
            ProfileRow("badge", "Nama tampilan", onClick = {}, value = "Rina Saraswati")
            SettingsDivider()
            ProfileRow("logout", "Keluar", onClick = {}, danger = true, trailing = null)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            IconBadge("download_done")
            IconBadge("location_off", size = 64.dp, iconSize = 32.dp, background = SigapTheme.colors.paper2, tint = SigapTheme.colors.ink2)
        }
        StepHeader(1, 3, "Langkah 2 dari 3", "Bukti kepegawaian", body = "Dipakai admin SIGAP RI.")
        UploadRow("Surat tugas atau kartu pegawai", "PDF atau foto, maks 5 MB", done = false, onPick = {})
        MiniReport("RS", "Air masuk rumah RT 04")
        CheckRow("Warga (anonim) · 14.05", checked = true, onCheckedChange = {}, body = "Air sudah sepaha di depan musala.")
        StatRow {
            StatCard("assignment", "14", "Laporan terkirim")
            StatCard("call_merge", "9", "Tergabung ke kejadian")
            StatCard("groups", "31", "Konfirmasi diberikan")
        }
    }
}
