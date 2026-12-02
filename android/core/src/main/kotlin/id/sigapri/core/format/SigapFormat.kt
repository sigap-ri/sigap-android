package id.sigapri.core.format

import id.sigapri.core.model.GeoPoint
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Format waktu, jarak, koordinat, dan arah untuk copy warga (design/readme.md » Konten): waktu 24 jam dengan titik ("10.32"),
 * relatif untuk kesegaran ("25 mnt lalu", "3 jam lalu", "kemarin"), desimal koma ("1,4 km"), zona WIB.
 * Kosakata hanya yang dipakai design (data*.js); tidak ada bentuk baru.
 */
object SigapFormat {
    val WIB: ZoneId = ZoneId.of("Asia/Jakarta")
    private val ID = Locale.forLanguageTag("id-ID")
    private val clockFmt = DateTimeFormatter.ofPattern("HH.mm", ID).withZone(WIB)
    private val dayFmt = DateTimeFormatter.ofPattern("d MMM", ID).withZone(WIB)

    /** "16.40" */
    fun clock(t: Instant): String = clockFmt.format(t)

    /** "23 Sep" (history.jsx `period`). */
    fun day(t: Instant): String = dayFmt.format(t).replace(".", "")

    private fun isYesterday(t: Instant, now: Instant): Boolean =
        t.atZone(WIB).toLocalDate() == now.atZone(WIB).toLocalDate().minusDays(1)

    private fun isToday(t: Instant, now: Instant): Boolean = t.atZone(WIB).toLocalDate() == now.atZone(WIB).toLocalDate()

    /** Umur ringkas kartu/pin (data.js `age`, `statusMeta`): "25 mnt lalu", "1 jam lalu", "kemarin", "23 Sep". */
    fun ageShort(t: Instant, now: Instant): String = relative(t, now, "mnt")

    /** Umur panjang ringkasan AI (data.js `ai.updated`): "6 menit lalu", "1 jam lalu", "kemarin". */
    fun ageLong(t: Instant, now: Instant): String = relative(t, now, "menit")

    private fun relative(t: Instant, now: Instant, minuteWord: String): String {
        val d = Duration.between(t, now).coerceAtLeast(Duration.ZERO)
        return when {
            d.toMinutes() < 60 -> "${d.toMinutes().coerceAtLeast(1)} $minuteWord lalu"
            d.toHours() < 24 && (isToday(t, now) || d.toHours() < 6) -> "${d.toHours()} jam lalu"
            isYesterday(t, now) || d.toHours() < 24 -> "kemarin"
            else -> day(t)
        }
    }

    /** Jam dengan hari bila bukan hari ini (notifications data-3.js): "16.40", "Kemarin, 21.40", "23 Sep, 05.10". */
    fun dayClock(t: Instant, now: Instant): String = when {
        isToday(t, now) -> clock(t)
        isYesterday(t, now) -> "Kemarin, ${clock(t)}"
        else -> "${day(t)}, ${clock(t)}"
    }

    /** Waktu Detail (data.js `detail.time`): "Mulai 13.40 · laporan terakhir 16.52" atau "Dilaporkan 16.40". */
    fun incidentTime(startedAt: Instant, lastReportAt: Instant, reportCount: Int, now: Instant): String {
        fun at(t: Instant) = if (isToday(t, now)) clock(t) else dayClock(t, now).replaceFirstChar { it.lowercase() }
        return if (reportCount <= 1) "Dilaporkan ${at(startedAt)}" else "Mulai ${at(startedAt)} · laporan terakhir ${at(lastReportAt)}"
    }

    /** "350 m" (dibulatkan 10 m), "1,4 km", "2 km" (tanpa ",0"), "12 km". */
    fun distance(meters: Double): String = when {
        meters < 995 -> "${((meters / 10).roundToInt() * 10).coerceAtLeast(10)} m"
        meters < 9_950 -> String.format(ID, "%.1f", meters / 1000.0).removeSuffix(",0").removeSuffix(".0") + " km"
        else -> "${(meters / 1000.0).roundToInt()} km"
    }

    /** Radius Area Pantau / jarak notifikasi (watch-areas.jsx `fmtRadius`): "500 m", "1 km", "1,5 km". */
    fun radius(meters: Int): String =
        if (meters >= 1000) (meters / 1000.0).toString().removeSuffix(".0").replace('.', ',') + " km" else "$meters m"

    /** Koordinat titik (data-2.js `coords`): "-6,1912, 106,7879" — 4 desimal, desimal koma. */
    fun coords(p: GeoPoint): String = String.format(ID, "%.4f, %.4f", p.lat, p.lng)

    /** Nama tampilan ringkas (detail-screen.jsx: komentar sendiri "Rina S."): "Rina Saraswati" → "Rina S.". */
    fun shortName(full: String): String {
        val parts = full.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return if (parts.size < 2) full.trim() else "${parts.first()} ${parts.last().first()}."
    }

    /** Arah delapan mata angin dari bearing (data.js `dir`): "ke utara", "ke barat laut". */
    fun direction(bearingDeg: Double): String {
        val names = arrayOf("utara", "timur laut", "timur", "tenggara", "selatan", "barat daya", "barat", "barat laut")
        val i = (((bearingDeg % 360 + 360) % 360 + 22.5) / 45.0).toInt() % 8
        return "ke ${names[i]}"
    }
}
