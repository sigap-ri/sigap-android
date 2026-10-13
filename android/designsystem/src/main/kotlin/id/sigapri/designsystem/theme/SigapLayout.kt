package id.sigapri.designsystem.theme

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ukuran tata letak LAYAR yang tidak punya token di design/tokens, disalin apa adanya dari file layar di
 * design/ui_kits/android (frame 360×800). Modul :app tidak boleh menulis angka dp sendiri (`checkDesignRules`);
 * setiap nilai di sini menyebut sumbernya. Nilai yang sama dengan token memakai token, bukan angka.
 */
object SigapLayout {
    // ---------------- Umum (pola berulang di ui_kits/android) ----------------
    /** Garis pemisah & border kartu `1px solid var(--line)`. */
    val hairline: Dp = 1.dp
    /** Ukuran ikon kecil yang dipakai berulang: 14 (label aktif pencarian), 16, 18 (catatan), 20, 22. */
    val icon14: Dp = 14.dp
    val icon16: Dp = 16.dp
    val icon18: Dp = 18.dp
    val icon20: Dp = 20.dp
    /** Jarak `gap: 6` / `marginBottom: 6` dan `gap: 10` (catatan berikon). */
    val gap6: Dp = 6.dp
    val gap10: Dp = 10.dp
    /** Padding horizontal catatan feed/tip `14px`. */
    val notePadding: Dp = 14.dp

    // ---------------- Skeleton (states.jsx) ----------------
    val skeletonLine: Dp = 14.dp
    val skeletonLineSm: Dp = 10.dp
    val skeletonLineXs: Dp = 12.dp
    val skeletonChipW: Dp = 84.dp
    val skeletonChipH: Dp = 20.dp
    val skeletonTitle: Dp = 24.dp
    val skeletonTitleRadius: Dp = 6.dp
    val skeletonStatusW: Dp = 92.dp
    val skeletonCatW: Dp = 56.dp
    val skeletonHeadW: Dp = 128.dp
    val skeletonHeadH: Dp = 18.dp
    val skeletonButtonW: Dp = 96.dp

    // ---------------- Beranda (home-screen.jsx, states.jsx) ----------------
    /** `BottomNav` tinggi 80 (home-screen.jsx `bottom: 80` untuk sheet). */
    val bottomNavHeight: Dp = 80.dp
    /** `SHEET_TOPS.peek` 560 → tinggi sheet terlihat di atas BottomNav = 800 − 80 − 560. */
    val sheetPeek: Dp = 160.dp
    /** `SHEET_TOPS.half` 404 → 800 − 80 − 404. */
    val sheetHalf: Dp = 316.dp
    /** `SHEET_TOPS.full` 128 — jarak tepi atas sheet penuh dari atas layar. */
    val sheetFullTop: Dp = 128.dp
    /** Pengalih Peta/Feed menggeser sheet turun 48 (home-screen.jsx `+ 48`). */
    val sheetToggleShift: Dp = 48.dp
    /** states.jsx loading/kosong `sheetTop` 488 → 800 − 80 − 488. */
    val sheetStateLoading: Dp = 232.dp
    /** FAB `top: sheetTop − 76`: tepi atas FAB 76 di atas sheet. */
    val fabAboveSheet: Dp = 76.dp
    /** Tombol "Lokasi saya" `top: sheetTop − 140`, `right: 20`. */
    val locateAboveSheet: Dp = 140.dp
    val locateEnd: Dp = 20.dp
    /** FAB saat sheet penuh/offline: `bottom: 96`, `right: 16`. */
    val fabBottomOverNav: Dp = 96.dp
    /** Atribusi OSM `left: 8`, `top: sheetTop − 30` (chip 24 → tepi bawah 6 di atas sheet). */
    val attributionStart: Dp = 8.dp
    val attributionAboveSheet: Dp = 6.dp
    /** Garis pemisah baris daftar sheet `marginLeft: 68`. */
    val sheetDividerInset: Dp = 68.dp
    /** Snackbar di atas BottomNav: `bottom: 92`. */
    val snackbarAboveNav: Dp = 92.dp

    // ---------------- SearchBar / HomeToggle (home-screen.jsx, feed.jsx) ----------------
    val searchBarHeight: Dp = 56.dp
    /** HomeToggle opsi `minHeight: 40` di dalam padding 4. */
    val toggleOptionHeight: Dp = 40.dp

    // ---------------- Pencarian (search.jsx) ----------------
    /** Field pencarian tinggi 48, radius 24, padding kiri 14. */
    val searchFieldStart: Dp = 14.dp
    val searchRecentRow: Dp = 56.dp
    val searchResultRow: Dp = 72.dp
    val searchResultIcon: Dp = 40.dp
    /** Jarak ikon–teks baris pencarian `gap: 14`. */
    val searchRowGap: Dp = 14.dp

    // ---------------- Detail (detail-screen.jsx, states.jsx) ----------------
    /** Ikon kategori di kepala Detail 28. */
    val detailGlyph: Dp = 28.dp
    /** Teks penjelas konfirmasi `paddingLeft: 34`. */
    val signalNoteInset: Dp = 34.dp
    /** Ikon SignalRow 22. */
    val signalIcon: Dp = 22.dp
    /** Pemisah daftar laporan `marginLeft: 48`, komentar `marginLeft: 44`. */
    val reportDividerInset: Dp = 48.dp
    val commentDividerInset: Dp = 44.dp
    /** Snackbar Detail `bottom: 132` (di atas bilah aksi). */
    val detailSnackbarBottom: Dp = 132.dp
    /** Bilah aksi bawah `padding: 10px 16px 16px`. */
    val actionBarTop: Dp = 10.dp
    /** Kepala sheet "Masih terjadi?" glyph 44; "Kabari orang terdekat" glyph 40. */
    val stillGlyph: Dp = 44.dp
    /** Skeleton Detail (states.jsx). */
    val skeletonMedia: Dp = 120.dp
    val skeletonCardTall: Dp = 112.dp
    val skeletonCardAi: Dp = 124.dp

    // ---------------- Penampil foto (capture.jsx PhotoViewer) ----------------
    val viewerThumb: Dp = 52.dp
    val viewerThumbBorder: Dp = 2.dp
    /** Garis diagonal latar foto 16, foto sensitif 12, thumbnail 8/6. */
    val viewerStripe: Dp = 16.dp
    val viewerStripeSensitive: Dp = 12.dp
    val viewerThumbStripe: Dp = 8.dp
    val viewerThumbStripeSensitive: Dp = 6.dp
    val viewerPlaceholderIcon: Dp = 44.dp
    val viewerSensitiveIcon: Dp = 34.dp

    // ---------------- Form Lapor & Laporan Saya (report-form.jsx, report-saved.jsx, my-reports.jsx) ----------------
    /** Jarak judul–anak `gap: 2` (FormSection subtipe, bar bawah form, judul + keterangan). */
    val gap2: Dp = 2.dp
    /** Ubin foto form 104×104 (MediaTile `width={104} height={104}`). */
    val formMediaTile: Dp = 104.dp
    /** Lingkaran ikon "Laporan tersimpan" 72, ikon `download_done` 36. */
    val savedBadge: Dp = 72.dp
    val savedIcon: Dp = 36.dp

    // ---------------- Onboarding, masuk, izin (onboarding.jsx, permissions.jsx) ----------------
    /** Kepala onboarding tinggi 64 (sama dengan TopAppBar). */
    val headerHeight: Dp = 64.dp
    /** Logo kepala onboarding 24; logo layar masuk 32. */
    val logoSmall: Dp = 24.dp
    val logoLarge: Dp = 32.dp
    /** Panel ilustrasi onboarding tinggi 280, radius 24. */
    val onboardingPanel: Dp = 280.dp
    val onboardingPanelRadius: Dp = 24.dp
    /** Jarak ilustrasi–teks onboarding 28; indentasi laporan mini ketiga 44; lebar kartu kejadian ilustrasi 296. */
    val gap28: Dp = 28.dp
    val onboardingIndent: Dp = 44.dp
    val onboardingCard: Dp = 296.dp
    /** Radius kartu ilustrasi onboarding 14 (`borderRadius: 14`). */
    val radius14: Dp = 14.dp
    /** Jarak ikon–teks butir izin `gap: 14`. */
    val gap14: Dp = 14.dp
    /** Lingkaran ikon 64/32 (izin ditolak, pengajuan diperiksa, avatar profil). */
    val badge64: Dp = 64.dp
    val badgeIcon32: Dp = 32.dp
    /** Ikon kartu besar 36 (riwayat kejadian, form update resmi). */
    val glyph36: Dp = 36.dp

    // ---------------- Area Pantau (watch-areas.jsx, empty-states.jsx) ----------------
    /** Peta daftar 260, peta ubah area 272, peta keadaan kosong 220. */
    val areaMap: Dp = 260.dp
    val areaEditMap: Dp = 272.dp
    val areaEmptyMap: Dp = 220.dp
    /** Lingkaran contoh keadaan kosong 132 dengan ikon `add_circle` 30 dan garis putus-putus 2. */
    val areaEmptyCircle: Dp = 132.dp
    val areaEmptyIcon: Dp = 30.dp
    val areaEmptyStroke: Dp = 2.dp
    /** Lembar ubah area naik 24 menutupi tepi bawah peta (`marginTop: -24`). */
    val areaSheetOverlap: Dp = 24.dp

    // ---------------- Dokumen (rules.jsx PrivacyScreen) ----------------
    /** Kolom nilai "Lama penyimpanan" `maxWidth: 150`. */
    val privacyValueMax: Dp = 150.dp

    // ---------------- Mode petugas (officer.jsx, detail-screen.jsx) ----------------
    /** Tombol melayang "Pisahkan laporan" `right: 16, bottom: 148`. */
    val splitButtonBottom: Dp = 148.dp

    // ---------------- Peta (map-view.jsx) ----------------
    /** UserDot: halo 44 (18% warna lokasi), titik 16, cincin 3. */
    val userHalo: Dp = 44.dp
    val userDot: Dp = 16.dp
    val userRing: Dp = 3.dp
    /** OsmAttribution: `minHeight: 24`, `padding: 0 6px`, radius 4 (= `--radius-xs`). */
    val attributionHeight: Dp = 24.dp
    val attributionPadding: Dp = 6.dp
    /** Jarak minimum antar-pin sebelum digabung menjadi cluster (prompt Tahap 4: < 48 dp = target sentuh). */
    val clusterDistance: Dp = 48.dp
}
