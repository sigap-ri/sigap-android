package id.sigapri.core

import id.sigapri.core.data.CommentRules
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

/** Format copy (design/readme.md » Konten) dan aturan komentar (CLAUDE.md » Angka ambang). */
class FormatAndRulesTest {
    private val now = Instant.parse("2026-09-26T10:30:00Z") // 17.30 WIB

    @Test
    fun jam24DenganTitikDalamWib() {
        assertEquals("17.30", SigapFormat.clock(now))
        assertEquals("05.05", SigapFormat.clock(Instant.parse("2026-09-25T22:05:00Z")))
    }

    @Test
    fun umurRelatifMengikutiKosakataDesign() {
        assertEquals("25 mnt lalu", SigapFormat.ageShort(now.minusSeconds(25 * 60), now))
        assertEquals("1 mnt lalu", SigapFormat.ageShort(now.minusSeconds(10), now))
        assertEquals("3 jam lalu", SigapFormat.ageShort(now.minusSeconds(3 * 3600), now))
        assertEquals("kemarin", SigapFormat.ageShort(Instant.parse("2026-09-25T12:00:00Z"), now))
        assertEquals("23 Sep", SigapFormat.ageShort(Instant.parse("2026-09-23T03:00:00Z"), now))
        assertEquals("6 menit lalu", SigapFormat.ageLong(now.minusSeconds(6 * 60), now))
    }

    @Test
    fun jamDenganHari() {
        assertEquals("Kemarin, 21.40", SigapFormat.dayClock(Instant.parse("2026-09-25T14:40:00Z"), now))
        assertEquals("23 Sep, 05.10", SigapFormat.dayClock(Instant.parse("2026-09-22T22:10:00Z"), now))
    }

    @Test
    fun waktuKejadian() {
        val start = Instant.parse("2026-09-26T06:40:00Z")
        val last = Instant.parse("2026-09-26T09:52:00Z")
        assertEquals("Mulai 13.40 · laporan terakhir 16.52", SigapFormat.incidentTime(start, last, 23, now))
        assertEquals("Dilaporkan 13.40", SigapFormat.incidentTime(start, start, 1, now))
    }

    @Test
    fun jarakDesimalKoma() {
        assertEquals("350 m", SigapFormat.distance(347.0))
        assertEquals("1,4 km", SigapFormat.distance(1_400.0))
        assertEquals("2 km", SigapFormat.distance(2_000.0))
        assertEquals("12 km", SigapFormat.distance(12_300.0))
    }

    @Test
    fun radiusDanKoordinatDesimalKoma() {
        assertEquals("500 m", SigapFormat.radius(500))
        assertEquals("1 km", SigapFormat.radius(1_000))
        assertEquals("1,5 km", SigapFormat.radius(1_500))
        assertEquals("-6,1912, 106,7879", SigapFormat.coords(GeoPoint(-6.19123, 106.78791)))
    }

    @Test
    fun arahDelapanMataAngin() {
        assertEquals("ke utara", SigapFormat.direction(5.0))
        assertEquals("ke barat laut", SigapFormat.direction(315.0))
        assertEquals("ke tenggara", SigapFormat.direction(140.0))
        assertEquals("ke utara", SigapFormat.direction(-10.0))
    }

    @Test
    fun namaRingkas() {
        assertEquals("Rina S.", SigapFormat.shortName("Rina Saraswati"))
        assertEquals("Budi", SigapFormat.shortName("Budi"))
    }

    @Test
    fun komentarTanpaTautanAtauNomorHp() {
        assertEquals(CommentRules.Issue.LINK, CommentRules.issueOf("cek www.contoh.com"))
        assertEquals(CommentRules.Issue.LINK, CommentRules.issueOf("info di posko.id ya"))
        assertEquals(CommentRules.Issue.PHONE, CommentRules.issueOf("hubungi 0812 3456 7890"))
        assertEquals(CommentRules.Issue.PHONE, CommentRules.issueOf("+62 812-3456-7890"))
        assertNull(CommentRules.issueOf("Pompa sudah jalan sejak 14.45"))
        assertNull(CommentRules.issueOf("Posko buka 08.00 - 12.00"))
        assertNull(CommentRules.issueOf("Jadwal 08.00-12.00 13.00-15.00"))
        assertEquals(CommentRules.Issue.PHONE, CommentRules.issueOf("WA 0812-345-678"))
    }

    @Test
    fun komentarMinimalTigaHurufDanMaksimalLimaPerJam() {
        assertFalse(CommentRules.canPost("ok", 0))
        assertTrue(CommentRules.canPost("Air mulai surut", 4))
        assertFalse(CommentRules.canPost("Air mulai surut", 5))
    }
}
