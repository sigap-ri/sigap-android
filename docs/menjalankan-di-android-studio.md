# Menjalankan SIGAP RI di Android Studio

Panduan untuk tim frontend. Diuji di: Windows 11, Android Studio **2026.1.1**, emulator **Pixel_9_Pro_XL** (Android 36.1).

## 1. Prasyarat
| Kebutuhan | Versi | Catatan |
|---|---|---|
| Android Studio | **2026.1.1 atau lebih baru** | Proyek memakai AGP **9.2.1**; Android Studio 2026.1.1 mendukung AGP s.d. 9.2.1. Kalau Android Studio menolak sync dengan pesan "incompatible version of the Android Gradle plugin", perbarui Android Studio (Help › Check for Updates). |
| Gradle JDK | JetBrains Runtime bawaan Android Studio (JBR 21) | Settings › Build, Execution, Deployment › Build Tools › Gradle › **Gradle JDK = jbr-21** (Embedded JDK). |
| Android SDK | Platform **37** (compileSdk/targetSdk 37), minSdk 26 | Tools › SDK Manager › SDK Platforms › centang "Android 37". |
| Internet | – | Sync pertama mengunduh dependensi Gradle; peta mengunduh tile OpenFreeMap. |

Gradle (9.6.1) diunduh otomatis oleh wrapper — tidak perlu dipasang sendiri.

## 2. Membuka proyek
1. Android Studio › **File › Open…**
2. Pilih folder **`android`** di dalam repo (folder yang berisi `settings.gradle.kts`) — **bukan** folder repo di atasnya. Folder `design/`, `docs/`, `admin/` bukan bagian proyek Gradle; backend ada di repo terpisah `SIGAPRI_BE`.
3. Klik **Trust Project**, lalu tunggu **Gradle Sync** selesai (beberapa menit pertama kali).
4. `android/local.properties` dibuat otomatis berisi `sdk.dir=…`. File ini **tidak di-commit** (sudah di `.gitignore`).

## 3. Memilih varian build
Panel **Build Variants** (View › Tool Windows › Build Variants), baris modul `app`:

| Varian | Isi | Kapan dipakai |
|---|---|---|
| **`mockDebug`** (disarankan) | Data contoh dari `android/app/src/mock/assets/fixtures`, lokasi contoh Kampung Melayu, **Menu debug** (simulator jaringan, preset lokasi, skenario) | Mencoba semua layar tanpa server |
| `prodDebug` | Backend **NestJS** (repo `SIGAPRI_BE`; emulator otomatis ke `http://10.0.2.2:3000`, lihat `docs/setup-backend.md`), lokasi perangkat asli | Menguji dengan server sungguhan (lokal atau produksi) |

Bila backend tidak terjangkau, `prodDebug` tetap jalan dan semua panggilan server gagal secara aman (laporan menunggu di outbox, Beranda menampilkan "Kejadian belum bisa dimuat"). Jalankan `npm run dev` di repo backend lebih dulu.

## 4. Menjalankan di emulator / HP
1. **Device Manager** (ikon HP di kanan) › pilih/buat perangkat (mis. Pixel 9 Pro XL, API 36). Atau HP asli dengan **Opsi pengembang › USB debugging** aktif.
2. Pilih konfigurasi **app** dan perangkatnya di toolbar, klik **Run ▶** (Shift+F10).
3. Aplikasi terbuka di Beranda (peta). Ikon aplikasi: "SIGAP RI" (varian mock ber-ID `id.sigapri.mock`, prod `id.sigapri` — keduanya bisa terpasang bersamaan).

### Yang bisa dicoba di `mockDebug`
- **Beranda**: geser/zoom peta, ketuk pin → Detail, ketuk cluster (zoom out) → memisah, chip kategori & "Riwayat", tombol "Lokasi saya", tarik/ketuk panah sheet (3 tinggi), pengalih **Peta / Feed**.
- **Feed**: "Saya melihat ini" (hanya kejadian ≤ 500 m), "Komentar" → Detail langsung di bagian Komentar, urut Terdekat/Terbanyak.
- **Pencarian**: ketik "Jatinegara"; hasil berkejadian membuka Detail, lainnya memusatkan peta.
- **Detail**: Ikuti, Saya melihat ini, kirim komentar (coba tautan/nomor HP → ditolak), Membantu, laporkan penyalahgunaan (bendera), "Bukan kejadian yang sama?", "Kategori ini keliru", riwayat perubahan, foto → penampil foto, Bagikan.
- **Menu debug** (alat pengembang, hanya mock): tab **Profil › "Menu debug (mock)"**, atau dari terminal:
  ```
  adb shell am start -a android.intent.action.VIEW -d "sigapri://debug" id.sigapri.mock
  ```
  Isi: Online / Offline / Putus-sambung / Lambat / Server tidak merespons · lokasi Kampung Melayu / Kemanggisan / di luar Jakarta / tidak diketahui · tutup komentar · "Masih terjadi?" · pengingat pelapor (tiap 3 jam) · peran warga / BPBD / Damkar · notifikasi contoh · Laporan Saya (sembunyikan/kosongkan/isi ulang) · tampilkan lagi petunjuk Detail · hapus cache kejadian · ulang onboarding.
- **Offline**: Menu debug › Offline › kembali → peta abu-abu, banner "Offline · data terakhir HH.MM", daftar cache urut jarak.
- Mode gelap: aktifkan tema gelap di HP/emulator.

### Layar lain yang bisa dicoba
- **Lapor**: form (pin bisa digeser ≤ 150 m), kamera (foto saja, maks 3), "Laporan tersimpan" → **Laporan Saya** (status teks & foto terpisah).
- **Masuk**: onboarding, nomor HP, OTP (`000000` = kode salah), izin lokasi/kamera.
- **Area Pantau** (maks 5, radius 500 m–3 km), **Notifikasi** + pengaturannya, **Profil** (riwayat, privasi, bantuan, aturan, pengajuan akun instansi).
- **Mode petugas**: Menu debug › peran BPBD/Damkar → Detail menampilkan bilah petugas (ubah status, pisahkan laporan, update resmi).

## 5. Preview Compose
Setiap komponen dan helper layar punya `@Preview` terang, gelap, dan skala font 1,3 (anotasi `@SigapPreviews`). Buka file mis. `designsystem/src/main/kotlin/id/sigapri/designsystem/component/incident/IncidentCard.kt` › mode **Split/Design**.

## 6. Menjalankan uji
Di Windows, path proyek berisi spasi (mis. `C:\Users\Nama Kamu\…`) membuat Robolectric gagal menemukan jar bila dijalankan apa adanya. Pakai skrip yang sudah menangani itu, dari **Terminal** Android Studio (PowerShell) di folder `SIGAPRI_FE`:
```
.\scripts\gw.ps1 check
.\scripts\gw.ps1 :app:assembleMockDebug :app:assembleProdDebug
.\scripts\gw.ps1 :app:verifyRoborazziMockDebug :designsystem:verifyRoborazziDebug
```
- `check` = lint + semua unit test (domain, outbox offline, klien REST prod dengan HTTP tiruan, screenshot + audit aksesibilitas) + `checkDesignRules` (kata terlarang, warna/ukuran literal).
- Merekam ulang screenshot setelah perubahan tampilan yang disengaja: `.\scripts\gw.ps1 :app:recordRoborazziMockDebug :designsystem:recordRoborazziDebug` (PNG di `android/*/src/test/screenshots`).

## 7. Masalah yang sering muncul
| Gejala | Penyebab / solusi |
|---|---|
| Sync gagal "incompatible version of the Android Gradle plugin" | Android Studio terlalu lama untuk AGP 9.2.1 → perbarui Android Studio. |
| Sync gagal soal JDK | Set Gradle JDK = jbr-21 (lihat §1). |
| Peta kosong/abu-abu polos | Tidak ada internet saat pertama membuka area itu (tile belum ter-cache). |
| Uji Robolectric gagal "Unable to resolve artifact android-all" | Jalankan lewat `scripts\gw.ps1`, bukan tombol ▶ di samping kelas uji. |
| `adb` menampilkan perangkat "unauthorized" | Jalankan `adb kill-server` lalu `adb start-server`, terima dialog di emulator. |
