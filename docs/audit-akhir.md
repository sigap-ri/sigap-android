# Audit akhir SIGAP RI — 2026-10-09

Tahap 8 (`design/prompts/tahap-8-pemeriksaan-akhir.txt`): audit tanpa fitur baru, perbaiki yang gagal. Cakupan: aplikasi
Android (`android/`), panel moderasi web (`admin/`), usulan Supabase (`supabase/`), alat (`tools/`).

## Ringkasan

| # | Poin | Hasil |
|---|---|---|
| 1 | Kata terlarang + CI lint | **LULUS** |
| 2 | Tanpa warna/ukuran hardcode di luar tema | **LULUS** (dengan catatan) |
| 3 | Teks ≥ 12 sp, judul ≤ 22 sp, sentuh ≥ 48 dp + uji semantics | **LULUS** |
| 4 | Skala font 1,3 & 2,0 pada 10 layar terpadat | **LULUS** |
| 5 | Mode gelap: screenshot gelap tiap layar, kontras ≥ 4,5:1 | **LULUS** (panel web: tidak ada varian gelap di design) |
| 6 | Offline: outbox, duplikat, foto gagal | **LULUS** |
| 7 | FLOWS vs navigasi aplikasi | **LULUS** — 66/66, tidak ada layar yang belum ada |
| 8 | `docs/api-gaps.md` & `docs/visual-diff.md` diperbarui | **LULUS** — G1–G28, V1–V67 |

Gerbang akhir (dijalankan ulang penuh, `--rerun-tasks`):
| Bagian | Perintah | Hasil |
|---|---|---|
| Android | `.\scripts\gw.ps1 check :app:assembleMockDebug :app:assembleProdDebug :app:verifyRoborazziMockDebug :designsystem:verifyRoborazziDebug --rerun-tasks` | `BUILD SUCCESSFUL` (236 task dijalankan ulang) |
| ↳ `:app` mock | uji unit + layar (Robolectric/Roborazzi) | **451** uji, 0 gagal |
| ↳ `:app` prod | uji Supabase (Ktor MockEngine) | **19** uji, 0 gagal |
| ↳ `:core` | outbox, sinkronisasi, akun, petugas, gerbang sesi | **42** uji, 0 gagal |
| ↳ `:designsystem` | token, kontras, tipografi, komponen, semantics | **133** uji, 0 gagal |
| ↳ screenshot | `verifyRoborazzi*` | 143 golden aplikasi (65 terang, 65 gelap, 13 skala 1,3) + 60 golden design system — semua cocok |
| ↳ lint | Android Lint + `checkDesignRules` | 0 galat; 3 peringatan + 1 petunjuk (lihat di bawah) |
| Panel web | `cd admin; npm run check` | kata terlarang bersih · ESLint · typecheck · **48** uji Vitest lulus · build OK |
| SQL usulan | parser Postgres (`libpg_query`) | 173 pernyataan + 48 fungsi PL/pgSQL tanpa galat sintaks (belum dieksekusi di Postgres sungguhan — G17) |

Peringatan lint yang tersisa (tidak memblokir, sengaja tidak diubah setelah gerbang akhir):
- `ObsoleteSdkInt` (`:app`, folder `mipmap-anydpi-v26`) — memindahkan isinya ke `mipmap-anydpi` membuat AAPT gagal pada AGP 9.2.1; dikembalikan.
- `UseOfNonLambdaOffsetOverload`, `UseKtx` (peringatan) dan `AutoboxingStateCreation` (petunjuk) di `:designsystem` — optimasi kecil, tidak mengubah tampilan atau perilaku.

---

## 1. Kata terlarang (`verified` / `verify` / `verifies` / `terverifikasi`) — LULUS
- **Bukti grep seluruh repo** (tanpa `node_modules`, `build`): di luar `design/` hanya tersisa
  - identifier pihak ketiga yang dikecualikan persis di `config/banned-words-allow.txt` (Keputusan tambahan #16): fungsi OTP telepon supabase-kt (`android/app/src/prod/.../SupabaseAuth.kt`) dan konfirmasi TOTP supabase-js (`admin/src/api/supabaseApi.ts`);
  - dokumentasi aturan itu sendiri (`CLAUDE.md`, `docs/*`, `config/banned-words*.txt`) dan nama task pihak ketiga Roborazzi / produk "Twilio Verify" di `docs/`;
  - `android/.idea/workspace.xml` (berkas IDE lokal, di-`.gitignore`).
  - `design/` (read-only) masih memuat kata itu di copy/ikon asli; semua penggantian tercatat di `CLAUDE.md` » Penggantian copy dan tidak pernah sampai ke aplikasi (fixture & copy diperiksa saat dihasilkan).
- **Lint mesin aktif:** task Gradle `checkDesignRules` (berjalan sebelum setiap build, memindai `android/*/src`, `supabase/`, `tools/`, `.github/`), `npm run check:words` (seluruh `admin/`, bagian dari `npm run check`), pemeriksaan di `tools/fixtures/normalize.mjs` & `admin.mjs`.
- **CI:** `.github/workflows/ci.yml` (job `admin`: `npm ci && npm run check`; job `android`: `./gradlew check :app:assembleMockDebug :app:assembleProdDebug`) — aktif begitu pemilik proyek mendorong repo ke GitHub.
- **Perbaikan sesi ini:** dua skrip alat (`tools/fixtures/normalize.mjs`, `tools/inventory/inventory.mjs`) memuat kata itu sebagai string pencocok copy design → diganti pola kelas karakter; cakupan `checkDesignRules` diperluas ke `tools/` & `.github/` (langsung menangkap komentar CI yang menyebut nama task Roborazzi → diperbaiki); identifier `challengeAndVerify` ditambahkan ke daftar pengecualian dengan CLAUDE.md #16.

## 2. Tanpa warna atau ukuran hardcode di luar tema — LULUS (catatan)
- **Android:** `checkDesignRules` gagal bila ada literal warna (`Color(0x…)`, `"#RRGGBB"`, `Color.White`…) di luar `designsystem/.../theme/`, atau ukuran literal (`12.dp`, `14.sp`, `TextStyle(`, `fontSize =`) di `:app` — 0 pelanggaran. Ukuran layar memakai `SigapDimens`/`SigapLayout` (setiap konstanta merujuk berkas design sumbernya). Komponen `:designsystem` boleh memakai dp literal karena disalin dari `design/components/**/*.jsx` (Tahap 2).
- **Panel web:** `admin/src/designRules.test.tsx` gagal bila ada warna hex di luar `src/ds/`. Halaman & rangka memakai token CSS `design/styles.css`. Hex yang tersisa di `src/ds/` adalah literal komponen design itu sendiri (glyph kategori Selesai, palet ubin foto sensitif, logo di atas latar gelap) dan dijaga identik oleh `src/ds/parity.test.tsx`. Ukuran px pada halaman disalin dari `design/ui_kits/admin/*.jsx` (aturan "salin nilainya").

## 3. Teks ≥ 12 sp, judul ≤ 22 sp, target sentuh ≥ 48 dp — LULUS
- **Uji semantics Android** (`designsystem/src/testFixtures/.../testing/SemanticsAudit.kt`) memeriksa setiap node: target sentuh ≥ 48 dp, teks ≥ 12 sp, judul ≤ 22 sp, teks terpotong / kata patah / label meluber. Dipakai oleh `FlowScreensTest` (65 layar), katalog komponen (13 seksi × terang/gelap/1,3/2,0), `GuestProfileTest`. Token tipografi diuji 12–22 sp (`ThemeRulesTest`).
- **Panel web:** `designRules.test.tsx` menelusuri semua bagian ketiga peran: teks inline ≥ 12 px (glyph ikon dikecualikan), setiap tombol/radio/sakelar ≥ 48 px.
- **Perbaikan sesi ini:** navigasi sidebar panel 44 → 48 px dan kolom cari log 40 → 48 px (V66); isian nama profil kini minimal 2 karakter (sama dengan server).

## 4. Skala font 1,3 dan 2,0 pada sepuluh layar terpadat — LULUS
- Sepuluh layar `docs/frontend-plan.md` §3.1 (detail-comments, officer-status, form-other, feed, home, reports, privacy-policy, help, agency-3, notif-settings) termasuk `DenseScreens` (13 layar) yang direkam pada skala 1,3 (`layar_*_font13.png`) dan diaudit. Skala 2,0 diaudit untuk **semua** 65 layar (`FlowScreensTest.aturanAksesibilitasSkala2`).
- **Perbaikan sesi ini (temuan audit 2,0):** ilustrasi onboarding (teks terpotong) → diperlakukan sebagai gambar (V46); kartu kontribusi Profil (kata patah) → `StatRow`; catatan + tombol di Pengaturan notifikasi → `AdaptiveRow`; badge + keterangan di pengajuan instansi (lebar 0) → `FlowRow` (V56).

## 5. Mode gelap — LULUS
- Setiap layar aplikasi punya screenshot gelap: 65/65 `android/app/src/test/screenshots/layar_*_gelap.png`, ditambah katalog token & komponen gelap (16 berkas). Skema gelap disusun dari blok `[data-theme="dark"]` `design/tokens/colors.css` (bukan dihitung otomatis), diuji paritas 72 token gelap.
- Kontras: `ThemeRulesTest` memeriksa pasangan token teks ≥ 4,5:1 dan non-teks ≥ 3:1 pada **kedua** tema.
- Panel web tidak punya varian gelap karena kit admin design tidak mendefinisikannya (Q-T7-5).

## 6. Offline — LULUS
`core/src/test/.../OutboxTest.kt` dijalankan ulang di gerbang akhir (11 uji), antara lain: offline → tersimpan `queued` → terkirim saat online tanpa duplikat walau worker diulang; putus setelah server menyimpan → kirim ulang tanpa duplikat dan `received_at` asli dipertahankan; foto gagal tidak membatalkan teks; foto ditolak tetap dicoba ulang (tanpa status gagal permanen); foto menunggu teks diterima. Ditambah `ReportFormViewModelTest` (outbox ditulis sebelum layar apa pun, proses mati setelah tersimpan, tiga kondisi jaringan) dan smoke test emulator (Tahap 4 offline, Tahap 5–6 kirim online).

## 7. FLOWS (`prototype.jsx`) vs navigasi aplikasi — LULUS
`FlowCoverageTest` memastikan ke-66 id punya kasus layar yang direkam & diaudit (atau uji non-layar untuk `push`), dan tidak ada kasus layar tanpa id. Rute setiap id (`android/app/src/main/kotlin/id/sigapri/navigation/Routes.kt`) — dijelajahi di emulator pada smoke test Tahap 4 dan Tahap 5–6:

| Alur | Id FLOWS | Rute / keadaan di aplikasi | Uji |
|---|---|---|---|
| Onboarding & masuk | `onboard-1` | `OnboardingRoute(0)` — layar awal pertama kali | `FlowScreensTest` |
| Onboarding & masuk | `onboard-2` | `OnboardingRoute(1)` | `FlowScreensTest` |
| Onboarding & masuk | `onboard-3` | `OnboardingRoute(2)` | `FlowScreensTest` |
| Onboarding & masuk | `login` | `LoginRoute` — onboarding, Lapor/konfirmasi/komentar saat belum masuk, Profil tamu | `FlowScreensTest` |
| Onboarding & masuk | `otp` | `OtpRoute` | `FlowScreensTest` |
| Onboarding & masuk | `perm-location` | `PermissionRoute(Location, 1)` | `FlowScreensTest` |
| Onboarding & masuk | `perm-camera` | `PermissionRoute(Camera, 2)` | `FlowScreensTest` |
| Onboarding & masuk | `denied-location` | `PermissionDeniedRoute(Location)` | `FlowScreensTest` |
| Onboarding & masuk | `denied-camera` | `PermissionDeniedRoute(Camera)` | `FlowScreensTest` |
| Beranda, peta & feed | `home` | `HomeRoute` (tab Beranda, mode Peta) | `FlowScreensTest` |
| Beranda, peta & feed | `feed` | `HomeRoute` mode Feed (pengalih) | `FlowScreensTest` |
| Beranda, peta & feed | `home-offline` | `HomeRoute` tanpa jaringan (data) | `FlowScreensTest` |
| Beranda, peta & feed | `home-dense` | `HomeRoute` zoom keluar (cluster) | `FlowScreensTest` |
| Beranda, peta & feed | `home-full` | `HomeRoute` sheet penuh | `FlowScreensTest` |
| Beranda, peta & feed | `search` | `SearchRoute` | `FlowScreensTest` |
| Beranda, peta & feed | `search-results` | `SearchRoute` + kueri | `FlowScreensTest` |
| Beranda, peta & feed | `search-empty` | `SearchRoute` tanpa hasil | `FlowScreensTest` |
| Beranda, peta & feed | `home-loading` | `HomeRoute` memuat (data) | `FlowScreensTest` |
| Beranda, peta & feed | `home-empty` | `HomeRoute` tanpa kejadian ≤ 2 km (data) | `FlowScreensTest` |
| Beranda, peta & feed | `home-error` | `HomeRoute` server gagal (data) | `FlowScreensTest` |
| Membuat laporan | `form` | `ReportFormRoute` (FAB Lapor) | `FlowScreensTest` |
| Membuat laporan | `form-similar` | Dihapus 2026-10-11 (CLAUDE.md #22, penggabungan otomatis) | `ReportFormViewModelTest` |
| Membuat laporan | `form-offline` | `ReportFormRoute` tanpa jaringan | `FlowScreensTest` |
| Membuat laporan | `form-other` | `ReportFormRoute` kategori Lainnya | `FlowScreensTest` |
| Membuat laporan | `camera` | `CameraRoute` | `FlowScreensTest` |
| Membuat laporan | `saved` | `SavedRoute` | `FlowScreensTest` |
| Membuat laporan | `reports` | `ReportsRoute` (tab Laporan Saya) | `FlowScreensTest` |
| Membuat laporan | `reports-empty` | `ReportsRoute` tanpa laporan | `FlowScreensTest` |
| Detail kejadian | `detail` | `DetailRoute` | `FlowScreensTest` |
| Detail kejadian | `detail-tip` | `DetailRoute` kunjungan pertama (petunjuk) | `FlowScreensTest` |
| Detail kejadian | `detail-outside` | `DetailRoute` > 500 m (data lokasi) | `FlowScreensTest` |
| Detail kejadian | `detail-merged` | `DetailRoute` kejadian tujuan gabungan | `FlowScreensTest` |
| Detail kejadian | `detail-merge-sheet` | `DetailRoute` → sheet "Bukan kejadian yang sama?" | `FlowScreensTest` |
| Detail kejadian | `detail-abuse` | `DetailRoute` → sheet laporkan penyalahgunaan | `FlowScreensTest` |
| Detail kejadian | `detail-comments` | `DetailRoute(focusComments)` | `FlowScreensTest` |
| Detail kejadian | `detail-comments-closed` | `DetailRoute` komentar ditutup (data) | `FlowScreensTest` |
| Detail kejadian | `detail-inconsistent` | `DetailRoute` penanda belum sejalan (data) | `FlowScreensTest` |
| Detail kejadian | `detail-adjusted` | `DetailRoute` kategori disesuaikan (Laporan Saya → kartu) | `FlowScreensTest` |
| Detail kejadian | `viewer` | `ViewerRoute` | `FlowScreensTest` |
| Detail kejadian | `still-happening` | `HomeRoute(stillHappening)` — notifikasi "Masih terjadi?" | `FlowScreensTest` |
| Detail kejadian | `safety` | `HomeRoute(safety)` — "Kabari keluarga" | `FlowScreensTest` |
| Detail kejadian | `detail-loading` | `DetailRoute` memuat | `FlowScreensTest` |
| Detail kejadian | `detail-sparse` | `DetailRoute` data minim | `FlowScreensTest` |
| Detail kejadian | `detail-error` | `DetailRoute` gagal + ringkasan tersimpan | `FlowScreensTest` |
| Area Pantau & notifikasi | `areas` | `WatchAreasRoute` (tab Area Pantau) | `FlowScreensTest` |
| Area Pantau & notifikasi | `areas-edit` | `WatchAreaEditRoute(id)` | `FlowScreensTest` |
| Area Pantau & notifikasi | `areas-empty` | `WatchAreasRoute` tanpa area / tamu | `FlowScreensTest` |
| Area Pantau & notifikasi | `push` | Notifikasi sistem (`PushNotifier`) → deep link `sigapri://incident/{id}` / `areas` / `notifications` | `PushNotifierTest` |
| Area Pantau & notifikasi | `notifs` | `NotificationsRoute` (lonceng) | `FlowScreensTest` |
| Area Pantau & notifikasi | `notifs-empty` | `NotificationsRoute` kosong | `FlowScreensTest` |
| Area Pantau & notifikasi | `notif-settings` | `NotifSettingsRoute` | `FlowScreensTest` |
| Mode petugas resmi | `officer` | `DetailRoute` dengan peran instansi | `FlowScreensTest` |
| Mode petugas resmi | `officer-form` | `OfficialUpdateRoute` | `FlowScreensTest` |
| Mode petugas resmi | `officer-status` | `DetailRoute` → sheet Ubah status | `FlowScreensTest` |
| Mode petugas resmi | `officer-split` | `DetailRoute` → sheet Pisahkan laporan | `FlowScreensTest` |
| Mode petugas resmi | `officer-scope` | `DetailRoute` di luar kewenangan | `FlowScreensTest` |
| Profil & dokumen | `profile` | `ProfileRoute` (tab Profil) | `FlowScreensTest` |
| Profil & dokumen | `history` | `HistoryRoute` | `FlowScreensTest` |
| Profil & dokumen | `privacy-settings` | `PrivacySettingsRoute` | `FlowScreensTest` |
| Profil & dokumen | `help` | `HelpRoute` | `FlowScreensTest` |
| Profil & dokumen | `rules` | `RulesRoute` | `FlowScreensTest` |
| Profil & dokumen | `privacy-policy` | `PrivacyPolicyRoute` | `FlowScreensTest` |
| Profil & dokumen | `agency-1` | `AgencyApplyRoute(0)` | `FlowScreensTest` |
| Profil & dokumen | `agency-2` | `AgencyApplyRoute(1)` | `FlowScreensTest` |
| Profil & dokumen | `agency-3` | `AgencyApplyRoute(2)` | `FlowScreensTest` |
| Profil & dokumen | `agency-pending` | `AgencyPendingRoute` | `FlowScreensTest` |

**Layar yang belum ada: tidak ada.** Panel web: tujuh bagian kit admin (masuk + 2FA, antrean konten, banding, kontrol komentar, mungkin terkait, sengketa kategori, akun instansi, log audit) semuanya dibangun.

## 8. Dokumen — LULUS
- `docs/api-gaps.md`: G1–G28 (baru di sesi ini: G22–G28; G4 dikoreksi sesuai implementasi push).
- `docs/visual-diff.md`: V1–V67 (baru di sesi ini: V43–V67).
- `docs/data-contract.md`: RPC akun/Area Pantau/notifikasi/pengajuan/petugas dan RPC panel.
- `docs/progress.md`: log Tahap 5, 6, smoke test emulator, 7, 8 beserta daftar file per tahap.

---

## Perbaikan yang dilakukan di sesi ini (Tahap 5–8)
1. Bentrok deklarasi JVM (`setX` vs setter properti) → `updateX`.
2. Ikon yang belum ada di subset font (flash_on, tune, 6 panah arah) → subset 184 ikon.
3. Enam masalah skala font 2,0 (lihat poin 4).
4. Tombol "Pisahkan laporan" tergambar di atas sheet → di bawah sheet; disembunyikan di luar kewenangan, server menolak (`out_of_scope`).
5. Chip area di luar peta tertutup sheet di "Ubah area" → hanya di daftar (sesuai design).
6. Nomor OTP terbelah setelah "+62" → spasi tak terputus.
7. Default pengaturan & fixture tidak sesuai design (jarak 2 km, konten sensitif disembunyikan, anonim ON) → normalizer, model, SQL.
8. Status kejadian hasil pisah melanggar aturan 3 akun → `STATUS_ACCOUNTS`.
9. SQL usulan: default profil, `agency_name`, update resmi tanpa alasan diizinkan di audit, teks "Riwayat perubahan" (`audit_display`), RPC Tahap 6 & panel, 5 galat sintaks PL/pgSQL (ditemukan parser Postgres) diperbaiki.
10. Lint: `toMinutesPart` (API 31), cast `Activity`, `fullBackupContent`.
11. Smoke test emulator: keluar akun kembali ke Profil akun lama → tumpukan dibuang; data akun hanya saat masuk (`SessionGatedUserBackend`), Profil tamu; angka belum dibaca dimuat ulang; kalimat di luar wilayah hanya nama wilayah; wilayah petugas BPBD contoh disamakan dengan panel.
12. Panel: label isian yang memuat helper & penghitung → `aria-labelledby`/`aria-describedby` (V64); target 48 px.
13. Kata terlarang di skrip alat; cakupan lint diperluas; workflow CI.

## Sisa pekerjaan (di luar jangkauan Claude / menunggu keputusan)
- **Git & GitHub (pemilik proyek):** commit, push; setelah itu workflow CI aktif.
- **Supabase:** buat proyek, jalankan `supabase/migrations/0001_proposal.sql` (baru diperiksa sintaksnya — belum pernah dieksekusi, G17) dan `supabase/seed.sql`, isi `android/local.properties` & `admin/.env.local`, atur penyedia SMS untuk OTP (G13). Rotasi kredensial penyedia SMS yang sempat terlihat di tangkapan layar tetap disarankan. Akun panel: `panel_members` + TOTP (G27).
- **Push dari server:** proyek Firebase + `google-services.json` (G4).
- **Uji perangkat nyata:** keterbacaan pin di bawah matahari, sinyal timbul-tenggelam, skala font 200% di HP sungguhan, kamera fisik.
- **Pertanyaan terbuka:** Q-T4-1…6, Q-T5-1…3, Q-T6-1…7, Q-T7-1…5 (`docs/progress.md`).

## Rekomendasi perbaikan dokumen design (design/ tidak diubah dari repo kode)
1. Copy yang memuat kata terlarang: `OfficerModeBar.jsx`, `profile.jsx`, `data-6.js`, catatan FLOWS `prototype.jsx`.
2. SLA moderasi "1×24 jam" di copy layar vs 2×24 jam kerja di keputusan produk.
3. Copy & komponen video (form, kamera, izin) vs keputusan foto saja di rilis 1.
4. Kewenangan BPBD memuat Jalan tertutup di data admin vs keputusan rilis 1; wilayah petugas di `scopeText` admin belum ada di data Android.
5. Kit admin: jalur "email pribadi" bertentangan dengan email dinas .go.id; "Buka lagi" komentar tanpa alasan; target 44/40 px.
6. Teks < 12 px (badge `IconButton`, tagline `Logo`, inisial onboarding) dan `#FFFFFF` di atas navy (`CategoryChip`).
7. `TextField`/`TextArea`: label membungkus helper & penghitung sehingga nama aksesibel isian ikut membacakan "0/280".
8. `PushShade` menggambar status bar palsu; kartu ilustrasi onboarding berbayangan di atas kertas.
9. Nilai yang hanya ada di layar (jarak notifikasi 2 km, konten sensitif `hide`) sebaiknya juga ada di data contoh.
10. Keadaan yang belum didefinisikan: Profil/Area Pantau untuk tamu, form tanpa izin lokasi, kalimat di luar wilayah kewenangan, layar tersimpan saat sudah terkirim online, mode gelap panel.
