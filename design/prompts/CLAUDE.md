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
