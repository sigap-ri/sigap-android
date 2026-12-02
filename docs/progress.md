# Progres pembangunan SIGAP RI — repo frontend

**AKSI BERIKUTNYA:** Frontend (Tahap 0–8) dan backend NestJS (B0–B11) selesai; backend kini di **repo terpisah `SIGAPRI_BE`** (2026-10-18, log backend di `docs/progress.md` repo itu). Android `prod` dan panel sudah memakai backend. Menunggu tim: uji manual (`docs/panduan-uji-manual.md`), lalu produksi dan operasi git kedua repo. Pembagian kerja & tugas terbuka: `docs/koordinasi-fe-be.md`. Tinjauan & sisa rekomendasi: `docs/tinjauan-teknis.md`.

Aturan: `CLAUDE.md`. Claude tidak menjalankan git; daftar file per tahap di bawah dipakai pemilik proyek untuk commit.

## Status tahap
| Tahap | Status | Verifikasi terakhir | Hasil |
|---|---|---|---|
| Setup | selesai | prototipe `design/ui_kits/android/index.html` & `design/ui_kits/admin/index.html` dibuka lewat live-server (port 5500) | tampil benar |
| 0 — Audit & rencana | selesai | `node tools/inventory/inventory.mjs` | OK: 152 token (+72 gelap) = 224 entri manifest, 46 komponen, 66 id FLOWS semua punya rute |
| 1 — Fondasi tema | selesai | `.\scripts\gw.ps1 check` + `:designsystem:recordRoborazziDebug` | Hijau: 20 uji designsystem (paritas 152 token terang+gelap, kontras, tipografi 12–22 sp, 48 slot M3, amber, ikon), 2 uji manifest app, lint, `checkDesignRules` (uji negatif: 3 pelanggaran terdeteksi) |
| 2 — Komponen | selesai | `.\scripts\gw.ps1 check :app:assembleMockDebug :app:assembleProdDebug` + `:designsystem:recordRoborazziDebug` | Hijau: 126 uji designsystem — 46/46 komponen (uji cakupan), 13 seksi katalog × 4 varian (terang/gelap/1,3/2,0) screenshot + audit semantics (sentuh ≥ 48 dp, teks ≥ 12 sp, judul ≤ 22 sp, tanpa teks terpotong/kata patah/label meluber); lint; `checkDesignRules` |
| 3 — Data, mock, outbox | selesai | `.\scripts\gw.ps1 check :app:assembleMockDebug :app:assembleProdDebug` | Hijau: core 17 uji (outbox offline→online tanpa duplikat walau worker diulang 3×, putus setelah server menyimpan, foto gagal/ditolak tidak membatalkan teks & tetap dicoba ulang, `reported_at` tetap + `received_at` dari server, EXIF GPS terhapus, penggabungan 300 m/90 mnt, `other` tidak digabung, validasi 3 foto/150 m, constraint WorkManager, reconcile); app prod 6 uji Supabase (HTTP tiruan: RPC snake_case, pemetaan galat, TUS ke `report-photos/{uid}/…`, 409 = selesai, tanpa sesi, tanpa kredensial) + 2 uji manifest; designsystem 126; lint; `checkDesignRules` (kini juga memindai `supabase/*.sql`); APK mock & prod terbangun |
| 4 — Beranda, peta, feed, detail | selesai | `.\scripts\gw.ps1 check :app:assembleMockDebug :app:assembleProdDebug` + `:app:verifyRoborazziMockDebug :designsystem:verifyRoborazziDebug` + emulator `Pixel_9_Pro_XL` (mockDebug) | Hijau: app mock 123 uji — 27/27 id FLOWS alur 2 & 4 direkam terang + gelap (+ skala 1,3 untuk 6 layar terpadat) = 60 screenshot dengan audit semantics lulus, `FlowCoverageTest`; app prod 8; core 31 (format waktu/jarak/arah, aturan komentar, aksi Detail ≤ 500 m); designsystem 133 (proyeksi & cluster < 48 dp); lint; `checkDesignRules`. Emulator: peta MapLibre terang/gelap/offline, Feed, Detail, Pencarian, komentar terkirim, "Masih terjadi?", menu debug, deep link |
| 5 — Membuat laporan, Laporan Saya | selesai | `.\scripts\gw.ps1 check :app:assembleMockDebug :app:assembleProdDebug :app:verifyRoborazziMockDebug :designsystem:verifyRoborazziDebug` | Hijau: 8/8 id FLOWS alur 3 direkam terang + gelap (+ 1,3 untuk form-other & reports) dan diaudit pada skala 1,0/1,3/2,0; `ReportFormViewModelTest` 7 uji (outbox sebelum sheet serupa, sheet tetap setelah proses dibuat ulang tanpa insert ganda, offline tanpa sheet & pin terkunci, clamp 150 m, subtipe Lainnya wajib, maks 3 foto, tiga kondisi jaringan sampai terkirim tanpa duplikat); uji manifest foto saja |
| 6 — Onboarding … petugas | selesai | sama dengan Tahap 5 (satu gerbang) | Hijau: app mock 447 uji — **66/66 id FLOWS** (65 kasus layar terang + gelap, 13 layar terpadat juga 1,3, audit 1,0/1,3/2,0 + `push` lewat `PushNotifierTest`), `FlowCoverageTest`; app prod 19 (Supabase: Area Pantau, pengaturan, nama, pengajuan + unggah `agency-docs/{uid}/…`, aksi petugas, OTP WhatsApp / kode salah); core 40 (OTP 000000, Area Pantau maks 5 & 500 m–3 km, email `.go.id`, kewenangan kategori + wilayah, alasan wajib, Riwayat perubahan di kedua kejadian saat dipisah); designsystem 133; lint (1 peringatan: folder `mipmap-anydpi-v26`); `checkDesignRules`; APK mock & prod |
| 7 — Panel moderasi web | selesai | `cd admin; npm run check` + browser (live-server design vs `npm run dev`, 1440 & 1100 px) | Hijau: kata terlarang, ESLint, typecheck, **48 uji Vitest** (peran 7, aturan 16, paritas port TSX = JSX design 18, aturan visual 4, tata letak 3), build (kode mock dimuat dinamis, tidak ikut bundel prod). Browser: tiga peran masuk dengan akun berbeda & hanya melihat bagiannya; tampilan identik dengan prototipe kecuali V58–V67; menumpuk < 1180 px; konsol tanpa galat. SQL usulan diperiksa parser Postgres (libpg_query): 173 pernyataan + 48 fungsi PL/pgSQL tanpa galat sintaks |
| 8 — Pemeriksaan akhir | selesai | `.\scripts\gw.ps1 check :app:assembleMockDebug :app:assembleProdDebug :app:verifyRoborazziMockDebug :designsystem:verifyRoborazziDebug --rerun-tasks` + `cd admin; npm run check` | Hijau: app mock 451, app prod 19, core 42, designsystem 133 uji (0 gagal); 143 + 60 screenshot cocok; lint 0 galat (3 peringatan + 1 petunjuk, tercatat di audit); panel 48 uji Vitest + build. Delapan poin audit LULUS → `docs/audit-akhir.md` |
| B0 — Kontrak API | selesai | Redocly lint + uji rute = OpenAPI | 67 endpoint (V1–V44, P1–P22, H1) di `backend/openapi.yaml`, penjelasan `docs/api.md` |
| B1–B9 — Backend | selesai | `cd backend; npm run check` | Hijau: kata terlarang, OpenAPI, ESLint strict, typecheck, tipe DB, **289 uji** (unit + e2e di PostgreSQL 17 sungguhan, setiap respons divalidasi terhadap OpenAPI), cakupan baris ±95% |
| B10 — Pindah FE | selesai | `.\scripts\gw.ps1 check :app:assembleMockDebug :app:assembleProdDebug :app:lintProdDebug :app:verifyRoborazziMockDebug` + `cd admin; npm run check` | Hijau: app mock 457 + prod 40 uji (29 di antaranya klien REST prod, termasuk 1 uji asap opsional), core 42, designsystem 133; 143 + 60 screenshot identik (2 baru: hapus akun); lint mock & prod tanpa temuan; panel 48 uji + build |
| B11 — Verifikasi akhir | selesai | `LiveBackendSmokeTest` (`-Psigap.liveApi=http://localhost:3000`) + browser panel | Klien Android prod → backend lokal: 37 permintaan nyata lulus (OTP, lapor idempoten, foto tus, gabung, foto tampil, konfirmasi, komentar, Area Pantau, refresh token, petugas, hapus akun). Panel → backend lokal: masuk + TOTP, semua antrean, keluar; cookie tidak terlihat JS |
| Perapian & pengaman kode mati | selesai | `.\scripts\gw.ps1 check :app:assembleMockDebug :app:assembleProdDebug :app:lintProdDebug :app:verifyRoborazziMockDebug :designsystem:verifyRoborazziDebug` + `npm --prefix admin run check` | Hijau (2026-10-18): app mock 457, prod 41, core 43, designsystem 133 uji; 203 screenshot identik; lint mock & prod tanpa temuan dengan `UnusedResources` = error; Kotlin `allWarningsAsErrors`; `checkDesignRules` #4 (uji negatif: ViewModel salah file terdeteksi); panel 48 uji + knip + build |

## Pertanyaan terbuka untuk pemilik proyek
Dijawab 2026-10-11 (CLAUDE.md » Keputusan tambahan #17–21): semua asumsi disetujui; nama petugas ringkas "Andi P." di elemen sempit; copy di luar design memakai kalimat baku; atribusi peta "© OpenStreetMap"; ikon live tanpa atribusi.

Dijawab juga (CLAUDE.md #22–23): penggabungan otomatis + pengingat pelapor tiap 3 jam; "Saya aman" dibekukan (flag `safetyCheck` OFF).

Backend (CLAUDE.md #25, 2026-10-16): pertanyaan `docs/api.md` §9 tidak dijawab → default dipakai.

Masih terbuka (tugas pemilik proyek, langkah di `docs/setup-backend.md` §2):
- Proyek Supabase (Postgres + bucket privat `report-photos`, `agency-docs`) + `npm run db:migrate`; isi `backend/.env`.
- Twilio berbayar untuk OTP SMS (rotasi token lama), proyek Firebase (service account backend + `sigap.firebase.*` Android), hosting backend.
- Data operasional: tabel `public_holidays` (libur nasional tiap tahun) dan gazetteer `places` (jalan/kelurahan Jakarta).
- Git: branch `be-dev`, commit, push; aktifkan Dependabot & branch protection.

## Log per tahap

### Setup — 2026-10-03
File:
- `design/**` — seluruh isi design system dipindah dari root (tanpa perubahan isi)
- `CLAUDE.md` — dari `design/prompts/CLAUDE.md` + Stack Supabase + Keputusan tambahan
- `.gitignore`, `.editorconfig` (pengaturan lokal `.claude/` tidak di-commit)
- `config/banned-words.txt`, `scripts/gw.ps1`
- `docs/progress.md`

### Tahap 0 — 2026-10-03
File:
- `tools/inventory/inventory.mjs` (keluaran `tools/inventory/out/{inventory.json,flows.json,inventory.md}`)
- `docs/frontend-plan.md` (lampiran A–C dihasilkan skrip), `docs/data-contract.md`, `docs/api-gaps.md`

### Tahap 1 — 2026-10-03
Versi final (berbeda dari rencana awal karena library terbaru butuh Kotlin 2.4): Gradle **9.6.1** (AGP 9.4.1 minta ≥ 9.6.0), AGP **9.4.1** (Kotlin bawaan), Kotlin **2.4.20** (KGP di-classpath), KSP 2.3.12, Hilt 2.60.1, Compose BOM **2026.09.00** (UI 1.12.1, material3 1.4.0), compile/target SDK 37, minSdk 26.

Masalah lingkungan & solusi (di `scripts/gw.ps1`, tanpa mengubah konfigurasi global):
- JDK gagal membuat socket AF_UNIX di `%TEMP%` → `-Djdk.net.unixdomain.tmpdir=~/.gradle/udtmp` (path 8.3) via `JAVA_TOOL_OPTIONS`.
- Robolectric tidak menemukan `android-all-instrumented` karena spasi di path `.m2` menjadi `%20` → `-Dmaven.repo.local` path 8.3.
- Perintah Gradle harus dijalankan di luar sandbox (loopback daemon).

File:
- `android/` — `settings.gradle.kts`, `build.gradle.kts` (task `checkDesignRules`), `gradle.properties`, `gradle/libs.versions.toml`, wrapper; `local.properties` (tidak di-commit)
- `android/designsystem/` — `build.gradle.kts`; `theme/` (`generated/SigapTokenTable.kt`, `SigapColors.kt` [dihasilkan], `SigapTypography.kt`, `SigapDimens.kt`, `SigapShapes.kt`, `SigapElevation.kt`, `SigapMotion.kt`, `SigapIndication.kt`, `SigapColorScheme.kt`, `SigapTheme.kt`); `icon/Icon.kt`, `icon/generated/SigapIconSubset.kt`; `preview/SigapPreviews.kt`; `catalog/TokenCatalog.kt`; `res/font/*` (4 Plus Jakarta Sans + Material Symbols subset 214 KB/176 ikon); `assets/licenses/*`
- `android/designsystem/src/test/` — `CssTokens.kt`, `TokenParityTest.kt`, `ThemeRulesTest.kt`, `testing/Snap.kt`, `catalog/TokenCatalogScreenshotTest.kt`, `screenshots/token_*.png` (8)
- `android/core/` — `build.gradle.kts`, `CoreModule.kt` (penanda); `failOnNoDiscoveredTests=false` sementara sampai Tahap 3
- `android/app/` — `build.gradle.kts` (flavor mock/prod), `AndroidManifest.xml`, `SigapApp.kt`, `MainActivity.kt` (sementara menampilkan katalog token), `res/values/*`, `res/xml/data_extraction_rules.xml`, `src/test/.../ManifestPermissionsTest.kt`
- `tools/tokens/gen-tokens.mjs`, `tools/fonts/build_fonts.py`, `tools/fonts/extra-icons.txt` (font sumber di `tools/fonts/source/` tidak di-commit)
- `scripts/gw.ps1`, `docs/visual-diff.md`

### Tahap 2 — 2026-10-03
Catatan teknis:
- `TextLayoutResult.hasVisualOverflow` di Compose 1.12 bernilai true setiap kali teks lebih sempit dari lebar paragraf — audit memakai pemeriksaan luapan sendiri (lebar baris, `didExceedMaxLines`, tinggi) + deteksi kata patah.
- Jangan pakai `Select-Object -First N` pada output `gw.ps1`: menghentikan pipeline dan mematikan Gradle (exit −1). Pakai `-Last N`.

File:
- `android/designsystem/src/main/kotlin/id/sigapri/designsystem/component/` — `Support.kt` (LabelOverflow, dashedBorder), `core/{Button,IconButton}.kt` (+ `ButtonRow`), `incident/{CategoryGlyph,CategoryChip,StatusChip,OfficialBadge,AILabel,MapPin,ClusterPin,IncidentCard,DetailBlocks,ReportItem,MediaTile,IncidentFeedCard}.kt`, `feedback/{OfflineBanner,Snackbar,SystemNote,EmptyState}.kt` (+ Skeleton), `navigation/{TopAppBar,BottomNav,Fab,BottomSheet,PageDots}.kt`, `forms/{TextFields,Controls,OtpInput}.kt`, `report/{ReportParts,MyReportCard}.kt`, `alerts/Alerts.kt`, `official/Official.kt`, `brand/Logo.kt`
- `.../designsystem/model/Category.kt`, `map/MapOverlay.kt`, `theme/SigapComponentColors.kt`, `theme/SigapMotion.kt` (+ `LocalReduceMotion`), `icon/Icon.kt` (+ `IconGlyph`), `catalog/ComponentCatalog.kt`
- `.../designsystem/src/main/res/` — `values/strings.xml` (copy default komponen), `drawable/ic_live.xml`
- `.../designsystem/src/test/` — `testing/{Snap,SemanticsAudit}.kt`, `catalog/{ComponentCatalogTest,ComponentCoverageTest}.kt`, `screenshots/komponen_*.png` (52)
- `android/designsystem/build.gradle.kts` (activity-compose, lint PluralsCandidate), `android/app/.../MainActivity.kt` (sementara menampilkan katalog komponen)
- `docs/visual-diff.md` (V7–V24)

### Tahap 3 — 2026-10-03
Catatan teknis:
- Fixture dihasilkan `node tools/fixtures/extract.mjs && node tools/fixtures/normalize.mjs` (jangkar waktu 2026-09-26T10:30:00Z; FakeBackend menggeser semua waktu relatif ke "sekarang"). `tools/fixtures/raw/` tidak di-commit.
- Outbox: `ReportRepository.submit()` menulis Room dalam satu transaksi **sebelum** menjadwalkan apa pun; job unik `report-text-{id}` → `report-photo-{pid}` (per foto, Wi-Fi bila dipilih & ≥ 1 MB) → `report-status-{id}`; backoff eksponensial + constraint jaringan; `reconcile()` saat aplikasi mulai. WorkManager diinisialisasi `SigapApp` (`SigapWorkerFactory`), bukan `@HiltWorker`.
- Prod: klien TUS supabase-kt mencoba ulang tanpa batas saat jaringan putus dan melempar `IllegalStateException` (bukan `RestException`) untuk 409/kegagalan unggah — `SupabaseBackend` memetakan ulang dan memasang penjaga "30 detik tanpa kemajuan" agar backoff tetap milik WorkManager.
- `supabase/migrations/0001_proposal.sql` belum pernah dijalankan (tidak ada Postgres di mesin ini) — G17.

File:
- `tools/fixtures/extract.mjs`, `tools/fixtures/normalize.mjs`
- `android/app/src/mock/assets/fixtures/*.json` (11), `android/app/src/main/assets/content/*.json` (5), `android/app/src/test/resources/flows.json`
- `android/core/build.gradle.kts`, `android/core/src/main/kotlin/id/sigapri/core/` — `CoreModule.kt`, `model/{Enums,Models,Serialization}.kt`, `platform/Platform.kt`, `data/local/{Entities,Daos,SigapDatabase}.kt`, `data/remote/Backend.kt`, `data/geo/Geo.kt`, `data/repository/{ReportRepository,IncidentRepository}.kt`, `data/fake/FakeBackend.kt`, `media/PhotoProcessor.kt`, `work/OutboxWork.kt`
- `android/core/src/test/` — `kotlin/id/sigapri/core/{OutboxTest,DataLayerTest}.kt`, `testing/TestEnv.kt`, `resources/robolectric.properties`
- `android/app/build.gradle.kts` (BuildConfig Supabase dari `local.properties`, dependensi prod), `android/app/src/main/AndroidManifest.xml` (INTERNET, ACCESS_NETWORK_STATE, inisialisasi WorkManager manual), `src/main/kotlin/id/sigapri/{SigapApp.kt,platform/Platform.kt}`
- `android/app/src/mock/kotlin/id/sigapri/mock/{MockModule,DebugMenu}.kt`
- `android/app/src/prod/kotlin/id/sigapri/prod/{ProdModule,SupabaseBackend}.kt`, `android/app/src/testProd/kotlin/id/sigapri/prod/SupabaseBackendTest.kt`, `android/app/src/test/resources/robolectric.properties`
- `android/build.gradle.kts` (`checkDesignRules` memindai `supabase/`), `android/gradle/libs.versions.toml` (Room, Work, DataStore, supabase-kt 3.8.0, Ktor 3.6.0, …)
- `supabase/migrations/0001_proposal.sql`
- `docs/data-contract.md` (konvensi RPC, RPC baru), `docs/api-gaps.md` (G5, G15–G17), `docs/visual-diff.md` (V25)

### Tahap 4 — rencana (2026-10-03)
Sumber dibaca: `design/prompts/tahap-4-…txt`, `ui_kits/android/{prototype,home-screen,map-view,feed,search,detail-screen,states,capture,still-happening,safety}.jsx`, `data{,-3,-4,-5,-7}.js`, `readme.md` (format waktu).

Arsitektur:
- **Peta:** MapLibre Android 13.6.1 + OpenFreeMap. Style `positron` diunduh sekali (`tools/map-style/`), warnanya diganti token `map-*` → `app/src/main/assets/map/style-{terang,gelap,offline,offline-gelap}.json`. Rotasi & kemiringan dimatikan sehingga proyeksi Web Mercator milik sendiri (tile 512 dp) sama persis dengan MapLibre → pin (composable DS) ditaruh di overlay Compose; `StaticMapSurface` (ilustrasi `MapCanvas`) dipakai preview & screenshot test. Cluster: fungsi murni, pin berjarak < 48 dp digabung; ketuk cluster → zoom +1,5.
- **Navigasi:** satu `NavHost` (route `@Serializable`), deep link `sigapri://incident/{id}` & `sigapri://debug` (mock). Tab lain, lonceng, dan FAB menuju layar sementara (judul saja) sampai Tahap 5/6.
- **Layar:** Beranda (peta + sheet 3 tinggi, mode Peta/Feed, offline, loading/kosong/error), Pencarian, Detail (lengkap + sheet koreksi/kategori/penyalahgunaan, komentar ber-flag `citizenComments`), Penampil foto, sheet "Masih terjadi?" dan "Kabari orang terdekat" di atas Beranda.
- **Ukuran literal** layar masuk `designsystem/theme/SigapLayout.kt` (dengan rujukan file sumber); helper layar yang dipakai ulang (`SearchBar`, `HomeToggle`, `SheetGrip`, `SectionHead`, `SignalRow`, `InfoNote`, `ReasonSheet`, `OsmAttribution`, `UserDot`) di `designsystem/component/screen/`.
- **Data:** state dari data, bukan route. `IncidentDetail.viewer {following, corroborated}` ditambahkan (G16). Aksi Detail (konfirmasi, ikuti, komentar, laporan penyalahgunaan, koreksi) lewat `IncidentBackend` baru; offline → tombol aksi nonaktif + `OfflineBanner` (tidak ada varian offline di design → visual-diff). Lokasi pengguna lewat `LocationProvider` (mock: lokasi fixture + preset debug; prod: `LocationManager`, izin di Tahap 6).
- **Skenario mock** (menu debug): kondisi jaringan + "server tidak merespons", preset lokasi, komentar ditutup, munculkan "Masih terjadi?", tampilkan lagi petunjuk Detail.
- **Uji:** Roborazzi per layar FLOWS alur 2 & 4 (terang + gelap; 10 layar terpadat juga skala 1,3) + audit semantics; uji unit proyeksi/cluster/format; smoke test emulator `Pixel_9_Pro_XL`.

Pertanyaan terbuka (asumsi bertanda, tidak memblokir): (Q-T4-1) konfirmasi "Saya melihat ini" saat offline — antre seperti laporan atau nonaktif? Asumsi: nonaktif. (Q-T4-2) memilih hasil pencarian — prototipe membuka Detail; asumsi: buka kejadian berlangsung di tempat itu bila ada, selain itu pusatkan peta (butuh `center` di `SearchResult`, G18). (Q-T4-3) isi menu "Lainnya" di Detail tidak ada di design. (Q-T4-4) sumber kontak "Saya aman" di prod (pemilih kontak perangkat).

### Tahap 4 — 2026-10-04
Catatan teknis:
- Peta: MapLibre Android 13.6.1; style dari `node tools/map-style/gen-styles.mjs` (sumber `tools/map-style/source/positron.json`). Kamera tanpa rotasi/kemiringan sehingga `MapProjection` (Web Mercator, tile 512 dp) memproyeksikan pin persis seperti MapLibre; overlay pin = komponen DS. Robolectric memakai `StaticMapRenderer` lewat `LocalMapRenderer`.
- Sheet Beranda: `AnchoredDraggableState` (peek/setengah/penuh); isi selalu setinggi sheet penuh dan dipotong tepi sheet (bukan dipadatkan). Memuat/error tanpa pengalih Peta/Feed (states.jsx).
- Aturan nomor HP komentar diperketat dari pola prototipe (yang juga menandai jam "08.00 - 12.00"): `08…`/`+62 8…` + 8–11 digit setelah pemisah dibuang — klien (`CommentRules`) dan usulan SQL sama.
- Audit semantics: target sentuh memakai ukuran tata letak bila node terpotong viewport/gulir (sebelumnya elemen tergulir terbaca 0×0).
- Emulator: jalankan server ADB di luar sandbox (`adb kill-server; adb start-server`), kalau tidak perangkat berstatus "unauthorized". Screenshot via `adb shell screencap` + `adb pull` (redirect PowerShell merusak PNG).
- Bug yang ditemukan di emulator & diperbaiki: sheet "Masih terjadi?" terbuka lagi setelah activity dibuat ulang (argumen route kini dipakai sekali); tanda kutip di copy "Masih terjadi" hilang (di-escape).

File:
- `tools/map-style/gen-styles.mjs`, `tools/map-style/source/positron.json`, `android/app/src/main/assets/map/style-{terang,gelap,offline,offline-gelap}.json`
- `tools/fixtures/normalize.mjs` (`SEARCH_PLACES`: `center` + `incident_id` hasil pencarian), fixture `search.json`
- `android/designsystem/` — `theme/SigapLayout.kt`, `theme/SigapComponentColors.kt` (palet penampil foto), `map/{MapProjection,Clustering,StaticMapSurface,MapOverlay}.kt`, `component/screen/{ScreenParts,ReasonSheet}.kt`, `component/incident/MediaTile.kt` (`stripes` publik), `res/values/strings.xml`; uji `map/MapMathTest.kt`, `testing/SemanticsAudit.kt`
- `android/core/` — `model/{Enums,Models}.kt` (ContentTarget, AbuseReason, MergeFeedbackReason, StillHappeningAnswer, ViewerState, SearchResult.center/incidentId), `platform/Platform.kt` (SERVER_DOWN), `data/CommentRules.kt`, `data/remote/Backend.kt` (aksi Detail), `data/fake/FakeBackend.kt`, `data/local/Daos.kt`, `data/repository/{IncidentRepository,ReportRepository}.kt`, `format/SigapFormat.kt`, `location/LocationProvider.kt`, `settings/Settings.kt`, `CoreModule.kt`; uji `FormatAndRulesTest.kt`, `EngagementTest.kt`
- `android/app/` — `build.gradle.kts` (MapLibre, lint, srcDir helper uji), `AndroidManifest.xml` (lokasi saat digunakan, deep link `sigapri://`), `MainActivity.kt`, `navigation/{Routes,SigapNavHost,PendingScreen}.kt`, `map/{SigapMap,MapLibreRenderer}.kt`, `ui/Mapping.kt`, `platform/DeviceLocation.kt`, `feature/home/{HomeViewModel,HomeScreen,HomeSheets,HomeRoute}.kt`, `feature/search/SearchScreen.kt`, `feature/detail/{DetailViewModel,DetailScreen,DetailRoute}.kt`, `feature/viewer/PhotoViewerScreen.kt`, `res/values/strings.xml`
- `android/app/src/mock/kotlin/id/sigapri/mock/{MockModule,DebugMenu}.kt` (lokasi preset, skenario, rute debug), `android/app/src/prod/kotlin/id/sigapri/prod/{ProdModule,SupabaseBackend}.kt` (aksi Detail via RPC)
- `android/app/src/testMock/kotlin/id/sigapri/screens/{ScreenFixtures,ScreenCases,Tahap4ScreensTest,FlowCoverageTest}.kt`, `android/app/src/test/screenshots/layar_*.png` (60)
- `supabase/migrations/0001_proposal.sql` (viewer, mark_helpful, dispute_category, flag foto, pola nomor HP)
- `docs/data-contract.md`, `docs/api-gaps.md` (G16, G18–G21), `docs/visual-diff.md` (V26–V39)

### Tahap 5 — rencana (2026-10-04)
Sumber dibaca: `design/prompts/tahap-5-…txt`, `ui_kits/android/{report-form,location-picker,capture,report-saved,my-reports,empty-states,prototype}.jsx`, `data-2.js`, `components/report/*`.

Arsitektur:
- **Form Lapor** (`feature/report/`): state draf di `SavedStateHandle` (bertahan saat proses mati). "Kirim Laporan" → `ReportRepository.submit()` (outbox Room dulu) → id disimpan → baru kandidat serupa diambil (hanya online, ≤ 2 dtk) → sheet serupa; offline/tanpa kandidat → langsung "Laporan tersimpan". Sheet terbuka + proses mati → laporan sudah di outbox & job kirim terjadwal; saat dipulihkan sheet tampil lagi tanpa insert ganda.
- **LocationPicker**: peta (MapLibre, gestur mati) berpusat di lokasi pengguna dengan skala 150 m = 78 dp (location-picker.jsx `R = 78`), lingkaran batas, pin DS bisa digeser dan dibatasi 150 m (`Geo.clamp`), chip "Akurasi ±N m". Offline: pin terkunci ke GPS, peta abu-abu. Tanpa lokasi: peta bisa digeser, pin di tengah (permissions.jsx: "titik kejadian harus kamu pilih sendiri di peta dan indikator akurasi tidak tersedia").
- **Foto**: kamera CameraX (`camera-compose` `CameraXViewfinder`, foto saja) + Photo Picker sistem (tanpa izin penyimpanan). Setiap foto langsung diproses `PhotoStaging` (decode → putar → perkecil → JPEG baru = EXIF terbuang) ke `filesDir/outbox-photos/`; file dihapus setelah terunggah. Maks 3.
- **Alamat**: `PlaceResolver` (mock: tempat terdekat dari fixture; prod: `Geocoder` perangkat). Laporan offline menampilkan koordinat; alamat dilengkapi dari `report_status` (`place_street/place_area`) setelah terkirim (G5).
- **Laporan Saya**: `MyReportCard` dari outbox (status teks, unggah per foto, hasil gabung, penyesuaian kategori → sheet kategori di Detail, disembunyikan sementara, dihapus + banding sekali → RPC `submit_report_appeal`). Kosong → `MyReportsEmpty`.
- **Navigasi**: FAB & keadaan kosong → Form; Form → Kamera → kembali dengan foto; Kirim → Laporan tersimpan → Laporan Saya / peta. Layar sementara untuk FAB dan tab Laporan Saya dihapus.
- **Uji**: urutan outbox → sheet, proses mati saat sheet terbuka, offline (pin terkunci, tanpa sheet), clamp 150 m, subtipe wajib, maks 3 foto, tiga kondisi jaringan (online/offline/putus-sambung) sampai terkirim tanpa duplikat; screenshot + audit 8 id FLOWS.

Pertanyaan terbuka (asumsi bertanda): **Q-T5-1** menghapus foto yang sudah ditambahkan di form tidak ada di design — asumsi: belum bisa dihapus (tutup form untuk mengulang). **Q-T5-2** kategori awal form: design memilih Banjir lebih dulu (`startCategory = 'flood'`) — diikuti.

### Tahap 5 — 2026-10-04/05
Catatan teknis:
- `ReportFormViewModel` dibuat lewat `ViewModelStore` di uji (bukan Hilt) dengan `Dispatchers.setMain(Unconfined)`; draf di `SavedStateHandle`.
- Audit semantics: lebar baris memakai kanan − kiri bila lebar terbatas, `getLineWidth` bila tidak terbatas (baris foto bergulir horizontal) — mencegah positif palsu presisi float.
- Uji clamp: pin digeser ke arah 160° (arah timur laut mendarat dekat kejadian banjir sehingga sheet serupa muncul).

File:
- `android/core/` — `media/PhotoStaging.kt`, `location/PlaceResolver.kt`, `data/remote/Backend.kt` (`ReportStatusResult.placeStreet/placeArea`, `submitAppeal`), `data/repository/ReportRepository.kt` (`observeOwnReport`, `refreshStatuses`, `appeal`, `setModeration`, `clearAll`), `data/local/Daos.kt`, `work/OutboxWork.kt` (hapus berkas setelah terunggah, isi alamat), `settings/Settings.kt` (`ReportDefaults`, `AppPreferences`), `CoreModule.kt`, `data/fake/FakeBackend.kt` (geocoder palsu, banding)
- `android/designsystem/` — `component/screen/{LocationPicker,CameraFrame}.kt`, `component/core/Button.kt` (`danger`), `component/incident/MediaTile.kt` (`LocalRevealSensitiveMedia`), `theme/{SigapLayout,SigapComponentColors}.kt`, `map/MapProjection.kt` (`zoomFor`), `res/values/strings.xml`, uji `testing/SemanticsAudit.kt`
- `android/app/` — `feature/report/{ReportFormViewModel,ReportFormScreen,ReportFormRoute,CameraRoute,ReportSavedScreen}.kt`, `feature/reports/{OwnReportCard,MyReportsScreen}.kt`, `platform/DeviceGeocoder.kt`, `map/` (renderer `interactive`), `res/values/strings.xml`, `AndroidManifest.xml` (CAMERA, `camera.any` tidak wajib), `build.gradle.kts` (CameraX, Coil, work-testing)
- Uji: `app/src/testMock/.../report/ReportFormViewModelTest.kt`, `screens/{FlowScreensTest (dulu Tahap4ScreensTest),ScreenCases,ScreenFixtures,FlowCoverageTest}.kt`, `app/src/test/.../ManifestPermissionsTest.kt`, `app/src/test/screenshots/layar_{form,form-similar,form-offline,form-other,camera,saved,reports,reports-empty}_*.png` (18)
- `supabase/migrations/0001_proposal.sql` (`report_status` alamat, `submit_report_appeal`), `tools/fixtures/normalize.mjs` + `privacy.json` ("Foto & video" → "Foto")
- `docs/visual-diff.md` (V43–V45)

### Tahap 6 — 2026-10-04/05
Catatan teknis:
- Kotlin: fungsi `setX(String)` bentrok dengan setter properti `var x` di JVM → nama `updateX`. `/*` di dalam KDoc membuka komentar bersarang (menelan deklarasi berikutnya).
- Kata terlarang: fungsi SDK `verifyPhoneOtp` dikecualikan persis di `config/banned-words-allow.txt` (Keputusan tambahan #16); fungsi aplikasi bernama `confirmOtp`. Path endpoint Auth pihak ketiga di uji dicocokkan tanpa menuliskan kata itu.
- Gerbang skala font 2,0 menemukan 6 masalah di layar baru → `StatRow` (designsystem), `AdaptiveRow`, `FlowRow`, panel ilustrasi onboarding sebagai gambar (V46, V56). Tinjauan screenshot menemukan & memperbaiki: tombol "Pisahkan laporan" tergambar di atas sheet (zIndex), chip area di luar peta tertutup sheet di "Ubah area", nomor OTP terbelah setelah "+62".
- Fixture & default disamakan dengan design: jarak notifikasi 2 km, konten sensitif `hide`, anonim ON (`normalize.mjs`, model `NotificationSettings`, usulan SQL). Status kejadian hasil pisah mengikuti aturan 3 akun (`STATUS_ACCOUNTS`).
- Lint: `Duration.toMinutesPart` (API 31) dan cast `LocalContext` → `Activity` diperbaiki; `fullBackupContent="false"`; peringatan versi AGP/Gradle dimatikan karena versi sengaja dipatok (CLAUDE.md » Stack). Memindah ikon ke `mipmap-anydpi` membuat AAPT gagal menautkan → dibiarkan di `-v26`.

File:
- `android/core/` — `data/remote/Backend.kt` (`AuthBackend`, `OfficerBackend`, `AuthSession`, `OtpChannel`, tulis Area Pantau/notifikasi/pengaturan/nama/pengajuan, `WatchAreaRules`, `OfficerRules`, `ProfileRules`), `model/Models.kt` (`OfficerRole`, `UserProfile.officer`, `AgencyApplication`, default `NotificationSettings`), `data/fake/{FakeBackend,FakeAuth}.kt`, `notifications/PushContent.kt`; uji `AccountAndOfficerTest.kt`
- `android/designsystem/` — `component/screen/{SettingsParts (+ StatRow),DocParts}.kt`, `map/AreaOverlay.kt`, `theme/SigapLayout.kt`, `icon/generated/SigapIconSubset.kt` + `res/font/material_symbols_rounded.ttf` (184 ikon)
- `android/app/` — `content/AppContent.kt`, `feature/onboarding/{OnboardingScreens,OnboardingRoutes}.kt`, `feature/watch/{WatchAreasScreens,WatchAreasRoutes}.kt`, `feature/notifications/{NotificationsScreens,NotificationsRoutes}.kt`, `platform/PushNotifier.kt`, `feature/profile/{ProfileScreens,HistoryScreen,DocScreens,AgencyScreens,ProfileRoutes}.kt`, `feature/officer/{OfficerScreens,OfficerRoutes}.kt`, `feature/detail/{DetailViewModel,DetailScreen,DetailRoute}.kt` (mode petugas, wajib masuk untuk "Saya melihat ini" & komentar), `feature/home/{HomeViewModel,HomeRoute}.kt`, `navigation/{Routes,SigapNavHost,AppViewModel}.kt` (`PendingScreen.kt` dihapus), `AppModule.kt`, `res/values/{strings_tahap6,strings_tahap6_akun}.xml`, `AndroidManifest.xml` (POST_NOTIFICATIONS, `fullBackupContent`), `build.gradle.kts` & `designsystem/build.gradle.kts` (lint)
- `android/app/src/mock/kotlin/id/sigapri/mock/{MockModule,DebugMenu}.kt` (sesi, peran warga/BPBD/Damkar, push contoh, reset onboarding, keluar), `android/app/src/prod/kotlin/id/sigapri/prod/{SupabaseAuth,SupabaseBackend,ProdModule}.kt`
- Uji: `app/src/testMock/.../screens/{ScreenCases,ScreenFixtures,FlowCoverageTest}.kt` (66 id), `app/src/test/.../platform/PushNotifierTest.kt`, `app/src/test/.../ManifestPermissionsTest.kt`, `app/src/testProd/.../SupabaseBackendTest.kt` (+4), `app/src/test/screenshots/layar_*.png` (+65)
- `tools/fonts/extra-icons.txt`, `tools/fixtures/normalize.mjs` → `android/app/src/mock/assets/fixtures/notification_settings.json`
- `supabase/migrations/0001_proposal.sql` (§7b RPC akun/Area Pantau/notifikasi/pengajuan/petugas, `audit_display`, `current_officer`, `officer_can_manage`, default profil, `agency_name`)
- `config/banned-words-allow.txt`, `android/build.gradle.kts` (`allowedIdentifiers`), `CLAUDE.md` (Keputusan tambahan #16)
- `docs/data-contract.md`, `docs/api-gaps.md` (G4, G22–G25), `docs/visual-diff.md` (V46–V56)

### Smoke test emulator Tahap 5–6 — 2026-10-05
`Pixel_9_Pro_XL` (API 37), `app-mock-debug.apk` dipasang bersih, dikendalikan lewat `adb` + `uiautomator dump` (skrip bantu di scratchpad, tidak masuk repo). Ditelusuri: onboarding 1–3 → Masuk (+62) → OTP `000000` ("Kode salah. Sisa 2 percobaan.") → kode benar → izin lokasi (dialog sistem hanya "saat aplikasi digunakan") → izin kamera ditolak → layar "Izin kamera dimatikan" → Beranda (MapLibre); Lapor → form (peta pemilih, lingkaran 150 m, akurasi, alamat) → "Tambah foto" meminta izin kamera lagi → CameraX (kamera virtual) → foto 1 dari 3 → Kirim → Laporan tersimpan → Laporan Saya ("Kejadian baru"); Area Pantau → tambah "Sekolah" (ketuk peta memindah titik pusat) → 4 dari 5; Profil → ubah nama (1 huruf: tombol nonaktif; "Rina S." tersimpan); menu debug → izin notifikasi → notifikasi sistem sungguhan ("Resmi · BPBD DKI Jakarta · Update resmi", tanpa teks AI) → ketuk → Detail lewat deep link; peran BPBD → ubah status Berlangsung → Mereda dengan alasan (update resmi + Riwayat perubahan + snackbar) → kejadian Kemanggisan (Jakarta Barat) di luar wilayah: "Ubah status" nonaktif, "Pisahkan laporan" tersembunyi, Update Resmi tetap bisa diterbitkan; pengajuan akun instansi 3 langkah (email non-.go.id ditolak, pemilih dokumen sistem, pernyataan) → "Pengajuan sedang diperiksa"; notifikasi "telah digabung" → kejadian tujuan; keluar → tamu. Tidak ada crash aplikasi (logcat).

Ditemukan & diperbaiki:
1. Setelah keluar, "Lihat peta tanpa masuk" kembali ke Profil akun lama (masih menampilkan nama, 4 area, dll.) → keluar kini membuang tumpukan layar (Beranda + Masuk di atasnya); `SessionGatedUserBackend` (core) di kedua varian: tamu tanpa Area Pantau/notifikasi/pengajuan, profil & tulis ditolak; Profil tamu (V57); angka belum dibaca dimuat ulang setiap Beranda tampil. Uji: `SessionGateTest` (2), `GuestProfileTest` (4, termasuk audit skala 1,3 & 2,0).
2. Kalimat di luar wilayah memakai seluruh alamat ("Kemanggisan, Palmerah, Jakarta Barat di luar wilayah …") → hanya wilayah ("Jakarta Barat di luar wilayah …").
3. Petugas BPBD mock kini berwilayah Jakarta Timur & Jakarta Pusat (sama dengan panel moderasi `admin/data.js`); deskripsi peran di menu debug ikut.

File: `core/.../data/remote/SessionGate.kt`, `core/src/test/.../SessionGateTest.kt`, `core/.../data/fake/FakeBackend.kt`, `app/src/{mock,prod}/.../{MockModule,ProdModule}.kt`, `app/.../feature/profile/{ProfileScreens,ProfileRoutes}.kt`, `app/.../feature/home/{HomeViewModel,HomeRoute}.kt`, `app/.../feature/detail/DetailScreen.kt`, `app/.../navigation/SigapNavHost.kt`, `app/src/mock/.../DebugMenu.kt`, `app/src/testMock/.../screens/GuestProfileTest.kt`, `docs/visual-diff.md` (V57).

### Tahap 7 — 2026-10-05
Arsitektur:
- `admin/` Vite 8 + React 18 + TypeScript 6; `@design` → `../design` (alias), `design/styles.css` diimpor apa adanya, React di-dedupe agar JSX design bisa dirender di uji. Komponen DS yang dipakai panel di-port ke `src/ds/*.tsx` (badan JSX disalin, props dari `.d.ts`); `src/ds/parity.test.tsx` merender port & JSX asli dan membandingkan HTML (beda yang disengaja: atribut aksesibilitas, sumber ikon live, on-action #7, tagline 12 px #6).
- Antarmuka `AdminApi` (`src/api/AdminApi.ts`): mode mock = `httpApi` ke `/api/*` yang dijawab MSW (`src/mocks/handlers.ts`, basis data in-memory dari fixture), mode Supabase = `supabaseApi` (email + kata sandi → TOTP AAL2, RPC panel). Mode dipilih dari `.env.local`; kode mock dimuat dinamis.
- Aturan ditegakkan server mock (sama dengan RPC usulan §8b): peran 403, alasan 422, audit 405, banding penghapus 403, admin sama 409, nomor pemohon 422, kewenangan kategori + wilayah (disaring + 403). Aturan bersama UI/server di `src/api/rules.ts`.
- Fixture: `tools/fixtures/admin.mjs` (← `tools/fixtures/raw/SIGAP_ADMIN.json`), penyesuaian kontrak tercatat di kepala berkas.

File:
- `admin/` — `package.json`, `package-lock.json`, `vite.config.ts`, `tsconfig{,.app,.node}.json`, `eslint.config.js`, `index.html`, `.env.example`, `README.md`, `scripts/check-words.mjs`, `public/mockServiceWorker.js`
- `admin/src/` — `main.tsx`, `App.tsx`, `styles/admin.css`; `ds/{Icon,Button,TextField,TextArea,RadioOption,Switch,CategoryChip,CategoryGlyph,StatusChip,OfficialBadge,IncidentCard,SystemNote,MediaTile,EmptyState,Snackbar,Logo}.tsx`, `ds/{categories,index}.ts`; `shell/{Shell.tsx,sections.ts}`; `pages/{AdminLogin,MockAccounts,ContentQueue,AppealsQueue,CommentControls,AgencyQueues,AccountsQueue,AuditLog}.tsx`; `api/{AdminApi,types,rules,httpApi,supabaseApi}.ts`; `mocks/{accounts,db,handlers,browser,node}.ts`, `mocks/fixtures/admin.json`; `test/{setup.ts,helpers.tsx}`
- Uji: `admin/src/{roles,rules,designRules}.test.tsx`, `admin/src/layout.test.ts`, `admin/src/ds/parity.test.tsx`
- `tools/fixtures/admin.mjs`, `config/banned-words-allow.txt` (`challengeAndVerify`), `CLAUDE.md` (#16)
- `supabase/migrations/0001_proposal.sql` (§8b RPC panel, `possible_related.id`, pemeriksaan dokumen pengajuan; 5 galat sintaks PL/pgSQL ditemukan parser & diperbaiki)
- `docs/data-contract.md` (RPC panel), `docs/api-gaps.md` (G26–G28), `docs/visual-diff.md` (V58–V67)

### Tahap 8 — 2026-10-05/09
Audit delapan poin prompt (`design/prompts/tahap-8-pemeriksaan-akhir.txt`), tanpa fitur baru. Hasil, bukti, perbaikan, sisa pekerjaan, dan rekomendasi perbaikan dokumen design: `docs/audit-akhir.md` (termasuk tabel 66 id FLOWS → rute aplikasi).

Ditemukan & diperbaiki:
1. Dua skrip alat memuat kata terlarang sebagai string pencocok copy design → pola kelas karakter (`ter[v]erifikasi`); fixture & inventaris dihasilkan ulang (isi sama, gerbang screenshot tetap cocok).
2. `checkDesignRules` kini juga memindai `tools/**/*.{mjs,py}` (tanpa `node_modules`) dan `.github/**/*.yml` — langsung menangkap komentar CI yang menyebut nama task Roborazzi → komentar diubah.
3. Workflow CI baru (aktif setelah pemilik proyek mendorong repo): job `admin` (`npm ci`, `npm run check`) dan job `android` (`./gradlew check :app:assembleMockDebug :app:assembleProdDebug`). Perbandingan piksel Roborazzi tetap dijalankan lokal (golden direkam di Windows).

Peringatan lint yang dibiarkan (tidak memblokir): `ObsoleteSdkInt` (`mipmap-anydpi-v26`; memindahkan isinya membuat AAPT gagal), `UseOfNonLambdaOffsetOverload`, `UseKtx`, `AutoboxingStateCreation` di `:designsystem`.

File:
- `docs/audit-akhir.md` (baru), `.github/workflows/ci.yml` (baru)
- `android/build.gradle.kts` (cakupan `checkDesignRules`)
- `tools/fixtures/normalize.mjs`, `tools/inventory/inventory.mjs`; keluaran yang dihasilkan ulang: `tools/fixtures/raw/*.json`, `android/app/src/mock/assets/fixtures/*.json`, `android/app/src/main/assets/content/*.json`, `android/app/src/test/resources/flows.json`, `docs/frontend-plan.md`

### Perapian — 2026-10-11 (permintaan pemilik proyek)
- Dihapus (hasil build/sementara, bisa dibuat ulang): `android/build`, `android/{app,core,designsystem}/build`, `android/.gradle`, `android/.kotlin`, `admin/dist`, `tools/inventory/out` (keluaran `inventory.mjs`), `tools/fonts/source/_symbols_grad0.ttf` (berkas sementara `build_fonts.py`).
- `README.md` (baru): panduan singkat untuk tim — progres, isi folder, cara menjalankan, arsitektur, dokumen.
- `.gitignore`: `.idea/` di root dan `tools/inventory/out/`.

### Jawaban pertanyaan — 2026-10-11
- Nama petugas ringkas: `core/.../data/fake/FakeBackend.kt` (Riwayat perubahan), `app/.../feature/officer/OfficerScreens.kt`, `app/.../feature/detail/DetailScreen.kt`, `core/src/test/.../AccountAndOfficerTest.kt`, `supabase/migrations/0001_proposal.sql` (fungsi `short_name`; parser: 174 pernyataan, 48 fungsi PL/pgSQL, 0 galat).
- Kalimat baku: `app/src/main/res/values/{strings,strings_tahap6_akun}.xml`, `admin/src/pages/AgencyQueues.tsx`, `admin/src/rules.test.tsx`.
- `CLAUDE.md` (#17–21), `docs/api-gaps.md` (G24 selesai), `docs/visual-diff.md` (V26).

### Penggabungan otomatis, pengingat pelapor, "Saya aman" dibekukan — 2026-10-11
- Sheet "Ada laporan serupa" dihapus: `app/.../feature/report/{ReportFormViewModel,ReportFormScreen,ReportFormRoute}.kt`, `res/values/strings.xml`; uji `ReportFormViewModelTest` (tanpa permintaan kandidat serupa; proses mati setelah tersimpan), `ScreenCases.kt` (`form-similar` → `NonScreenFlows`), `ScreenFixtures.kt`; golden `layar_form-similar_*` dihapus. Lapisan data `similar_*` (Room, kirim, RPC) dibiarkan dorman — G29.
- Pengingat pelapor: `core/.../model/Enums.kt` (`MY_REPORT_STILL_HAPPENING`), `core/.../notifications/PushContent.kt` (`PushTarget.StillHappening`), `app/.../platform/PushNotifier.kt` (deep link `sigapri://map?stillHappening=…&stillReporter=true`), `navigation/{Routes,SigapNavHost}.kt`, `feature/home/{HomeRoute,HomeViewModel,HomeSheets}.kt` (kejadian dimuat bila tidak di daftar sekitar; kalimat pelapor), `feature/notifications/NotificationsRoutes.kt`, `app/src/mock/.../DebugMenu.kt` (tombol "Tampilkan pengingat pelapor"); uji `PushNotifierTest` (+1), `ReporterReminderTest` (3). SQL: `reporter_reminders`, `send_reporter_reminders()`, `answer_still_happening` (aturan Mereda pelapor) — parser 177 pernyataan, 50 fungsi PL/pgSQL, 0 galat.
- "Saya aman": `core/.../settings/Settings.kt` (`safetyCheck = false`), `feature/home/{HomeViewModel,HomeScreen,HomeRoute}.kt`.
- Gerbang: `check :app:assembleMockDebug :app:assembleProdDebug :app:verifyRoborazziMockDebug :designsystem:verifyRoborazziDebug` hijau (app mock 449, prod 20, core 42, designsystem 133 uji; 141 golden aplikasi); panel `npm run check` hijau (48 uji).

### Perapian kode & pemeriksaan menyeluruh — 2026-10-11 (permintaan pemilik proyek)
Kode mati dibuang:
- Lapisan data sheet "Ada laporan serupa": `SimilarAnswer`, kolom outbox (`core/.../data/local/{Entities,Daos,SigapDatabase}.kt` — Room v2 + `AutoMigration` 1→2 `@DeleteColumn`, skema `core/schemas/.../2.json`), `ReportRepository` (tanpa `connectivity`/`incidentBackend`), `OutboxWork.kt`, `Backend.kt`, `FakeBackend.kt`, `CoreModule.kt`, `app/src/prod/.../SupabaseBackend.kt`; SQL: enum `similar_answer`, kolom `reports.similar_*`, RPC `similar_candidates`/`answer_similar`. Antrean "Mungkin terkait" kini diisi `match_report` (nyaris cocok) + `send_merge_feedback` (G29). Panel: `admin/src/api/types.ts`, `pages/AgencyQueues.tsx` (lencana hanya "kejadian lain"), `tools/fixtures/admin.mjs`, `rules.test.tsx`.
- Fungsi/konstanta tak terpakai: `DetailViewModel.awaitLoaded`, `OfficialUpdateViewModel.awaitOfficer`, `nearestMonitoring`, `DeepLinks.INCIDENT`, `FakeBackend.Meta.agencyScopes` (+ `agency_scopes` di fixture), `ReportRepository.ownReport`, `isIconAvailable`, `Incident.mergedIntoId`, `SigapDimens.frameW/H`, `SigapMotion.easeDecelerate/Accelerate`, `SigapTheme.dimens`; 16 import tak terpakai.
Mudah dirawat:
- `tools/generate.mjs` (semua generator berurutan — sebelumnya `normalize.mjs` gagal bila `tools/inventory/out` belum ada).
- `DetailScreen.kt` (859 baris) dipecah → `DetailScreen.kt` + `DetailSections.kt` (pindah murni; screenshot identik).
- `strings_tahap6.xml` → `strings_onboarding.xml`, `strings_tahap6_akun.xml` → `strings_account.xml`.
- 0 peringatan compiler (API uji Compose v2, `!!` mubazir, opt-in, `Json` berulang); lint: 3 peringatan designsystem diperbaiki, `NewerVersionAvailable` dimatikan (versi dipin), `ObsoleteSdkInt` diabaikan khusus `mipmap-anydpi-v26` (`android/app/lint.xml`).
- Uji baru `core/src/test/.../DatabaseMigrationTest.kt` (outbox v1 bertahan setelah migrasi).
Verifikasi:
- Gerbang: `check :app:assembleMockDebug :app:assembleProdDebug :app:verifyRoborazziMockDebug :designsystem:verifyRoborazziDebug` hijau — app mock 449, prod 20, core 42, designsystem 133 uji; 141 + 60 screenshot identik; lint 0 temuan. Panel `npm run check` hijau (48 uji). SQL: parser 174 pernyataan, 50 fungsi PL/pgSQL, 0 galat.
- Emulator `Pixel_9_Pro_XL`: APK baru dipasang di atas versi lama (DB v1) → laporan lama tetap ada (migrasi nyata), masuk OTP, Kirim → langsung "Laporan tersimpan", laporan kedua di lokasi sama → "Tergabung" otomatis, pengingat pelapor dari menu debug, baris "Kabari keluarga" tidak tampil, tanpa crash.
- Browser: panel petugas BPBD — "Mungkin terkait" 2 item + catatan di luar wilayah, tanpa galat konsol.

### Review kode dari Inspect Code Android Studio — 2026-10-13
Sumber: ekspor **Code › Inspect Code** pemilik proyek (± 115 temuan kode + 12.399 temuan ejaan/tata bahasa Inggris atas teks Indonesia).
- **Akar masalah "never used" palsu & "unitTest tidak bergantung main":** `app/build.gradle.kts` meminjam folder helper uji `:core` dan `:designsystem` (satu folder milik dua modul IDE). Helper dipindah ke **test fixtures**: `core/src/testFixtures/.../testing/TestEnv.kt` (+ `MemorySessionStore`, dipindah dari kode aplikasi `FakeAuth.kt`), `designsystem/src/testFixtures/.../testing/{Snap,SemanticsAudit}.kt`; `app` memakai `testImplementation(testFixtures(project(...)))`.
- **Struktur:** `DeviceGeocoder.kt`, `DeviceLocation.kt` (khusus prod) → `app/src/prod/.../platform/`.
- **Dibuang:** `ReportFormActions.onPinMoved` (dobel dengan picker), `SigapTheme.shapes/motion`, `StillHappeningAnswer.UNKNOWN` (tidak pernah dikirim), `Snap.Required`, parameter berulang (`overlapAbove`, `OverflowAwareText.textAlign`, argumen `clusterPins`), variabel `context` di `PhotoViewerScreen`, string `sigap_report_abuse`, 5 alias pustaka tak terpakai di `libs.versions.toml`, 6 impor.
- **Gaya:** waktu `Long` → `kotlin.time.Duration` (32 tempat: toast, debounce, timeout, uji), `when (phase)`, deklarasi + inisialisasi digabung, SAM/argumen tipe/qualifier berlebih, `+=`, `runBlocking` di dalam coroutine (uji).
- **Bukan masalah (diberi keterangan, bukan dihapus):** nilai enum yang hanya datang dari server (`ActorType`, `NotificationType`, `ContactChannel`), token warna dari CSS yang belum dipakai (`@Suppress` di generator `tools/tokens/gen-tokens.mjs`), parameter `note`/`photoId` (dipakai varian prod, tidak terlihat saat IDE menganalisis mock), `robolectric.properties`, `settings.gradle.kts` (pola template Android Studio).
- **Error `RemoveWorkManagerInitializer`:** salah baca IDE — manifest hasil merge sudah tanpa initializer bawaan. Ditambah uji `ManifestPermissionsTest.workManagerMemakaiKonfigurasiAplikasi_initializerBawaanDihapus` + `tools:ignore` beralasan.
- **Profil inspeksi bersama:** `android/.idea/inspectionProfiles/` (di-commit; `.gitignore` mengecualikan sisa `.idea`): ejaan/tata bahasa Inggris dan peringatan versi baru dimatikan.
- Gerbang: `check :app:assembleMockDebug :app:assembleProdDebug :app:verifyRoborazziMockDebug :designsystem:verifyRoborazziDebug` hijau — app mock 450, prod 21, core 42, designsystem 133 uji; screenshot identik; lint 0; 0 peringatan compiler.

### Cek inspeksi terakhir — 2026-10-13
- Uji dobel dihapus: OutboxTest.laporanDekatKejadianSama_digabungOtomatis (isinya sudah dicakup statusPencocokan_matchingLaluTergabungKeKejadianTerdekat).
- Backend.kt: parameter note (flagContent, sendMergeFeedback, disputeCategory) dan photoId (uploadPhoto) diberi keterangan + @Suppress sempit di parameter. Dipakai SupabaseBackend (prod); inspeksi IDE hanya melihat varian aktif (mock).
- Profil inspeksi bersama baru terbaca setelah proyek ditutup lalu dibuka lagi (file dibuat saat proyek terbuka).
- Gerbang hijau: app mock 450, prod 21, core 41, designsystem 133 uji; screenshot identik; lint 0.

### CI GitHub pertama — 2026-10-14
- Job Android gagal di langkah `android-actions/setup-android@v3` (memasang paket `tools` yang sudah dihapus dari SDK; build belum sempat jalan). `.github/workflows/ci.yml`: langkah itu diganti penerimaan lisensi SDK bawaan runner (`(yes || true) | sdkmanager --licenses`); `checkout`/`setup-java`/`setup-node` dinaikkan ke v5 (peringatan Node 20). Job panel moderasi sudah hijau (48 uji).

### Inspeksi ke-3 — 2026-10-14
- FakeBackend mencatat isi aksi seperti server (`FlagRecord`/`MergeFeedbackRecord`/`DisputeRecord` dengan `note`; `UploadedPhoto` dengan `photoId`) dan punya simulasi `Config.photoRejection`; anotasi `@Suppress` di `Backend.kt` dicabut (tidak diperlukan lagi).
- `OutboxTest`: stub `ReportBackend` diganti `photoRejection` (uji lebih sederhana, 8 impor hilang).
- `LocationProvider.refresh`: bawaan kosong disengaja (keterangan + `@Suppress("EmptyMethod")`). `core`/`designsystem` `build.gradle.kts`: `@file:Suppress("UnstableApiUsage")` untuk `testFixtures` (API AGP @Incubating).
- Gaya di kode uji: `createBitmap` (KTX), string multi-dollar, `h[it]`, `roundToLong`, `arrayOf` tanpa argumen tipe, `params()` runner diberi keterangan.
- `android/lint.xml`: `NewerVersionAvailable`, `AndroidGradlePluginVersion`, `GradleDependency` diabaikan (versi dipatok sengaja).
- Gerbang hijau: app mock 450, prod 21, core 41, designsystem 133 uji; screenshot identik; lint 0.

### Backend NestJS · B0 Kontrak API — 2026-10-16 (default §9 dipakai, lihat entri B1–B11)
Rencana backend disetujui pemilik proyek 2026-10-15 (NestJS di `backend/`, Supabase hanya Postgres + Storage, OTP driver `dev` dulu, tahap B0–B11).
- `backend/openapi.yaml` (OpenAPI 3.1): **64 endpoint** = V1–V43 (`/v1`, Android) + P1–P20 (`/api`, panel) + H1 (`/health`); setiap operasi bernomor `x-no` + fungsi FE `x-fe`. Skema `/v1` = `Models.kt` (snake_case), `/api` = `admin/src/api/types.ts` (camelCase); rute & kode error panel = mock MSW.
- `docs/api.md`: penjelasan untuk tim — aturan umum, alur masuk, tabel 64 endpoint, contoh, **74 kode error**, penyesuaian dari rencana (V4, V8, V19), celah di luar 64 (foto G15, dokumen pengajuan, email `.go.id`), keputusan terbuka.
- Pemeriksaan (skrip Python, PyYAML): 64 operasi tanpa nomor hilang/ganda, 75 `$ref` semuanya ditemukan, tanpa komponen tak terpakai, 36/38 fungsi Android + 20/20 fungsi panel terpetakan, tanpa kata terlarang. Lint OpenAPI resmi (Redocly) masuk `npm run check` backend di B1.

### Backend dipindah ke repo SIGAPRI_BE — 2026-10-18 (permintaan pemilik proyek)
Folder `backend/` (belum pernah di-commit) dipindah ke `C:/Users/Austin Yang/Documents/SIGAPRI_BE` dan dijadikan repo mandiri (CLAUDE.md #26). Rincian & daftar file repo backend: `SIGAPRI_BE/docs/progress.md`.
- Cara: salin tanpa `node_modules`/`dist`/`coverage`/`.data` → bandingkan (166 file identik) → putuskan ketergantungan ke repo ini (snapshot data contoh `fixtures/fe/` + `npm run fixtures:sync`, salinan `config/banned-words.txt`, CI/gitleaks/.gitignore/CLAUDE.md sendiri, `docs/api.md` + `docs/setup.md` pindah ke sana) → verifikasi → baru `backend/` dihapus dari repo ini (0 file sumber tertinggal; database dev lokal & `node_modules` dibuat ulang otomatis).
- Verifikasi: repo backend `npm ci` + `npm run check` hijau (289 uji, cakupan baris 95,01%, `npm audit --omit=dev` 0 kerentanan); `npm run dev:reset` dari lokasi baru; `LiveBackendSmokeTest` dari repo ini → backend di lokasi baru: 38 permintaan nyata lulus (log OTP dibaca dari `../SIGAPRI_BE`).
- File repo ini yang berubah: `backend/` (dihapus), `.github/workflows/ci.yml` (job backend dibuang, semgrep hanya `admin/src`), `.gitleaks.toml`, `.gitignore`, `config/banned-words.txt` (catatan salinan), `config/banned-words-allow.txt` (kosong), `CLAUDE.md` (Stack, sumber kebenaran, #26), `README.md`, `admin/README.md`, `admin/package.json`, `admin/src/api/{rules,types}.ts`, `admin/src/main.tsx`, `android/build.gradle.kts`, `android/app/build.gradle.kts` (`-Psigap.liveOtpLog`), `android/app/src/testProd/.../LiveBackendSmokeTest.kt`, `android/app/src/prod/.../net/ApiRequest.kt`, `android/core/.../remote/Backend.kt`, `android/core/.../repository/IncidentRepository.kt` (komentar), `docs/api.md` (kini penunjuk), `docs/setup-backend.md` (sisi frontend saja), `docs/koordinasi-fe-be.md` (baru), `docs/{panduan-uji-manual,menjalankan-di-android-studio,tinjauan-teknis,api-gaps,data-contract,progress}.md`.

### Serah terima backend — 2026-12-01
- `docs/koordinasi-fe-be.md`: status diperbarui + rujukan ke `SIGAPRI_BE/docs/serah-terima-be.md`. Temuan untuk FE: layar masuk menampilkan pesan umum untuk semua kegagalan minta OTP (`otp_limit`, `locked`).
- File: `docs/{koordinasi-fe-be,progress}.md`.

### Verifikasi build rilis + keamanan panel — 2026-11-30 (permintaan pemilik proyek)
- **Perubahan 2026-11-29 terverifikasi dikompilasi**: `.\scripts\gw.ps1 check :app:assembleMockDebug :app:assembleProdDebug :app:assembleMockRelease :app:assembleProdRelease :app:lintProdDebug :app:verifyRoborazziMockDebug :designsystem:verifyRoborazziDebug` → BUILD SUCCESSFUL; app mock 457 · prod 41 · core 43 · designsystem 133 uji; 203 screenshot identik.
- **Build rilis R8 di emulator** (`mockRelease`, Pixel 9 Pro XL API 36): terbuka 4,4 dtk; 1.500 aksi acak (`monkey`) tanpa crash; Beranda (peta + pin), Feed, Detail kejadian tampil normal; tidak ada error serialisasi/kelas hilang di logcat. APK rilis 51 MB (debug 67 MB).
- **S1** panel: mode tiruan hanya saat pengembangan; build produksi tanpa `VITE_API_URL` menampilkan "Panel belum dikonfigurasi" (dist diperiksa: tanpa file mock & kata sandi uji). **S12** `testTimeout` 15 dtk. `npm audit fix` panel → 0 celah.
- Ringkasan keamanan: `docs/tinjauan-teknis.md` §9. Backend: `SIGAPRI_BE/docs/progress.md` 2026-11-30.
- File: `admin/src/main.tsx`, `admin/vite.config.ts`, `admin/package-lock.json`, `docs/{tinjauan-teknis,progress}.md`.
- Verifikasi panel: `npm --prefix admin run check` hijau — 48 uji + knip + build.

### Materi MTS + build rilis — 2026-11-29 (permintaan pemilik proyek)
Menerapkan materi kelas MTS tanpa mengubah UI. Pemetaan lengkap sesi → kode: `docs/materi-mts.md`.
- **S13 build rilis:** R8 (`isMinifyEnabled`) + `isShrinkResources` + `proguard-rules.pro`; signing dari `android/keystore.properties` (tidak di-commit; tanpa file itu tetap kunci debug); `versionCode`/`versionName` dari `-Psigap.versionCode` / `-Psigap.versionName`.
- **§7 anti-pattern:** 10 pemakaian `!!` di kode utama diganti smart cast (perilaku sama): `DetailScreen`, `HistoryScreen`, `SearchScreen`, `PhotoViewerScreen`, `ReportFormViewModel`, `FakeBackend`.
- Tidak diterapkan (alasan di `docs/materi-mts.md`): layout XML, RecyclerView, Fragment, Retrofit, Maps SDK, FusedLocation, foreground service.
- File: `android/app/build.gradle.kts`, `android/app/proguard-rules.pro` (baru), `android/app/src/main/kotlin/id/sigapri/feature/{detail/DetailScreen,profile/HistoryScreen,search/SearchScreen,viewer/PhotoViewerScreen,report/ReportFormViewModel}.kt`, `android/core/src/main/kotlin/id/sigapri/core/data/fake/FakeBackend.kt`, `docs/materi-mts.md` (baru), `docs/progress.md`.
- Verifikasi: dikompilasi & diuji 2026-11-30 (entri di atas).

### Perapian kecil & keamanan dependensi panel — 2026-10-19 s.d. 2026-10-30
- Panel mode tiruan: petunjuk kode autentikator kini "6 digit apa pun kecuali 000000" (`000000` sengaja ditolak untuk menguji kode salah).
- `docs/panduan-uji-manual.md`: jumlah uji backend 289 → 293.
- `docs/SIGAP-RI-Endpoint-Checklist-AI.docx` (baru): cara menjalankan, 67 endpoint + checklist, checklist uji manual, to-do AI. Dokumen kerja; sumber kebenaran tetap di repo.
- `npm audit fix` di panel (2026-10-30): 3 celah high di alat pengembangan (`vite`, `undici`, `zod`) ditutup dengan versi patch/minor; `npm audit` = 0. Tidak ada yang ikut ke bundel browser.
- File: `admin/src/pages/MockAccounts.tsx`, `admin/package-lock.json`, `docs/panduan-uji-manual.md`, `docs/SIGAP-RI-Endpoint-Checklist-AI.docx`, `docs/progress.md`.
- Verifikasi: `npm --prefix admin run check` hijau — 48 uji + knip + build.

### AI, kode mati, dan struktur — 2026-10-18 (permintaan pemilik proyek)
Permintaan: jelaskan apakah fitur AI butuh model sendiri; pastikan kode FE & BE mudah dirawat, bebas kode mati, dan
strukturnya mudah dipahami. Ringkasan untuk tim: `docs/koordinasi-fe-be.md` §5–§6; rincian AI `SIGAPRI_BE/docs/ai.md`;
aturan struktur `docs/tinjauan-teknis.md` §8.
- **AI:** rilis 1 tanpa model sendiri. Ringkasan SIGAP AI via Claude API, fitur lain aturan. Celah baru **G31**: penanda inkonsistensi belum punya pengisi di backend.
- **Pengaman kode mati:** Kotlin `allWarningsAsErrors` (menemukan API FCM usang → `register`/`onRegistered`), lint `UnusedResources`/`UnusedIds` = error, knip di panel, CI menjalankan juga `:app:lintProdDebug`.
- **Kode mati dibuang:** `UserProfile.homeAreaLabel` (+ fixture), `SigapDatabase.inMemory()`, `STATUSES` + 8 export lokal di panel.
- **Struktur Android:**
  - 18 ViewModel pindah ke file `XViewModel.kt` masing-masing; aturannya kini `checkDesignRules` #4.
  - Helper lintas fitur keluar dari fitur Beranda/laporan: `UiMessage` → `ui/`, `DEFAULT_CENTER` → `LocationProvider`, `formatRadius`/`coordsText` → `SigapFormat.radius`/`coords` (+ uji), `dialEmergency` → `platform/EmergencyCall.kt`.
  - Ketergantungan melingkar `report` ↔ `reports` hilang.
- **Push:** `PushTokenSync` mengirim token terakhir saat akun lain masuk tanpa mendaftar ulang; uji baru untuk pendaftaran FCM yang gagal.

File (untuk commit):
- **Android baru** (jalur relatif `android/`):
  - `app/src/main/kotlin/id/sigapri/feature/` — `notifications/{NotificationsViewModel,NotifSettingsViewModel}.kt`, `officer/OfficialUpdateViewModel.kt`, `onboarding/{LoginViewModel,OtpViewModel}.kt`, `profile/{ProfileViewModel,HistoryViewModel,PrivacySettingsViewModel,AgencyViewModel,AgencyPendingViewModel}.kt`, `report/{CameraViewModel,ReportSavedViewModel}.kt`, `reports/MyReportsViewModel.kt`, `search/SearchViewModel.kt`, `viewer/PhotoViewerViewModel.kt`, `watch/{WatchAreasViewModel,WatchAreaEditViewModel}.kt`;
  - `app/src/main/kotlin/id/sigapri/ui/UiMessage.kt`, `app/src/main/kotlin/id/sigapri/platform/EmergencyCall.kt`, `app/src/mock/kotlin/id/sigapri/mock/DebugMenuViewModel.kt`.
- **Android berubah** (jalur relatif `android/`):
  - `app/src/main/kotlin/id/sigapri/feature/` — `notifications/{NotificationsRoutes,NotificationsScreens}.kt`, `officer/OfficerRoutes.kt`, `onboarding/OnboardingRoutes.kt`, `profile/ProfileRoutes.kt`, `report/{CameraRoute,ReportSavedScreen,ReportFormRoute,ReportFormScreen,ReportFormViewModel}.kt`, `reports/{MyReportsScreen,OwnReportCard}.kt`, `search/SearchScreen.kt`, `viewer/PhotoViewerScreen.kt`, `watch/{WatchAreasRoutes,WatchAreasScreens}.kt`, `home/{HomeViewModel,HomeRoute}.kt`, `detail/DetailViewModel.kt`;
  - `app/src/mock/.../mock/DebugMenu.kt`;
  - prod: `app/src/prod/.../prod/push/{FirebasePush,PushTokenSync,SigapMessagingService}.kt`, `app/src/testProd/.../prod/PushAndTokenStoreTest.kt`;
  - core (`core/src/main/kotlin/id/sigapri/core/`): `location/LocationProvider.kt`, `format/SigapFormat.kt`, `model/Models.kt`, `data/local/SigapDatabase.kt`, `testFixtures/.../testing/TestEnv.kt`, `test/.../FormatAndRulesTest.kt`;
  - build & data: `build.gradle.kts`, `lint.xml`, `app/src/mock/assets/fixtures/profile.json`; di akar repo: `tools/fixtures/normalize.mjs`.
- **Panel:** `admin/package.json`, `admin/package-lock.json` (knip), `admin/src/ds/{categories,index}.ts`, `admin/src/api/{rules,types}.ts`, `admin/src/pages/{AgencyQueues,AuditLog}.tsx`, `admin/src/mocks/db.ts`.
- **Repo:** `.github/workflows/ci.yml`, `CLAUDE.md` (Cara kerja: struktur & kode mati), `README.md`, `docs/{koordinasi-fe-be,tinjauan-teknis,api-gaps,progress}.md`.

Verifikasi: baris "Perapian & pengaman kode mati" di tabel status. Backend: `SIGAPRI_BE/docs/progress.md` 2026-10-18.

### Backend NestJS · B1–B11 + tinjauan teknis — 2026-10-16
Permintaan pemilik proyek: tinjau kekurangan FE/BE, jalankan rencana B1–B11 dengan kode yang mudah dirawat dan tersegmentasi jelas, lalu evaluasi. Temuan & statusnya: `docs/tinjauan-teknis.md`. Default `docs/api.md` §9 dipakai (CLAUDE.md #25).

**Backend (`backend/`, semua file baru)**
- Fondasi: NestJS 11 + TypeScript strict, Kysely + migrasi SQL (`migrations/0001_init.sql` 37 tabel, `0002_lockdown.sql` RLS tolak-semua), env tervalidasi (produksi menolak driver dev), katalog 77 error, `Clock`, penjaga akses tolak-semua, helmet/CORS/batas body/pembatas request.
- Akun: OTP (driver `dev`/`twilio`), token acak + refresh berputar dengan deteksi pemakaian ulang, nomor HP AES-GCM + HMAC. Panel: argon2id + TOTP + cookie httpOnly + anti-CSRF.
- Domain: kejadian & penggabungan (`IncidentLifecycleService`), laporan idempoten, tus + buang EXIF (sharp), interaksi, komentar, moderasi, koreksi, petugas, Area Pantau, notifikasi, pengajuan instansi, foto & dokumen (V44, P21, P22), hapus akun.
- 9 pekerjaan terjadwal, push FCM (data-only), Ringkasan SIGAP AI (Claude, penjaga isi).
- Alat: `npm run dev` (Postgres tertanam + data contoh), `db:migrate`, `db:types`, `panel:create-user`; `README.md`.

**Android (B10)**
- Baru `app/src/prod/kotlin/id/sigapri/prod/`: `net/{ApiRequest,HttpFailures,HttpTransport,ApiClient}.kt`, `auth/{TokenStore,SessionManager,RestAuth}.kt`, `api/{IncidentApi,ReportApi,TusUploader,UserApi,OfficerApi}.kt`, `push/{FirebasePush,PushTokenSync,SigapMessagingService}.kt`; `ProdModule.kt` ditulis ulang; `app/src/prod/AndroidManifest.xml`.
- Dihapus: `SupabaseBackend.kt`, `SupabaseAuth.kt`, `testProd/.../SupabaseBackendTest.kt`; supabase-kt dari `libs.versions.toml`/`app/build.gradle.kts`.
- Baru uji `app/src/testProd/kotlin/id/sigapri/prod/`: `FakeServer`, `SessionAndErrorsTest`, `RestAuthTest`, `ReportApiTest`, `IncidentAndOfficerApiTest`, `UserApiTest`, `PushAndTokenStoreTest`, `LiveBackendSmokeTest`; `app/src/testMock/.../screens/DeleteAccountTest.kt`; screenshot `app/src/test/screenshots/layar_profile-delete_{terang,gelap}.png`.
- Berubah: `app/build.gradle.kts` (`sigap.api.url`, `sigap.firebase.*`, buildTypes, Firebase/Coil network, `-Psigap.liveApi`), `gradle/libs.versions.toml`, `build.gradle.kts` (root), `app/src/main/AndroidManifest.xml` + `res/xml/network_security_config.xml` + `app/src/debug/res/xml/network_security_config.xml`, `MainActivity.kt`, `platform/PhotoUrls.kt` (baru), `platform/Platform.kt`, `feature/detail/DetailScreen.kt`, `feature/viewer/PhotoViewerScreen.kt`, `feature/profile/{ProfileRoutes,ProfileScreens}.kt`, `res/values/{strings_account,strings_onboarding}.xml`, `mock/MockModule.kt`, `mock/res/values/strings_mock.xml` (baru, string khusus mock); `core`: `data/remote/Backend.kt` (`AuthBackend.deleteAccount`), `data/fake/FakeAuth.kt`, `data/local/Daos.kt`, `data/repository/{IncidentRepository,ReportRepository}.kt`, `CoreModule.kt`, `model/Serialization.kt`, uji `DataLayerTest.kt`.

**Panel (B10)**: `admin/src/api/{httpApi,AdminApi,rules,types}.ts`, `src/api/supabaseApi.ts` (dihapus), `src/main.tsx`, `src/mocks/handlers.ts`, `src/pages/{ContentQueue,AccountsQueue,MockAccounts}.tsx`, `src/test/{helpers.tsx,setup.ts}`, `src/{rules,roles}.test.tsx`, `package.json` + `package-lock.json` (supabase-js dibuang, `dev:backend`), `.env.example`, `README.md`.

**Repo**: `supabase/` dan `tools/fixtures/seed-supabase.mjs` dihapus, `tools/generate.mjs`, `config/banned-words-allow.txt`, `.gitignore`, `.gitleaks.toml` (baru), `.github/workflows/ci.yml` (job backend + security), `.claude/launch.json`, `CLAUDE.md`, `README.md`, `docs/{api,api-gaps,data-contract,menjalankan-di-android-studio,progress,tinjauan-teknis,visual-diff}.md`, `docs/setup-backend.md` (baru, menggantikan `docs/setup-supabase.md` yang dihapus), `docs/panduan-uji-manual.md` (baru).

**Verifikasi**: lihat baris B1–B11 di tabel status.

### Evaluasi ulang — 2026-10-04 (permintaan pemilik proyek)
Diperiksa: teknologi UI, setiap tombol/aksi, bug UI (termasuk skala font 2,0), kesiapan Android Studio & Supabase.
- **UI = Jetpack Compose seluruhnya** (`setContent { SigapTheme { SigapNavHost() } }`, tanpa layout XML). Satu-satunya View: `MapView` MapLibre lewat `AndroidView` (SDK MapLibre tidak punya renderer Compose).
- **Ditemukan & diperbaiki:**
  1. AGP 9.4.1 lebih baru dari yang didukung Android Studio 2026.1.1 milik pemilik (maks AGP 9.3) → sync akan gagal. Diturunkan ke **AGP 9.3.3**; seluruh build & uji hijau.
  2. Beranda: memilih chip kategori yang tidak ada di sekitar menampilkan "Belum ada laporan di sekitarmu" (salah) — kini keadaan kosong dihitung dari data tanpa filter.
  3. Peta: overlay pin melompat ke tujuan sebelum animasi MapLibre selesai — kamera kini hanya mengikuti peta.
  4. Feed: tombol Komentar tidak mengikuti flag `citizenComments`.
  5. Detail: "Lihat sumber" pada Informasi Resmi tidak tersambung ke `source_url`.
  6. Prod: tanpa sesi (layar OTP baru Tahap 6) laporan ditolak 403/28000 dan dianggap gagal permanen — kini menunggu di outbox (dicoba ulang).
  7. SQL usulan: tidak ada profil otomatis untuk akun baru (laporan pengguna tanpa profil hilang dari Detail) → trigger `on_auth_user_created`; RPC `search_places` dipanggil aplikasi tetapi belum didefinisikan → tabel `places` + fungsi; nama "Damkar Jakarta Timur" diseragamkan dengan data design.
  8. Skala font 2,0 (audit baru untuk 27 layar): kata patah di `SectionHead`, baris "Ada kejadian di areamu", kepala Detail, tab komentar, tombol keadaan kosong; placeholder cari terpotong; label tombol "Saya aman" meluber → `AdaptiveRow`, `FlowRow`, ellipsis placeholder, `Button(maxLines)` (V40–V41).
  9. Ikon aplikasi belum ada (lint MissingApplicationIcon) → adaptive icon dari `design/assets/app-icon.svg` (V42).
- **Tombol:** setiap tombol di layar Tahap 1–4 punya aksi. Pengecualian yang disengaja: "Simpan ke galeri" nonaktif (URL foto belum ada, G15); tombol **Lapor**, tab **Laporan Saya / Area Pantau / Profil**, dan **lonceng** membuka layar sementara sampai Tahap 5–6.
- **Panduan baru:** `docs/menjalankan-di-android-studio.md`, `docs/setup-supabase.md`; data contoh Supabase `supabase/seed.sql` (dari `tools/fixtures/seed-supabase.mjs`).
- Verifikasi: `.\scripts\gw.ps1 check :app:assembleMockDebug :app:assembleProdDebug :app:verifyRoborazziMockDebug :designsystem:verifyRoborazziDebug` hijau — app mock 183 uji, app prod 8, core 31, designsystem 133.

File tambahan/berubah: `android/gradle/libs.versions.toml` (AGP 9.3.3), `designsystem/.../component/screen/ScreenParts.kt` (`AdaptiveRow`, `SectionHead`), `designsystem/.../component/core/Button.kt` (`maxLines`), `designsystem/src/test/.../testing/SemanticsAudit.kt`, `app/.../feature/{home/HomeScreen,home/HomeViewModel,home/HomeRoute,home/HomeSheets,detail/DetailScreen,detail/DetailRoute,search/SearchScreen}.kt`, `app/.../map/SigapMap.kt`, `app/src/prod/.../SupabaseBackend.kt`, `app/src/testProd/.../SupabaseBackendTest.kt`, `app/src/testMock/.../Tahap4ScreensTest.kt`, `app/src/main/res/{drawable/ic_launcher_foreground.xml,mipmap-anydpi-v26/ic_launcher*.xml,values/ic_launcher_colors.xml}`, `AndroidManifest.xml`, `core/.../data/CommentRules.kt`, `supabase/migrations/0001_proposal.sql`, `supabase/seed.sql`, `tools/fixtures/seed-supabase.mjs`, `CLAUDE.md` (Stack), `docs/{data-contract,api-gaps,visual-diff}.md`.

- 2026-10-04: Gradle Sync di Android Studio 2026.1.1 milik pemilik menolak AGP 9.3.3 ("Latest supported version is AGP 9.2.1") → diturunkan ke **AGP 9.2.1**; check + kedua APK + verify screenshot hijau.
