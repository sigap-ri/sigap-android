# Celah kontrak data (api-gaps)

Kebutuhan layar yang belum dijamin kontrak backend. Selama terbuka, frontend memakai mock dan **tidak** mengubah bentuk
data diam-diam (CLAUDE.md » Cara kerja). Kontrak: `openapi.yaml` + `docs/api.md` di repo backend `SIGAPRI_BE` (sejak 2026-10-16;
`docs/data-contract.md` = arsip usulan Supabase).

**Pembaruan 2026-10-16 (backend NestJS B1–B11):** baris bertanda **Selesai** ditutup oleh backend; **Sebagian** berarti
kode sudah ada tetapi butuh data atau keputusan pemilik proyek.

| # | Celah | Layar terdampak | Perilaku / status | Pemilik |
|---|---|---|---|---|
| G1 | Belum ada skema backend resmi | semua (varian prod) | **Selesai:** backend NestJS + migrasi SQL yang diuji di PostgreSQL 17 sungguhan; Android prod & panel memakainya | – |
| G2 | Definisi aturan penggabungan | Laporan Saya, Detail, admin "Mungkin terkait" | **Selesai:** otomatis di server (#22): kategori sama, ≤ 300 m dari titik pusat, ≤ 90 menit dari aktivitas terakhir; Lainnya tidak digabung (`incident-lifecycle.service.ts`) | – |
| G3 | Perhitungan 24 jam menuju Selesai | Riwayat, gaya pin | **Selesai:** 24 jam tanpa aktivitas atau ditutup instansi (pekerjaan terjadwal #2) | – |
| G4 | Penyedia push notification | Push, Area Pantau, notifikasi | **Sebagian:** backend mengirim FCM data-only; Android menerima (`SigapMessagingService` → `PushContentBuilder` → `PushNotifier`) dan mendaftarkan token (V5). Aktif setelah pemilik proyek membuat proyek Firebase (`docs/setup-backend.md` §2.4) | Pemilik proyek |
| G5 | Geocoding: pencarian tempat dan nama tempat laporan | Pencarian, Form, Laporan Saya | **Sebagian:** server memakai gazetteer tabel `places` (+ `place_street` dari HP sebagai petunjuk). Di lokal tabel diisi data contoh; **di produksi tabel masih kosong** → pencarian kosong dan nama tempat bergantung pada petunjuk HP. Perlu impor data jalan/kelurahan Jakarta (mis. dari OpenStreetMap) | Backend + pemilik proyek |
| G6 | Jawaban sheet "serupa" | – | **Tidak berlaku lagi (2026-10-11)**: sheet dihapus, penggabungan otomatis (CLAUDE.md #22) | – |
| G7 | Foto "ditandai sensitif oleh pelapor" tetapi form tidak punya toggle sensitif | Form, Detail, admin | Tidak ada toggle di form (tidak ada di design); `sensitive` diisi moderator/sistem (alasan `victim_face_or_child` menandai foto sensitif selama pemeriksaan) | Produk |
| G8 | Subtipe Lainnya: enum vs teks bebas | Form, admin sengketa kategori | Enum + `lain_lain`; teks bebas tidak dikirim | Produk |
| G9 | Unggah foto tidak punya state gagal permanen; file lokal hilang/rusak | Laporan Saya | Coba ulang otomatis dengan backoff (`photo_invalid` dari server juga dicoba ulang); file hilang → baris foto dihapus dari outbox | Produk |
| G10 | Kalender jam kerja untuk tenggat 2×24 / 3×24 jam kerja | Laporan Saya, admin | **Sebagian:** server menghitung jam kerja WIB dengan tabel `public_holidays`, tetapi **tabel belum berisi data** → libur nasional & cuti bersama belum dikecualikan sampai diisi tiap tahun | Pemilik proyek |
| G11 | Area Pantau "Lokasi saat ini" | Area Pantau | **Selesai:** disetujui #17 — lokasi dikirim hanya saat aplikasi dibuka; notifikasi memakai jarak "Beri tahu jika dalam" (asumsi A-N1) | – |
| G12 | Judul kejadian dibuat server atau klien | Semua daftar | **Selesai:** dibuat server dari kategori/subtipe + jalan/wilayah | – |
| G13 | Kirim ulang OTP via WhatsApp | OTP | **Sebagian:** didukung driver `twilio` bila `TWILIO_WHATSAPP_FROM` diisi; tanpa itu server menjawab `channel_unavailable` | Pemilik proyek |
| G14 | Satuan `flaggedRate` di kontrol komentar | admin Kontrol komentar | **Selesai:** persen 0–100 dihitung server | – |
| G15 | URL foto: bucket `report-photos` privat | Detail, penampil foto | **Selesai:** `GET /v1/photos/{id}` (V44) dan `GET /api/content/{id}/media/{n}` (P21) dialirkan backend; Android prod menampilkan foto asli (`remotePhoto`), mock tetap placeholder | – |
| G16 | `incident_detail.viewer`; `feed_incidents` | Feed | `viewer` tersedia di V8. Masih terbuka: Feed memakai V6 + detail tersimpan untuk keadaan konfirmasi | Backend |
| G17 | Usulan `0001_proposal.sql` belum pernah dijalankan | – | **Tidak berlaku lagi:** folder `supabase/` dihapus; migrasi backend (`SIGAPRI_BE/migrations/`) dijalankan di setiap uji | – |
| G18 | Titik tempat (`center`) dan kejadian utama (`incident_id`) di hasil pencarian | Pencarian | **Selesai:** diisi server (kejadian berlangsung ≤ 500 m dari tempat; tepat satu → `incident_id`) | – |
| G19 | Daftar kontak "Saya aman" di prod | Kabari orang terdekat | Fitur dibekukan (#23). Usulan tetap: pemilih kontak perangkat (tanpa izin READ_CONTACTS), disimpan lokal | Produk + Frontend |
| G20 | Daftar semua laporan publik satu kejadian | Detail | Terbuka: tombol tidak ditampilkan sampai ada endpoint ber-halaman + layar tujuan (docs/visual-diff.md V31) | Backend + Produk |
| G21 | Pemicu "Masih terjadi?" | Beranda | **Selesai:** warga sekitar saat Mereda + pengingat pelapor tiap 3 jam (pekerjaan terjadwal #3–#4) | – |
| G22 | Instansi di form pengajuan lebih banyak dari instansi berkewenangan | Pengajuan akun instansi, admin | **Selesai:** server menyimpan nama pilihan pemohon; persetujuan ditolak `agency_unlinked` sampai admin mengaitkan instansi terdaftar | – |
| G23 | Pemicu & isi notifikasi server | Notifikasi, push | **Selesai:** dibuat dalam transaksi perubahan kejadian (asumsi A-N1/A-N2, `docs/api.md` §8), jam tenang dihormati, isi hanya fakta/kutipan resmi | – |
| G24 | Nama petugas ringkas | Detail mode petugas, Riwayat perubahan | **Selesai 2026-10-11** | – |
| G25 | Hak data pengguna (unduh / hapus data) | Kebijakan privasi, Profil | **Sebagian:** hapus akun ada (V30, tombol di Profil). Unduh data tetap lewat email ke privasi@sigap.id | Backend + Produk |
| G26 | Data tampilan panel (waktu relatif, jam kerja tersisa, keragaman pelapor) | Panel: semua antrean | **Selesai:** dihitung server (zona Asia/Jakarta); jam kerja bergantung G10 | – |
| G27 | Pengelolaan akun panel & kewenangan instansi lewat layar | Panel | Terbuka: akun panel dibuat lewat CLI `npm run panel:create-user` (kata sandi acak + QR TOTP) | Produk + Backend |
| G28 | Definisi "Lonjakan" komentar | Panel Kontrol komentar | **Selesai** (angka usulan): komentar 1 jam terakhir ≥ max(30, 4 × rata-rata per jam 24 jam terakhir) → ditutup 6 jam lalu dibuka otomatis | – |
| G29 | Pengisian antrean "Mungkin terkait" | Panel petugas | **Selesai:** kejadian baru yang nyaris cocok (≤ 600 m, ≤ 3 jam, #24) + "Bukan kejadian yang sama?" dari pelapor | – |
| G30 | "Simpan ke galeri" di penampil foto | Penampil foto | Terbuka: tombol tetap nonaktif sampai ada keputusan produk (menyalin foto warga lain keluar aplikasi) | Produk |
| G31 | Pengisi penanda inkonsistensi (`incidents.inconsistency`) | Detail: catatan "Laporan belum sejalan …" | Terbuka: kontrak & FE siap (`Inconsistency { title, body, detected_at }`, mock memakai `data-7.js`), tetapi backend tidak pernah mengisi kolomnya, jadi di prod catatan ini tidak pernah tampil. Pilihan aturan / LLM / hanya petugas di `docs/ai.md` repo backend | Produk + Backend |
