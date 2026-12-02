# Panduan uji manual — Android prod + panel + backend lokal

Untuk pemilik proyek dan tim. Semua berjalan di laptop tanpa kredensial apa pun: backend lokal memakai Postgres
tertanam, OTP tanpa SMS (kode muncul di log), dan penyimpanan file lokal. Push dan Ringkasan SIGAP AI tidak aktif di
lokal (butuh Firebase/kunci AI, lihat `docs/setup.md` §2 di repo backend). Backend ada di repo `SIGAPRI_BE`, di-clone
sebagai folder saudara repo ini (`../SIGAPRI_BE`).

## 0. Uji otomatis (opsional, ±10 menit)
Dari folder repo frontend (PowerShell):
```powershell
cd ../SIGAPRI_BE; npm ci; npm run check; cd ../SIGAPRI_FE
cd admin; npm ci; npm run check; cd ..
.\scripts\gw.ps1 check :app:assembleMockDebug :app:assembleProdDebug :app:verifyRoborazziMockDebug :designsystem:verifyRoborazziDebug
```
Hasil yang diharapkan: backend 293 uji lulus (cakupan ≥ 85%), panel 48 uji lulus + build, Android `BUILD SUCCESSFUL`.

## 1. Siapkan (sekali per sesi uji)
1. **Backend** — terminal 1, di folder repo backend:
   ```powershell
   cd ../SIGAPRI_BE
   npm run dev:reset
   ```
   Biarkan terminal ini terbuka. Catat dari lognya (tampil **sekali**):
   - `Akun petugas (mode petugas di aplikasi): +6281200000001`
   - `Akun warga contoh berumur > 7 hari …`: tiga nomor untuk uji moderasi (M1)
   - `Akun panel — kata sandi semua akun: …` dan lima baris `otpauth://totp/…` (moderator, petugas, admin).
2. **Aplikasi autentikator** (Google Authenticator / Microsoft Authenticator / 2FAS) di HP kamu: tambah akun → *Masukkan kunci penyiapan* → tempel nilai `secret=` dari baris `otpauth://` akun yang ingin dipakai (mis. sari.wulandari, dewi.lestari, budi.santika, andi.pratama, yoga.pratama).
3. **Panel** — terminal 2, di folder repo frontend:
   ```powershell
   cd admin
   npm run dev:backend
   ```
   Buka http://localhost:5173.
4. **Android** — Android Studio › buka folder `android` repo frontend › **Build Variants** › `app` = **`prodDebug`** › pilih emulator › **Run ▶**.
   Di emulator: **⋯ › Location** › isi `-6.2249, 106.8667` (Kampung Melayu) › **Set location**.

Kode OTP setiap kali masuk di aplikasi: lihat terminal 1, baris `[DEV] kode OTP untuk +62…`. Satu nomor hanya bisa
minta kode sekali per 60 detik dan maksimal 5 kali per jam.

## 2. Aplikasi warga (prodDebug)
Centang bila hasilnya sesuai.

| # | Langkah | Hasil yang diharapkan |
|---|---|---|
| A1 | Buka aplikasi → lewati onboarding → **Lihat peta tanpa masuk** | Peta Jakarta Timur dengan pin kejadian contoh; Feed berisi kartu kejadian |
| A2 | Ketuk pin → Detail | Status, imbauan instansi (badge "Resmi · …"), laporan warga, komentar, Riwayat perubahan |
| A3 | Profil → **Masuk** → nomor `0813…` (bebas, nomor Indonesia) → kode dari log | Masuk; Profil menampilkan nomor kamu |
| A4 | Pakai nomor lain → ketik kode salah 3× | "Kode salah. Sisa … percobaan", lalu harus minta kode baru. Server mengunci nomor itu 15 menit, jadi lanjutkan uji dengan nomor lain |
| A5 | **Lapor** → Banjir → ambil foto (kamera emulator) → Kirim | Langsung "Laporan tersimpan"; di Laporan Saya: teks terkirim lalu **Tergabung** atau **Kejadian baru**; foto berstatus per file sampai selesai |
| A6 | Ketuk kejadian laporan tadi → bagian Media | **Foto asli** tampil (bukan kotak bergaris); ketuk → penampil foto |
| A7 | Nyalakan **mode pesawat** di emulator → Lapor lagi → Kirim → matikan mode pesawat | Tetap "Laporan tersimpan" saat offline; Beranda menampilkan banner offline; setelah online laporan terkirim sendiri (bisa butuh beberapa detik) tanpa duplikat |
| A8 | Detail kejadian ≤ 500 m dari lokasi emulator → **Saya melihat ini** | Hitungan konfirmasi bertambah; kejadian > 500 m menolak dengan pesan jarak |
| A9 | Detail → **Ikuti**, tulis komentar, tandai komentar orang lain "Membantu" | Tersimpan; komentar dengan tautan/nomor HP ditolak; komentar ke-6 dalam 1 jam ditolak |
| A10 | Area Pantau → tambah **Rumah** radius 1 km → matikan sakelarnya | Tersimpan; batas 5 area |
| A11 | Profil → Pengaturan notifikasi → ubah jam tenang | Tersimpan setelah aplikasi dibuka ulang |
| A12 | Biarkan aplikasi > 15 menit lalu buka Detail lagi | Tetap masuk (sesi diperpanjang otomatis, tanpa OTP) |
| A13 | Profil → **Keluar** → masuk lagi dengan nomor yang sama | Akun yang sama: nama, Area Pantau, dan notifikasi kembali |

## 3. Mode petugas
| # | Langkah | Hasil yang diharapkan |
|---|---|---|
| P1 | Keluar → masuk dengan **+6281200000001** (kode dari log) | Detail menampilkan bilah mode petugas BPBD DKI Jakarta dan tombol aksi petugas |
| P2 | Detail kejadian Banjir → **Tulis update resmi** (≥ 20 karakter) | Muncul di Informasi Resmi + Riwayat perubahan atas nama "Andi P." |
| P3 | **Ubah status** → Mereda + alasan | Status berubah; tanpa alasan tombol tidak aktif |
| P4 | Buka kejadian Kebakaran | Ubah status tidak tersedia, dengan keterangan di luar kewenangan (BPBD hanya banjir, longsor, lainnya); update resmi tetap boleh |
| P5 | **Pisahkan laporan** (pilih sebagian) + alasan | Kejadian baru muncul; minimal satu laporan tetap di kejadian asal |

## 4. Panel moderasi (http://localhost:5173)
Antrean panel di data contoh masih kosong; isi lewat aplikasi seperti berikut.

| # | Siapkan dari aplikasi | Uji di panel | Hasil yang diharapkan |
|---|---|---|---|
| M1 | Laporan warga dari akun A (langkah A5). Lalu masuk bergantian dengan **3 nomor lain** (minimal satu dari "Akun warga contoh berumur > 7 hari" di log), masing-masing membuka Detail kejadian itu dan **Laporkan** laporan tersebut. Konten hanya disembunyikan otomatis bila ada pelapor berumur akun ≥ 7 hari (perlindungan dari akun palsu massal) | Masuk **sari.wulandari@sigap.id** → Antrean konten | Laporan muncul (di aplikasi sudah tersembunyi); foto tampil bila berfoto; putuskan **Hapus** + alasan |
| M2 | Masuk lagi sebagai akun A → Laporan Saya → laporan yang dihapus → **Ajukan banding** | **sari** → Banding: ditolak "moderator berbeda"; keluar → **yoga.pratama** → putuskan | Aturan peninjau ≠ penghapus |
| M3 | — | sari → **Kontrol komentar** → tutup komentar satu kejadian + alasan | Di aplikasi: komentar kejadian itu ditutup |
| M4 | Detail → **Kategori ini keliru?** → usulkan kategori lain | Masuk **andi.pratama@bpbd.jakarta.go.id** → Sengketa kategori | Muncul bila kategori/wilayah dalam kewenangan; putuskan + alasan |
| M5 | Pelapor yang laporannya tergabung → Detail → **Bukan kejadian yang sama?** | andi → Mungkin terkait | Muncul; "Gabungkan" memindahkan laporan, kejadian asal yang kosong hilang dari peta |
| M6 | Akun warga mana pun → Profil → **Ajukan akun instansi** → pilih BPBD DKI Jakarta, email `….go.id`, NIP ≥ 8 karakter, lampirkan PDF/foto surat tugas | Masuk **dewi.lestari@sigap.id** → Akun instansi | Nama dokumen bisa diklik dan terbuka; catat pemeriksaan dokumen & telepon (nomor resmi dari sumber publik, bukan nomor pemohon); **Setujui** → "menunggu persetujuan kedua"; dewi menyetujui lagi → ditolak (admin yang sama) |
| M7 | — | Keluar → **budi.santika@sigap.id** → setujui pengajuan yang sama | Akun aktif (dua admin berbeda); di aplikasi, akun pemohon kini punya mode petugas setelah Profil dibuka ulang |
| M8 | — | Peran mana pun → **Log audit** | Semua keputusan di atas tercatat dengan alasan; tidak ada tombol ubah/hapus |
| M9 | — | Biarkan panel 30 menit tanpa aktivitas, lalu muat ulang halaman | Diminta masuk lagi |

## 5. Hapus akun (lakukan terakhir)
| # | Langkah | Hasil yang diharapkan |
|---|---|---|
| D1 | Masuk dengan nomor petugas → Profil → **Hapus akun** → konfirmasi | Ditolak: akun instansi aktif harus dinonaktifkan admin dulu |
| D2 | Masuk dengan nomor warga biasa → Profil → **Hapus akun** → lembar "Hapus akun?" → **Hapus akun** | Kembali sebagai tamu; Laporan Saya di HP kosong; laporan & komentar publiknya tetap ada sebagai "Warga" |
| D3 | Masuk lagi dengan nomor yang sama | Akun baru (profil kosong) |

## 6. Varian mock tetap jalan
Build Variants → **`mockDebug`** → Run. Semua layar tetap berjalan dengan data contoh tanpa backend (kode OTP apa pun
kecuali `000000`; Menu debug di Profil).

## Bila ada yang tidak sesuai
Catat nomor langkah (mis. "A7"), apa yang terjadi, dan jamnya. Sertakan potongan log terminal 1 di sekitar jam itu:
setiap baris `[HTTP]` memuat id permintaan yang memudahkan pelacakan. Log tidak memuat nomor HP utuh atau token.
