package id.sigapri.designsystem.testing

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnitType
import id.sigapri.designsystem.component.LabelOverflow
import id.sigapri.designsystem.icon.IconGlyph

/**
 * Pemeriksaan aturan aksesibilitas CLAUDE.md pada pohon semantics:
 * - setiap elemen yang bisa diketuk punya area sentuh ≥ 48×48 dp;
 * - tidak ada label komponen yang meluber ([LabelOverflow]);
 * - teks tidak terpotong kecuali klip yang disengaja (ellipsis);
 * - setiap teks ≥ 12 sp, setiap judul (heading) ≤ 22 sp.
 * Mengembalikan daftar pelanggaran (kosong = lulus).
 */
fun ComposeContentTestRule.auditSemantics(context: String): List<String> {
    val density = density
    val minTouchPx = with(density) { 48f * this.density } - 0.5f
    val nodes = onAllNodes(isRoot().not().or(isRoot()), useUnmergedTree = true).fetchSemanticsNodes()
    val problems = mutableListOf<String>()
    fun describe(n: SemanticsNode): String =
        n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
            ?: n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }
            ?: "node#${n.id}"

    nodes.forEach { n ->
        val c = n.config
        if (c.contains(SemanticsActions.OnClick) && c.getOrNull(SemanticsProperties.Disabled) == null) {
            // touchBoundsInRoot terpotong oleh viewport/gulir (elemen di luar layar = 0×0); ukuran tata letak node
            // (tidak terpotong) tetap dihitung agar elemen yang sekadar tergulir tidak dianggap kecil.
            val b = n.touchBoundsInRoot
            val w = maxOf(b.width, n.size.width.toFloat())
            val h = maxOf(b.height, n.size.height.toFloat())
            if (w < minTouchPx || h < minTouchPx) {
                problems += "$context: target sentuh ${(w / density.density).toInt()}×${(h / density.density).toInt()} dp < 48 — ${describe(n)}"
            }
        }
        if (c.getOrNull(LabelOverflow) == true) problems += "$context: label meluber — ${describe(n)}"
        if (c.getOrNull(IconGlyph) == true) return@forEach
        val layouts = mutableListOf<TextLayoutResult>()
        c.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
        layouts.forEach { layout ->
            val style = layout.layoutInput.style
            val text = layout.layoutInput.text.text
            if (style.fontSize.type == TextUnitType.Sp && style.fontSize.value < 12f) {
                problems += "$context: teks ${style.fontSize} < 12 sp — \"$text\""
            }
            if (c.contains(SemanticsProperties.Heading) && style.fontSize.value > 22f) {
                problems += "$context: judul ${style.fontSize} > 22 sp — \"$text\""
            }
            // Catatan: TextLayoutResult.hasVisualOverflow tidak dipakai — di Compose 1.12 didOverflowWidth bernilai true
            // setiap kali teks lebih sempit dari lebar paragraf. Periksa luapan nyata secara langsung.
            // Lebar baris (kanan − kiri), bukan tepi kanan: teks rata tengah/kanan diposisikan dalam lebar paragraf.
            // Teks di field editable dilewati karena memang menggulir di dalam field.
            val editable = c.contains(SemanticsProperties.EditableText)
            val exceededLines = layout.multiParagraph.didExceedMaxLines
            // Lebar tanpa batas (mis. di dalam baris bergulir horizontal): paragraf selebar ±2,1 miliar px sehingga selisih
            // koordinat tepi kehilangan presisi float — pakai lebar baris langsung (teks tidak membungkus, tanpa spasi akhir).
            // Lebar terbatas: kanan − kiri (getLineWidth ikut menghitung spasi di akhir baris yang membungkus).
            val bounded = layout.layoutInput.constraints.hasBoundedWidth
            val lineWidth = (0 until layout.lineCount).maxOfOrNull {
                if (bounded) layout.getLineRight(it) - layout.getLineLeft(it) else layout.multiParagraph.getLineWidth(it)
            } ?: 0f
            val clippedWidth = lineWidth > layout.size.width + 1f
            val clippedHeight = layout.multiParagraph.height > layout.size.height + 1f
            if (!editable && (exceededLines || clippedWidth || clippedHeight) && layout.layoutInput.overflow != TextOverflow.Ellipsis) {
                val why = when {
                    exceededLines -> "melebihi maxLines"
                    clippedWidth -> "lebar baris ${lineWidth.toInt()} > ${layout.size.width} px"
                    else -> "tinggi ${layout.multiParagraph.height.toInt()} > ${layout.size.height} px"
                }
                problems += "$context: teks terpotong ($why) — \"$text\""
            }
            // Kata patah di tengah (mis. "Menu|nggu"): baris berakhir di huruf dan baris berikutnya diawali huruf.
            if (!editable) {
                for (line in 0 until layout.lineCount - 1) {
                    val end = layout.getLineEnd(line)
                    if (end in 1 until text.length && text[end - 1].isLetterOrDigit() && text[end].isLetterOrDigit()) {
                        problems += "$context: kata patah \"${text.substring(maxOf(0, end - 6), minOf(text.length, end + 6))}\" — \"$text\""
                        break
                    }
                }
            }
        }
    }
    return problems
}
