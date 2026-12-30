# SIGAP RI — Frontend

Aplikasi pelaporan bencana berbasis komunitas di Jakarta. Banyak laporan warga tentang kejadian yang sama digabung menjadi satu kejadian, jadi peta menampilkan satu pin per kejadian.

Repo ini berisi dua frontend:
- **Aplikasi Android** untuk warga dan petugas instansi (`android/`).
- **Panel moderasi web** untuk moderator, petugas, dan admin (`admin/`).

Branch kerja frontend: **`frontend_2`**.

---

## 1. Setup pertama kali (dari GitHub)

### Yang perlu dipasang
| Alat | Versi | Untuk |
|---|---|---|
| [Git](https://git-scm.com/downloads) | terbaru | Mengambil kode |
| [Android Studio](https://developer.android.com/studio) | **2026.1.1 atau lebih baru** | Aplikasi Android (sudah termasuk JDK, SDK, emulator) |
| [Node.js](https://nodejs.org) | **24** | Panel web dan skrip `tools/` |

### Ambil kode
```bash
git clone -b frontend_2 https://github.com/MikailMuh/SigapRI.git
```
Atau di Android Studio: **File › New › Project from Version Control**, tempel URL di atas, lalu pindah ke branch `frontend_2` (klik nama branch di kiri atas).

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
- Ke-14 kejadian contoh punya Detail lengkap (imbauan, Informasi Resmi, laporan warga, komentar, riwayat, foto) untuk menguji layar Detail. Data tambahannya ada di `tools/fixtures/extra-details.json`.

Panduan lengkap dan masalah umum: [`docs/menjalankan-di-android-studio.md`](docs/menjalankan-di-android-studio.md).

### Jalankan panel web
```bash
cd admin
npm ci
npm run dev
```
Buka alamat yang tampil (biasanya http://localhost:5173). Tanpa file `admin/.env.local`, panel memakai data tiruan. Akun uji tiap peran ada di [`admin/README.md`](admin/README.md).

### Memakai backend asli (sigap-be) — opsional
- Android: `local.properties` di root repo → `sigap.api.url=https://<alamat sigap-be>` (backend di laptop: `http://localhost:3000` + `adb reverse tcp:3000 tcp:3000`), lalu pilih varian **`prodDebug`**.
- Panel admin masih memakai rancangan Supabase lama di [`docs/setup-supabase.md`](docs/setup-supabase.md).
- Panel: salin `admin/.env.example` menjadi `admin/.env.local`, lalu isi kedua nilainya.

Kedua file itu **tidak pernah di-commit** (sudah di `.gitignore`). Jangan pernah memakai `service_role` / secret key.

---

## 2. Alur kerja harian

1. Ambil perubahan terbaru dari `frontend_2`. Di Android Studio: **Git › Pull** (atau `git pull`).
2. Buat branch dari `frontend_2` untuk pekerjaanmu, misalnya `fe/form-lapor`: klik nama branch › **New Branch**.
3. Kerjakan, lalu **cek sebelum commit** dari folder repo (Terminal Android Studio, PowerShell):
   ```powershell
   .\scripts\gw.ps1 check
   ```
   ```bash
   npm --prefix admin run check
   ```
   Di macOS/Linux, ganti perintah pertama dengan `cd android && ./gradlew check`.
4. Commit (**Ctrl+K**), push (**Ctrl+Shift+K**), lalu buat **Pull Request ke `frontend_2`** di GitHub.
5. CI GitHub (tab **Actions**) menjalankan cek yang sama untuk setiap push dan PR. Merge hanya kalau hijau.

Mengubah tampilan dengan sengaja? Catat perbedaannya dari design di `docs/visual-diff.md` dan keputusannya di `CLAUDE.md`. (Uji screenshot View dengan Roborazzi belum ada, lihat `docs/rencana-xml.md` X10.)

Kalau `design/` berubah (token, data contoh, daftar layar): jalankan `node tools/generate.mjs`, lalu cek seperti di atas.

---

## 3. Progres

Perkiraan progres frontend: **±78%**. Tampilan dan alur di varian mock hampir selesai; sambungan ke backend asli dan uji di HP sungguhan yang paling banyak tersisa.

| Bagian | Status |
|---|---|
| Design system: tema + komponen (XML/View) | Selesai |
| Data, offline (outbox), mock | Selesai |
| 66 layar aplikasi | Selesai, port ke layout XML (Keputusan #31), dicoba di emulator |
| Panel moderasi web (7 bagian, 3 peran) | Selesai dengan data tiruan |
| Audit akhir | Lulus, lihat [`docs/audit-akhir.md`](docs/audit-akhir.md) |
| Perbaikan UI/UX Desember 2026 | Selesai di kode, belum semuanya di-build (lihat di bawah) |
| **Backend** | Varian prod memanggil **sigap-be** (Retrofit + Gson); sigap-ai dipanggil sigap-be. `supabase/` = usulan lama, hanya untuk panel admin |
| Notifikasi push dari server | Belum, butuh proyek Firebase |
| Uji screenshot View (Roborazzi) | Belum |
| Uji di HP sungguhan | Belum |
| Fitur "Saya aman" | Dibekukan (saklar `safetyCheck` di `core/.../settings/Settings.kt`) |

Perubahan UI terbaru (rincian di `CLAUDE.md` Keputusan #32–#41 dan `docs/visual-diff.md` V93–V115):
- **Detail** dipisah Informasi | Komentar dan dipangkas; komentar dengan penanda "Di sekitar lokasi", snackbar "Saya lihat" + Batalkan.
- **Garis kartu lebih tegas** (`line-strong`), metadata 14 sp lebih gelap, foto bukti lebar penuh di Feed.
- **OTP terisi otomatis** (SMS User Consent API) dan getar halus saat Kirim Laporan / "Saya lihat".
- **Pengaturan notifikasi & Privasi** bergaya kartu SIGAP (tetap Preference library).
- **Beranda**: daftar "Kejadian di sekitarmu" dikelompokkan per status dalam kartu padat; jarak dan waktu di kanan.
- **Tag status** gaya "rona lembut": Berlangsung tidak lagi mirip tombol aksi, teks 13 sp.
- **Layar pembuka**: logo sigapRI + tagline "Banyak laporan, satu gambaran." di tengah layar.
- **Profil**: tanpa logo dan nomor versi di bagian bawah.
- Dead code, resource, dan dependency yang tidak dipakai sudah dibersihkan.

Riwayat kerja dan keputusan: [`docs/progress.md`](docs/progress.md) dan bagian "Keputusan tambahan" di [`CLAUDE.md`](CLAUDE.md).

---

## 4. Isi folder

```
android/      Aplikasi Android (Kotlin + layout XML / View system)
admin/        Panel moderasi web (React + TypeScript + Vite)
design/       Design system & prototipe dari tim desain: sumber kebenaran, JANGAN diubah
supabase/     Usulan skema database + data contoh
docs/         Dokumentasi (tabel di bawah)
tools/        Generator: token, data contoh, font, gaya peta (node tools/generate.mjs)
config/       Daftar kata terlarang (dicek otomatis)
scripts/      gw.ps1: menjalankan Gradle dengan JDK bawaan Android Studio (Windows)
.github/      CI GitHub Actions
CLAUDE.md     Aturan proyek: visual, produk, bahasa, keputusan
MATERI_MTS.md Materi mata kuliah MTS yang wajib dipakai di kode Android (Activity, XML, RecyclerView, Fragment, Preference, Retrofit)
```

## 5. Memahami kode Android

Tiga modul, ketergantungan satu arah `app → core → designsystem`:

| Modul | Isi |
|---|---|
| `designsystem` | Tema (warna, huruf, ukuran dari `design/tokens` sebagai resource XML), ikon, logo, dan komponen View (`view/`) dengan nama yang sama seperti di design (`StatusChipView`, `CategoryGlyphView`, `FeedCard`, …) beserta layout `sigap_*.xml`. Tidak tahu apa-apa soal domain |
| `core` | Model data (`model/`), database HP Room (`data/local/`), akses server Retrofit + Gson (`data/remote/`), backend tiruan (`data/fake/`), sinkronisasi latar WorkManager (`work/`), penghapus EXIF foto (`media/`) |
| `app` | `MainActivity` + tab Fragment (`ui/main/`), layar per fitur (`feature/`), peta MapLibre (`map/`), helper bersama (`ui/`, mis. `CardGroupDecoration` untuk kartu bergrup). Flavor `mock` = data tiruan, `prod` = sigap-be |

Tiap fitur di `app/.../feature/<fitur>/` (pola MATERI_MTS):
- `XxxActivity` / `XxxFragment` — layar dengan layout XML di `app/src/main/res/layout/`. Pindah layar lewat Intent (`navigation/Navigation.kt`).
- `XxxViewModel` — logika dan pengambilan data (Hilt).
- Adapter RecyclerView (`ListAdapter` + `DiffUtil`) untuk daftar, mis. `HomeAdapters.kt`.

Fitur: `home` (peta + feed), `search`, `detail`, `viewer` (foto), `report` (form, kamera), `reports` (Laporan Saya), `watch` (Area Pantau), `notifications`, `onboarding` (masuk + izin), `profile` (dokumen, pengajuan instansi), `officer` (mode petugas).

**Inti arsitektur: offline-first.** Tombol "Kirim Laporan" tidak pernah gagal karena jaringan:
1. Laporan disimpan dulu ke database HP (outbox) dengan ID buatan HP.
2. WorkManager mengirimnya saat ada sinyal, dengan percobaan ulang otomatis.
3. ID yang sama dipakai di setiap percobaan, jadi server tidak menerima laporan ganda.
4. Teks dan foto dikirim terpisah; teks tidak menunggu foto.
5. Server menggabungkan laporan ke kejadian yang sama secara otomatis.

Kodenya di `core/.../work/` dan `core/.../data/repository/`.

**Uji:** `src/test*` per modul: domain & outbox offline (`core`), ViewModel dan alur layar mock (`app/src/testMock`, termasuk `FlowCoverageTest`), backend prod Retrofit terhadap MockWebServer (`app/src/testProd`), cakupan komponen & kesetaraan token XML (`designsystem`). Uji screenshot View belum ada. Helper uji lintas modul ada di `src/testFixtures/` dan dipakai lewat `testFixtures(project(...))`.

**Inspeksi Android Studio:** profil bersama ada di `android/.idea/inspectionProfiles/` (pemeriksa ejaan/tata bahasa Inggris dan peringatan versi baru dimatikan karena tidak relevan). Jalankan **Code › Inspect Code…** sebelum PR besar; hasilnya seharusnya bersih.

## 6. Memahami kode panel web

- `src/pages/` — satu file per bagian (antrean konten, banding, kontrol komentar, mungkin terkait + sengketa kategori, akun instansi, log audit).
- `src/ds/` — komponen design system versi TypeScript; uji paritas memastikan hasilnya sama dengan aslinya.
- `src/api/` — antarmuka `AdminApi`: `httpApi` (mode tiruan, dijawab MSW di `src/mocks/`) dan `supabaseApi` (prod). Aturan bersama di `rules.ts`.
- Peran ditentukan dari sesi login; setiap peran hanya melihat bagiannya.

## 7. Dokumen

| File | Untuk apa |
|---|---|
| `CLAUDE.md` | Aturan wajib + semua keputusan produk (bertanggal) |
| `docs/menjalankan-di-android-studio.md` | Setup Android lengkap + masalah umum |
| `docs/setup-supabase.md` | Menyiapkan backend Supabase |
| `docs/data-contract.md` | Usulan bentuk data/API untuk tim backend |
| `docs/api-gaps.md` | Data yang dibutuhkan layar tetapi belum ada di backend |
| `docs/visual-diff.md` | Perbedaan yang disengaja dari design, beserta alasannya |
| `docs/progress.md` | Log kerja per tahap |
| `docs/audit-akhir.md` | Hasil pemeriksaan akhir + daftar layar ke rute |
| `docs/frontend-plan.md` | Rencana awal + inventaris token/komponen/layar |
| `docs/rencana-xml.md` | Rencana pemindahan UI dari Compose ke layout XML |
| `docs/reference-screens/` | Screenshot acuan versi Compose (pembanding tampilan XML) |
| `MATERI_MTS.md` | Materi kuliah yang wajib dipakai di kode Android |

## 8. Aturan singkat
- Ambil warna, ukuran, dan teks dari `design/`. Jangan mengarang sendiri.
- Merah bata logo sigapRI (`--brand-800` #C43C1E) satu-satunya warna aksi; latar krem `--paper` #F8F4E3, kartu gading #FFFCF2 bergaris `line-strong`.
- Teks minimal 12 sp, target sentuh minimal 48 dp.
- Kata "verified / verify / terverifikasi" dilarang; build gagal otomatis kalau muncul.
- Kredensial (`android/local.properties`, `admin/.env.local`) tidak pernah di-commit.
