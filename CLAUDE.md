# SIGAP RI — aturan untuk Claude Code

## Produk dalam satu paragraf
SIGAP RI adalah aplikasi pelaporan bencana berbasis komunitas di Jakarta. Warga melaporkan kejadian (banjir, kebakaran, jalan tertutup, longsor, lainnya). Laporan tentang kejadian yang sama digabung sistem menjadi satu Incident, sehingga peta menampilkan satu pin per kejadian. Prinsip: banyak laporan → satu kejadian → satu gambaran yang jelas. Ini aplikasi darurat, bukan media sosial: tenang, jelas, bisa diandalkan saat sinyal buruk.

## Sumber kebenaran (baca, jangan tebak)
Folder `design/` adalah design system (read-only — jangan diubah dari repo kode). Urutan prioritas kalau ada konflik:
1. `design/daftar-kesepakatan.md` dan `design/keputusan-produk.md` — keputusan produk dan angka ambang. Dikoreksi oleh bagian "Keputusan tambahan" di bawah.
2. `design/tokens/*.css` — semua warna, tipografi, spacing, radius, elevasi, motion. Nilai di sini menang atas ingatanmu tentang Material 3.
3. `design/components/**/*.jsx` + `*.d.ts` + `*.prompt.md` — perilaku dan props tiap komponen.
4. `design/ui_kits/android/*.jsx` — susunan layar. `design/ui_kits/android/index.html` adalah prototipe 66 layar; `prototype.jsx` berisi daftar alur (`FLOWS`) dan router semua layar.
5. `design/ui_kits/admin/` — panel moderasi web.
6. `design/ui_kits/android/data*.js` dan `design/ui_kits/admin/data.js` — bentuk data contoh. Ini BUKAN kontrak API. Kontrak API dimiliki **repo backend `SIGAPRI_BE`**: `openapi.yaml` + `docs/api.md` (`docs/data-contract.md` di sini = arsip usulan Supabase). Kalau berbeda, kontrak menang dan data contoh yang disesuaikan.
7. `design/readme.md` — panduan konten, visual, ikon.

Sebelum membuat layar atau komponen apa pun, buka file sumbernya dan salin nilainya. Jangan membulatkan angka ke kelipatan 4/8 dan jangan mengganti dengan default Material.

## Stack
- Android (`android/`): Kotlin 2.4, Jetpack Compose (BOM 2026.09), Material 3, minSdk 26, compile/targetSdk 37, AGP 9.2.1 + Gradle 9.6 (AGP tidak boleh melebihi versi yang didukung Android Studio pemilik proyek — 2026.1.1 mendukung s.d. AGP 9.2.1). Navigation Compose, Hilt, Room, WorkManager, kotlinx.serialization, Coil, MapLibre Android (tile OpenFreeMap, atribusi © OpenStreetMap wajib tampil), CameraX (foto saja).
- Modul: `:designsystem` (tema + komponen, bebas domain), `:core` (domain, data, Room, WorkManager, fake), `:app` (navigasi, layar, flavor `mock`/`prod`). Flavor `prod` = klien REST di `app/src/prod/.../prod/` (`net/` transport + aturan status HTTP, `auth/` sesi terenkripsi Keystore, `api/` satu kelas per domain + klien tus, `push/` FCM).
- Backend: **repo terpisah `SIGAPRI_BE`** (clone berdampingan dengan repo ini; aturan & gerbangnya di `CLAUDE.md` repo itu). **NestJS 11** + TypeScript strict + Kysely (migrasi SQL biasa) di atas PostgreSQL; produksi memakai Supabase **hanya** sebagai PostgreSQL + Storage (S3). Kontrak: `openapi.yaml` + `docs/api.md` di repo itu (67 endpoint). Android prod memakai Ktor (OkHttp) + kotlinx.serialization; Retrofit, supabase-kt, dan supabase-js tidak dipakai. Push lewat FCM (Firebase diinisialisasi manual dari `local.properties`, tanpa google-services.json). Kredensial di `.env` repo backend, `android/local.properties`, dan `admin/.env.local`, diisi pemilik proyek — tidak pernah ditulis Claude. Gerbang backend: `npm run check` di repo backend. Koordinasi FE ↔ BE (alur perubahan kontrak, sinkron data contoh): `docs/koordinasi-fe-be.md`.
- Admin web (`admin/`): React 18 + TypeScript + Vite. Impor `design/styles.css` langsung — token CSS dipakai apa adanya, tidak diterjemahkan. Satu klien `httpApi` untuk mock (MSW) dan backend; sesi lewat cookie httpOnly + header `X-Sigap-Panel: 1`.
- Mock: Android memakai Fake di build variant `mock`; admin memakai MSW. Keduanya membaca fixture yang dihasilkan `tools/fixtures/` dari `data*.js`.
- Semua perintah Gradle lewat `scripts/gw.ps1` (mengeset `JAVA_HOME` ke JBR Android Studio).

## Aturan visual yang tidak boleh dilanggar
- Navy `#13294B` satu-satunya warna aksi. **Amber hanya untuk logo**, tidak pernah untuk tombol, link, fokus, atau aksen — oranye/kuning milik kategori di peta.
- Kategori selalu ikon + label, tidak pernah warna saja. Status dibedakan lewat gaya pin (penuh / outline / pudar 50% / abu), bukan warna.
- Font hanya Plus Jakarta Sans. Ukuran teks dalam **sp**, bukan dp. Minimum 12 sp. Judul di dalam aplikasi maksimum 22 sp (`headline-l`). Token `display` (28) tidak dipakai di aplikasi. Isi input wajib 16 sp.
- Target sentuh minimum 48 dp. Kontras teks minimum 4.5:1.
- Tanpa gradasi dekoratif, tanpa emoji, tanpa status bar palsu, tanpa Garuda/lambang instansi/komposisi merah-putih.
- Ikon: Material Symbols Rounded, weight 400, 24 dp; versi filled hanya untuk state aktif dan ikon kategori.
- Bayangan hanya untuk elemen yang melayang di atas peta. Kartu di atas latar kertas memakai border 1 dp, bukan bayangan.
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
- Struktur & kode mati (rincian `docs/tinjauan-teknis.md` §8):
  - Satu ViewModel per file `XViewModel.kt` (diperiksa `checkDesignRules`).
  - Repository hanya untuk data ber-cache/outbox; data online-saja dipanggil ViewModel lewat antarmuka `*Backend`.
  - Helper lintas fitur tinggal di `ui/`, `platform/`, atau `:core`, tidak dipinjam dari fitur lain.
  - Peringatan Kotlin = error. Resource tak terpakai = error lint. Panel menjalankan `npm run check:unused` (knip).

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
7. Teks/ikon di atas permukaan navy memakai `on-action`, bukan `#FFFFFF` (`CategoryChip` terpilih). Warna literal lain di komponen (garis konten sensitif, palet kamera/penampil foto) menjadi konstanta bernama di tema dengan rujukan sumber.
8. Unggah via Wi-Fi: pengaturan global di Privasi & konten (default ON; foto < 1 MB tetap lewat data seluler, sesuai `settings.jsx`); switch di form laporan diisi dari nilai global.
9. Email pengajuan akun instansi wajib berdomain `.go.id`.
10. Copy "asumsi desain" untuk batas 5 Area Pantau dan radius 500 m–3 km dihapus (sudah diputuskan di keputusan-produk §3).
11. `SearchBar` dan `HomeToggle` di Feed (latar kertas) tanpa bayangan.
12. Unggah foto tidak punya state gagal permanen: dicoba ulang otomatis dengan backoff ("Terputus · dicoba lagi otomatis"). File lokal hilang/rusak dicatat sebagai celah di `docs/api-gaps.md`.
13. Komponen bertinggi tetap (`Button`, `StatusChip`, `OfficialBadge`, `CategoryChip`, `TopAppBar`) memakai tinggi **minimum** agar boleh membungkus di skala font besar (`guidelines/accessibility.html`). Label tombol tidak pernah di-ellipsis; dua tombol berdampingan menumpuk bila tidak muat (`ButtonRow`).
14. Definisi penggabungan (antar-laporan vs titik pusat + aktivitas terakhir) dan model auto-merge vs konfirmasi-saat-submit (docx #6) adalah urusan backend; UI hanya menampilkan status dari data. Dicatat di `docs/api-gaps.md`.
15. Pola kata terlarang: `verified|verify|verifies|terverifikasi` (tanpa membedakan huruf besar). Kata benda "verifikasi" dalam penafian ("bukan verifikasi resmi") tidak termasuk pola dan dipertahankan karena merupakan copy design yang jujur.

### 2026-10-04 — tambahan (oleh Claude, Tahap 6)
16. Nama API pihak ketiga yang tidak bisa diganti dan memuat pola kata terlarang dikecualikan **persis per identifier** di `config/banned-words-allow.txt` (sejak #25: `argon2.verify` dan flag CLI kysely-codegen; nama supabase-kt/supabase-js dibuang bersama pustakanya). Nama milik proyek tetap dilarang — fungsi aplikasi bernama `confirmOtp`, panel `confirmCode`, pencocokan kata sandi `passwordMatches`.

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

### 2026-10-15 — backend (dari pemilik proyek); default dipakai 2026-10-16
25. **Backend dibangun dengan NestJS** (awalnya di `backend/`, sejak #26 repo `SIGAPRI_BE`) (menggantikan "sumber data prod = Supabase" di #1). Supabase hanya PostgreSQL + Storage; semua logika & API di NestJS. OTP dikelola backend dengan driver yang bisa diganti (`dev` gratis tanpa SMS sekarang, `twilio` saat berbayar). Cakupan tahap 1: aplikasi warga + petugas, panel, push FCM, Ringkasan SIGAP AI. Pemilik proyek tidak menjawab pertanyaan `docs/api.md` §9, jadi default dipakai:
    - **Hapus akun** (V30): baris "Hapus akun" di Profil + lembar konfirmasi pola "Keluar", tanpa OTP ulang; laporan & foto akun itu di HP ikut dibuang.
    - **Angka:** laporan maks 10/akun/jam, OTP maks 5/nomor/jam & 20/IP/jam, radius maks 10 km, sesi panel idle 30 mnt / maks 8 jam, refresh token 30 hari, log 30 hari, cakupan uji backend ≥ 85%.
    - **Titik tepat pelapor** tidak publik (hanya petugas/moderator).
    - **Foto (V44, P21) dan dokumen pengajuan (P22) dibangun** → 67 endpoint; dialirkan backend dari bucket privat.
    - **Email `.go.id`** opsi B: panel menulis "Domain .go.id cocok dengan instansi." (copy lama tentang kode email dihapus).
    - Token warga berupa token acak (bukan JWT), sesi panel lewat cookie httpOnly; penyesuaian lain dari rencana tercatat di `docs/api.md` §7 (repo backend) dan `docs/tinjauan-teknis.md` §4.

### 2026-10-18 — struktur repo (dari pemilik proyek)
26. **Backend dipindah ke repo terpisah `SIGAPRI_BE`** (folder saudara repo ini). Repo backend memiliki kontrak API (`openapi.yaml` + `docs/api.md`), CI, kata terlarang (salinan `config/banned-words.txt`), dan `CLAUDE.md` sendiri; data contoh FE disalin ke sana sebagai snapshot (`fixtures/fe/`, `npm run fixtures:sync`) untuk seed dev dan uji kontrak. Claude juga tidak menjalankan git di repo backend.

### Penggantian copy (kata terlarang)
| Sumber | Asli | Pengganti |
|---|---|---|
| `components/official/OfficerModeBar.jsx:10` | "… · akun instansi terverifikasi" | "… · akun instansi resmi" |
| `ui_kits/android/profile.jsx:58` | "+62 … · terverifikasi" | "+62 … · terdaftar" |
| `ui_kits/android/data-6.js:19` | "… melihat hal serupa — bukan bahwa kejadian sudah terverifikasi." | "… melihat hal serupa — bukan verifikasi resmi." (frasa dari `detail-screen.jsx:126`) |
| `ui_kits/android/prototype.jsx:59` (catatan FLOWS, masuk `flows.json`) | "Hanya akun instansi terverifikasi" | "Hanya akun instansi resmi" |
