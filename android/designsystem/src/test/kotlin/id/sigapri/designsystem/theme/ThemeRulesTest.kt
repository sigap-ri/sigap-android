package id.sigapri.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.TextUnitType
import id.sigapri.designsystem.icon.generated.SigapIconSubset
import id.sigapri.designsystem.theme.generated.SigapTokenTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Aturan visual CLAUDE.md yang diperiksa pada level tema. */
class ThemeRulesTest {

    // ---------- Kontras (CLAUDE.md: teks ≥ 4,5:1; non-teks ≥ 3:1 — guidelines/touch-target.html) ----------

    private fun contrast(a: Color, b: Color): Double {
        val la = a.luminance() + 0.05
        val lb = b.luminance() + 0.05
        return maxOf(la, lb) / minOf(la, lb)
    }

    private val textPairs: List<Pair<String, String>> = buildList {
        listOf("--ink-1", "--ink-2", "--ink-3").forEach { fg -> listOf("--paper", "--white", "--paper-2").forEach { add(fg to it) } }
        listOf("--white", "--paper", "--navy-50", "--navy-100").forEach { add("--navy-800" to it) }
        addAll(
            listOf(
                "--on-action" to "--navy-800",
                "--on-action" to "--navy-900",
                "--text-on-inverse" to "--surface-inverse",
                "--text-on-inverse-muted" to "--surface-inverse",
                "--snackbar-fg" to "--snackbar-bg",
                "--snackbar-action" to "--snackbar-bg",
                "--error" to "--white", "--error" to "--error-soft",
                "--success" to "--white", "--success" to "--success-soft",
                "--cat-road-on" to "--cat-road",
                "--ink-2" to "--paper-3",
                "--navy-700" to "--white",
            ),
        )
        listOf("fire", "flood", "road", "slide", "other").forEach { c ->
            listOf("--white", "--paper", "--cat-$c-soft").forEach { add("--cat-$c-ink" to it) }
        }
    }

    /** Pasangan ikon kategori di atas isi pin/chip: non-teks, minimum 3:1. */
    private val iconPairs = listOf("fire", "flood", "road", "slide", "other").map { "--cat-$it-on" to "--cat-$it" }

    /**
     * Kegagalan mode gelap yang berasal dari token design sendiri. Mode gelap tidak memblokir rilis
     * (CLAUDE.md » Keputusan tambahan 2026-10-03 #3); dicatat di docs/visual-diff.md. Daftar ini mencegah
     * regresi baru: pasangan lain yang gagal tetap membuat uji merah.
     */
    private val knownDarkFailures = setOf(
        "--on-action" to "--navy-900", // action-primary-pressed; aplikasi memakai state layer, bukan token ini.
        "--text-on-inverse-muted" to "--surface-inverse", // detail OfflineBanner di mode gelap.
    )

    private fun failures(table: Map<String, Color>): List<String> =
        textPairs.filter { (f, b) -> contrast(table.getValue(f), table.getValue(b)) < 4.5 }.map { "${it.first} di atas ${it.second}" } +
            iconPairs.filter { (f, b) -> contrast(table.getValue(f), table.getValue(b)) < 3.0 }.map { "ikon ${it.first} di atas ${it.second}" }

    @Test
    fun kontrasModeTerangLulusSemua() {
        val failed = failures(SigapTokenTable.colorsLight)
        assertTrue("Kontras terang gagal: $failed", failed.isEmpty())
    }

    @Test
    fun kontrasModeGelapHanyaGagalYangSudahDicatat() {
        val known = knownDarkFailures.map { "${it.first} di atas ${it.second}" }.toSet()
        val failed = failures(SigapTokenTable.colorsDark).toSet()
        assertEquals("Kegagalan kontras gelap berubah — perbarui docs/visual-diff.md", known, failed)
    }

    // ---------- Tipografi (12–22 sp, display tidak diekspor) ----------

    @Test
    fun setiapGayaTeksAntara12dan22sp() {
        DefaultSigapTypography.all().forEach { (name, style) ->
            assertEquals(TextUnitType.Sp, style.fontSize.type)
            assertTrue("$name ${style.fontSize}", style.fontSize.value in 12f..22f)
            assertEquals(TextUnitType.Sp, style.lineHeight.type)
            assertEquals(PlusJakartaSans, style.fontFamily)
        }
        assertFalse(
            "--type-display tidak boleh diekspor ke aplikasi",
            SigapTypography::class.java.declaredFields.any { it.name.contains("display", ignoreCase = true) },
        )
        val inputStyle = DefaultSigapTypography.bodyL
        assertEquals("Isi input wajib 16 sp", 16f, inputStyle.fontSize.value, 0f)
    }

    // ---------- ColorScheme M3 diisi manual ----------

    /** Getter warna Compose di-mangle dengan akhiran `-0d7_KjU` (value class `Color`). */
    private fun slots(scheme: ColorScheme): Map<String, Long> =
        ColorScheme::class.java.methods
            .filter { it.name.startsWith("get") && it.name.endsWith("-0d7_KjU") && it.parameterCount == 0 }
            .associate { it.name.substringBefore('-') to it.invoke(scheme) as Long }

    @Test
    fun tidakAdaSlotM3YangMemakaiDefaultMaterial() {
        val cases = listOf(
            Triple(sigapColorScheme(LightSigapColors), lightColorScheme(), SigapTokenTable.colorsLight),
            Triple(sigapColorScheme(DarkSigapColors), darkColorScheme(), SigapTokenTable.colorsDark),
        )
        cases.forEach { (ours, material, tokens) ->
            val o = slots(ours)
            val m = slots(material)
            assertEquals("jumlah slot warna ColorScheme material3 1.4", 48, o.size)
            // Nilai yang kebetulan sama dengan default Material boleh, asalkan memang token SIGAP
            // (mis. on-action #FFFFFF, error #B3261E). Yang dilarang: nilai bawaan yang bukan token (ungu M3).
            val palette = tokens.values.map { it.value.toLong() }.toSet()
            val leaked = o.filter { (k, v) -> v == m[k] && v !in palette }.keys
            assertTrue("Slot memakai nilai bawaan Material: $leaked", leaked.isEmpty())
            val outsidePalette = o.filterValues { it !in palette }.keys
            assertTrue("Slot di luar palet token: $outsidePalette", outsidePalette.isEmpty())
        }
    }

    // ---------- Amber hanya untuk logo ----------

    @Test
    fun amberTidakAdaDiWarnaUiMaupunColorScheme() {
        val amber = setOf(
            SigapTokenTable.colorsLight.getValue("--amber-on-light").toArgb(),
            SigapTokenTable.colorsLight.getValue("--amber-on-dark").toArgb(),
        )
        assertFalse(SigapColors::class.java.declaredFields.any { it.name.contains("amber", ignoreCase = true) || it.name.startsWith("logo") })
        listOf(LightSigapColors, DarkSigapColors).forEach { colors ->
            val values = SigapColors::class.java.methods
                .filter { it.name.startsWith("get") && it.parameterCount == 0 && it.returnType == Long::class.javaPrimitiveType }
                .map { Color((it.invoke(colors) as Long).toULong()).toArgb() }
            assertTrue("Warna UI bernilai amber", values.none { it in amber })
            val scheme = slots(sigapColorScheme(colors)).values.map { Color(it.toULong()).toArgb() }
            assertTrue("ColorScheme bernilai amber", scheme.none { it in amber })
        }
    }

    // ---------- Ikon ----------

    @Test
    fun setiapLiteralIkonDiDesignSystemAdaDiFontSubset() {
        val src = File(CssTokens.repoRoot(), "android/designsystem/src/main/kotlin")
        // Icon("x"), IconButton("x", …), TopAppBarAction("x", …), BottomNavItem(k, label, "x"), icon/trailingIcon/navIcon = "x"
        val literal = Regex(
            """\b(?:Icon|IconButton|TopAppBarAction)\(\s*(?:name\s*=\s*)?"([a-z0-9_]+)"""" +
                """|\bBottomNavItem\([^,]+,[^,]+,\s*"([a-z0-9_]+)"""" +
                """|\b(?:icon|trailingIcon|navIcon)\s*=\s*"([a-z0-9_]+)"""" +
                """|\b[A-Z][A-Za-z]*\("([a-z_]+)",\s*R\.string""",
        )
        val used = src.walkTopDown().filter { it.extension == "kt" }.flatMap { f ->
            literal.findAll(f.readText()).map { m -> m.groupValues.drop(1).first { it.isNotEmpty() } to f.name }
        }.toList()
        assertTrue(used.isNotEmpty())
        val missing = used.filter { (name, _) -> name !in SigapIconSubset }
        assertTrue("Ikon tidak ada di subset (tambahkan ke tools/fonts/extra-icons.txt lalu jalankan build_fonts.py): $missing", missing.isEmpty())
    }
}
