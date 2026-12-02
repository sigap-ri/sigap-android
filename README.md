# SIGAP RI

Aplikasi pelaporan bencana berbasis komunitas di Jakarta. Banyak laporan warga tentang kejadian yang sama digabung menjadi satu kejadian, jadi peta menampilkan satu pin per kejadian.

Proyek ini terdiri dari **dua repo** yang di-clone berdampingan:
- **Repo ini (`SIGAPRI_FE`)** — aplikasi Android untuk warga dan petugas instansi (`android/`), panel moderasi web untuk moderator, petugas, dan admin (`admin/`), design system (`design/`), dan keputusan produk (`CLAUDE.md`).
- **Repo backend (`SIGAPRI_BE`)** — REST API NestJS 67 endpoint untuk keduanya, pemilik kontrak API (`openapi.yaml` + `docs/api.md`).

Pembagian kerja dan alur perubahan kontrak antar tim: [`docs/koordinasi-fe-be.md`](docs/koordinasi-fe-be.md). Branch kerja frontend: **`fe-dev`**. Operasi git dilakukan pemilik proyek / tim.

---

## 1. Setup pertama kali (dari GitHub)

### Yang perlu dipasang
| Alat | Versi | Untuk |
|---|---|---|
| [Git](https://git-scm.com/downloads) | terbaru | Mengambil kode |
| [Android Studio](https://developer.android.com/studio) | **2026.1.1 atau lebih baru** | Aplikasi Android (sudah termasuk JDK, SDK, emulator) |
| [Node.js](https://nodejs.org) | **24** | Backend, panel web, dan skrip `tools/` |

### Ambil kode
```bash
git clone -b fe-dev https://github.com/MikailMuh/SigapRI.git
```
Atau di Android Studio: **File › New › Project from Version Control**, tempel URL di atas, lalu pindah ke branch `fe-dev` (klik nama branch di kiri atas).

### Jalankan aplikasi Android
1. Android Studio › **File › Open…** › pilih folder **`SigapRI/android`** (bukan folder di atasnya).
2. Klik **Trust Project**, tunggu **Gradle Sync** selesai (pertama kali beberapa menit, butuh internet).
   - Kalau sync gagal soal JDK: **Settings › Build Tools › Gradle › Gradle JDK = jbr-21**.
   - Kalau diminta SDK: **Tools › SDK Manager**, pasang **Android 37**.
3. Panel **Build Variants** › modul `app` › pilih **`mockDebug`**.
4. Pilih emulator di **Device Manager** (atau HP dengan USB debugging), lalu klik **Run ▶**.

Varian `mockDebug` memakai data tiruan, jadi **tidak butuh backend atau kredensial apa pun**.
- Masuk: nomor HP bebas, kode OTP apa saja kecuali `000000` (`000000` = contoh kode salah).
- **Menu debug** ada di tab **Profil › Menu debug (mock)**: ganti jaringan (offline/lambat/putus-putus), peran (warga/BPBD/Damkar), lokasi, kirim notifikasi contoh, tampilkan "Masih terjadi?" dan pengingat pelapor.

Panduan lengkap dan masalah umum: [`docs/menjalankan-di-android-studio.md`](docs/menjalankan-di-android-studio.md).

### Jalankan panel web
```bash
cd admin
npm ci
npm run dev
```
Buka alamat yang tampil (biasanya http://localhost:5173). Tanpa file `admin/.env.local`, panel memakai data tiruan. Akun uji tiap peran ada di [`admin/README.md`](admin/README.md).

### Jalankan backend (lokal, tanpa konfigurasi)
Clone repo backend sebagai folder saudara (`../SIGAPRI_BE`), lalu di sana:
```bash
npm ci
npm run dev
```
Postgres tertanam, migrasi, dan data contoh dibuat otomatis di http://localhost:3000. Kode OTP dan akun panel contoh muncul di log (tanpa SMS). Lalu:
- Android: varian **`prodDebug`** di emulator otomatis tersambung ke backend lokal (`http://10.0.2.2:3000`).
- Panel: `npm run dev:backend` di `admin/`.

HP fisik dan konfigurasi produksi sisi frontend: [`docs/setup-backend.md`](docs/setup-backend.md); produksi backend (Supabase, Twilio, Firebase): `docs/setup.md` di repo backend. Kredensial hanya di `android/local.properties`, `admin/.env.local`, dan `.env` repo backend, yang **tidak pernah di-commit**.

---

## 2. Alur kerja harian

1. Ambil perubahan terbaru dari `fe-dev`. Di Android Studio: **Git › Pull** (atau `git pull`).
2. Buat branch dari `fe-dev` untuk pekerjaanmu, misalnya `fe/form-lapor`: klik nama branch › **New Branch**.
3. Kerjakan, lalu **cek sebelum commit** dari folder repo (Terminal Android Studio, PowerShell):
   ```powershell
   .\scripts\gw.ps1 check
   ```
   ```bash
   npm --prefix admin run check
   ```
   Di macOS/Linux, ganti perintah pertama dengan `cd android && ./gradlew check`.
4. Commit (**Ctrl+K**), push (**Ctrl+Shift+K**), lalu buat **Pull Request ke `fe-dev`** di GitHub.
5. CI GitHub (tab **Actions**) menjalankan cek yang sama untuk setiap push dan PR. Merge hanya kalau hijau.

Mengubah tampilan dengan sengaja? Rekam ulang screenshot uji: `.\scripts\gw.ps1 :app:recordRoborazziMockDebug :designsystem:recordRoborazziDebug`, lalu ikut commit PNG yang berubah.

Kalau `design/` berubah (token, data contoh, daftar layar): jalankan `node tools/generate.mjs`, lalu cek seperti di atas.

---

## 3. Progres

| Bagian | Status |
|---|---|
| Design system: tema + 46 komponen | Selesai |
| Data, offline (outbox), mock | Selesai |
| 66 layar aplikasi | Selesai, diuji di emulator |
| Panel moderasi web (7 bagian, 3 peran) | Selesai |
| Audit akhir | Lulus, lihat [`docs/audit-akhir.md`](docs/audit-akhir.md) |
| **Backend NestJS** (repo `SIGAPRI_BE`; 67 endpoint, 9 pekerjaan terjadwal, push FCM, Ringkasan SIGAP AI) | Selesai: 293 uji, cakupan baris ±96%. Android `prod` dan panel sudah memakainya |
| Notifikasi push dari server | Kode siap; aktif setelah proyek Firebase dibuat (`docs/setup-backend.md` §5) |
| Produksi (hosting, Supabase, Twilio) | Belum, menunggu pemilik proyek |
| Uji di HP sungguhan | Belum (klien prod sudah diuji terhadap backend lokal lewat `LiveBackendSmokeTest`) |
| AI | Rilis 1 tanpa model sendiri: Ringkasan SIGAP AI lewat Claude API, sisanya aturan. Lihat [`SIGAPRI_BE/docs/ai.md`](../SIGAPRI_BE/docs/ai.md) |
| Fitur "Saya aman" | Dibekukan (saklar `safetyCheck` di `core/.../settings/Settings.kt`) |

Riwayat kerja dan keputusan: [`docs/progress.md`](docs/progress.md) dan bagian "Keputusan tambahan" di [`CLAUDE.md`](CLAUDE.md).

---

## 4. Isi folder

```
android/      Aplikasi Android (Kotlin + Jetpack Compose)
admin/        Panel moderasi web (React + TypeScript + Vite)
design/       Design system & prototipe dari tim desain: sumber kebenaran, JANGAN diubah
docs/         Dokumentasi (tabel di bawah)
tools/        Generator: token, data contoh, font, gaya peta (node tools/generate.mjs)
config/       Daftar kata terlarang (dicek otomatis)
scripts/      gw.ps1: menjalankan Gradle dengan JDK bawaan Android Studio (Windows)
.github/      CI GitHub Actions
CLAUDE.md     Aturan proyek: visual, produk, bahasa, keputusan
```

## 5. Memahami kode Android

Tiga modul, ketergantungan satu arah `app → core → designsystem`:

| Modul | Isi |
|---|---|
| `designsystem` | Tema (warna, huruf, ukuran dari `design/tokens`), ikon, 46 komponen (`component/<grup>/`) dengan nama yang sama seperti di design (`MapPin`, `IncidentCard`, …). Tidak tahu apa-apa soal domain |
| `core` | Model data (`model/`), database HP Room (`data/local/`), akses server (`data/remote/`), backend tiruan (`data/fake/`), sinkronisasi latar WorkManager (`work/`), penghapus EXIF foto (`media/`) |
| `app` | Navigasi (`navigation/`), layar per fitur (`feature/`), peta MapLibre (`map/`). Flavor `mock` = data tiruan, `prod` = backend NestJS |

Flavor `prod` (`app/src/prod/kotlin/id/sigapri/prod/`) tersusun berlapis:
- `net/` — `HttpTransport` (Ktor + OkHttp), `HttpFailures` (satu-satunya tempat aturan status HTTP → coba ulang/permanen), `ApiClient` (token + perpanjangan sesi satu-jalur).
- `auth/` — `SessionManager` (token tersimpan terenkripsi Android Keystore), `RestAuth` (OTP, keluar, hapus akun).
- `api/` — satu kelas per domain: `IncidentApi`, `ReportApi` + `TusUploader` (foto bisa dilanjutkan), `UserApi`, `OfficerApi`.
- `push/` — Firebase (inisialisasi manual dari `local.properties`), `SigapMessagingService`, `PushTokenSync`.
- `ProdModule.kt` — merangkai semuanya untuk Hilt.

Tiap fitur di `app/.../feature/<fitur>/`:
- `XxxScreen` — tampilan saja, tanpa logika (bisa di-preview). Layar besar dipecah ke `XxxSections` / `XxxSheets`.
- `XxxRoute` — menyambungkan tampilan ke ViewModel.
- `XxxViewModel` — logika dan pengambilan data. **Satu ViewModel per file bernama sama** (build gagal kalau dilanggar).

Ke mana data mengalir:
- Data yang disimpan di HP (kejadian, laporan/outbox): ViewModel → `*Repository` di `core`.
- Data online-saja (profil, Area Pantau, notifikasi): ViewModel → antarmuka `*Backend`.
- Antarmuka `*Backend` dipenuhi `FakeBackend` (mock) atau `prod/api/*` (prod).

Kode yang dipakai lebih dari satu fitur tidak dipinjam dari fitur lain. Tempatnya:
- `app/.../ui/` — `UiMessage`, pemetaan model → komponen;
- `app/.../platform/` — intent, notifikasi;
- `core` — `SigapFormat` untuk format jarak/waktu/koordinat, `LocationProvider`.

Fitur: `home` (peta + feed), `search`, `detail`, `viewer` (foto), `report` (form, kamera), `reports` (Laporan Saya), `watch` (Area Pantau), `notifications`, `onboarding` (masuk + izin), `profile` (dokumen, pengajuan instansi), `officer` (mode petugas).

**Inti arsitektur: offline-first.** Tombol "Kirim Laporan" tidak pernah gagal karena jaringan:
1. Laporan disimpan dulu ke database HP (outbox) dengan ID buatan HP.
2. WorkManager mengirimnya saat ada sinyal, dengan percobaan ulang otomatis.
3. ID yang sama dipakai di setiap percobaan, jadi server tidak menerima laporan ganda.
4. Teks dan foto dikirim terpisah; teks tidak menunggu foto.
5. Server menggabungkan laporan ke kejadian yang sama secara otomatis.

Kodenya di `core/.../work/` dan `core/.../data/repository/`.

**Uji:** `src/test*` per modul. Uji layar merekam screenshot (`app/src/test/screenshots/`: terang, gelap, huruf besar) dan memeriksa aksesibilitas (teks ≥ 12 sp, sentuh ≥ 48 dp). Helper uji yang dipakai lintas modul ada di `src/testFixtures/` (`core`: lingkungan outbox; `designsystem`: screenshot + audit aksesibilitas) dan dipakai lewat `testFixtures(project(...))`.

**Pengaman kode mati:**
- Peringatan kompilator Kotlin dihitung sebagai error.
- Resource (string, warna, drawable) yang tak terpakai menggagalkan lint.

Keduanya ikut di `.\scripts\gw.ps1 check` dan CI.

**Inspeksi Android Studio:** profil bersama ada di `android/.idea/inspectionProfiles/` (pemeriksa ejaan/tata bahasa Inggris dan peringatan versi baru dimatikan karena tidak relevan). Jalankan **Code › Inspect Code…** sebelum PR besar; hasilnya seharusnya bersih.

## 6. Memahami kode panel web

- `src/pages/` — satu file per bagian (antrean konten, banding, kontrol komentar, mungkin terkait + sengketa kategori, akun instansi, log audit).
- `src/ds/` — komponen design system versi TypeScript; uji paritas memastikan hasilnya sama dengan aslinya.
- `src/api/` — antarmuka `AdminApi` dengan satu klien `httpApi` untuk mode tiruan (dijawab MSW di `src/mocks/`) dan backend NestJS. Sesi lewat cookie httpOnly (tidak terlihat JavaScript) + header anti-CSRF. Aturan bersama di `rules.ts`.
- Peran ditentukan dari sesi login; setiap peran hanya melihat bagiannya.
- `npm --prefix admin run check` juga menjalankan **knip** (`check:unused`), yang menolak file, export, dan dependensi yang tidak dipakai.

## 7. Dokumen

| File | Untuk apa |
|---|---|
| `CLAUDE.md` | Aturan wajib + semua keputusan produk (bertanggal) |
| `docs/menjalankan-di-android-studio.md` | Setup Android lengkap + masalah umum |
| `docs/koordinasi-fe-be.md` | Pembagian kerja FE ↔ BE, titik sambung, alur perubahan kontrak, status & tugas terbuka (salinan identik di repo backend) |
| `docs/setup-backend.md` | Menyambungkan Android & panel ke backend (lokal, HP fisik, produksi sisi frontend) |
| `docs/panduan-uji-manual.md` | Langkah uji manual Android prod + panel + backend lokal, dengan hasil yang diharapkan |
| `docs/api.md` | Penunjuk ke kontrak REST API (67 endpoint) di repo backend |
| `docs/tinjauan-teknis.md` | Temuan kekurangan FE/BE + statusnya; §8 = aturan struktur & pengaman kode mati |
| `SIGAPRI_BE/docs/ai.md` | Fitur AI: mana yang memakai LLM, mana yang aturan, kapan model dilatih |
| `docs/data-contract.md` | Arsip: usulan kontrak Supabase lama (digantikan `docs/api.md`) |
| `docs/api-gaps.md` | Data yang dibutuhkan layar tetapi belum ada di backend |
| `docs/visual-diff.md` | Perbedaan yang disengaja dari design, beserta alasannya |
| `docs/progress.md` | Log kerja per tahap |
| `docs/audit-akhir.md` | Hasil pemeriksaan akhir + daftar layar ke rute |
| `docs/frontend-plan.md` | Rencana awal + inventaris token/komponen/layar |

## 8. Aturan singkat
- Ambil warna, ukuran, dan teks dari `design/`. Jangan mengarang sendiri.
- Navy satu-satunya warna aksi. Amber hanya untuk logo.
- Teks minimal 12 sp, target sentuh minimal 48 dp.
- Kata "verified / verify / terverifikasi" dilarang; build gagal otomatis kalau muncul.
- Kode mati (peringatan Kotlin, resource/export/dependensi tak terpakai) menggagalkan build.
- Kredensial (`android/local.properties`, `admin/.env.local`) tidak pernah di-commit.
