# SIGAP RI — aturan untuk Claude Code

## Produk dalam satu paragraf
SIGAP RI adalah aplikasi pelaporan bencana berbasis komunitas di Jakarta. Warga melaporkan kejadian (banjir, kebakaran, jalan tertutup, longsor, lainnya). Laporan tentang kejadian yang sama digabung sistem menjadi satu Incident, sehingga peta menampilkan satu pin per kejadian. Prinsip: banyak laporan → satu kejadian → satu gambaran yang jelas. Ini aplikasi darurat, bukan media sosial: tenang, jelas, bisa diandalkan saat sinyal buruk.

## Sumber kebenaran (baca, jangan tebak)
Folder `design/` adalah design system (read-only — jangan diubah dari repo kode, kecuali atas keputusan pemilik proyek seperti gaya Apple 2026-12-02). Urutan prioritas kalau ada konflik:
1. `design/daftar-kesepakatan.md` dan `design/keputusan-produk.md` — keputusan produk dan angka ambang. Dikoreksi oleh bagian "Keputusan tambahan" di bawah.
2. `design/tokens/*.css` — semua warna, tipografi, spacing, radius, elevasi, motion. Nilai di sini menang atas ingatanmu tentang Material 3.
3. `design/components/**/*.jsx` + `*.d.ts` + `*.prompt.md` — perilaku dan props tiap komponen.
4. `design/ui_kits/android/*.jsx` — susunan layar. `design/ui_kits/android/index.html` adalah prototipe 66 layar; `prototype.jsx` berisi daftar alur (`FLOWS`) dan router semua layar.
5. `design/ui_kits/admin/` — panel moderasi web.
6. `design/ui_kits/android/data*.js` dan `design/ui_kits/admin/data.js` — bentuk data contoh. Ini BUKAN kontrak API. Kontrak data ada di `docs/data-contract.md` (usulan) sampai backend menerbitkan skema Supabase resmi. Kalau berbeda, kontrak menang dan data contoh yang disesuaikan.
7. `design/readme.md` — panduan konten, visual, ikon.

Sebelum membuat layar atau komponen apa pun, buka file sumbernya dan salin nilainya. Jangan membulatkan angka ke kelipatan 4/8 dan jangan mengganti dengan default Material.

## Stack
- Android (`android/`): Kotlin 2.4, **layout XML / View system** (Material Components 3) sesuai `MATERI_MTS.md` — Jetpack Compose sudah dihapus seluruhnya (Keputusan #31, rencana `docs/rencana-xml.md`), minSdk 29, compile/targetSdk 37, AGP 9.2.1 + Gradle 9.6 (AGP tidak boleh melebihi versi yang didukung Android Studio pemilik proyek — 2026.1.1 mendukung s.d. AGP 9.2.1). Activity + Intent & Fragment (tab), Preference library, Hilt, Room, WorkManager, kotlinx.serialization, Coil, MapLibre Android (tile OpenFreeMap, atribusi © OpenStreetMap wajib tampil), CameraX (foto saja).
- Modul: `:designsystem` (tema + komponen, bebas domain), `:core` (domain, data, Room, WorkManager, Supabase, fake), `:app` (navigasi, layar, flavor `mock`/`prod`).
- Backend prod: **Supabase** lewat REST dengan **Retrofit + Gson** di atas OkHttp (Auth OTP telepon, PostgREST RPC, Storage) — X9, 2026-12-13; supabase-kt/Ktor dihapus. Isi RPC tetap memakai kontrak kotlinx.serialization `SigapJson`. Tanpa Realtime: data dimuat ulang saat layar dibuka + WorkManager. Kredensial di `android/local.properties` dan `admin/.env.local`, diisi pemilik proyek — tidak pernah ditulis Claude.
- Admin web (`admin/`): React 18 + TypeScript + Vite. Impor `design/styles.css` langsung — token CSS dipakai apa adanya, tidak diterjemahkan. supabase-js untuk prod.
- Mock: Android memakai Fake di build variant `mock`; admin memakai MSW. Keduanya membaca fixture yang dihasilkan `tools/fixtures/` dari `data*.js`.
- Semua perintah Gradle lewat `scripts/gw.ps1` (mengeset `JAVA_HOME` ke JBR Android Studio).

## Aturan visual yang tidak boleh dilanggar
- Gaya visual mengikuti DESIGN.md Apple (awesome-design-md, keputusan pemilik 2026-12-02) dengan palet logo sigapRI (2026-12-06): latar krem `#F9F7DC`, kartu putih ber-hairline, ink hangat `#231C17`, blok penekanan = dark tile `--surface-inverse`.
- Merah bata logo `#C43C1E` (`--brand-800`; gelap `#F07A5A`) satu-satunya warna aksi. Logo = `design/assets/logo*.svg` (dilacak dari `design/assets/logo-source.png`), komponen `Logo` (varian Full/Stacked/Mark/Wordmark/AppIcon) — jangan menggambar ulang logo dengan teks/font. Oranye/kuning tetap milik kategori di peta, tidak pernah untuk aksi.
- Kategori selalu ikon + label, tidak pernah warna saja. Status dibedakan lewat gaya pin (penuh / outline / pudar 50% / abu), bukan warna.
- Font hanya Inter (pengganti terbuka SF Pro; SF Pro tidak boleh dibundel). Berat 400/600/700 — 800 hanya untuk wordmark logo. Jarak huruf dari token `--ls-*`. Ukuran teks dalam **sp**, bukan dp. Minimum 12 sp. Judul di dalam aplikasi maksimum 24 sp (`headline-l`). Token `display` (28) tidak dipakai di aplikasi. Isi input minimal 16 sp (`body-l` 17).
- Target sentuh minimum 48 dp. Kontras teks minimum 4.5:1.
- Tanpa gradasi dekoratif (pengecualian pemilik 2026-12-03: rona tunggal terang-di-puncak pada ikon kategori & pin, V85), tanpa emoji, tanpa status bar palsu, tanpa Garuda/lambang instansi/komposisi merah-putih.
- Ikon: Material Symbols Rounded, weight 400, 24 dp untuk UI; versi filled hanya untuk state aktif. Ikon kategori & subtipe = ilustrasi berwarna Icons8 Fluency (`design/assets/categories/`, `R.drawable.ic_cat_*`/`ic_sub_*`), lihat keputusan #28.
- Bayangan hanya untuk elemen yang melayang di atas peta. Kartu di atas latar kertas memakai border 1 dp, bukan bayangan.
- Kaca (glass, `theme/SigapGlass.kt`, token `--glass-*`) hanya untuk lapisan navigasi & kontrol yang melayang di atas konten: bilah cari, pengalih Peta/Feed, tombol peta, sheet, navigasi bawah, top bar. Kartu isi tetap padat. Efeknya Liquid Glass (`haze-glass`, gaya Regular: pembiasan, kilau, tepi bercahaya). Gaya iOS 26 (2026-12-03): kontrol berbentuk kapsul melayang, navigasi bawah = kapsul kaca (bukan bilah selebar layar), pilihan aktif = lensa transparan `glassSelection` + ikon `blue-800`, bukan blok biru padat. Layar tab & Detail memakai `GlassScaffold` (tab: `floatingBottomBar = true`) (isi bergulir di belakang top bar & navigasi; daftar menambahkan `LocalGlassContentPadding`); Beranda & Feed memakai `GlassHost` + `glassSource`.
- Mode gelap memakai blok `[data-theme="dark"]` di `design/tokens/colors.css`. Di Compose, buat `darkColorScheme` dari nilai itu, jangan dihitung otomatis.

## Aturan produk yang tidak boleh dilanggar
- Kata `verified` / `verify` / `terverifikasi` **dilarang** di kode, nama field, string, dan nama ikon. Status Incident: `single_report | active | monitoring | resolved` (label UI: Belum terkonfirmasi · Berlangsung · Mereda · Selesai). Hitungan dukungan bernama `corroboration_count`. Pemeriksaan otomatis: task Gradle `checkDesignRules` dan `npm run check:words` (pola di `config/banned-words.txt`).
- Konfirmasi warga adalah sinyal, bukan bukti. Tulis "8 orang di sekitar lokasi mengonfirmasi", tidak pernah "Terverifikasi".
- Informasi resmi instansi selalu di bagian terpisah dengan badge "Resmi · [Instansi]".
- Ringkasan AI selalu berlabel "Ringkasan SIGAP AI" + waktu pembaruan + penafian "bisa keliru". Ringkasan AI **tidak pernah** menjadi imbauan (`GuidanceBar` hanya berisi teks instansi) dan **tidak pernah** masuk isi push notification.
- Penanda inkonsistensi di level Incident, warna netral, tidak pernah menempel pada laporan satu orang.
- Kategori pilihan pelapor disimpan dan tidak pernah ditimpa; kategori kanonik di field terpisah.
- Tidak ada pelacakan lokasi di latar belakang. Izin lokasi hanya "saat aplikasi digunakan". Notifikasi dihitung server dari Area Pantau.
- "Saya aman" dikirim lewat aplikasi pesan milik pengguna (share intent), bukan lewat server SIGAP.

## Offline-first (inti arsitektur Android)
- Tombol "Kirim Laporan" tidak pernah gagal karena jaringan. Laporan ditulis ke Room (outbox) **sebelum** apa pun ditampilkan.
- ID laporan = UUID v4 dibuat di klien, dipakai sebagai kunci idempotensi di setiap percobaan kirim.
- Dua timestamp: `reported_at` (jam HP, UTC) dan `received_at` (server). UI menampilkan keduanya: "Dilaporkan 14.05 · terkirim 16.40".
- Teks dan foto dikirim terpisah. Teks tidak menunggu foto. Status foto ditampilkan per file, terpisah dari status teks.
- Status teks laporan: `queued → sent → matching → merged | new_incident`.
- EXIF foto dihapus di HP sebelum upload. Maksimal 3 foto per laporan, tanpa video di rilis pertama.
- Sinkronisasi lewat WorkManager dengan backoff; jangan pernah polling di foreground.
- Peta dan daftar menampilkan data cache dengan banner "Offline · data terakhir HH.MM".

## Angka ambang (dari daftar kesepakatan — jangan diubah tanpa persetujuan)
Penggabungan: kategori sama + ≤ 300 m dari titik pusat + ≤ 90 menit dari aktivitas terakhir; kategori `other` tidak pernah digabung otomatis. Radius konfirmasi 500 m. Geser pin maksimal 150 m. Status naik setelah 3 akun berbeda. Konten disembunyikan setelah 3 laporan dari akun beragam; tinjauan 2×24 jam kerja. Komentar: maks 5 per jam, tanpa tautan/nomor HP, komentar instansi di atas. Area Pantau: maks 5, radius 500 m–3 km. Akun instansi: dibuat admin, butuh 2 persetujuan admin berbeda.

## Bahasa dan copy
Bahasa Indonesia, sapaan "kamu". Sentence case. Waktu 24 jam dengan titik ("10.32"). Desimal koma ("1,4 km"). Pemisah metadata " · ". Di copy untuk warga tulis "kejadian", bukan "Incident". Ambil copy dari file layar di `design/ui_kits/android/` — jangan menulis ulang.

## Cara kerja
- Sebelum menulis kode di tahap baru: baca file sumber yang relevan, lalu tulis rencana singkat (file yang akan dibuat, komponen yang dipakai, pertanyaan terbuka).
- Satu tahap = satu blok kerja dengan gerbang "Selesai jika". **Claude tidak menjalankan git** (init/commit/push/remote) — operasi repo hanya oleh pemilik proyek. Daftar file per tahap dan hasil verifikasi dicatat di `docs/progress.md`.
- Jangan menyentuh fitur di luar cakupan tahap.
- Setiap komponen Compose punya `@Preview` terang + gelap + font scale 1.3, dan nama yang sama dengan komponen design system (`MapPin`, `IncidentCard`, `StatusChip`, …).
- Kalau sebuah nilai tidak ada di `design/`, berhenti dan tanyakan (kumpulkan di akhir tahap; pekerjaan yang tidak terblokir jalan terus dengan asumsi bertanda). Jangan mengarang warna, ukuran, atau copy.
- Kalau kontrak data belum memuat field yang dibutuhkan layar, catat di `docs/api-gaps.md` dan pakai mock; jangan mengubah bentuk data diam-diam.
- Perbedaan yang disengaja dari design dicatat di `docs/visual-diff.md`.

## Keputusan tambahan
Setiap jawaban atas pertanyaan, dengan tanggal. Bagian ini menang atas dokumen di `design/` bila bertentangan.

### 2026-10-03 — dari pemilik proyek
1. Design system berada di `design/`; root adalah repo kode. Stack default dipakai, kecuali sumber data prod = **Supabase** (proyek & skema belum ada; Claude menulis usulan di `docs/data-contract.md` dan `supabase/migrations/0001_proposal.sql`).
2. **Komentar warga dirilis** (mengikuti tanggapan tim di docx Kesepakatan #25, menggantikan "ditunda ke fase 2" di md). Dibangun di balik feature flag `citizenComments`, default **ON**. Aturan: wajib akun bernomor HP, maks 5/jam, tanpa tautan/nomor HP, disembunyikan otomatis setelah 3 laporan, komentar instansi selalu di atas, tidak menambah jumlah laporan.
3. **Mode gelap** dibangun penuh (preview + screenshot test gelap), tetapi kegagalan khusus mode gelap **tidak memblokir** gerbang tahap.
4. Copy di design yang memuat kata terlarang diganti padanan dari kosakata design; setiap penggantian dicatat di daftar "Penggantian copy" di bawah.
5. Claude tidak menjalankan operasi git apa pun.

### 2026-10-03 — resolusi konflik dokumen (oleh Claude, mengikuti urutan prioritas)
1. SLA tinjauan konten yang disembunyikan: **2×24 jam kerja** (copy "1×24 jam" di `detail-screen.jsx`, `settings.jsx`, `data-6.js` diganti). Tenggat banding **3×24 jam kerja** dipertahankan dari `MyReportCard`.
2. **Foto saja, maks 3.** Copy video ("Foto/video", "Video maks 30 detik", "Merekam video 30 detik", "Foto & video") diganti versi foto. Komponen tetap menyimpan dukungan `kind = video` untuk fase 2.
3. Ikon badge Resmi: `account_balance` (bukan `verified`).
4. Copy warga memakai "kejadian", bukan "Incident" (mis. notifikasi gabungan).
5. Kewenangan instansi rilis 1: BPBD DKI Jakarta = banjir, longsor, lainnya; Damkar = kebakaran; jalan tertutup belum punya instansi (fixture disesuaikan, `road` dihapus dari cakupan BPBD).
6. Teks di bawah 12 px di sumber (badge `IconButton` 10 px, tagline `Logo` 11 px, inisial onboarding 11 px) dinaikkan ke 12 sp.
7. Teks/ikon di atas permukaan biru aksi memakai `on-action`, bukan `#FFFFFF` (`CategoryChip` terpilih). Warna literal lain di komponen (garis konten sensitif, palet kamera/penampil foto) menjadi konstanta bernama di tema dengan rujukan sumber.
8. Unggah via Wi-Fi: pengaturan global di Privasi & konten (default ON; foto < 1 MB tetap lewat data seluler, sesuai `settings.jsx`); switch di form laporan diisi dari nilai global.
9. Email pengajuan akun instansi wajib berdomain `.go.id`.
10. Copy "asumsi desain" untuk batas 5 Area Pantau dan radius 500 m–3 km dihapus (sudah diputuskan di keputusan-produk §3).
11. `SearchBar` dan `HomeToggle` di Feed (latar kertas) tanpa bayangan.
12. Unggah foto tidak punya state gagal permanen: dicoba ulang otomatis dengan backoff ("Terputus · dicoba lagi otomatis"). File lokal hilang/rusak dicatat sebagai celah di `docs/api-gaps.md`.
13. Komponen bertinggi tetap (`Button`, `StatusChip`, `OfficialBadge`, `CategoryChip`, `TopAppBar`) memakai tinggi **minimum** agar boleh membungkus di skala font besar (`guidelines/accessibility.html`). Label tombol tidak pernah di-ellipsis; dua tombol berdampingan menumpuk bila tidak muat (`ButtonRow`).
14. Definisi penggabungan (antar-laporan vs titik pusat + aktivitas terakhir) dan model auto-merge vs konfirmasi-saat-submit (docx #6) adalah urusan backend; UI hanya menampilkan status dari data. Dicatat di `docs/api-gaps.md`.
15. Pola kata terlarang: `verified|verify|verifies|terverifikasi` (tanpa membedakan huruf besar). Kata benda "verifikasi" dalam penafian ("bukan verifikasi resmi") tidak termasuk pola dan dipertahankan karena merupakan copy design yang jujur.

### 2026-10-04 — tambahan (oleh Claude, Tahap 6)
16. Nama API pihak ketiga yang tidak bisa diganti dan memuat pola kata terlarang dikecualikan **persis per identifier** di `config/banned-words-allow.txt` (path REST konfirmasi OTP telepon Supabase Auth di Retrofit — dulu fungsi supabase-kt — dan konfirmasi kode TOTP supabase-js untuk panel). Nama milik proyek tetap dilarang — fungsi aplikasi bernama `confirmOtp`, panel `confirmCode`.

### 2026-10-11 — jawaban pertanyaan terbuka (dari pemilik proyek)
17. Semua asumsi yang sudah berjalan disetujui (frontend-plan Q1–Q9, Q-T4-1…5, Q-T5-1…3, Q-T6-3, Q-T6-5, Q-T6-7, Q-T7-1…5, V19), termasuk: banding 3×24 jam kerja, angka moderasi di layar/admin, "Lokasi saat ini" dikirim hanya saat aplikasi dibuka, subtipe Lainnya berupa pilihan, tanpa tombol foto sensitif di form, kategori awal Banjir.
18. Nama petugas: elemen ringkas (`OfficerModeBar`, Riwayat perubahan, catatan kaki form update resmi) memakai nama ringkas "Andi P." (`SigapFormat.shortName`, SQL `short_name`); nama lengkap di Profil dan panel.
19. Copy yang tidak ada di design memakai kalimat baku seperti aplikasi pada umumnya ("Gagal memuat …", "Simpan", "Gagal mengirim. Periksa koneksi internet, lalu coba lagi."), ditandai komentar "Bukan dari design".
20. Atribusi peta cukup "© OpenStreetMap". Ikon live (Icons8) tidak butuh atribusi.
21. Label peta memakai font glyph OpenFreeMap (Noto).
22. Penggabungan laporan **otomatis** oleh server (docx #6 diputuskan; ambang tetap 300 m / 90 menit, `other` tidak digabung). Sheet "Ada laporan serupa" **dihapus** dari aplikasi beserta lapisan datanya (kolom Room dibuang lewat migrasi v1→v2, RPC `similar_candidates`/`answer_similar` dihapus): setelah Kirim langsung ke "Laporan tersimpan". Antrean petugas "Mungkin terkait" diisi server dari kejadian baru yang nyaris cocok dan dari "Bukan kejadian yang sama?" pelapor.
    **Pengingat pelapor tiap 3 jam** (notifikasi `my_report_still_happening` → sheet "Masih terjadi?" versi pelapor): dikirim ke semua pelapor kejadian yang belum Selesai, di luar jam tenang. "Masih terjadi" → ditanya lagi 3 jam kemudian; "Sudah selesai" → berhenti untuk orang itu, dan status menjadi Mereda bila 3 pelapor berbeda menjawab selesai atau pelapornya hanya satu. 3 pengingat berturut-turut tidak dijawab → berhenti. Selesai tetap: 24 jam tanpa aktivitas atau ditutup instansi. Pertanyaan "Masih terjadi?" untuk warga sekitar (status Mereda, pengaturan "Pertanyaan Masih terjadi?") tetap seperti design.
23. Fitur "Saya aman" (Kabari orang terdekat) **dibekukan**: flag `safetyCheck` default OFF menyembunyikan baris "Kabari keluarga" di Beranda; kode, layar, dan uji tetap ada agar bisa dinyalakan lagi.
24. Antrean "Mungkin terkait": kejadian baru yang nyaris cocok = kategori sama, ≤ 600 m dan ≤ 3 jam dari aktivitas terakhir kejadian lain (disetujui pemilik proyek 2026-10-13).

### 2026-12-02 — gaya Apple (dari pemilik proyek)
25. Tampilan mengikuti `design-md/apple/DESIGN.md` dari github.com/VoltAgent/awesome-design-md: warna aksi biru Apple, font Inter, perubahan ditulis di `design/tokens/` lalu di-generate (`node tools/tokens/gen-tokens.mjs`, `python tools/fonts/build_fonts.py`). Token primitif `--navy-*` berganti nama menjadi `--brand-*`. Aturan keselamatan produk (target sentuh 48 dp, kontras 4,5:1, kategori ikon + label, tanpa gradasi, kata terlarang) tetap berlaku.

26. Peta gaya Apple Maps 3D (token `map-*`, bangunan timbul mulai zoom 16; peta Beranda bisa dimiringkan + tombol "Tampilan 3D"). Chip kategori & "Riwayat" di Beranda/Feed dihapus. Lapisan kontrol memakai Liquid Glass (Haze 2.2.0 `haze-glass`; penuh di Android 13+, terbatas di 12, lapisan hampir padat di bawahnya). MapLibre memakai TextureView agar peta bisa diburamkan.

### 2026-12-06 — logo & warna sigapRI (dari pemilik proyek)
27. Logo diganti dengan `ubah/sigapRI logo.png` (ikon peta + pin, wordmark "sigapRI", merah bata `#C43C1E` di atas krem `#F9F7DC`). Path vektor dilacak dengan potrace dan dipakai di `Logo.kt`, `admin/src/ds/Logo.tsx`, `design/components/brand/Logo.jsx`, `design/assets/*.svg`, ikon launcher, dan favicon panel. Tema mengikuti warna logo: token `--blue-*` berganti nama menjadi `--brand-*` (merah bata), latar `--paper` krem, ink & garis hangat. Token amber (`--amber-*`, `--logo-amber`) dihapus karena logo baru tidak memakai amber. Layar Masuk memakai varian Stacked (`SigapLayout.logoHero` 64 dp). Catatan: warna aksi kini sekeluarga dengan kategori Kebakaran (`--cat-fire`) dan `--error`; pembeda tetap ikon + label.

### 2026-12-07 — ikon Icons8, warna senada, lebih sedikit teks (dari pemilik proyek)
28. **Ikon kategori** (Banjir, Kebakaran, Jalan tertutup, Longsor, Lainnya) dan subtipe Lainnya memakai ilustrasi berwarna **Icons8 Fluency** (PNG 192 px; SVG Icons8 butuh lisensi berbayar): `floods`, `burning-house`, `road-closure`, `landslide`, `error`; subtipe `deciduous-tree`, `electricity`, `earthquakes`, `wind`, `crashed-car`, `more`. Disimpan di `design/assets/categories/` dan `android/designsystem/src/main/res/drawable-nodpi/`. `CategoryGlyph` = tile squircle `-soft` + ilustrasi 68% (Belum terkonfirmasi = garis warna kategori, Mereda = pudar 50%, Selesai = grayscale). `MapPin` = isi warna kategori + cakram kartu berisi ilustrasi. Form Lapor memakai `CategoryTile`/`SubtypeTile` (ubin ikon besar + label pendek). Kategori tetap ikon + label (label boleh lewat contentDescription bila judul sudah memuatnya).
29. **Warna senada**: putih murni diganti gading `#FFFCF2` (`--white`/`--surface-card`), latar krem `#F8F4E3`, garis & kaca ikut keluarga krem. Tile logo tetap `#F9F7DC`.
30. **Lebih sedikit teks**: copy di `strings*.xml` dipersingkat (aturan "jangan menulis ulang copy" dicabut untuk keputusan ini; penafian wajib tetap ada: "bisa keliru", "bukan verifikasi resmi", "Resmi · [Instansi]", 112). Kartu feed: jumlah laporan/konfirmasi = ikon + angka, komentar = ikon + angka (kalimat lengkap tetap dibacakan TalkBack). Navigasi bawah: hanya tab aktif yang berlabel. Judul bagian form diberi ikon dan dipendekkan.

### 2026-12-10 — UI XML murni sesuai MATERI_MTS.md (dari pemilik proyek)
31. **Seluruh UI Android dipindah dari Jetpack Compose ke layout XML (View system)** karena `MATERI_MTS.md` (mata kuliah MTS) wajib untuk penilaian: Activity + Intent (S3), layout XML (S4), RecyclerView (S5), menu/tema/Preference (S6), Fragment (S8), Retrofit + Gson (S10). Google Maps tidak wajib — MapLibre `MapView` tetap. Tampilan harus tetap sama/mirip (acuan: screenshot Compose di `docs/reference-screens/`). Efek Liquid Glass Haze (khusus Compose) diganti lapisan kaca fallback + blur bila tersedia; dicatat di `docs/visual-diff.md`. Sebelum menulis kode Android, baca `MATERI_MTS.md` §0 dan tandai kode non-T1 dengan `// [T2]` / `// [T3]`. Aturan di bagian lain file ini yang menyebut Compose (`@Preview`, `GlassScaffold`, `SigapGlass.kt`, dsb.) berlaku untuk padanan XML-nya. minSdk naik 26 → 29 (§0.2.3).

### 2026-12-17 — Detail ringkas (dari pemilik proyek)
32. **Detail kejadian dipisah Informasi | Komentar dan dipangkas** (usulan v2 di kanvas Claude Design, "detail terlalu banyak data"). Kepala: kategori + status, judul, satu baris "area · jarak · waktu", imbauan instansi; lalu pengalih Informasi | Komentar (komponen pengalih Peta | Feed) yang menempel di bawah top bar saat digulir (top bar menampilkan judul + "status · jarak"). Informasi: 2 angka sinyal warga + penafian "bukan verifikasi resmi" (wajib tetap), Informasi Resmi update terbaru (3 baris, sisanya dibuka), Ringkasan SIGAP AI dilipat 2 baris (label, waktu, "bisa keliru" tetap tampil), foto hanya bila ada, satu baris untuk yang belum ada, laporan warga langsung tampil bila ≤ 2 — selebihnya dan Riwayat lewat baris navigasi ke sheet. Komentar: penulis menempel di bawah menggantikan Ikuti/Saya lihat; tombol Komentar di Feed membuka tab Komentar. Kartu Tips dihapus (diganti menu ⋮ "Cara SIGAP RI bekerja"); "Ada laporan yang tidak cocok?" pindah ke menu ⋮. Perbedaan dari design dicatat di `docs/visual-diff.md` V93. Atas permintaan pemilik (2026-12-18) susunan ini juga diterapkan ke `design/ui_kits/android/detail-screen.jsx` (prototipe), jadi design dan kode kini sama untuk Detail.
33. **Lima perbaikan lanjutan dari ulasan UI/UX** (disetujui pemilik 2026-12-18): (1) kartu Feed diringkas — satu thumbnail + "+N", angka sebagai teks "23 laporan · 18 konfirmasi", ringkasan AI 2 baris tanpa kotak dengan "bisa keliru"; (2) Laporan Saya — tab Semua · Diproses · Selesai (angka 0 tidak ditampilkan), hasil penggabungan tanpa kotak di dalam kartu; (3) Masuk — "Lihat peta tanpa masuk" jadi tombol sekunder tepat di bawah "Kirim kode"; (4) tombol nonaktif selalu disertai alasan (Kirim Laporan, Simpan area, Tambah area); (5) petugas — "Pisahkan laporan" pindah dari tombol melayang ke menu ⋮ Detail. Dicatat di `docs/visual-diff.md` V94–V98.

### 2026-12-18 — ulasan komentar & layar lain (dari pemilik proyek, "eksekusi semuanya")
34. **Komentar, sheet alasan, dan perbaikan lintas layar.** Komentar: waktu di baris nama ("Nama · 120 m · 10.32"), avatar anonim = ikon orang (bukan inisial), penanda netral "Di sekitar lokasi" bila penulis ≤ 500 m (sinyal, bukan bukti), penghitung karakter baru tampil di 80% batas, alasan offline di bawah kolom tulis. Sheet alasan (laporkan konten): kutipan konten yang dilaporkan, opsi "Lainnya" yang wajib diberi keterangan, alasan tombol nonaktif. "Saya lihat" (Detail & Feed): snackbar "Konfirmasi terkirim." + "Batalkan", angka konfirmasi langsung ikut berubah. Feed: daftar diberi ruang di bawah tombol Lapor, tombol menyusut jadi ikon saat menggulir. Top bar tab & Detail padat (kertas) dan tepi atas Feed padat agar isi tidak tembus di belakang status bar; ruang bawah tab dihitung dari kapsul navigasi sebenarnya. Form Lapor: Anonim & Foto via Wi-Fi diringkas jadi satu baris "Pengaturan kiriman" yang bisa dibuka. Penampil foto: geser kiri/kanan. Update Resmi: pratinjau baru tampil setelah ada isi + "Tulis N karakter lagi". Notifikasi belum dibaca berlatar `brand-50`. Banner Anonim di Profil membuka Privasi & konten. Lencana layar izin 96 dp. Chip "Belum terkonfirmasi" di mode gelap berlatar `paper-2`. Ditunda: balasan komentar (butuh model data), memilih laporan tertentu di "Ada laporan yang tidak cocok?". Perbedaan dari design: `docs/visual-diff.md` V99–V106.
35. **Garis kartu lebih tegas** (pemilik 2026-12-18, "opsi 1"): garis 1 dp kartu di atas kertas memakai `--line-strong` (`#D3CAAA`; gelap `#545458`) lewat warna turunan `sigap_card_border`, bukan `--line` (±1,26:1, nyaris hilang di layar terang). Pembatas di dalam kartu tetap `--line`. Pembatas antar-komentar Detail (langsung di atas kertas) = `--line-strong`. Kartu Informasi Resmi/imbauan bergaris `--brand-200` (`sigap_official_card_border`). Tetap tanpa bayangan. Hanya Android; prototipe `design/` dan panel admin belum diubah. `docs/visual-diff.md` V107.
36. **Keterbacaan Gen Z & milenial** (pemilik 2026-12-18, usulan 1–3): (1) kartu Feed menampilkan foto bukti **lebar penuh** (180 dp) bila kejadian punya media, menggantikan thumbnail 56 dp; konten sensitif tetap tertutup. (2) Baris metadata (area · jarak · waktu, jumlah, waktu pembaruan, waktu komentar/laporan, alamat area) memakai gaya `TextAppearance.Sigap.Meta` **14 sp, ink-2** (sebelumnya body-s 13 sp/12 sp ink-3). (3) **OTP terisi otomatis** lewat SMS User Consent API (`play-services-auth-api-phone`, tanpa izin SMS, dialog persetujuan sistem; SMS tetap dikirim backend) + **getar halus** (`sigapHapticConfirm`) saat Kirim Laporan & "Saya lihat". Usulan 4 (Pengaturan gaya kartu) baru berupa preview di kanvas, halaman "Usulan · Pengaturan gaya kartu". `docs/visual-diff.md` V108–V110.

### 2026-12-22 — Pengaturan gaya kartu (dari pemilik proyek)
37. **Layar Pengaturan notifikasi & Privasi & konten bergaya kartu SIGAP** (usulan 4 dari #36, preview kanvas "Usulan · Pengaturan gaya kartu", pemilik: "langsung eksekusi"). Tetap Preference library (MATERI_MTS S6): layout baris lewat `preferenceTheme` (`sigap_pref_row`, `sigap_pref_category`, `sigap_pref_seekbar`), kartu gading bergaris `sigap_card_border` radius-lg digambar `PreferenceCardDecoration` (`app/.../ui/settings/SettingsPreferences.kt`). Kepala bagian title-m ink-1 + catatan meta ink-2; tiap baris ubin ikon 36 dp brand-50. Jam senyap = dua kotak "Mulai → Selesai" + pemilih jam 24 jam (`MaterialTimePicker`, menggantikan dialog ketik). Jarak = nilai besar brand di kanan + batas 500 m / 3 km, dibulatkan per 500 m. Foto sensitif = pilihan langsung di kartu (tanpa dialog, keterangan dari design). Moderasi = kotak info paper-2. Ikon Wi-Fi tidak ada di subset font → `cloud_upload`. Copy baru: "Foto luka atau korban di laporan warga." `docs/visual-diff.md` V111.

### 2026-12-22 — layar pembuka & data mock (dari pemilik proyek)
38. **Layar pembuka**: logo sigapRI varian Stacked (ikon + wordmark, path dari `sigap_logo_stacked`, bukan teks/font) tepat di tengah layar kertas, terang & gelap. Android 12+ lewat atribut SplashScreen bawaan (`values-v31/themes.xml`, ikon `sigap_splash_logo` 288 dp dengan logo 128 dp di lingkaran aman), Android 10–11 lewat `windowBackground` `Theme.Sigap.Launch`; MainActivity kembali ke `Theme.Sigap`. Tanpa library baru. **Data mock tambahan** untuk menguji Detail ada di `tools/fixtures/extra-details.json` (bukan dari design), digabung `normalize.mjs`; ke-14 kejadian kini punya detail. `docs/visual-diff.md` V112.
39. **Daftar "Kejadian di sekitarmu" dikelompokkan per status** (pemilik 2026-12-22, opsi B kanvas "Usulan · Kartu kejadian di sekitar"). Urutan kelompok Berlangsung → Belum terkonfirmasi → Mereda; kepala kelompok = `StatusChip` + "N kejadian" (status tetap bertulisan, bukan warna saja). Tiap kelompok satu kartu gading bergaris line-strong (`CardGroupDecoration`, dipakai bersama Pengaturan #37) sehingga label peta tidak tembus ke teks. Baris: glyph 44, "Kategori · Jalan", "23 laporan · 18 konfirmasi", badge "Resmi · [Instansi]" kecil bila ada; kanan = jarak (title-m) + umur laporan terakhir (Mereda: sejak status berubah). Offline: jarak + arah, area menggantikan jumlah. `docs/visual-diff.md` V113.
40. **Tag status opsi A "Rona lembut"** (pemilik 2026-12-22, kanvas "Usulan · Tag status"). `StatusChipView`: Berlangsung = latar `brand-50`, garis `brand-200`, teks & glyph live `brand-800` (bukan blok merah bata padat — tidak lagi mirip tombol aksi); Belum terkonfirmasi = garis utuh `ink-3` + cincin kosong (bukan garis putus); Mereda = `paper-2` + titik setengah; Selesai tetap hijau + centang. Teks 13 sp/600 (`TextAppearance.Sigap.Status`), teks ink-1 untuk Belum terkonfirmasi & Mereda, tinggi minimum 28. Status tetap bertulisan, penanda mengikuti gaya pin. Hanya Android; prototipe `design/` & panel admin belum diubah. `docs/visual-diff.md` V114.
41. **Layar pembuka opsi A + Profil tanpa versi & logo bawah** (pemilik 2026-12-22, kanvas "Usulan · Layar pembuka"). Layar pembuka #38 ditambah tagline dari design `Logo.jsx` "Banyak laporan, satu gambaran." di bawah: Android 12+ lewat `windowSplashScreenBrandingImage` (slot 200×80 dp), Android 10–11 di layer-list `sigap_splash_background` (48 dp dari bawah). VectorDrawable tidak bisa memuat teks, jadi tagline = path dari `inter_regular.ttf` (fontTools + kerning GPOS) di `sigap_splash_tagline.xml`, Inter 12,6 dp ink-2 (lebar slot 200 dp membatasi ukuran). Tanpa bilah memuat (data dari cache; opsi C ditolak). Profil: tulisan "SIGAP RI versi …" dan logo kecil di bagian paling bawah dihapus. `docs/visual-diff.md` V115.

### Penggantian copy (kata terlarang)
| Sumber | Asli | Pengganti |
|---|---|---|
| `components/official/OfficerModeBar.jsx:10` | "… · akun instansi terverifikasi" | "… · akun instansi resmi" |
| `ui_kits/android/profile.jsx:58` | "+62 … · terverifikasi" | "+62 … · terdaftar" |
| `ui_kits/android/data-6.js:19` | "… melihat hal serupa — bukan bahwa kejadian sudah terverifikasi." | "… melihat hal serupa — bukan verifikasi resmi." (frasa dari `detail-screen.jsx:126`) |
| `ui_kits/android/prototype.jsx:59` (catatan FLOWS, masuk `flows.json`) | "Hanya akun instansi terverifikasi" | "Hanya akun instansi resmi" |
