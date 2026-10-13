# SIGAP RI — Design System

SIGAP RI adalah aplikasi Android untuk pelaporan bencana berbasis komunitas di Indonesia. Warga melaporkan kejadian di sekitar mereka (banjir, kebakaran, jalan tertutup, longsor). Laporan tentang kejadian yang sama digabung sistem menjadi satu **Incident**, sehingga map menampilkan satu pin per kejadian.

**Prinsip produk:** Banyak laporan → satu Incident → satu gambaran yang jelas.

## Sources
- Brief tertulis dari user (tahap 1: fondasi + 4 layar inti). Tidak ada Figma, codebase, file logo, atau aset gambar yang dilampirkan.
- Logo: **Konsep C "Sinyal Siaga"** dari `uploads/C · Sinyal Siaga@1x.png` — pin navy berlubang bulat yang memancarkan dua gelombang sinyal amber di tiap sisi; wordmark "SIGAP RI" dengan "RI" amber; tagline "Banyak laporan, satu gambaran." SVG di `assets/` digambar ulang dari gambar tersebut (perlu dicocokkan dengan file vektor asli).
- Platform target: Android, Material 3, Jetpack Compose. Frame 360×800 dp.

## Konsep kunci
- **Report** = laporan individu satu user. **Incident** = satu kejadian berisi banyak report.
- Status Incident (dibedakan lewat **gaya pin**, bukan warna):
  - `SINGLE_REPORT` — 1 laporan · pin outline · "Belum terkonfirmasi"
  - `ACTIVE` — berlangsung · pin penuh + jumlah laporan
  - `MONITORING` — mereda · pin pudar 50% · "Mereda · diperbarui 3 jam lalu"
  - `RESOLVED` — tidak tampil di map, hanya di filter "Riwayat" (pin abu-abu)
- **Satu istilah per status.** Label UI: **Belum terkonfirmasi · Berlangsung · Mereda · Selesai**. Nama teknis (SINGLE_REPORT/ACTIVE/MONITORING/RESOLVED) hanya untuk kode dan dokumen. Di copy untuk warga selalu tulis "kejadian", bukan "Incident".
- **Kategori:** Kebakaran, Banjir, Jalan tertutup, Longsor, dan **Lainnya** (dengan subtipe wajib: pohon tumbang, listrik padam, gempa, angin kencang, kecelakaan, lain-lain) supaya kejadian di luar empat kategori tidak salah gabung.
- **Penggabungan bisa dikoreksi.** Warga punya "Bukan kejadian yang sama?"; petugas bisa memisahkan laporan. Semua perubahan masuk ke "Riwayat perubahan" (`AuditItem`).
- **Kewenangan petugas dibatasi kategori.** BPBD tidak bisa mengubah status kejadian kebakaran; tombol nonaktif dengan penjelasan.
- Informasi resmi instansi selalu di bagian terpisah "Informasi Resmi" dengan badge **"Resmi · [Instansi]"**.
- SIGAP AI = bantuan: label "Ringkasan SIGAP AI", waktu "Ringkasan diperbarui X menit lalu", dan penafian "Bisa keliru".
- Konfirmasi = sinyal: "8 orang di sekitar lokasi mengonfirmasi". Jangan pernah "Terverifikasi".
- Kirim laporan tidak pernah gagal karena jaringan: laporan selalu disimpan lokal dulu ("Laporan tersimpan — akan dikirim otomatis saat ada sinyal"), lalu status teks berjalan Menunggu jaringan → Terkirim → Sedang dicocokkan → Tergabung / Incident baru. Upload media ditampilkan terpisah.
- Izin diminta dengan penjelasan dulu (lokasi hanya saat aplikasi dipakai, kamera hanya saat memotret).
- Offline-first: banner "Offline · data terakhir 10.32", daftar dari cache diurutkan jarak, laporan diantrikan ("Dilaporkan 14.05 · terkirim 16.40").

---

## CONTENT FUNDAMENTALS
- **Bahasa:** Bahasa Indonesia baku yang santai-sopan. Sapaan **"kamu"** (bukan "Anda", bukan "lo"). Aplikasi tidak menyebut dirinya "saya"; tombol aksi user boleh orang pertama ("Saya melihat ini").
- **Nada:** tenang, faktual, singkat. Ini aplikasi darurat — tidak ada seruan, tidak ada tanda seru berlebihan, tidak ada humor, **tidak ada emoji**.
- **Casing:** Sentence case untuk semua judul, tombol, label ("Kejadian di sekitarmu", "Lihat semua 23 laporan"). Status di UI juga sentence case ("Belum terkonfirmasi"); huruf kapital hanya untuk nama status di dokumentasi (ACTIVE, MONITORING).
- **Waktu:** format 24 jam dengan titik — "10.32", "14.05". Relatif untuk kesegaran: "25 mnt lalu", "3 jam lalu", "kemarin".
- **Jarak & arah:** "350 m", "1,4 km" (koma desimal), arah mata angin: "800 m ke utara".
- **Pemisah:** titik tengah " · " untuk metadata berderet ("Banjir · 800 m ke utara · 2 jam lalu").
- **Kejujuran sinyal:** jelaskan sumber dan tingkat kepastian. "23 laporan warga digabung jadi satu kejadian", "Konfirmasi adalah sinyal dari warga, bukan verifikasi resmi.", "Dibuat otomatis dari 23 laporan warga. Bisa keliru — utamakan Informasi Resmi."
- **Keamanan & privasi:** pengingat singkat di titik keputusan — "Hindari menampilkan wajah korban atau anak.", "Darurat jiwa? Hubungi 112" selalu terlihat di form. Penjelasan izin memakai bahasa sehari-hari dan menyebut kapan data dipakai ("Hanya saat aplikasi dipakai").
- **Offline:** menenangkan, bukan menyalahkan: "Kamu tetap bisa melapor. Laporan disimpan di HP dan dikirim otomatis saat sinyal kembali."
- **Nama tempat:** nyata dan spesifik (Jl. Jatinegara Barat, Kampung Melayu, Bidara Cina). Tidak pernah lorem ipsum.

## VISUAL FOUNDATIONS
- **Warna:** Navy `#13294B` adalah satu-satunya warna aksi (tombol, chip terpilih, nav aktif, badge Resmi). Latar Kertas `#F5F3EE`, kartu putih. Garis abu hangat (`--line #DAD6CD`). Teks ink `#141B26 / #434C5B / #5E6673` — semua ≥ 4.5:1 di kertas & putih.
- **Amber hanya untuk logo** (`#D98200` di terang, `#F5A623` di gelap). Oranye/kuning milik kategori map; menjadikannya aksen UI akan membingungkan.
- **Kategori:** Kebakaran merah `#C8322B`, Banjir oranye `#E36B0A`, Jalan tertutup kuning `#F0C419` (ikon gelap), Longsor coklat `#7B4A2A`. Masing-masing punya `-ink` (teks, ≥ 4.5:1) dan `-soft`. Selalu ikon + label.
- **Status ≠ warna:** status memakai gaya (penuh / outline / pudar / abu), dan chip status netral (navy, putih bergaris putus, kertas, hijau untuk Selesai).
- **Tipografi:** Plus Jakarta Sans saja. ExtraBold 800 untuk headline/title besar, Bold 700 untuk title kecil & tombol, SemiBold 600 untuk label, Regular 400 untuk teks baca.
- **Batas ukuran di layar 360 dp** (lihat kartu "Aturan ukuran teks di 360 dp"):
  - Minimum **12 px**. Tidak ada teks di bawah itu, termasuk badge angka dan caption pin.
  - Maksimum judul di dalam aplikasi **22 px** (`headline-l`). Karena semua judul memakai berat 800, ukuran ini secara optis setara headline 24sp Material 3 yang berberat normal — lebih besar dari itu terasa berteriak di HP kecil.
  - `display` 28 px **tidak dipakai di aplikasi**; hanya untuk poster, slide, atau materi cetak.
  - `body-l` 16 px wajib untuk isi input (mencegah Android memperbesar layar saat fokus) dan hanya untuk paragraf pendek. Paragraf panjang memakai `body-m` 14 px.
  - Di Jetpack Compose semua angka ini ditulis dalam **sp**, bukan dp, agar ikut skala font pengguna.
- **Spacing:** basis 4 dp; margin layar 16 dp; jarak antar-section 24 dp di detail.
- **Touch target:** minimal 48 dp. Chip tampil 36 dp tapi area sentuh 48 dp.
- **Latar belakang:** polos. Tidak ada gradasi dekoratif, tekstur, ilustrasi, atau foto full-bleed. Satu-satunya "gambar" besar adalah map, dibuat hangat-kalem agar pin menonjol.
- **Sudut:** tombol & chip pill; kartu 16; media 12; snackbar 8; bottom sheet 28 (atas); FAB 16.
- **Kartu:** putih, border 1 px `--line`, tanpa bayangan saat di atas kertas. Informasi Resmi: latar navy-50 + border navy-100 solid. Ringkasan AI: putih + border **putus-putus** (menandakan konten sementara/otomatis). Tidak ada kartu dengan aksen border kiri.
- **Bayangan:** hanya untuk elemen yang melayang di atas map (chip map, pin, FAB, sheet, snackbar). Bayangan lembut ber-tint navy.
- **State:** pressed = state layer 12% `currentColor` (pola Material 3). Tidak ada efek scale/bounce pada tombol. Hover tidak relevan (Android), tetapi tersedia token 8%.
- **Mode gelap (eksperimen):** `[data-theme="dark"]` memetakan ulang token dasar (`--paper`, `--white`, `--ink-*`, `--line`, `--navy-*`, `--map-*`), jadi komponen tidak perlu diubah. Navy aksi dinaikkan ke `#7FA7E8` agar kontras tetap ≥ 4.5:1 — **karena itu ink di atas permukaan navy tidak boleh ditulis `#FFFFFF`, gunakan `--on-action`** (di mode gelap berbalik menjadi `#0B1220`). Token lain yang ikut berbalik: `--cat-*-ink` dan `--cat-*-soft` (warna **isi** kategori sengaja tidak diubah supaya pin tetap dikenali), `--success`/`--error`, `--user-location`, `--pin-ring`, `--overlay-strong`, `--snackbar-*`, dan `--logo-pin`/`--logo-amber`/`--logo-tile`. Belum diuji ke pengguna.
- **Kepadatan peta:** cluster (`ClusterPin`) wajib jika jarak antar-pin < 48 dp; maksimal ±12 pin per layar.
- **Motion:** easing M3 standard `cubic-bezier(.2,0,0,1)`; 150 ms (state), 250 ms (pin terpilih, indikator nav), 350 ms (sheet). Tanpa bounce, tanpa animasi dekoratif.
- **Transparansi & blur:** scrim `rgba(10,22,41,.42)` di balik modal sheet; pin MONITORING opacity 50%. Tidak ada blur (mahal di HP kelas bawah). Konten sensitif ditutup pola garis gelap, bukan blur.
- **Map:** peta dasar hangat (`--map-*`), jalan putih ber-casing, sungai biru pudar, label abu. Saat offline peta dibuat grayscale untuk menandai data cache.
- **Layout tetap:** search bar + chip di atas; FAB di kanan atas sheet; bottom sheet non-modal; bottom navigation 80 dp. Detail: top app bar 64 dp + action bar bawah menempel.
- **Imagery:** foto kiriman warga (tidak dikurasi). Di desain tampil sebagai placeholder bergaris.

## ICONOGRAPHY
- **Sistem:** Material Symbols **Rounded** (Google Fonts, variable: FILL, wght, opsz). Cocok dengan Material 3 / Compose (`material-icons-extended` atau Material Symbols). Dimuat dari CDN di `tokens/fonts.css`; tidak ada icon set milik brand yang diberikan.
- **Gaya:** 24 dp, weight 400, outline default; **filled** untuk state aktif (nav terpilih) dan untuk ikon kategori di pin/chip.
- **Ikon status "Berlangsung":** glyph live/broadcast dari `assets/icon-live.png` (diberikan klien, Icons8). Dipakai sebagai CSS mask di `StatusChip` supaya mengikuti warna teks — putih di chip navy. Bentuknya senada dengan gelombang sinyal di logo.
- **Ikon kategori:** `local_fire_department` (Kebakaran), `flood` (Banjir), `remove_road` (Jalan tertutup), `landslide` (Longsor).
- **Ikon kunci lain:** `map`, `assignment`, `radar`, `person` (nav); `add_location_alt` (Lapor); `cloud_off` (offline); `schedule_send` (laporan terantri); `verified` (Resmi); `auto_awesome` (SIGAP AI); `groups` (konfirmasi); `visibility_off` (konten sensitif).
- **Tidak dipakai:** emoji, karakter unicode sebagai ikon, ikon buatan tangan, lambang instansi/Garuda.
- Komponen `Icon` membungkus glyph; selalu pakai itu.

---

## Index
- `prompt-claude-code.md` — `CLAUDE.md` siap tempel + 9 prompt bertahap untuk membangun frontend Android (Compose) dan panel moderasi web dengan Claude Code.
- `daftar-kesepakatan.md` — 30 hal yang perlu disepakati tim sebelum produksi, dengan konteks masing-masing. Dipakai sebagai daftar periksa rapat.
- `serah-terima-tim.md` — cara menjelaskan desain ini ke tim, penanganan data dummy sebagai kontrak API, dan urutan pengerjaan FE/BE/AI.
- `keputusan-produk.md` — **keputusan produk**: cakupan rilis pertama, ambang pencocokan, radius, aturan perubahan status, istilah, kewenangan instansi, moderasi, batas yang tidak boleh dilanggar, dan tolok ukur keberhasilan. Menutup pertanyaan terbuka Tahap 1–7.
- `styles.css` — entry point (hanya `@import`)
- `tokens/` — `fonts.css`, `colors.css`, `typography.css`, `spacing.css` (spacing, radius, elevation, motion), `base.css`
- `assets/` — `logo.svg`, `logo-on-dark.svg`, `logo-mark.svg`, `logo-mark-on-dark.svg`, `app-icon.svg` (Konsep C Sinyal Siaga)
- `guidelines/` — kartu spesimen fondasi (warna, tipe, spacing, pin, ikon, motion)
- `components/` — primitif React (lihat daftar di bawah)
- `ui_kits/android/` — 4 layar inti + varian (lihat README di dalamnya)
- `SKILL.md` — agar bisa dipakai sebagai Agent Skill

## Components
- **core/** — `Button`, `IconButton`, `Icon`
- **incident/** — `CategoryChip`, `StatusChip`, `MapPin`, `ClusterPin`, `CategoryGlyph`, `IncidentCard`, `IncidentFeedCard`, `CommentItem`, `GuidanceBar`, `OfficialBadge`, `OfficialNotice`, `AILabel`, `AISummaryCard`, `ReportItem`, `MediaTile`
- **feedback/** — `OfflineBanner`, `Snackbar`, `EmptyState`, `Skeleton`, `SystemNote`
- **navigation/** — `TopAppBar`, `BottomNav`, `Fab`, `BottomSheet`, `PageDots`
- **brand/** — `Logo` (full, mark, wordmark, appIcon; opsi tagline)
- **forms/** — `TextArea`, `TextField`, `PhoneField`, `OtpInput`, `Switch`, `Slider`, `RadioOption`
- **report/** — `AccuracyChip`, `EmergencyCallout`, `MediaAddTile`, `UploadProgress`, `ReportStatusTrack`, `MyReportCard`
- **alerts/** — `NotificationItem`, `WatchAreaItem`
- **official/** — `OfficerModeBar` (hanya akun instansi terverifikasi), `AuditItem` (riwayat perubahan)

### Intentional additions
Tidak ada sumber komponen; set ini disusun dari brief + pola Material 3 yang diminta (top app bar, bottom nav, FAB, bottom sheet, chip, snackbar). Tambahan di luar daftar brief: `CategoryGlyph` (ikon kategori ber-gaya status untuk daftar), `OfficialNotice` / `AISummaryCard` / `ReportItem` / `MediaTile` (blok layar Detail), `Icon` (pembungkus Material Symbols), `Logo`.

## UI kits
- **`ui_kits/admin/index.html` — panel moderasi web.** Lima bagian (antrean konten, mungkin terkait, sengketa kategori, akun instansi, log audit) dengan tiga peran berbeda. Lihat `ui_kits/admin/README.md`.
- `ui_kits/android/tahap-7.html` — 65 Beranda Feed, 66 Beranda Peta + pengalih, 67 Komentar kejadian, 68 Laporan belum sejalan, 69 Kategori disesuaikan sistem, 70 Koreksi kategori, 71 Laporan Saya + catatan penyesuaian.
- **`ui_kits/android/index.html` — prototipe lengkap, mulai dari sini.** Satu frame 360×800 dp dengan rail indeks 60 layar tersusun per alur (onboarding & masuk, beranda & peta, membuat laporan, detail kejadian, area pantau & notifikasi, mode petugas, profil & dokumen), navigasi berurutan, serta pengalih mode gelap dan ukuran tampilan 130%. Papan artboard per tahap di bawah dipertahankan untuk perbandingan berdampingan.
- `ui_kits/android/tahap-6.html` — 57 Profil dengan baris Tentang aktif, 58 Cara SIGAP RI bekerja, 59 Aturan komunitas, 60 Kebijakan privasi, 61–63 Pengajuan akun instansi (3 langkah), 64 Pengajuan diperiksa.
- `ui_kits/android/tahap-5.html` — 45 Profil, 46 Riwayat kejadian, 47 Kamera, 48 Penampil foto, 49–51 Pencarian (awal / hasil / tanpa hasil), 52 Laporan Saya kosong, 53 Area Pantau kosong, 54 Notifikasi kosong, 55 Izin lokasi ditolak, 56 Izin kamera ditolak.
- `ui_kits/android/tahap-4.html` — 31 Detail dengan baris tindakan + riwayat perubahan, 32 koreksi penggabungan, 33 lapor penyalahgunaan, 34 petugas pisahkan laporan, 35 petugas di luar kewenangan, 36 peta padat + cluster, 37 daftar penuh, 38 “Saya aman”, 39 pengaturan notifikasi, 40 privasi & konten, 41 kategori Lainnya, 42–43 mode gelap, 44 ukuran tampilan 130%.
- `ui_kits/android/tahap-3.html` — 12–14 Onboarding, 15 Masuk nomor HP, 16 OTP, 17 Area Pantau, 18 Ubah area, 19 Push notification, 20 Notifikasi, 21 Incident tujuan (digabung), 22 Detail mode petugas, 23 Tulis Update Resmi, 24 Ubah status, 25–30 state loading/kosong/error Beranda & Detail.
- `ui_kits/android/tahap-2.html` — 06 Form Lapor, 07 Form Offline, 08 Laporan tersimpan, 09 Laporan Saya, 10 Izin lokasi, 11 Izin kamera, 06b Form halaman penuh.
- `ui_kits/android/tahap-1.html` — 01 Beranda Map, 02 Offline, 03 Detail Incident, 04 Detail di luar radius, 05 "Masih terjadi?", 03b Detail halaman penuh.

## Catatan teknis UI kit
Compiler ikut membundel file JSX di `ui_kits/`. Karena itu setiap `app*.jsx` hanya me-render papan jika `<body data-sigap-board="t1|t2|t3">` cocok, sehingga memuat `_ds_bundle.js` di proyek lain tidak mengambil alih `#root`.

## Tahap 4 — tindak lanjut evaluasi UX
Diselesaikan di tahap ini (urut dari prioritas tinggi):
1. Istilah status diseragamkan; "Incident" diganti "kejadian" pada copy warga.
2. Legibilitas peta: `ClusterPin` + aturan kepadatan (kartu "Kepadatan pin"), artboard peta padat.
3. Kategori "Lainnya" + subtipe wajib di form.
4. Koreksi penggabungan: sheet "Laporan tidak cocok?" (warga) dan "Pisahkan laporan" (petugas).
5. "Riwayat perubahan" di Detail + batas kewenangan petugas per kategori.
6. "Kabari orang terdekat / Saya aman" lewat aplikasi pesan pengguna sendiri — bukan panggilan darurat.
7. `GuidanceBar`: satu baris tindakan di atas Detail, hanya dari imbauan instansi.
8. Bottom sheet Beranda tiga tinggi (peek / setengah / penuh).
9. Pengaturan notifikasi: per jenis, jam senyap, ambang jarak.
10. Unggah media hanya via Wi-Fi + perkiraan ukuran; teks laporan tetap dikirim lebih dulu.
11. Aksesibilitas: caption minimum 12 px (naik dari 11 px), badge pin 24 dp, kartu checklist, artboard ukuran tampilan 130%.
12. Konten sensitif punya pengaturan; laporan warga bisa dilaporkan ke moderator.
13. Onboarding layar 3 diringkas; penjelasan sumber dipindah ke petunjuk sekali-tampil di Detail.
14. Radius 500 m–3 km dan batas 5 area ditandai sebagai asumsi desain di UI dan dokumen.
15. Mode gelap eksperimen (token + dua artboard).
16. Nada bahasa disetel: "kejadian", bukan "Incident".

### Tahap 5 — layar pelengkap
Menutup gap yang tersisa setelah Tahap 1–4: tab **Profil** (identitas, ringkasan kontribusi tanpa peringkat antarwarga, pengajuan akun instansi, keluar), **Riwayat kejadian** sebagai daftar tersendiri dengan filter kategori dan "Laporan saya", **kamera** (foto/video 30 detik dengan pengingat privasi dan peringatan jangan mendekat ke lokasi berbahaya), **penampil foto layar penuh** (konten sensitif tetap tertutup sampai diketuk), **pencarian** jalan/kelurahan dengan penanda kejadian yang sedang berlangsung, tiga **state kosong** (Laporan Saya, Area Pantau, Notifikasi), dan dua layar **izin ditolak permanen** yang menjelaskan apa yang tetap bisa dipakai versus tidak tersedia.

### Tahap 6 — bantuan, aturan, privasi, akun instansi
Empat baris di Profil yang sebelumnya hanya placeholder sekarang punya layar: **Cara SIGAP RI bekerja** (alur satu laporan, arti empat status dengan contoh pin, tiga sumber informasi dengan tampilan aslinya, FAQ akordion), **Aturan komunitas** (yang membuat laporan berguna, yang dilarang, dan akibatnya secara bertahap), **Kebijakan privasi** (ringkasan, tabel data yang dikumpulkan beserta apa yang terlihat warga lain, masa simpan, hak pengguna), dan **Pengajuan akun instansi** tiga langkah (instansi + kategori kewenangan → email dinas/NIP/surat tugas → periksa & pernyataan kebenaran data) lalu layar status "Pengajuan sedang diperiksa".

### Tahap 7 — penyesuaian dengan dokumen System Flow
Setelah membaca `uploads/SIGAP_RI_SystemFlow.docx`, empat hal yang ada di dokumen tapi belum ada di UI sudah dibuat:

1. **Feed (forum).** §1, §10, dan §14 menyebut Forum/Feed sebagai fitur Core. Feed dipasang sebagai pengalih **Peta / Feed** di dalam tab Beranda, bukan tab kelima — bottom navigation tetap empat tujuan. Satu kartu `IncidentFeedCard` = satu kejadian, berisi ringkasan AI, thumbnail bukti, dan dua aksi warga (konfirmasi, komentar).
2. **Komentar.** §12–§13 menempatkan comments sebagai anak Incident, terpisah dari reports. Bagian "Komentar" di Detail punya urutan "Paling membantu" / "Terbaru", composer dengan pilihan anonim, dan penegasan **"Tidak menambah jumlah laporan"** — komentar tidak boleh ikut menghitung sinyal atau memengaruhi status.
3. **Inconsistency flag** (§9C). Ditampilkan lewat `SystemNote kind="inconsistency"` **di level kejadian, bukan per laporan**, dengan warna netral abu-abu: sistem menyampaikan pengamatan mesin, bukan menuduh warga berbohong. Di Feed muncul sebagai chip "Belum sejalan" bergaris putus-putus.
4. **Tag bukan sumber kebenaran** (§7). Saat pencocokan mengubah kategori, muncul `SystemNote kind="adjustment"` di Detail dan di kartu Laporan Saya, dengan aksi "Kategori ini keliru" yang membuka sheet masukan.

**Keputusan yang saya ambil sendiri:** moderasi admin (§2, §14 "memoderasi laporan, menangani report") **tidak dibuat sebagai layar Android**. Antrean moderasi, peninjauan konten yang dilaporkan, dan pengelolaan akun instansi adalah pekerjaan meja yang butuh layar lebar dan riwayat — tempatnya panel web terpisah, di luar cakupan desain Android ini. Sisi warga (tombol bendera, pesan "diperiksa dalam 1×24 jam") sudah ada.

**Ketegangan konsep yang perlu diputuskan tim, bukan saya:**
- Kata **"Verify"** di alur inti §1 (`Report → Group → Verify → Summarize → Inform`) bertabrakan dengan §8 yang tegas menolak AI sebagai penentu benar/hoax. Sebaiknya diganti "Corroborate" atau "Assess" — sekali kata "verified" masuk ke kode, ia akan bocor ke UI dan membatalkan janji "bukan verifikasi resmi".
- **Status kejadian tidak ada di §13.** Empat status (Belum terkonfirmasi, Berlangsung, Mereda, Selesai) berasal dari brief awal dan sudah tersebar di gaya pin, filter Riwayat, prompt "Masih terjadi?", serta kewenangan petugas. Struktur data Incident di dokumen perlu menambah field ini.
- **Siapa pemilik kategori final** setelah pencocokan mengoreksi pilihan user, dan apakah koreksi warga otomatis atau lewat peninjauan petugas.

### Tahap 8 — penerapan Daftar Kesepakatan Pra-Produksi
Dari `uploads/SIGAP_RI_Daftar_Kesepakatan_Pra-Produksi.docx`:
- **Status `unverified` diganti `single_report`** di seluruh komponen dan data, supaya lint CI "tanpa kata verified" (poin 14) tidak gagal. Ikon glyph `verified` pada badge Resmi diganti `account_balance` dengan alasan yang sama. Label UI tetap "Belum terkonfirmasi".
- **Langkah opsional "Ada laporan serupa"** di form Lapor (poin 6): hanya saat online, bisa dilewati, laporan sudah tersimpan sebelum pertanyaan muncul. Offline langsung tersimpan tanpa pertanyaan.
- **Keadaan "Disembunyikan sementara"** di Laporan Saya (poin 23): `SystemNote kind="moderation"`, tetap terlihat oleh pelapor, dengan tenggat tinjauan.
- **Atribusi © OpenStreetMap** di semua peta (poin 29, lisensi OSM).
- **Komentar warga** (poin 25, tim memilih tetap dirilis): wajib akun dengan nomor HP, maks 5 komentar per jam, tautan dan nomor HP ditolak di klien, disembunyikan otomatis setelah 3 laporan, komentar instansi selalu di atas.
- **Angka baru**: radius konfirmasi 500 m, geser pin 150 m, foto saja maks 3 (video fase 2; komponen video tetap ada di `MediaTile`/`CameraScreen allowVideo`).
- **Transisi otomatis tercatat** di Riwayat perubahan dengan aktor "Sistem SIGAP · aturan otomatis" dan aturan yang terpenuhi sebagai alasan (poin 21).

Masih terbuka (perlu keputusan produk/teknis): ambang jumlah jawaban "Masih terjadi?" sebelum status berubah; radius konfirmasi (sekarang 1 km) dan radius geser pin (100 m); SLA moderasi; daftar instansi dan pemetaan kewenangan; apakah "Saya aman" cukup lewat aplikasi pesan pihak ketiga atau perlu kanal sendiri; validasi mode gelap dan skala font 200% di perangkat asli; lama penyimpanan Riwayat (sekarang 90 hari, asumsi); alur pengajuan akun instansi; naskah kebijakan privasi dan aturan komunitas perlu ditinjau tim hukum dan disesuaikan dengan UU Pelindungan Data Pribadi; daftar instansi dan pemetaan kewenangan; SLA verifikasi akun instansi (sekarang 2–3 hari kerja, asumsi).
