package id.sigapri.designsystem.theme

import androidx.compose.ui.graphics.toArgb
import id.sigapri.designsystem.theme.generated.SigapTokenTable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

/** Setiap token di design/tokens/(*.css) (terang & gelap) harus identik dengan tabel Kotlin hasil generator. */
class TokenParityTest {
    private val css = CssTokens.load()

    @Test
    fun setiapTokenCssTercakupTabel() {
        val covered = SigapTokenTable.colorsLight.keys + SigapTokenTable.dimensionsDp.keys + SigapTokenTable.numbers.keys +
            SigapTokenTable.fontMetricsSp.keys + SigapTokenTable.typeStyles.keys + SigapTokenTable.shadows.keys +
            SigapTokenTable.durationsMs.keys + SigapTokenTable.easings.keys + "--font-sans"
        val missing = css.light.keys - covered
        val extra = covered - css.light.keys
        assertTrue("Token CSS tanpa padanan Kotlin: $missing", missing.isEmpty())
        assertTrue("Token Kotlin tanpa sumber CSS: $extra", extra.isEmpty())
        assertEquals(152, css.light.size)
    }

    @Test
    fun warnaTerangDanGelapIdentik() {
        listOf("terang" to (css.light to SigapTokenTable.colorsLight), "gelap" to (css.dark to SigapTokenTable.colorsDark))
            .forEach { (theme, pair) ->
                val (source, table) = pair
                val colorTokens = source.filterValues { CssTokens.argb(it) != null }
                assertEquals("jumlah warna $theme", colorTokens.size, table.size)
                colorTokens.forEach { (name, value) ->
                    val expected = CssTokens.argb(value)!!
                    val actual = table.getValue(name).toArgb().toLong() and 0xFFFFFFFFL
                    val rgbOk = (expected and 0xFFFFFF) == (actual and 0xFFFFFF)
                    val alphaOk = abs((expected ushr 24) - (actual ushr 24)) <= 1
                    assertTrue("$theme $name: CSS $value ≠ Kotlin #${actual.toString(16)}", rgbOk && alphaOk)
                }
            }
    }

    @Test
    fun dimensiAngkaDanMetrikFontIdentik() {
        SigapTokenTable.dimensionsDp.forEach { (k, v) -> assertEquals(k, CssTokens.px(css.light.getValue(k)), v, 0f) }
        SigapTokenTable.fontMetricsSp.forEach { (k, v) -> assertEquals(k, CssTokens.px(css.light.getValue(k)), v, 0f) }
        SigapTokenTable.numbers.forEach { (k, v) -> assertEquals(k, css.light.getValue(k).toFloat(), v, 0f) }
        SigapTokenTable.durationsMs.forEach { (k, v) -> assertEquals(k, css.light.getValue(k).removeSuffix("ms").toInt(), v) }
    }

    @Test
    fun gayaTeksIdentik() {
        SigapTokenTable.typeStyles.forEach { (k, t) ->
            val m = Regex("""^(\d+)\s+([\d.]+)px/([\d.]+)px\s""").find(css.light.getValue(k))!!
            assertEquals("$k berat", m.groupValues[1].toInt(), t.weight)
            assertEquals("$k ukuran", m.groupValues[2].toFloat(), t.sizeSp, 0f)
            assertEquals("$k tinggi baris", m.groupValues[3].toFloat(), t.lineHeightSp, 0f)
        }
        assertTrue(css.light.getValue("--font-sans").startsWith("'${SigapTokenTable.FONT_FAMILY_PRIMARY}'"))
    }

    @Test
    fun bayanganDanEasingIdentik() {
        SigapTokenTable.shadows.forEach { (k, layers) ->
            val parts = css.light.getValue(k).split(Regex(""",(?![^(]*\))""")).map { it.trim() }
            assertEquals("$k jumlah lapis", parts.size, layers.size)
            parts.zip(layers).forEach { (src, layer) ->
                val m = Regex("""^(-?[\d.]+)(?:px)?\s+(-?[\d.]+)(?:px)?\s+(-?[\d.]+)(?:px)?\s+(rgba\([^)]*\))$""").find(src)!!
                assertEquals(m.groupValues[1].toFloat(), layer.offsetX, 0f)
                assertEquals(m.groupValues[2].toFloat(), layer.offsetY, 0f)
                assertEquals(m.groupValues[3].toFloat(), layer.blur, 0f)
                val expected = CssTokens.argb(m.groupValues[4])!!
                val actual = layer.color.toArgb().toLong() and 0xFFFFFFFFL
                assertTrue("$k warna", (expected and 0xFFFFFF) == (actual and 0xFFFFFF) && abs((expected ushr 24) - (actual ushr 24)) <= 1)
            }
        }
        SigapTokenTable.easings.forEach { (k, pts) ->
            val src = Regex("""cubic-bezier\(([^)]+)\)""").find(css.light.getValue(k))!!.groupValues[1].split(',').map { it.trim().toFloat() }
            assertEquals(k, src, pts)
        }
    }

    @Test
    fun aliasGelapDihitungDiBloknya() {
        // Contoh dari catatan colors.css: alias diulang di blok gelap sehingga memakai nilai dasar gelap.
        assertEquals(SigapTokenTable.colorsDark.getValue("--paper"), SigapTokenTable.colorsDark.getValue("--surface-app"))
        assertEquals(SigapTokenTable.colorsDark.getValue("--navy-800"), SigapTokenTable.colorsDark.getValue("--action-primary"))
        // on-action berbalik gelap di mode gelap (README: jangan tulis #FFFFFF di atas navy).
        assertEquals(0xFF0B1220.toInt(), SigapTokenTable.colorsDark.getValue("--on-action").toArgb())
        assertEquals(0xFFFFFFFF.toInt(), SigapTokenTable.colorsLight.getValue("--on-action").toArgb())
    }
}
