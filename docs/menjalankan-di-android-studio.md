# Menjalankan SIGAP RI di Android Studio

Panduan untuk tim frontend. Diuji di: Windows 11, Android Studio **2026.1.1**, emulator **Pixel_9** (Android 15, API 35, penyimpanan internal 16 GB).
UI Android memakai **layout XML / View system** (Keputusan #31, `docs/rencana-xml.md`); backend prod lewat **Retrofit + Gson**.

## 1. Prasyarat
| Kebutuhan | Versi | Catatan |
|---|---|---|
| Android Studio | **2026.1.1 atau lebih baru** | Proyek memakai AGP **9.2.1**; Android Studio 2026.1.1 mendukung AGP s.d. 9.2.1. Kalau sync ditolak dengan pesan "incompatible version of the Android Gradle plugin", perbarui Android Studio (Help › Check for Updates). |
| Gradle JDK | JetBrains Runtime bawaan Android Studio (JBR 21) | Settings › Build, Execution, Deployment › Build Tools › Gradle › **Gradle JDK = jbr-21** (Embedded JDK). |
| Android SDK | Platform **37** (compileSdk/targetSdk 37), **minSdk 29** | Tools › SDK Manager › SDK Platforms › centang "Android 37". Perangkat minimal Android 10. |
| Internet | – | Sync pertama mengunduh dependensi Gradle; peta mengunduh tile OpenFreeMap. |

Gradle (9.6.1) diunduh otomatis oleh wrapper — tidak perlu dipasang sendiri.

## 2. Membuka proyek
1. Android Studio › **File › Open…**
2. Pilih folder **`android`** di dalam repo (folder yang berisi `settings.gradle.kts`) — **bukan** folder repo di atasnya. Folder `design/`, `docs/`, `supabase/`, `admin/` bukan bagian proyek Gradle.
3. Klik **Trust Project**, lalu tunggu **Gradle Sync** selesai (beberapa menit pertama kali).
4. `android/local.properties` dibuat otomatis berisi `sdk.dir=…`. File ini **tidak di-commit** (sudah di `.gitignore`).

## 3. Memilih varian build
Panel **Build Variants** (View › Tool Windows › Build Variants), baris modul `app`:

| Varian | Isi | Kapan dipakai |
|---|---|---|
| **`mockDebug`** (disarankan) | Data contoh dari `android/app/src/mock/assets/fixtures`, lokasi contoh Kampung Melayu, **Menu debug** (simulator jaringan, preset lokasi, skenario) | Mencoba semua layar tanpa server |
| `prodDebug` | Backend **sigap-be** lewat Retrofit (`sigap.api.url` di `local.properties` root repo atau folder `android`), lokasi perangkat asli | Setelah sigap-be jalan (laptop: `http://localhost:3000` + `adb reverse tcp:3000 tcp:3000`) |

Tanpa `sigap.api.url`, `prodDebug` tetap jalan tetapi semua panggilan server gagal secara aman ("Gagal mengirim…" saat masuk, laporan menunggu di outbox, Beranda menampilkan "Kejadian belum bisa dimuat").

## 4. Menjalankan di emulator / HP
1. **Device Manager** (ikon HP di kanan) › pilih/buat perangkat (mis. Pixel 9, API 35). Beri penyimpanan internal **≥ 8 GB** (Edit › Show Advanced Settings › Internal Storage): APK debug ±85 MB dan Android menolak memasang aplikasi bila ruang kosong di bawah ±500 MB. Atau pakai HP asli dengan **Opsi pengembang › USB debugging** aktif.
2. Pilih konfigurasi **app** dan perangkatnya di toolbar, klik **Run ▶** (Shift+F10).
3. Pertama kali dibuka: onboarding → Masuk → izin lokasi & kamera → Beranda. Ikon aplikasi: "SIGAP RI" (varian mock ber-ID `id.sigapri.mock`, prod `id.sigapri` — keduanya bisa terpasang bersamaan).

Tanpa Android Studio, dari terminal di folder `android` (emulator sudah menyala):
```
.\gradlew :app:installMockDebug
```

### Yang bisa dicoba di `mockDebug`
- **Masuk**: nomor HP bebas; kode OTP bebas kecuali `000000` (= kode salah). Isi otomatis OTP bisa dicoba di emulator: `adb emu sms send 6282100000000 "Kode SIGAP RI kamu 123456"` saat layar OTP terbuka. Lalu izin lokasi (langkah 1) dan kamera (langkah 2); pilih "Don't allow" untuk melihat layar izin ditolak.
- **Layar pembuka**: logo sigapRI + tagline di tengah (Android 12+ lewat SplashScreen bawaan).
- **Beranda**: geser/zoom peta, ketuk pin → Detail, ketuk cluster (zoom out) → memisah, tombol "Lokasi saya" dan "Tampilan 3D", tarik sheet (3 tinggi; daftar dikelompokkan Berlangsung / Belum terkonfirmasi / Mereda), pengalih **Peta / Feed**.
- **Feed**: "Saya lihat" (hanya kejadian ≤ 500 m), ikon komentar → Detail langsung di bagian Komentar, urut Terdekat/Terbanyak.
- **Pencarian** (ketuk bilah cari): ketik "Jatinegara"; hasil berkejadian membuka Detail, lainnya memusatkan peta.
- **Detail** (tab Informasi | Komentar; ke-14 kejadian contoh punya data lengkap): Ikuti, Saya melihat ini (snackbar + Batalkan), kirim komentar (coba tautan/nomor HP → ditolak), Membantu, laporkan penyalahgunaan (bendera), "Bukan kejadian yang sama?", "Kategori ini keliru", riwayat perubahan, foto → penampil foto, Bagikan.
- **Lapor** (tombol Lapor): pilih kategori, geser pin (≤ 150 m), tulis cerita, Tambah foto (kamera, maks 3), Kirim → "Laporan tersimpan" → **Laporan Saya** (status teks & foto terpisah).
- **Area Pantau** (maks 5, radius 500 m–3 km), **Notifikasi** (ikon lonceng) + Pengaturan notifikasi (kartu, jam senyap dengan pemilih jam), **Profil** (riwayat, privasi, tampilan, bantuan, aturan, kebijakan privasi, pengajuan akun instansi).
- **Menu debug** (alat pengembang, hanya mock): tab **Profil** › gulir ke bawah › **"Menu debug (mock)"**.
  Isi: Online / Offline / Putus-sambung / Lambat / Server tidak merespons · lokasi Kampung Melayu / Kemanggisan / di luar Jakarta / tidak diketahui · tutup komentar · "Masih terjadi?" · pengingat pelapor (tiap 3 jam) · peran warga / BPBD / Damkar · notifikasi contoh · Laporan Saya (sembunyikan/kosongkan/isi ulang) · tampilkan lagi petunjuk Detail · hapus cache kejadian · ulang onboarding.
- **Offline**: Menu debug › Offline › kembali → peta pudar, banner "Offline · data terakhir HH.MM", daftar cache urut jarak. Kembalikan ke **Online** setelah selesai.
- **Mode petugas**: Menu debug › peran BPBD/Damkar → Detail menampilkan bilah petugas (ubah status, pisahkan laporan, update resmi).
- **Mode gelap**: aktifkan tema gelap di HP/emulator, atau Profil › Tampilan.
- **Teks besar**: Pengaturan HP › Tampilan › Ukuran font (layar diuji sampai skala 1,3).

## 5. Menjalankan uji
Di Windows, path proyek berisi spasi (mis. `C:\Users\Nama Kamu\…`) membuat Robolectric gagal menemukan jar bila dijalankan apa adanya. Pakai skrip yang sudah menangani itu, dari **Terminal** Android Studio (PowerShell) di **folder repo** (yang berisi `scripts/`):
```
.\scripts\gw.ps1 check
.\scripts\gw.ps1 :app:assembleMockDebug :app:assembleProdDebug
.\scripts\gw.ps1 :app:testMockDebugUnitTest :app:testProdDebugUnitTest
```
- `check` = lint + semua unit test (domain & outbox offline di `:core`, ViewModel/layar mock, backend prod Retrofit terhadap server tiruan **MockWebServer**, cakupan komponen & token XML di `:designsystem`) + `checkDesignRules` (kata terlarang, warna/ukuran literal).
- Uji screenshot View (Roborazzi) belum ada — dijadwalkan di X10 (`docs/rencana-xml.md`).

## 6. Masalah yang sering muncul
| Gejala | Penyebab / solusi |
|---|---|
| Sync gagal "incompatible version of the Android Gradle plugin" | Android Studio terlalu lama untuk AGP 9.2.1 → perbarui Android Studio. |
| Sync gagal soal JDK | Set Gradle JDK = jbr-21 (lihat §1). |
| Pasang gagal `INSTALL_FAILED_INSUFFICIENT_STORAGE` / "not enough space" | Penyimpanan emulator penuh → perbesar Internal Storage lalu **Wipe Data** (lihat §4), atau hapus aplikasi lain di emulator. |
| Emulator `offline` di `adb devices` / tidak merespons | Device Manager › ⋮ › **Cold Boot Now**. |
| Peta kosong/abu-abu polos | Tidak ada internet saat pertama membuka area itu (tile belum ter-cache). |
| Uji Robolectric gagal "Unable to resolve artifact android-all" | Jalankan lewat `scripts\gw.ps1`, bukan tombol ▶ di samping kelas uji. |
| `adb` menampilkan perangkat "unauthorized" | Jalankan `adb kill-server` lalu `adb start-server`, terima dialog di emulator. |
