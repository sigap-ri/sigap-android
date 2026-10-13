package id.sigapri.designsystem.theme

import java.io.File
import kotlin.math.roundToLong

/**
 * Parser CSS token yang SENGAJA ditulis terpisah dari generator Node (tools/tokens/gen-tokens.mjs), supaya
 * TokenParityTest benar-benar memeriksa hasil generator terhadap design/tokens/(*.css).
 * Semantik var(): dihitung di blok tempat dideklarasikan (catatan di colors.css).
 */
internal class CssTokens(val light: Map<String, String>, val dark: Map<String, String>) {

    companion object {
        fun repoRoot(): File = File(
            System.getProperty("sigap.repoRoot")
                ?: error("System property sigap.repoRoot tidak diset (lihat designsystem/build.gradle.kts)"),
        )

        fun load(dir: File = File(repoRoot(), "design/tokens")): CssTokens {
            val root = linkedMapOf<String, String>()
            val darkDecl = linkedMapOf<String, String>()
            listOf("colors.css", "typography.css", "spacing.css").forEach { name ->
                val css = File(dir, name).readText().replace(Regex("""/\*[\s\S]*?\*/"""), "")
                Regex("""([^{}]+)\{([^{}]*)\}""").findAll(css).forEach { m ->
                    val selector = m.groupValues[1].trim()
                    val target = when (selector) {
                        ":root" -> root
                        "[data-theme=\"dark\"]" -> darkDecl
                        else -> null
                    } ?: return@forEach
                    m.groupValues[2].split(';').forEach { decl ->
                        val i = decl.indexOf(':')
                        if (i > 0) {
                            val key = decl.substring(0, i).trim()
                            if (key.startsWith("--")) target[key] = decl.substring(i + 1).trim()
                        }
                    }
                }
            }
            fun resolve(v: String, scope: Map<String, String>, depth: Int = 0): String {
                check(depth < 20) { "var() terlalu dalam: $v" }
                return Regex("""var\((--[\w-]+)\)""").replace(v) { r ->
                    resolve(scope.getValue(r.groupValues[1]), scope, depth + 1)
                }
            }
            val light = root.mapValues { (_, v) -> resolve(v, root) }
            val darkScope = root + darkDecl
            val dark = root.keys.associateWith { k -> darkDecl[k]?.let { resolve(it, darkScope) } ?: light.getValue(k) }
            return CssTokens(light, dark)
        }

        /** ARGB dari `#RRGGBB` atau `rgba(r,g,b,a)`; null bila bukan warna. */
        fun argb(value: String): Long? {
            Regex("""^#([0-9a-fA-F]{6})$""").find(value)?.let { return 0xFF000000L or it.groupValues[1].toLong(16) }
            Regex("""^rgba\(\s*(\d+)\s*,\s*(\d+)\s*,\s*(\d+)\s*,\s*([\d.]+)\s*\)$""").find(value)?.let { m ->
                val (r, g, b) = m.groupValues.subList(1, 4).map { it.toLong() }
                val a = (m.groupValues[4].toDouble() * 255).roundToLong()
                return (a shl 24) or (r shl 16) or (g shl 8) or b
            }
            return null
        }

        fun px(value: String): Float = value.removeSuffix("px").toFloat()
    }
}
