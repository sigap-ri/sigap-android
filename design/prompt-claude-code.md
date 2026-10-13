# Prompt Claude Code — Frontend SIGAP RI

Dokumen ini berisi semua yang perlu ditempel ke Claude Code untuk membangun frontend SIGAP RI dari design system ini: satu file aturan permanen (`CLAUDE.md`) dan delapan prompt bertahap.

## Cara pakai

1. Unduh proyek design system ini, lalu taruh di repo kode sebagai folder `design/` (read-only, jangan diubah dari repo kode).
2. Salin isi bagian **A** ke `CLAUDE.md` di root repo. Claude Code membacanya otomatis di setiap sesi.
3. Jalankan prompt bagian **B** satu per satu, berurutan. Satu prompt = satu sesi = satu PR. Jangan menggabungkan dua tahap dalam satu sesi: konteks yang terlalu panjang membuat Claude Code mulai mengarang nilai alih-alih membaca file.
4. Setelah tiap tahap, cek daftar "Selesai jika" di prompt itu sebelum lanjut.
5. Kalau Claude Code bertanya atau menemukan konflik antara design dan kontrak API, jawab di sesi yang sama, lalu catat jawabannya di `CLAUDE.md` bagian "Keputusan tambahan".

**Stack di bawah adalah default.** Kalau tim sudah memilih stack lain, ganti di bagian A sebelum mulai. Semua aturan lain tetap berlaku.

---

## A. `CLAUDE.md` (aturan permanen)

````markdown
# SIGAP RI — aturan untuk Claude Code

## Produk dalam satu paragraf
SIGAP RI adalah aplikasi pelaporan bencana berbasis komunitas di Jakarta. Warga melaporkan kejadian (banjir, kebakaran, jalan tertutup, longsor, lainnya). Laporan tentang kejadian yang sama digabung sistem menjadi satu Incident, sehingga peta menampilkan satu pin per kejadian. Prinsip: banyak laporan → satu kejadian → satu gambaran yang jelas. Ini aplikasi darurat, bukan media sosial: tenang, jelas, bisa diandalkan saat sinyal buruk.

## Sumber kebenaran (baca, jangan tebak)
Folder `design/` adalah design system. Urutan prioritas kalau ada konflik:
1. `design/daftar-kesepakatan.md` dan `design/keputusan-produk.md` — keputusan produk dan angka ambang.
2. `design/tokens/*.css` — semua warna, tipografi, spacing, radius, elevasi, motion. Nilai di sini menang atas ingatanmu tentang Material 3.
3. `design/components/**/*.jsx` + `*.d.ts` + `*.prompt.md` — perilaku dan props tiap komponen.
4. `design/ui_kits/android/*.jsx` — susunan layar. `design/ui_kits/android/index.html` adalah prototipe 60+ layar; `prototype.jsx` berisi daftar alur dan router semua layar.
5. `design/ui_kits/admin/` — panel moderasi web.
6. `design/ui_kits/android/data*.js` dan `design/ui_kits/admin/data.js` — bentuk data contoh. Ini BUKAN kontrak API. Kontrak API ada di `api/openapi.yaml` (dibuat backend). Kalau berbeda, kontrak menang dan data contoh yang disesuaikan.
7. `design/readme.md` — panduan konten, visual, ikon.

Sebelum membuat layar atau komponen apa pun, buka file sumbernya dan salin nilainya. Jangan membulatkan angka ke kelipatan 4/8 dan jangan mengganti dengan default Material.

## Stack
- Android: Kotlin, Jetpack Compose, Material 3, minSdk 26, targetSdk terbaru. Navigation Compose, Hilt, Room, WorkManager, Retrofit + kotlinx.serialization, Coil, MapLibre Android (tile OpenFreeMap, atribusi © OpenStreetMap wajib tampil).
- Admin web: React 18 + TypeScript + Vite. Impor `design/styles.css` langsung — token CSS dipakai apa adanya, tidak diterjemahkan.
- Mock: Android memakai `FakeRepository` di build variant `mock`; admin memakai MSW. Keduanya membaca fixture yang diturunkan dari `data*.js`.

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
- Kata `verified` / `verify` / `terverifikasi` **dilarang** di kode, nama field, string, dan nama ikon. Status Incident: `single_report | active | monitoring | resolved` (label UI: Belum terkonfirmasi · Berlangsung · Mereda · Selesai). Hitungan dukungan bernama `corroboration_count`. Tambahkan lint/CI yang gagal kalau kata itu muncul.
- Konfirmasi warga adalah sinyal, bukan bukti. Tulis "8 orang di sekitar lokasi mengonfirmasi", tidak pernah "Terverifikasi".
- Informasi resmi instansi selalu di bagian terpisah dengan badge "Resmi · [Instansi]".
- Ringkasan AI selalu berlabel "Ringkasan SIGAP AI" + waktu pembaruan + penafian "bisa keliru". Ringkasan AI **tidak pernah** menjadi imbauan (`GuidanceBar` hanya berisi teks instansi) dan **tidak pernah** masuk isi push notification.
- Penanda inkonsistensi di level Incident, warna netral, tidak pernah menempel pada laporan satu orang.
- Kategori pilihan pelapor disimpan dan tidak pernah ditimpa; kategori kanonik di field terpisah.
- Tidak ada pelacakan lokasi di latar belakang. Izin lokasi hanya "saat aplikasi digunakan". Notifikasi dihitung server dari Area Pantau.
- "Saya aman" dikirim lewat aplikasi pesan milik pengguna (share intent), bukan lewat server SIGAP.

## Offline-first (inti arsitektur Android)
- Tombol "Kirim Laporan" tidak pernah gagal karena jaringan. Laporan ditulis ke Room (outbox) **sebelum** apa pun ditampilkan atau ditanyakan — termasuk sheet "Ada laporan serupa".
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
- Sebelum menulis kode di tahap baru: baca file sumber yang relevan, lalu tulis rencana singkat (file yang akan dibuat, komponen yang dipakai, pertanyaan terbuka). Tunggu persetujuan kalau ada pertanyaan terbuka.
- Satu tahap = satu PR. Jangan menyentuh fitur di luar cakupan tahap.
- Setiap komponen Compose punya `@Preview` terang + gelap + font scale 1.3, dan nama yang sama dengan komponen design system (`MapPin`, `IncidentCard`, `StatusChip`, …).
- Kalau sebuah nilai tidak ada di `design/`, berhenti dan tanyakan. Jangan mengarang warna, ukuran, atau copy.
- Kalau kontrak API belum memuat field yang dibutuhkan layar, catat di `docs/api-gaps.md` dan pakai mock; jangan mengubah bentuk data diam-diam.

## Keputusan tambahan
(Tambahkan di sini setiap jawaban atas pertanyaan Claude Code, dengan tanggal.)
````

---

## B. Prompt bertahap

Tempel satu per satu. Setiap prompt sudah memuat konteks yang dibutuhkan, jadi aman dipakai di sesi baru.

### Tahap 0 — Audit dan rencana (tanpa kode)

```text
Peranmu: senior Android engineer yang akan membangun frontend SIGAP RI dari design system di folder design/. Baca CLAUDE.md dulu.

Tugas sesi ini hanya membaca dan merencanakan. Jangan menulis kode aplikasi.

1. Baca design/readme.md, design/daftar-kesepakatan.md, design/keputusan-produk.md, design/serah-terima-tim.md.
2. Baca semua file di design/tokens/ dan daftar setiap token beserta nilainya.
3. Baca semua design/components/**/*.d.ts. Buat tabel: nama komponen, props, varian, dan layar mana yang memakainya (cari di design/ui_kits/android/*.jsx).
4. Baca design/ui_kits/android/prototype.jsx (konstanta FLOWS) untuk daftar lengkap layar per alur.
5. Kalau api/openapi.yaml sudah ada, bandingkan dengan data*.js dan daftar perbedaannya. Kalau belum ada, tulis daftar entitas dan field yang dibutuhkan UI.

Keluaran: buat docs/frontend-plan.md berisi
- peta token → Compose (ColorScheme, Typography dalam sp, Dimens, Shapes),
- inventaris komponen dengan urutan pembangunan (yang dipakai paling banyak dulu),
- daftar layar per alur dengan komponen yang dipakai,
- struktur modul/paket yang kamu usulkan,
- daftar pertanyaan terbuka dan konflik yang kamu temukan antara dokumen.

Selesai jika: docs/frontend-plan.md ada, setiap token dan komponen tercantum, dan pertanyaan terbuka ditulis jelas. Jangan lanjut ke tahap berikutnya.
```

### Tahap 1 — Fondasi tema

```text
Baca CLAUDE.md dan docs/frontend-plan.md.

Buat proyek Android (Kotlin, Compose, Material 3, Hilt) dengan dua build variant: mock dan prod. Lalu bangun modul :designsystem berisi tema saja.

Sumber nilai: design/tokens/colors.css, typography.css, spacing.css, fonts.css. Salin nilainya persis.
- SigapColors: semua token dasar (navy-*, paper*, ink-*, line*, cat-*-{color,ink,soft,on}, success/error, map-*) dan alias semantik. lightColorScheme dan darkColorScheme dibuat manual dari blok :root dan [data-theme="dark"]. Amber hanya ada sebagai konstanta logo, tidak masuk ColorScheme.
- SigapTypography: Plus Jakarta Sans (400/600/700/800) sebagai font bundel di res/font. Skala dari typography.css dalam sp. Jangan buat style display untuk dipakai di layar.
- SigapDimens (space-1..10, screenMargin 16, touchMin 48), SigapShapes (radius xs..xl, full), elevasi dan durasi/easing motion.
- Material Symbols Rounded sebagai font ikon variabel, plus composable Icon(name, size, filled, weight).
- SigapTheme yang membungkus semuanya, mendukung terang/gelap.

Buat satu layar katalog token (warna, tipografi, spacing, radius) dengan @Preview terang, gelap, dan fontScale 1.3.

Selesai jika: semua nilai cocok dengan file CSS (tulis unit test yang membandingkan beberapa nilai kunci), katalog tampil benar di dua mode, dan tidak ada warna hardcode di luar SigapColors.
```

### Tahap 2 — Komponen

```text
Baca CLAUDE.md. Bangun komponen di modul :designsystem dengan urutan dari docs/frontend-plan.md.

Untuk setiap komponen: baca <Nama>.jsx, <Nama>.d.ts, dan <Nama>.prompt.md di design/components/. Pertahankan nama, props, varian, ukuran, padding, radius, dan copy default persis seperti sumbernya. Terjemahkan inline style ke Modifier dan token tema — jangan ada angka warna di komponen.

Prioritas pertama (dipakai hampir di semua layar): Button, IconButton, CategoryGlyph, CategoryChip, StatusChip, MapPin, ClusterPin, IncidentCard, OfficialBadge, AILabel, OfflineBanner, TopAppBar, BottomNav, Fab, BottomSheet, Snackbar.
Prioritas kedua: AISummaryCard, OfficialNotice, GuidanceBar, ReportItem, CommentItem, MediaTile, IncidentFeedCard, SystemNote, EmptyState, Skeleton, TextField, TextArea, Switch, Slider, RadioOption, PhoneField, OtpInput, PageDots.
Prioritas ketiga: AccuracyChip, EmergencyCallout, MediaAddTile, UploadProgress, ReportStatusTrack, MyReportCard, NotificationItem, WatchAreaItem, OfficerModeBar, AuditItem, Logo.

Perhatikan khusus:
- MapPin: ujung pin di koordinat; gaya per status (penuh, outline + label "Belum terkonfirmasi", pudar 50%, abu); badge jumlah laporan saat > 1; contentDescription lengkap.
- Button: tinggi 48/56 dp, padding 18 dp kalau berikon dan 24 dp kalau tidak, label tidak pernah di-ellipsis.
- Semua state pressed memakai state layer 12% currentColor.

Setiap komponen punya @Preview terang, gelap, fontScale 1.3, dan semua varian. Buat layar katalog komponen.

Selesai jika: setiap komponen di design/components ada padanannya, preview tidak meluber pada fontScale 1.3, semua target sentuh ≥ 48 dp, dan grep untuk "verified" di modul ini kosong.
```

### Tahap 3 — Data, mock, dan outbox offline

```text
Baca CLAUDE.md, bagian "Offline-first". Bangun lapisan data, belum ada layar.

1. Model domain sesuai api/openapi.yaml (atau docs/frontend-plan.md kalau belum ada): User, Report, Incident, OfficialUpdate, AiSummary, Comment, WatchArea, Notification, AuditEntry. IncidentStatus = SINGLE_REPORT, ACTIVE, MONITORING, RESOLVED. ReportSyncState = QUEUED, SENT, MATCHING, MERGED, NEW_INCIDENT.
2. Interface repository per domain. Implementasi Fake di variant mock dengan fixture yang diturunkan dari design/ui_kits/android/data*.js (pindahkan ke JSON di assets, jangan menyalin kode JS).
3. Room: tabel outbox laporan (id UUID klien, reported_at UTC, payload, sync state, attempt count), tabel foto per laporan (state per file), cache Incident terdekat untuk offline.
4. WorkManager: SendReportWorker (teks dulu, idempoten dengan id klien), UploadPhotoWorker per file (hapus EXIF sebelum upload), backoff eksponensial, constraint jaringan.
5. Simulator jaringan di variant mock: online, offline, putus-sambung, lambat — bisa diubah dari menu debug.

Uji wajib:
- Submit saat offline → tersimpan, status QUEUED, terkirim otomatis saat online, tidak ada duplikat walau worker diulang tiga kali.
- Foto gagal tidak membatalkan pengiriman teks.
- reported_at tidak berubah setelah terkirim; received_at diisi dari respons.

Selesai jika: semua uji lulus di variant mock dan tidak ada layar yang dibangun di tahap ini.
```

### Tahap 4 — Layar: Beranda, peta, feed, detail

```text
Baca CLAUDE.md. Bangun alur "Beranda, peta & feed" dan "Detail kejadian" dari konstanta FLOWS di design/ui_kits/android/prototype.jsx.

Sumber per layar:
- Beranda peta: home-screen.jsx, map-view.jsx (peta di design hanya placeholder SVG — ganti dengan MapLibre + OpenFreeMap, warna basemap menyesuaikan token map-*), feed.jsx untuk pengalih Peta/Feed.
- Feed: feed.jsx.
- Pencarian: search.jsx.
- Detail: detail-screen.jsx (termasuk komentar, SystemNote inkonsistensi/penyesuaian kategori, riwayat perubahan, sheet koreksi penggabungan & lapor penyalahgunaan, komentar ditutup sementara).
- Penampil foto: capture.jsx (PhotoViewer).
- "Masih terjadi?": still-happening.jsx. "Saya aman": safety.jsx.
- State loading/kosong/error: states.jsx.

Aturan:
- Bottom sheet Beranda tiga tinggi (peek/setengah/penuh). Cluster pin jika jarak antar-pin < 48 dp.
- Status ditampilkan dari data, bukan dihitung di klien.
- Tombol "Saya melihat ini" hanya aktif dalam radius 500 m; di luar radius berganti "Ikuti".
- Atribusi © OpenStreetMap selalu terlihat di peta.
- Copy diambil dari file sumber, bukan ditulis ulang.

Untuk setiap layar, buat screenshot test (Paparazzi atau Roborazzi) terang dan gelap, lalu bandingkan secara visual dengan layar yang sama di design/ui_kits/android/index.html. Tulis perbedaan yang disengaja di docs/visual-diff.md.

Selesai jika: semua layar alur ini bisa dinavigasi di variant mock, termasuk mode offline, dan screenshot test lulus.
```

### Tahap 5 — Layar: membuat laporan dan Laporan Saya

```text
Baca CLAUDE.md. Bangun alur "Membuat laporan" dari FLOWS di prototype.jsx.

Sumber: report-form.jsx, location-picker.jsx, capture.jsx (CameraScreen, mode foto saja), report-saved.jsx, my-reports.jsx, empty-states.jsx.

Aturan kritis (ada uji untuk setiap poin):
- Urutan saat tekan Kirim: tulis ke outbox Room → baru tampilkan sheet "Ada laporan serupa" (hanya kalau online). Menutup aplikasi saat sheet terbuka tidak boleh menghilangkan laporan.
- Saat offline: pin terkunci ke GPS, tanpa sheet kemiripan, tombol tetap "Kirim Laporan".
- Pin bisa digeser maksimal 150 m dari lokasi pengguna; tampilkan lingkaran batas dan "Akurasi ±N m".
- Kategori "Lainnya" mewajibkan subtipe.
- Maksimal 3 foto; pengingat "Hindari menampilkan wajah korban atau anak"; "Darurat jiwa? Hubungi 112" selalu terlihat (intent dial).
- Laporan Saya: ReportStatusTrack untuk teks, UploadProgress per foto, SystemNote untuk penyesuaian kategori, disembunyikan sementara, dan dihapus + banding (satu kali).

Selesai jika: alur lengkap berjalan di mock dalam tiga kondisi jaringan, dan uji urutan outbox → sheet lulus.
```

### Tahap 6 — Layar: onboarding, izin, Area Pantau, notifikasi, profil, petugas

```text
Baca CLAUDE.md. Bangun alur yang tersisa dari FLOWS di prototype.jsx: "Onboarding & masuk", "Area Pantau & notifikasi", "Mode petugas resmi", "Profil & dokumen".

Sumber: onboarding.jsx, permissions.jsx, watch-areas.jsx, notifications.jsx, settings.jsx, officer.jsx, profile.jsx, history.jsx, docs.jsx, rules.jsx, agency-apply.jsx.

Aturan:
- Izin lokasi diminta dengan layar penjelasan lebih dulu, hanya "saat aplikasi digunakan". Tangani "jangan izinkan" dan ditolak permanen (layar PermissionDeniedScreen).
- Tidak ada izin lokasi latar belakang di manifest. Tambahkan uji yang gagal kalau ACCESS_BACKGROUND_LOCATION muncul.
- Push notification: isi hanya fakta mekanis atau kutipan resmi, tidak pernah ringkasan AI.
- Mode petugas hanya tampil untuk akun instansi; tombol ubah status nonaktif di luar kategori dan wilayah kewenangan, dengan penjelasan.
- Setiap perubahan status oleh petugas wajib alasan dan muncul di Riwayat perubahan.

Selesai jika: semua layar di FLOWS ada dan bisa dicapai dari navigasi nyata (bukan hanya dari debug menu), dan pemeriksaan aksesibilitas (Accessibility Scanner atau compose-ui-test semantics) bersih.
```

### Tahap 7 — Panel moderasi web

```text
Baca CLAUDE.md. Bangun panel moderasi di folder admin/ (React 18 + TypeScript + Vite) dari design/ui_kits/admin/.

- Impor design/styles.css apa adanya. Port komponen yang dipakai panel dari design/components/**/*.jsx ke TSX dengan props dari .d.ts — jangan membuat ulang tampilannya.
- Halaman (sumber di design/ui_kits/admin/): masuk + 2FA (controls.jsx), antrean konten (content-queue.jsx), banding dan kontrol komentar (controls.jsx), mungkin terkait dan sengketa kategori (agency-queues.jsx), akun instansi (accounts.jsx), log audit (audit-log.jsx). Rangka: shell.jsx. State dan alur keputusan: app.jsx.
- Peran menentukan menu dan data: moderator, petugas instansi (dibatasi kategori + wilayah), admin akun. Hapus pengalih "Lihat sebagai" — peran berasal dari sesi.
- Setiap keputusan wajib alasan dan menulis entri log audit. Log tidak bisa diubah dari panel.
- Banding harus ditinjau moderator yang berbeda dari yang menghapus. Akun instansi aktif setelah dua admin berbeda menyetujui, dan nomor konfirmasi harus berasal dari sumber publik, bukan dari pemohon.
- Mock dengan MSW dari design/ui_kits/admin/data.js. Tata letak cair: menumpuk di bawah 1180 px.

Selesai jika: tiga peran bisa masuk dengan akun mock berbeda dan hanya melihat bagiannya, semua aturan di atas punya uji, dan grep "verified" di admin/ kosong.
```

### Tahap 8 — Pemeriksaan akhir

```text
Baca CLAUDE.md. Jangan menambah fitur. Lakukan audit dan perbaiki yang gagal.

1. Grep seluruh repo untuk verified/verify/terverifikasi (kode, string, nama ikon). Harus kosong; CI lint harus aktif.
2. Tidak ada warna atau ukuran hardcode di luar modul tema / design/styles.css.
3. Semua teks ≥ 12 sp, semua judul ≤ 22 sp, semua target sentuh ≥ 48 dp. Tulis uji semantics yang memeriksa ukuran target.
4. Uji fontScale 1.3 dan 2.0 untuk sepuluh layar terpadat (daftar di docs/frontend-plan.md): tidak ada teks terpotong atau tombol meluber.
5. Mode gelap: setiap layar punya screenshot test gelap; kontras teks ≥ 4.5:1.
6. Offline: jalankan ulang uji outbox, uji duplikat, uji foto gagal.
7. Bandingkan daftar layar di FLOWS (prototype.jsx) dengan navigasi aplikasi; tulis layar yang belum ada.
8. Perbarui docs/api-gaps.md dan docs/visual-diff.md.

Keluaran: docs/audit-akhir.md berisi hasil setiap poin (lulus/gagal + bukti), daftar perbaikan yang sudah dilakukan di sesi ini, dan sisa pekerjaan.
```

---

## C. Kenapa prompt ini disusun begini

- **Aturan permanen dipisah dari tugas.** `CLAUDE.md` memuat yang berlaku di setiap sesi; prompt tahap hanya memuat tugasnya. Ini mencegah aturan penting hilang saat konteks sesi panjang dipangkas.
- **Sumber kebenaran diberi urutan.** Tanpa urutan, Claude Code cenderung memakai default Material 3 dari ingatannya ketika file design tidak langsung terlihat.
- **Tahap 0 tanpa kode.** Kesalahan termahal di proyek ini adalah salah memahami Report vs Incident dan alur offline. Satu sesi membaca jauh lebih murah daripada membongkar arsitektur.
- **Data dan outbox dibangun sebelum layar.** Janji "kirim tidak pernah gagal" harus ada di arsitektur, bukan ditambal di layar.
- **Setiap tahap punya "Selesai jika" yang bisa diuji.** Tanpa itu, "sudah selesai" berarti "sudah ditulis", bukan "sudah benar".
- **Larangan dibuat bisa diperiksa mesin.** Kata `verified`, izin lokasi latar belakang, ukuran teks, dan target sentuh semuanya punya uji atau lint, karena aturan yang hanya tertulis akan terlanggar di sesi ke-20.
