package id.sigapri.core.data

import java.time.Duration

/**
 * Aturan komentar warga (CLAUDE.md » Angka ambang; Keputusan tambahan #2): 3–280 karakter, maks 5 per jam, tanpa
 * tautan atau nomor HP. Pola disalin dari design/ui_kits/android/detail-screen.jsx (`commentIssue`). Dipakai UI
 * (pesan langsung di bawah kolom) dan server palsu; server asli menegakkannya lagi.
 */
object CommentRules {
    const val MIN_LENGTH = 3
    const val MAX_LENGTH = 280
    const val MAX_PER_HOUR = 5
    val RATE_WINDOW: Duration = Duration.ofHours(1)

    enum class Issue { LINK, PHONE }

    private val link = Regex("""(https?://|www\.|\b[a-z0-9-]+\.(com|id|net|org|co|ly|me)\b)""", RegexOption.IGNORE_CASE)

    /**
     * Nomor HP Indonesia setelah pemisah dibuang: "08…"/"+62 8…" diikuti 8–11 digit, tanpa digit lain di sekitarnya.
     * Lebih tepat dari pola prototipe `(\+?62|0)8[\d\s.-]{7,}` yang juga menandai jam ("Posko buka 08.00 - 12.00").
     * Sama dengan usulan SQL `post_comment`.
     */
    private val phone = Regex("""(?<!\d)(\+?62|0)8\d{8,11}(?!\d)""")
    private val separators = Regex("""[\s.()\-]""")

    fun issueOf(text: String): Issue? = when {
        link.containsMatchIn(text) -> Issue.LINK
        phone.containsMatchIn(text.replace(separators, "")) -> Issue.PHONE
        else -> null
    }

    fun canPost(text: String, postedInLastHour: Int): Boolean =
        text.trim().length >= MIN_LENGTH && issueOf(text) == null && postedInLastHour < MAX_PER_HOUR
}
