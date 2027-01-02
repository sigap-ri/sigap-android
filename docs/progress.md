# Progres pembangunan frontend SIGAP RI

**AKSI BERIKUTNYA:** Semua tahap (Setup, 0–8) selesai — menunggu evaluasi akhir pemilik proyek. Ringkasan & sisa pekerjaan: `docs/audit-akhir.md`. Operasi git/GitHub, proyek Supabase, penyedia SMS, dan Firebase dikerjakan pemilik proyek.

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

## Pertanyaan terbuka untuk pemilik proyek
Dijawab 2026-10-11 (CLAUDE.md » Keputusan tambahan #17–21): semua asumsi disetujui; nama petugas ringkas "Andi P." di elemen sempit; copy di luar design memakai kalimat baku; atribusi peta "© OpenStreetMap"; ikon live tanpa atribusi.

Dijawab juga (CLAUDE.md #22–23): penggabungan otomatis + pengingat pelapor tiap 3 jam; "Saya aman" dibekukan (flag `safetyCheck` OFF).

Masih terbuka:
- Tugas pemilik proyek: proyek Supabase + migrasi (termasuk penjadwal `send_reporter_reminders` via pg_cron), penyedia SMS OTP (rotasi token Twilio), proyek Firebase, push ke GitHub.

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

### Gaya Apple — 2026-12-02 (permintaan pemilik proyek)
Sumber: `design-md/apple/DESIGN.md` dari github.com/VoltAgent/awesome-design-md. Keputusan pemilik: warna aksi biru Apple, font Inter, token diubah di `design/` lalu di-generate (CLAUDE.md #25).
- **Token** (`design/tokens/`): primitif `--navy-*` → `--blue-*` (diganti nama di design/, android/, admin/, tools/, docs/); Action Blue `#0066CC` (gelap `#2997FF`, ink di atasnya `#000000`); parchment `#F5F5F7`, ink `#1D1D1F`, hairline `#E0E0E5`, `--surface-inverse` dark tile `#1D1D1F`; peta netral dingin; radius `xs` 5, `lg` 18; bayangan netral hitam; logo tetap navy `#13294B`.
- **Tipografi:** Inter (OFL, google/fonts v4.001) 400/600/700/800, di-subset Latin (~101 KB per berat); skala body 17/15/13, title 20/17/15, headline 24/22; berat judul 600/700; token baru `--ls-*` (jarak huruf em, kurva tracking Inter) dipakai `SigapTypography` dan `base.css`.
- **Komponen:** `OfficerModeBar` & `GuidanceBar` resmi → dark tile; teks sekunder di atas permukaan gelap → `textOnInverseMuted`; `Button` mengecil 0,95 saat ditekan, garis 1 dp; berat 800 di teks UI → 700 (logo tetap 800); "Pisahkan laporan" diberi `elev-2` (V72–V75).
- **Generator:** `gen-tokens.mjs` (kelas `--ls-*`), `build_fonts.py` (Inter + subset; Material Symbols hanya dibangun bila sumbernya ada).
- **Uji:** batas judul 22 → 24 sp (`SemanticsAudit`), font `Inter`, jumlah token 152 → 163, mode gelap kini tanpa kegagalan kontras yang dikecualikan.
- **Gerbang:** `check :app:assembleMockDebug :app:assembleProdDebug :app:verifyRoborazziMockDebug :designsystem:verifyRoborazziDebug` hijau (screenshot direkam ulang dengan gaya baru); panel `npm run check` hijau (48 uji). Dijalankan dengan `ANDROID_HOME` sementara karena `android/local.properties` belum ada.
- **Peta:** `node tools/map-style/gen-styles.mjs` dijalankan ulang — `android/app/src/main/assets/map/style-*.json` memakai warna `--map-*` baru (netral dingin).
- **Kartu design/** (`guidelines/*.html`, `components/**/*.card.html`, `thumbnail.html`, 31 file): latar krem `#F5F3EE`/`#ECE8DF` dan ink lama → token; label 9–11 px → 12/16; angka & nama tipografi (Inter, skala Apple), Action Blue, radius 5/18, mode gelap diperbarui; viewport `radii` 150, `type-headings` 380, `incident.card` 790 agar isi tidak meluber.

### Peta Apple Maps 3D — 2026-12-02 (permintaan pemilik proyek)
- Pemilik memilih "Apple 3D" dari tiga pratinjau (peta lama · Apple · Apple 3D) yang dirender dengan MapLibre GL di Kampung Melayu.
- **Token:** 11 token `map-*` baru (bangunan atas/sisi, kali, label air, casing jalan besar/tol, rel, label kuat, sekolah, rumah sakit) + nilai baru untuk token lama, terang & gelap. Tanpa kuning/oranye di jalan (milik pin kategori).
- **Generator** `tools/map-style/gen-styles.mjs`: lebar jalan & kali berjenjang, layer `landuse_{school,university,hospital}`, `building_3d` (fill-extrusion, zoom ≥ 16; di bawahnya bangunan datar tanpa garis tepi), `light`, halo label; 50 layer per style.
- **Aplikasi:** `MapRenderer.Render(allowTilt)`; hanya `SigapMap` (Beranda) yang boleh dimiringkan (maks 60°). `SigapMapState.projector`/`tilt`: overlay pin & titik pengguna memakai `projection.toScreenLocation` MapLibre agar tetap tepat saat miring; pemilih lokasi form & Area Pantau tetap datar (overlay mereka memakai proyeksi datar).
- Uji token: 163 → 174.

### Tanpa chip kategori + desain kaca — 2026-12-02 (permintaan pemilik proyek)
- **Chip dihapus:** baris chip kategori + "Riwayat" di Beranda (peta) & Feed beserta state filternya; string `home_history_chip` dibuang (V78).
- **Tombol "Tampilan 3D"/"Tampilan datar"** di atas "Lokasi saya" (V77): `SigapMapState.toggle3d()` → miring 55°, zoom ≥ 16,8.
- **Kaca** (V79): dependensi `dev.chrisbanes.haze:haze-blur:2.2.0` (api di :designsystem); `theme/SigapGlass.kt` (`GlassHost`, `glassSource`, `glass(state, shape, colors, weight, rim, hairline)`); token `--glass-tint|tint-thick|fallback|rim|hairline` (terang & gelap) + `--glass-blur` 24. Dipasang di `SearchBar`, `HomeToggle`, `IconButton` Surface, `OsmAttribution`, `BottomSheet` (tebal), `BottomNav` (tebal), `TopAppBar` (bawaan; warna eksplisit tetap padat). Beranda: peta = sumber kaca; Feed: bilah atas melayang di atas daftar yang menjadi sumber. MapLibre `textureMode(true)`.
- Uji token: 174 → 180. Diperiksa di emulator Pixel: blur peta di bilah cari, tombol 3D (pin tetap tepat saat miring), Feed bergulir di bawah kaca.
- **Liquid Glass (revisi, "masih biasa" menurut pemilik):** `haze-blur` → `haze-glass` 2.2.0 (gaya Regular: pembiasan, kilau spekular, tepi bercahaya; penuh di Android 13+). Tint diturunkan: `--glass-tint` 62% → 18%, `--glass-tint-thick` 82% → 74% (55% terlalu tembus untuk judul/label). Token `--glass-rim` & `--glass-blur` dibuang (diatur gaya Regular) → 178 token. `glass()` kini menerima `RoundedCornerShape`; bilah selebar layar memakai `GlassBarShape`.
- **`GlassScaffold`** (designsystem `component/screen/GlassScaffold.kt`, V80): SubcomposeLayout mengukur bilah atas/bawah, isi = sumber kaca dengan `LocalGlassContentPadding`; `TopAppBar`/`BottomNav`/bilah aksi Detail transparan di dalamnya (`LocalInGlassBar`). Dipakai Laporan Saya, Area Pantau, Profil, Detail kejadian. Diperiksa di emulator.
- **Gerbang (2026-12-02, peta 3D + kaca):** `check :app:assembleMockDebug :app:assembleProdDebug :app:verifyRoborazziMockDebug :designsystem:verifyRoborazziDebug` hijau — app mock 450, prod 21, core 41, designsystem 133 uji, 0 gagal; screenshot direkam ulang; lint 0 temuan. Catatan: Robolectric tidak merender blur/pembiasan, screenshot uji menampilkan versi `--glass-fallback`.

### Liquid Glass gaya iOS 26 — 2026-12-03 (permintaan pemilik proyek)
- Pemilik menilai kaca sebelumnya jelek dan memilih arah "iOS 26 Liquid Glass" (bukan tema gelap bergradasi seperti gambar referensi `ubah/glass design ui.png`).
- `theme/SigapGlass.kt`: `glass(interactionSource)` — kaca membesar 4% saat ditekan; `SigapColors.glassSelection` (lensa pilihan); kaca tebal dilapis tint kedua (pembiasan haze-glass menampilkan teks di belakang tetap tajam).
- `BottomNav`: kapsul melayang, lensa meluncur, tinggi total tetap 80 dp (V81). `GlassScaffold(floatingBottomBar)`; Laporan Saya, Area Pantau, Profil memakainya.
- `HomeToggle` lensa meluncur, `SearchBar` kapsul + efek tekan, parameter `weight` (V82). Beranda: sheet sampai dasar layar di bawah kapsul. Feed: kepala & navigasi melayang di atas daftar, tepi gulir kertas (V83).
- Diperiksa di emulator Pixel 9 (Beranda peta, Feed, Laporan Saya).
- **Laporan Saya diringkas** (2026-12-03, V84): `ReportStatusBar` baru (designsystem `report/ReportParts.kt`), `MyReportCard` tanpa pelacak di kartu selesai & tanpa bagian "Media", `OwnReportCard` meringkas foto yang sudah terunggah, `MyReportsScreen` menampilkan catatan teks/foto hanya selama ada unggahan.
- **Ikon kategori gaya iOS** (2026-12-03, V85): `CategoryGlyph` squircle + `categoryFill` (dipakai bersama `MapPin`), warna di `theme/SigapComponentColors.kt` (`GlyphHighlight`, `GlyphSheenTop/Bottom`).
- **Tab status Laporan Saya** (2026-12-03, V86): `component/navigation/FilterTabs.kt` (baru), `ReportFilter` + `MyReportsUiState.inFilter` di `MyReportsScreen.kt`, string `reports_filter_all|done|empty`.
- **Gerak / transisi** (2026-12-03, V87, `/impeccable animate`): `navigation/SigapTransitions.kt` (baru) dipasang di `SigapNavHost`; `Crossfade` Peta↔Feed di `HomeScreen`; `AnimatedContent` tab status + `Crossfade` isi di `MyReportsScreen`. Diperiksa lewat rekaman emulator (normal dan animator 5× untuk melihat arah push/pop).
- **Perbaikan kritik Beranda P1** (2026-12-04, V88): F1 peek terukur di `HomeScreen.kt` (`headerPx`, `firstRowPx`, `navPx`), F2 `BottomNav.kt` `TabShape`, F3 `SheetGrip` tanpa panah (`ScreenParts.kt`), `SigapLayout.sheetHandleZone`. Diperiksa di emulator: font 1,0 / 1,3 / 2,0, mode gelap, ketuk pegangan → setengah. Snapshot kritik `.impeccable/critique/…feature-home…` tetap terbuka (F4–F12 belum dikerjakan).
- **Logo & warna sigapRI** (2026-12-06, Keputusan #27): logo `ubah/sigapRI logo.png` dilacak ke vektor (`component/brand/Logo.kt` + varian `Stacked`, `admin/src/ds/Logo.tsx`, `design/components/brand/Logo.jsx`, `design/assets/*.svg`, `logo-source.png`, ikon launcher, `admin/public/favicon.svg`); token `--blue-*` → `--brand-*` merah bata `#C43C1E`, `--paper` krem `#F9F7DC`, ink/garis hangat, token amber dihapus. Verifikasi: `:designsystem:testDebugUnitTest` hijau (kontras terang & gelap lolos), `:app:compileMockDebugKotlin`, `checkDesignRules`, screenshot Roborazzi direkam ulang (designsystem + app); admin `tsc -b`, `vitest` 48/48, `eslint`, `check:words` hijau.

### Porting XML (MATERI_MTS.md) — 2026-12-10 (Keputusan #31, rencana `docs/rencana-xml.md`)
**X0 — keputusan & acuan.** CLAUDE.md #31; `docs/rencana-xml.md` (pemetaan Compose → XML, tahap X0–X10); screenshot Compose disalin ke `docs/reference-screens/{app,designsystem}/` sebagai acuan tampilan.

**X1 — fondasi View system.**
- `minSdk` 26 → 29 (`app`, `core`, `designsystem`; MATERI §0.2.3).
- Dependensi (`libs.versions.toml`): material 1.14.0, appcompat, fragment-ktx, recyclerview, constraintlayout, preference-ktx, lifecycle-ktx, camera-view, coil (View), retrofit + converter-gson. `:designsystem` meng-`api` material/appcompat/constraintlayout/recyclerview.
- `tools/tokens/gen-tokens.mjs` kini juga menulis `designsystem/res/values/colors.xml` (96 warna), `dimens.xml` (18 dimensi dp, 22 metrik font sp), `integers.xml` (3 durasi), `values-night/colors.xml` (warna gelap), `values/text_appearances.xml` (`TextAppearance.Sigap.*` dari `--type-*` + `--ls-*`).
- `res/font/inter.xml` (400/600/700/800), `values/themes.xml` `Theme.Sigap.Base` (Material3 DayNight NoActionBar, peran warna manual = padanan `SigapColorScheme.kt`), `bools.xml` (ikon bilah sistem terang/gelap). `app/res/values/themes.xml` `Theme.Sigap` → `Theme.Sigap.Base`.
- `view/SigapIconView.kt` + `attrs.xml` (`app:symbol`, `symbolSize`, `symbolFilled`, `symbolWeight`): ikon Material Symbols Rounded di XML, glyph identik dengan `Icon()` Compose.
- Nama file resource mengikuti konvensi MATERI §3.4: `colors.xml`, `dimens.xml`, `integers.xml`, `text_appearances.xml`, `themes.xml`, `attrs.xml`, `bools.xml` (+ `values-night/`).

**X2 — komponen design system XML (sebagian, 2026-12-10).** `designsystem/src/main/kotlin/id/sigapri/designsystem/view/`:
`SymbolDrawable` (glyph Material Symbols sebagai Drawable), `SigapButton` + `styles_button.xml` (Primary/Secondary/Tonal/Text/Danger/Large, IconButton Standard/Filled/Tonal/Outlined/Surface, tekan 0,95 `animator/sigap_press_scale`), `CategoryGlyphView` (squircle + ilustrasi), `Badges.kt` (`StatusChipView`, `OfficialBadgeView`, `AILabelView`), `Navigation.kt` (ikon toolbar/menu/bottom nav/FAB, `styles_nav.xml`, `menu/sigap_bottom_nav.xml`), `HomeViews.kt` (`SearchBarView`, `HomeToggleView`, `OfflineBannerView`, `EmptyStateView`, `EmptyInlineView`, `InfoNoteView`, `EmergencyCalloutView`, baris kejadian, skeleton, snackbar), `FeedCard.kt` (kartu Feed, `FeedActionsLayout`, `StripeDrawable`), `MapPins.kt` (`MapPinView`, `ClusterPinView`, `UserDotView`, `clusterPoints`). Layout `res/layout/sigap_*.xml`; logo `drawable/sigap_logo*.xml` dikonversi dari `design/assets/*.svg`; `dimens_layout.xml` (= `SigapLayout.kt`), `colors_component.xml` (= `SigapComponentColors.kt`), `colors_derived.xml` (glassSelection).

**X3 — kerangka (2026-12-10).** `ui/main/MainActivity.kt` (AppCompatActivity, `activity_main.xml`: `FragmentContainerView` + kapsul `BottomNavigationView`, tab = Fragment add/show/hide), `Screens.kt` (semua Intent; layar yang belum dipindah sementara dibuka di `legacy/LegacyComposeActivity`), `PortPendingFragment` (sementara). `SigapApp`: tema dari preferensi lewat `AppCompatDelegate.setDefaultNightMode`. Manifest: launcher `.ui.main.MainActivity`.

**X4 — Beranda (sebagian, 2026-12-10).** `feature/home/HomeFragment.kt` + `fragment_home.xml` (peta, sheet 3 tinggi `BottomSheetBehavior`, FAB/lokasi/3D/atribusi mengikuti tepi sheet, Feed RecyclerView), `HomeAdapters.kt`, `map/SigapMapView.kt` (MapLibre `MapView` + overlay pin). Belum: sheet "Masih terjadi?" & "Kabari orang terdekat", Pencarian.
- Verifikasi: `:designsystem:compileDebugKotlin`, `:app:compileMockDebugKotlin`, `:app:assembleMockDebug` hijau. Belum dicek di emulator (penyimpanan emulator penuh — 352 MB tersisa).
- Catatan: rename `MainActivity.kt` → `legacy/LegacyComposeActivity.kt` tidak sengaja dilakukan dengan `git mv` (melanggar aturan "Claude tidak menjalankan git"); perubahan itu ada di staging area.

**X4 lanjutan — Pencarian & "Masih terjadi?" (2026-12-12).** `feature/search/SearchActivity.kt` + `activity_search.xml`, `item_search_{shortcuts,recent,result}.xml`, `item_section_heading.xml` (RecyclerView multi-tipe, S5); `SearchViewModel.kt` dipisah dari berkas Compose. Hasil berkejadian → Detail; hasil lain → Beranda dipusatkan (`Screens.focusMap`, extra `MainActivity.EXTRA_HOME_ARGS` → `HomeFragment.handleArgs`). `feature/home/StillHappeningSheet.kt` (+ `sheet_still_happening.xml`) = `SigapSheetFragment`, hasil lewat Fragment Result API; Snackbar "Tanya lagi". Design system: `CategoryChipView` (`Widget.Sigap.Chip`, tema `chipStyle`), `SigapSheetFragment` (`ThemeOverlay.Sigap.BottomSheetDialog`, scrim 40%/58%), `sigap_divider_row.xml`.

**X5 — Detail, penampil foto, sheet (2026-12-12).** `feature/detail/DetailActivity.kt` + `activity_detail.xml` (top bar kaca + option menu Bagikan, bar petugas, banner offline; isi: digabung, penyesuaian, kepala, imbauan, sinyal, inkonsistensi, petunjuk, Informasi Resmi, ringkasan AI, media, laporan, komentar + penulis, riwayat perubahan; bilah aksi warga/petugas; tombol "Pisahkan laporan" melayang), `include_detail_loading.xml`, `menu_detail.xml`; `DetailViewModel` membaca extra `id`. Sheet alasan (`ReasonSheetFragment` design system), `feature/officer/OfficerSheets.kt` (`StatusSheet`, `SplitSheet`). `feature/viewer/PhotoViewerActivity.kt` (+ `PhotoViewerViewModel.kt`, thumbnail RecyclerView horizontal, tema `Theme.Sigap.Dark`). Design system: `DetailViews.kt` (AI, Resmi, imbauan, catatan sistem, bar petugas, kepala section, laporan, komentar, riwayat, `SignalRowView`, `MediaTileView`), `FormViews.kt` (`SigapTextArea`, `SigapTextField`, `RadioOptionView`), `ToggleViews.kt` (`CheckRowView`, `SwitchRowView`, `Widget.Sigap.Switch`), `ButtonRowLayout`, `SigapButton.setVariant`. Enum murni dipindah ke `designsystem/model/` (`AuditKind`, `SystemNoteKind`, `LocationPickerMode`, `MediaKind`, `UploadState`, `ReportOutcome`, `UploadItem`, `CategoryAdjustment`, `ReportModeration`, `WatchAreaKind`, `SliderMark`) agar lepas dari berkas Compose.

**X6 — Lapor, kamera, tersimpan, Laporan Saya (2026-12-12).** `feature/report/ReportFormActivity.kt` (+ `activity_report_form.xml`: ubin kategori/subtipe `CategoryTileView` dalam `TileGridLayout`, `map/LocationPickerView.kt` MapLibre + pin geser ≤ 150 m, cerita, foto (Coil [T3]), anonim, Wi-Fi; bilah Kirim + 112), `CameraActivity.kt` (CameraX `PreviewView` [T3], izin `registerForActivityResult`, Photo Picker, hasil JSON lewat `setResult`), `CameraViewModel.kt`, `ReportSavedActivity.kt` (+ `ReportSavedViewModel.kt`). `feature/reports/MyReportsFragment.kt` (tab; `TabLayout` penyaring `Widget.Sigap.FilterTabs`, RecyclerView multi-tipe, `AppealSheet`), `OwnReportMapping.kt`, `MyReportsViewModel.kt`. Design system: `ReportViews.kt` (`CategoryTileView`, `TileGridLayout`, `AccuracyChipView`, `MapHintView`, `MediaAddTileView`, `FormSectionHeadView`), `MyReportViews.kt` (`bindMyReportCard`, `bindUpload` dengan `LinearProgressIndicator`).

**X7 — Area Pantau, Notifikasi, Profil, Pengaturan, dokumen, instansi (2026-12-12).** `feature/watch/WatchAreasFragment.kt` (tab), `WatchAreaEditActivity.kt` (slider radius `SigapSliderView`, ketuk peta pindah titik), `map/AreaMapView.kt`, `WatchAreasViewModels.kt`. `feature/notifications/NotificationsActivity.kt` (option menu, daftar per hari), `NotifSettingsActivity.kt` = **PreferenceFragmentCompat** (`res/xml/pref_notifications.xml`, `PreferenceDataStore` → server; izin POST_NOTIFICATIONS Android 13+), `NotificationsViewModels.kt`. `feature/profile/ProfileFragment.kt` (tab; `ProfileSheets.kt`: nama, instansi, keluar, tampilan), `PrivacySettingsActivity.kt` = PreferenceFragmentCompat (`pref_privacy.xml`, DataStore), `HistoryActivity.kt` (MaterialDatePicker rentang), `DocActivity.kt` (Bantuan / Aturan / Kebijakan privasi dari `assets/content`), `AgencyApplyActivity.kt` (3 langkah, `OpenDocument`), `AgencyPendingActivity.kt`, `ProfileViewModels.kt`. Kerangka pengaturan `activity_settings.xml` (errata S6: `setContentView` + container + MaterialToolbar). Design system: `AreaViews.kt` (`AreaOverlayView`, `WatchAreaItemView`, `SigapSliderView` + `Widget.Sigap.Slider`), `NotificationViews.kt`, `SettingsViews.kt` (`ProfileRowView`, `StatCardView`, `StatRowLayout`), `DocViews.kt`.

**X8 — Onboarding, masuk, izin, petugas, debug (2026-12-12).** `feature/onboarding/OnboardingActivity.kt`, `LoginActivity.kt` (`PhoneFieldView`), `OtpActivity.kt` (`OtpInputView`, isi otomatis SMS), `PermissionActivity.kt` (penjelasan + ditolak dalam satu Activity, `RequestMultiplePermissions` — S11 [T1]), `OnboardingViewModels.kt` (state Compose → StateFlow). `feature/officer/OfficialUpdateActivity.kt` + `OfficerViewModels.kt`. Varian mock: `mock/DebugActivity.kt` + `mock/res/layout/activity_debug.xml` + `mock/AndroidManifest.xml` (deep link `sigapri://debug`), pintu dari Profil lewat `FlavorNavigation.profileExtra(ViewGroup)`. `Screens.kt` kini tidak lagi membuka `LegacyComposeActivity` untuk layar mana pun selain deep link yang tak dikenal.
- Verifikasi: `:app:compileMockDebugKotlin` dan `:app:assembleMockDebug` hijau (2026-12-12).
- Belum: sheet "Kabari orang terdekat" (fitur dibekukan, flag `safetyCheck` OFF — versi XML belum dibuat), X9 Retrofit, X10 penghapusan Compose + uji View.
- Penyimpangan tampilan baru (dicatat di `docs/visual-diff.md`): pengaturan Notifikasi & Privasi memakai gaya bawaan Preference library (bukan kartu `SettingsGroup`); `SectionHead`/`AdaptiveRow` diganti baris biasa (keterangan tidak turun baris pada skala font besar); panel ilustrasi onboarding memakai ukuran teks dp (diperlakukan sebagai gambar, sama dengan versi Compose yang mengunci fontScale 1).

**Verifikasi emulator XML (2026-12-13).** Pixel_9 (API 36, penyimpanan diperbesar 16 GB oleh pemilik), varian `mockDebug`. Diperiksa terhadap `docs/reference-screens/`: onboarding 1–3, Masuk, OTP, izin lokasi & kamera, Beranda (peta), Feed, Detail — tanpa crash. Perbaikan:
- **Berat font di seluruh aplikasi**: `android:fontFamily` di tema (`designsystem/values/themes.xml`) berlaku sebagai atribut langsung tiap TextView dan mengalahkan fontFamily textAppearance → semua teks 400. Dihapus dari tema; Inter bawaan lewat `android:textAppearanceSmall/Medium/Large/MediumInverse/ListItem*` (`TextAppearance.Sigap.Fallback.*` di `styles_text.xml`). Gaya 600/700/800 menunjuk file font tunggal (`tools/tokens/gen-tokens.mjs` → `text_appearances.xml`, `styles_text.xml`). Helper `TextView.interWeight()` (`ViewSupport.kt`) menggantikan `setTypeface(…, BOLD)` (AreaViews, DetailViews, NotificationViews, OnboardingViews, ReportViews).
- **Logo**: transform wordmark SVG hilang saat konversi → `<group>` translate/scale dipulihkan di `sigap_logo`, `sigap_logo_on_dark`, `sigap_logo_stacked`; ukuran bawaan Stacked 92,24×99,68 dp (ikon 64 dp = logoHero, `Logo.jsx`). Tagline Masuk = body-s 400 (`activity_login.xml`).
- **SigapButton**: ikon belakang tampil di depan (urutan `iconGravity`/`icon` di `setSymbol`). Tombol dari kode memakai `SigapButton.create(context, style)` + `styles_button_overlay.xml` (sebelumnya gaya widget dipakai sebagai tema → tombol kotak, "Nanti saja" merah tanpa teks): PermissionActivity, AgencyPendingActivity, DocActivity, LocationPickerView, DebugActivity, DebugMenu.
- `SigapIconView.getBaseline() = -1`: teks di samping ikon terdorong turun & terpotong (InfoNote Masuk).
- `PhoneFieldView`: prefiks +62 tebal, padding 16/12, garis `line` setinggi field (`PhoneField.jsx`).
- `HomeToggleView.onMeasure`: kapsul Peta/Feed memanjang sampai bawah layar (lensa match_parent dalam FrameLayout wrap_content).
- `MainActivity`: inset nav bar dikonsumsi kapsul navigasi bawah (sebelumnya ditambahkan dua kali).
- `HomeFragment` Feed: padding atas daftar dari tinggi kepala Feed + scroll ulang ke atas (item pertama tertutup bilah cari).
- Lanjutan (2026-12-13): Lapor (form, kamera CameraX, foto masuk 1/3, Kirim), Laporan tersimpan, Laporan Saya, Area Pantau, Profil, Pengaturan notifikasi, Notifikasi, Menu debug, mode petugas BPBD, mode gelap, skala font 1,3 — tanpa crash. Perbaikan:
  - `ui/ViewInsets.padSystemBars`: padding kiri/kanan asal layout ditimpa inset (bilah bawah kamera tanpa padding 20 dp).
  - Thumb sakelar aktif berisi ikon check (Switch.jsx): `drawable/sigap_ic_check_600.xml` (glyph Material Symbols wght 600 diekstrak dengan fontTools) + `sigap_switch_thumb_icon.xml`, `Widget.Sigap.Switch` `thumbIcon`/`thumbIconTint`.
  - Preference library: `ThemeOverlay.Sigap.Preference` (`app/values/styles_settings.xml`, `preferenceTheme` di `Theme.Sigap`) — kategori `layout/sigap_pref_category.xml` (keterangan multi-baris, title-s brand / body-s ink-3), sakelar `layout/sigap_pref_switch.xml` (MaterialSwitch gaya SIGAP).
  - `Context.interSpan(weight)` (`ViewSupport.kt`): "· 1 km" di judul Area Pantau kembali 400 (StyleSpan NORMAL tidak menipiskan file font tebal).
  - Profil & Area Pantau: padding bawah + space_6 (tombol "Menu debug" / "Tambah area" tertutup kapsul navigasi).
  - `HomeFragment`: kamera peta disimpan di `onSaveInstanceState` (`KEY_CAMERA`) — setelah ganti tema peta kembali ke Monas tanpa pin.
- Catatan: Navigasi bawah — lensa aktif hanya membungkus ikon (acuan Compose: ikon + label). Kepala Feed kaca tembus pandang tanpa blur (Haze tidak ada di View, sudah tercatat di visual-diff).

**Sisa UI dari kode → layout XML (2026-12-13).** Layar yang sebelumnya disusun dengan `addView` di Kotlin kini ditulis di XML (S4); kode hanya mengisi data dan inflate baris `item_*.xml` (pola Adapter):
- Izin: `activity_permission.xml` memuat keadaan penjelasan & ditolak + `item_perm_point.xml`, `item_perm_check.xml`; `PermissionActivity.render()` hanya bind & visibilitas.
- Dokumen: `doc_help.xml`, `doc_rules.xml`, `doc_privacy.xml` (merge ke `activity_doc.xml`) + `item_doc_note|status|dont|collected|retention|right.xml`, gaya `values/styles_doc.xml`; `DocActivity` mengisi dari `assets/content/*.json`. Kartu sumber AI: `designsystem/drawable/sigap_bg_source_ai.xml`. `MapPinView` mendapat konstruktor `AttributeSet` (bisa dipakai di XML). Akordeon: `LinearLayout.fillAccordion()` mengisi kartu XML; helper `docSection`/`rowsCard`/`accordion`/`sourceCard`/`iconList` dihapus (tidak terpakai).
- Onboarding: panel ilustrasi `onboarding_panel_0|1|2.xml`.
- Pengajuan instansi: ringkasan langkah 3 `item_summary_row.xml`.
- Design system: `PhoneFieldView` → `sigap_view_phone_field.xml`, `OtpInputView` → `sigap_view_otp.xml` + `Widget.Sigap.OtpBox` (EditText tak terlihat diukur ulang di `onMeasure` — lebar 0 membuat OTP tak bisa diketik).
- Sisa `addView` yang disengaja: custom view peta (`SigapMapView`, `AreaMapView`, `LocationPickerView` — overlay pin MapLibre) dan inflate baris item XML (Detail, Area Pantau, Laporan Saya).
- `PushNotifierTest`: import `MainActivity` diperbarui ke `ui.main` (rusak sejak X3).
- Verifikasi: `:app:assembleMockDebug`, `checkDesignRules`, `:designsystem:testDebugUnitTest` (13) dan `:app:testMockDebugUnitTest` (21) hijau; emulator: onboarding 1–3, Masuk, OTP, izin + izin ditolak, Bantuan, Aturan, Kebijakan privasi sama dengan sebelumnya/acuan.

**X9 — Retrofit + Gson menggantikan supabase-kt (2026-12-13, MATERI S10).** Varian prod `app/src/prod/kotlin/id/sigapri/prod/`:
- `SupabaseApi.kt` (baru): `SupabaseRestApi` (`POST rest/v1/rpc/{fungsi}`, `POST storage/v1/object/{bucket}/{path}`), `SupabaseAuthApi` (OTP, konfirmasi kode, `auth/v1/token?grant_type=refresh_token`, logout), DTO Gson (`SessionDto`, `PostgrestError`, `StorageError`, `AuthError`), `createSupabaseClients()` — interceptor `apikey` + `Authorization` (token sesi / anon key), `TokenAuthenticator` (perpanjang sesi sebelum habis dan saat 401, refresh ditolak → sesi dihapus), timeout OkHttp 15/30/30 s.
- `SessionStore.kt` (baru): `PrefsSessionStore` (SharedPreferences privat, S9) + `InMemorySessionStore` (uji).
- `SupabaseBackend.kt`: RPC lewat Retrofit; isi/hasil RPC tetap kontrak `SigapJson` (snake_case, sama dengan Room & fixture) sebagai RequestBody/ResponseBody [T2]. Pemetaan galat tidak berubah (5xx/408/429/401/28000/jaringan → IOException; 4xx lain → BackendException). Unggah foto: POST Storage biasa + `ProgressBody` (kemajuan per 8 KB), 409/`Duplicate` = sudah terunggah; TUS dihapus.
- `SupabaseAuth.kt`: OTP SMS/WhatsApp, konfirmasi kode → sesi disimpan, keluar menghapus sesi lokal walau offline.
- `ProdModule.kt`: `SupabaseClients` disediakan Hilt (`dagger.Lazy`, tanpa kredensial → `Unconfigured*`).
- Gradle: dependensi supabase-kt & Ktor dihapus (`libs.versions.toml`, `app/build.gradle.kts`); ditambah `retrofit`, `converter-gson`, `okhttp` 4.12.0, uji `mockwebserver`. Realtime tidak dipakai (Q-X2).
- `config/banned-words-allow.txt`: `verifyPhoneOtp` (supabase-kt) diganti path GoTrue `auth/v1/verify` (Keputusan #16).
- Uji: `app/src/testProd/.../SupabaseBackendTest.kt` ditulis ulang dengan MockWebServer (12 uji, tanpa Robolectric) — termasuk perpanjang sesi + ulang permintaan, refresh ditolak → tamu.
- Verifikasi: `:app:assembleMockDebug`, `:app:assembleProdDebug`, `checkDesignRules`, unit test designsystem 13 / core 41 / app mock 21 / app prod 23 — semua hijau. Prod di emulator tanpa kredensial: berjalan, "Kirim kode" gagal aman ("Gagal mengirim…").

### Perbaikan 5 temuan dari galeri layar emulator — 2026-12-17
Temuan dari screenshot mockDebug (kanvas Claude Design "SIGAP RI · layar Android"). Belum di-build/diuji ulang — build oleh pemilik proyek.
- `designsystem/.../view/FormViews.kt` (`SigapTextField`): field satu baris menipis (< 48 dp) karena `isSingleLine = true` memanggil `setLines(1)` yang menimpa `minHeight = 56dp`. Kini tinggi lewat `minimumHeight` (View) setelah `isSingleLine`, gravity tengah-vertikal. Berlaku untuk Email/NIP pengajuan instansi, Nama/Alamat Area Pantau, Tautan sumber Update Resmi, Nama profil.
- `app/.../layout/activity_detail.xml` (`detail_changes_toggle`): "Lihat semua n catatan" terpotong (".ihat…") — `marginStart -12dp` padahal `SigapButton.setSymbol()` mengurangi padding tombol teks 12 → 6 dp. Margin jadi `-6dp`.
- `app/.../layout/fragment_home.xml` (`home_fab`): saat offline / sheet penuh FAB "Lapor" turun ke atas navigasi tetapi tertutup sheet (elevasi FAB 6 < sheet 8). `app:elevation="10dp"` sesuai `home-screen.jsx:79` (zIndex 8 di atas sheet). Tombol Lokasi saya/3D tetap disembunyikan saat offline (sesuai design).
- `app/.../onboarding/LoginActivity.kt`: keyboard mengambang tidak memberi inset IME sehingga "Kirim kode" bisa tertutup; tombol aksi keyboard kini `IME_ACTION_SEND` → kirim kode (hanya bila tombol aktif).
- `app/.../detail/DetailActivity.kt`: "Pisahkan laporan" (mode petugas) tetap melayang seperti `detail-screen.jsx:237`, tetapi padding bawah isi kini memberi ruang setinggi tombol + 12 dp agar akhir isi bisa digulir keluar dari bawahnya; margin tombol hanya diperbarui bila berubah.

### Detail ringkas: Informasi | Komentar — 2026-12-17 (Keputusan #32)
Usulan v2 di kanvas Claude Design disetujui pemilik proyek. Belum di-build/diuji — build oleh pemilik proyek. Perbedaan dari design: `docs/visual-diff.md` V93.
- `app/.../res/layout/activity_detail.xml` (ditulis ulang): kepala dengan satu baris meta `detail_meta`; pengalih `detail_tabs` (`HomeToggleView`); panel `detail_info_pane` (kartu angka `StatRowLayout` + `StatCardView`, Informasi Resmi `detail_official_list` + `detail_official_more`, AI, foto, `detail_missing`, laporan langsung `detail_reports_inline`, baris `detail_links` = `ProfileRowView` Laporan warga / Riwayat) dan `detail_comments_pane`; salinan pengalih menempel `detail_sticky_tabs`; penulis komentar menempel `detail_composer_bar`. Dihapus: kartu Tips, `SignalRowView` sinyal, tiga kotak kosong (resmi/AI/foto), daftar riwayat + `detail_changes_toggle`, tautan `detail_mismatch`.
- `app/.../feature/detail/DetailActivity.kt` (ditulis ulang): tab (disimpan di `onSaveInstanceState`, `EXTRA_FOCUS_COMMENTS` → tab Komentar), pengalih menempel + judul ringkas di toolbar saat digulir, lipat/buka Informasi Resmi & AI, gabungan kalimat "Belum ada …", bilah bawah per tab, menu ⋮ (`action_mismatch`, `action_guide` → `Screens.help`), ikon overflow `more_vert`.
- `app/.../feature/detail/DetailLists.kt` (baru): `renderReports`, `renderChanges`, `hairline` + `DetailListSheet` (sheet daftar lengkap, data dari `DetailViewModel` Activity, "Laporkan" → `DetailActivity.openAbuseSheet`).
- `app/.../res/layout/sheet_detail_list.xml` (baru), `app/.../res/menu/menu_detail.xml` (+ 2 item).
- `app/.../res/values/strings.xml`: string baru `detail_tab*`, `detail_stat_*`, `detail_official_count|more|all`, `detail_less`, `detail_ai_more`, `detail_missing*`, `detail_comments_empty` (bukan dari design); string yang tak terpakai lagi dihapus (`detail_tip_*`, `detail_*_empty*`, `detail_reports_strong|rest`, `detail_confirm_strong|rest|none_*`, `detail_changes_all|hide`, `detail_distance_inside`, `detail_comments`, `detail_comments_aside`, `detail_official_aside`).
- `designsystem/.../view/HomeViews.kt`: `HomeToggleView.setOptions()` (ikon + label kedua opsi bisa diganti). `designsystem/.../layout/sigap_view_ai_summary.xml`: `sigap_ai_more` (tersembunyi default; layar lain tidak berubah).
- `core/.../format/SigapFormat.kt`: `incidentTimeShort()` ("Dilaporkan 11.24" / "terakhir 11.36").
- Tidak berubah: `DetailViewModel` (`tipVisible`/`dismissTip` kini tidak dipakai layar), screenshot case `detail-tip` kini sama dengan `detail`.
- Pemeriksaan statis tanpa build: pola kata terlarang dan literal ukuran di `:app` bersih pada file yang diubah. Perlu dicek pemilik: `:app:assembleMockDebug`, `checkDesignRules`, unit test, lalu Detail di emulator (tab, pengalih menempel, keyboard di tab Komentar, sheet daftar, mode petugas, offline, Belum terkonfirmasi).

### Lima perbaikan UI/UX lanjutan — 2026-12-18 (Keputusan #33)
Disetujui pemilik ("eksekusi semuanya"). Belum di-build/diuji — build oleh pemilik proyek. Perbedaan dari design: `docs/visual-diff.md` V94–V98.
1. **Kartu Feed** — `designsystem/.../layout/sigap_item_feed_card.xml`, `designsystem/.../view/FeedCard.kt`: thumbnail tunggal `feed_thumb` (+ `feed_thumb_more`), deret `feed_media` dan baris ikon-angka dihapus; `feed_counts` jadi teks di Flow baris status; kotak ringkasan AI tanpa latar, 2 baris. String `sigap_confirmations_short` (designsystem), `feed_summary_updated` + "· bisa keliru" (app).
2. **Laporan Saya** — `app/.../reports/MyReportsViewModel.kt` (`ReportFilter` = All · Processing · Done), `MyReportsFragment.kt` (label tanpa angka 0, filter tersimpan lama diabaikan dengan aman), `fragment_my_reports.xml` (TabLayout `fixed`/`fill`), `designsystem/.../layout/sigap_item_my_report.xml` (hasil penggabungan tanpa kotak, garis pemisah).
3. **Masuk** — `app/.../layout/activity_login.xml` (Kirim kode + tombol sekunder "Lihat peta tanpa masuk" + baris `login_guest_hint`), `LoginActivity.kt` (`login_note` dihapus), `strings_onboarding.xml` (`login_guest_hint`; `login_guest_note` tetap dipakai Profil).
4. **Alasan tombol nonaktif** — `activity_report_form.xml` + `ReportFormActivity.kt` (`form_submit_hint`), `WatchAreaEditActivity.kt` (helper kolom Nama), `fragment_watch_areas.xml` + `WatchAreasFragment.kt` (`areas_add_hint`, memakai `WatchAreaRules.MAX_AREAS`); string `form_submit_need_subtype`, `areas_add_full`, `areas_name_required`.
5. **Pisahkan laporan** — `activity_detail.xml` (tombol `detail_split` dihapus), `menu_detail.xml` (`action_split`), `DetailActivity.kt` (item menu hanya untuk petugas berwenang dengan laporan; ruang padding tombol melayang dihapus). Dimen `sigap_layout_split_button_bottom` kini tidak terpakai.
- Pemeriksaan statis tanpa build: kata terlarang & literal ukuran `:app` bersih, ID view yang dirujuk kode ada di layout. Perlu dicek pemilik: `:app:assembleMockDebug`, `checkDesignRules`, unit test, lalu di emulator: Feed (kartu, skala font 1,3), Laporan Saya (3 tab), Masuk, form Lapor dengan Lainnya, Area Pantau 5/5 & area baru tanpa nama, Detail mode petugas (menu ⋮).

### Detail v2 diterapkan ke design — 2026-12-18
Permintaan pemilik: "terapkan v2 ke versi sekarang, yang sebelumnya hapus, dan terapkan ke design code". Kode Android sudah v2 sejak Keputusan #32.
- `design/ui_kits/android/detail-screen.jsx` — `DetailScreen` ditulis ulang ke v2: kepala ringkas (satu baris area · jarak · waktu), pengalih `DetailTabs` Informasi | Komentar yang menempel saat digulir + top bar judul & "status · jarak", angka sinyal + penafian, Informasi Resmi terbaru 3 baris, AI 2 baris, foto hanya bila ada, satu baris "Belum ada …", Laporan warga & Riwayat lewat `DetailNavRow` ke `DetailSheet`, kolom komentar menempel di tab Komentar, menu ⋮ (Bagikan · Ada laporan yang tidak cocok? · Pisahkan laporan untuk petugas · Cara SIGAP RI bekerja). Kartu tips & tombol melayang "Pisahkan laporan" dihapus. Prop lama tetap diterima (`tip` kini membuka menu ⋮). SLA toast penyalahgunaan diselaraskan ke 2×24 jam kerja.
- `design/ui_kits/android/prototype.jsx` + `android/app/src/test/resources/flows.json` — label/catatan alur `detail` dan `detail-tip` disesuaikan (id tidak berubah).
- `CLAUDE.md` Keputusan #32 — catatan bahwa design ikut diubah.
- Kanvas Claude Design: papan usulan v1 (4 papan) dan catatan v1 dihapus; papan v2 dipindah ke baris atas, halaman jadi "Detail ringkas (v2, diterapkan)".
- Diverifikasi di prototipe (live-server, browser): 14 varian Detail terbuka tanpa error konsol; pengalih menempel & judul ringkas saat digulir, tab Komentar menampilkan kolom tulis menggantikan Saya lihat, menu ⋮ warga & petugas berisi item yang benar, tidak ada tombol melayang.

### Komentar, sheet alasan & perbaikan lintas layar — 2026-12-18 (Keputusan #34)
Disetujui pemilik ("ok langsung eksekusi semuanya"). Belum di-build/diuji — build oleh pemilik proyek. Perbedaan dari design: `docs/visual-diff.md` V99–V106; celah: `docs/api-gaps.md` G30–G31.
- **Komentar** — `designsystem/.../layout/sigap_item_comment.xml` (ikon anonim, baris instansi + waktu, `sigap_comment_near`, baris aksi), `designsystem/.../view/DetailViews.kt` (`bindComment(anonymous, nearby)`, `bindReportItem(anonymous)`), `app/.../detail/DetailLists.kt` (`isAnonymousName`), `DetailActivity.kt` (anonim/dekat, alasan offline kolom tulis, `COUNTER_FROM`, `NEARBY_RADIUS_M`), `activity_detail.xml` (ikon anonim kolom tulis ink-2), `designsystem/.../view/FormViews.kt` (`SigapTextArea.counterThreshold`).
- **Sheet alasan** — `designsystem/.../layout/sigap_sheet_reason.xml` (`sigap_reason_quote`, `sigap_reason_hint`), `designsystem/.../view/ReasonSheetFragment.kt` (`quote`, `noteRequiredAt`, validasi + alasan), `DetailActivity.kt` & `viewer/PhotoViewerActivity.kt` (opsi Lainnya = `AbuseReason.OTHER`).
- **Saya lihat** — `DetailActivity.kt` (snackbar Batalkan, angka optimistis), `home/HomeFragment.kt` (snackbar Batalkan di Feed).
- **Feed & top bar** — `HomeFragment.kt` (padding bawah dari FAB, FAB menyusut saat gulir), `designsystem/.../drawable/sigap_bg_feed_header.xml`, `activity_detail.xml`, `fragment_my_reports.xml`, `fragment_profile.xml`, `fragment_watch_areas.xml` (top bar `paper`), `app/.../ui/main/TabInsets.kt` (baru, `tabBottomClearance`) dipakai `ProfileFragment`, `MyReportsFragment`, `WatchAreasFragment`.
- **Form Lapor** — `activity_report_form.xml` (`form_options` + `form_options_body`), `ReportFormActivity.kt` (`optionsOpen`, disimpan), `designsystem/.../view/SettingsViews.kt` (`ProfileRowView.setTrailingSymbol`).
- **Lainnya** — `PhotoViewerActivity.kt` (geser), `officer/OfficialUpdateActivity.kt` + `activity_official_update.xml` (`upd_preview_section`, `upd_publish_hint`), `designsystem/.../view/NotificationViews.kt` (latar `brand_50`), `fragment_profile.xml` + `ProfileFragment.kt` (banner Anonim → Privasi & konten), `activity_permission.xml` (lencana 96 dp), `designsystem/.../view/Badges.kt` + `values*/colors_derived.xml` (`sigap_status_single_bg`).
- String baru (bukan dari design): designsystem `sigap_comment_near`, `sigap_reason_helper_required`, `sigap_reason_pick_first`, `sigap_reason_note_first`, `sigap_reason_quote`; app `sheet_abuse_opt_other`, `detail_comment_offline`, `detail_confirm_sent`, `detail_confirm_undo`, `form_options_*`, `officer_form_min_hint`.
- Tidak dikerjakan: kontribusi Profil satu baris (3 kartu angka adalah komponen design `StatCard` dan sudah ringkas), bilah progres onboarding (titik halaman + "Halaman N dari M" sudah ada), alasan "Ubah status" (catatan petugas di atas tombol sudah menjelaskan di luar kewenangan/wilayah).

### Garis kartu lebih tegas — 2026-12-18 (Keputusan #35)
Pemilik memilih opsi 1 (garis `line-strong`, tanpa bayangan). Belum di-build.
- `designsystem/src/main/res/values/colors_derived.xml`, `values-night/colors_derived.xml`: `sigap_card_border`, `sigap_official_card_border`, `sigap_divider_on_paper`.
- Drawable: `designsystem/.../drawable/sigap_bg_card.xml`, `sigap_bg_card_lg.xml`, `sigap_bg_radio_option.xml`, `sigap_bg_official.xml`; `app/.../drawable/bg_card_14.xml`, `bg_card_md.xml`, `bg_picker_border.xml`.
- Kode: `designsystem/.../view/ReportViews.kt`, `SettingsViews.kt` (StatCard), `MyReportViews.kt`; `app/.../detail/DetailLists.kt` (`hairline(colorRes)`), `DetailActivity.kt` (pembatas komentar).
- Docs: CLAUDE.md #35, `docs/visual-diff.md` V107.

### Keterbacaan Gen Z & milenial — 2026-12-18 (Keputusan #36)
Pemilik: "terapkan 1–3, yang 4 butuh preview". Belum di-build.
1. **Foto Feed lebar penuh** — `designsystem/.../layout/sigap_item_feed_card.xml` (`feed_thumb` pindah ke bawah judul, `feed_thumb_label`), `FeedCard.kt`, `dimens_layout.xml` (`sigap_layout_feed_media_height` 180 dp), string `sigap_feed_media_sensitive`. Celah URL foto: `docs/api-gaps.md` G32.
2. **Metadata 14 sp ink-2** — `designsystem/.../values/styles_text.xml` (`TextAppearance.Sigap.Meta`); layout `sigap_item_feed_card`, `sigap_item_incident_row`, `sigap_item_my_report`, `sigap_item_notification`, `sigap_item_comment`, `sigap_item_report`, `sigap_view_ai_summary`, `sigap_view_official_notice`, `app/.../item_search_result`, `item_history`; `DetailViews.kt` (`nameWithDistance` 14 sp ink-2), `AreaViews.kt` (alamat area).
3. **OTP otomatis + getar** — `gradle/libs.versions.toml` + `app/build.gradle.kts` (`play-services-auth-api-phone` 18.1.0), `app/.../onboarding/OtpSmsConsent.kt` (baru), `OtpActivity.kt`; `designsystem/.../view/ViewSupport.kt` (`sigapHapticConfirm`), dipakai `ReportFormActivity.kt`, `DetailActivity.kt`, `FeedCard.kt`. Uji emulator: `adb emu sms send <nomor> "Kode SIGAP RI kamu 123456"` saat layar OTP terbuka.
4. **Pengaturan gaya kartu** — hanya preview di kanvas Claude Design (halaman "Usulan · Pengaturan gaya kartu"), belum di kode.

### Pembersihan dead code — 2026-12-22
Permintaan pemilik: "evaluasi code kita semuanya, hapus semua dead code dan yang tidak digunakan". Pemindaian statis (tanpa build) atas `android/`, `admin/`, `tools/`, `scripts/`. Belum di-build — perlu `:app:assembleMockDebug`, `:app:assembleProdDebug`, `checkDesignRules`, unit test.
- **Perbaikan build** — `designsystem/.../view/DetailViews.kt` `bindReportItem`: `text =` di dalam `apply` pada TextView menimpa parameter `text` (galat "val cannot be reassigned") → `this.text =`.
- **Bug ditemukan saat audit** — kolom komentar Detail tidak dibatasi 280 karakter (memakai bawaan `SigapTextArea` 500). `FormViews.kt`: `SigapTextArea.maxLength` kini publik; `DetailActivity.kt`: `composer.maxLength = CommentRules.MAX_LENGTH`.
- **Kotlin dihapus** — sisa kartu Tips Detail (#32): `DetailViewModel` (`tipVisible`, `dismissTip`, injeksi `AppPreferences`), `core/.../settings/Settings.kt` (`detailTipSeen`, `setDetailTipSeen`, kunci `detail_tip_seen`), `mock/DebugMenu.kt` (`showTipAgain`) + tombol di `mock/DebugActivity.kt`. Lainnya: `navigation/Navigation.kt` (`Destinations`), `notifications/NotificationsViewModels.kt` (`NOTIFICATION_TYPES`, `quietFromFlow`, `quietToFlow`), `profile/ProfileViewModels.kt` (`ProfileSheet`), `report/ReportFormViewModel.kt` (`PHOTOS_RESULT_KEY`), `reports/MyReportsViewModel.kt` (`APPEAL_MAX`), `core/.../remote/Backend.kt` (`OfficerRules.REASON_MAX`), `core/.../local/Daos.kt` (`retainOnly`), `designsystem/.../view/DetailViews.kt` (`SignalRowView`, `inflateBlock`), `ReportViews.kt` (`boldText`), `FormViews.kt` + `SettingsViews.kt` (`setLabel`), `CategoryGlyphView.kt` (`artPaint`).
- **Import tak terpakai** — 37 baris di `OfficerSheets.kt`, `OfficerViewModels.kt`, `OnboardingActivity.kt`, `OnboardingViewModels.kt`, `ProfileViewModels.kt`, `PushNotifier.kt`, `ui/Mapping.kt`, `mock/DebugMenu.kt`, `DetailViewModel.kt`, designsystem `AreaViews.kt`, `DocViews.kt`, `FeedCard.kt`, `DetailViews.kt`, `ReportViews.kt`.
- **Resource dihapus** — warna `sigap_chip_dot_ring`, `sigap_glyph_highlight`, `sigap_logo_pin_on_dark`, `sigap_resolved_icon`, file `res/color/sigap_paper_90.xml`; 21 dimen `sigap_layout_*` tak terpakai; drawable `sigap_logo_on_dark`, `sigap_logo_mark_on_dark`; string `form_pin_hint`, `form_subtype_prompt`, `home_offline_note`, `port_pending_body`, `port_pending_open` (+ komentarnya), `sigap_brand`, `sigap_confirmations_near_location`, `sigap_media_section`; style `ShapeAppearance.Sigap.Md`, `ShapeAppearance.Sigap.Sm`, `TextAppearance.Sigap.BodyM.Semibold`, `TextAppearance.Sigap.LabelL.Bold`, `Widget.Sigap.Chip.OnMap`, `Widget.Sigap.Snackbar` (+ `.Text`, `.Action`; snackbar diberi gaya di `sigapSnackbar`).
- **Gradle** — dependency `androidx.lifecycle:lifecycle-process` (tidak dipakai kode) dari `app/build.gradle.kts` + `gradle/libs.versions.toml`; versi katalog tanpa pemakai `navigation`, `androidxHilt`.
- **Komentar usang** — rujukan ke kode Compose yang sudah dihapus ("padanan `XScreen` Compose", `theme/SigapLayout.kt`, `theme/SigapComponentColors.kt`, `theme/SigapGlass.kt`, `navigation/Routes.kt`, "NavHost lama") di ±35 file Kotlin/XML dirapikan; rujukan ke file design `.jsx` tetap.
- **Tools** — `tools/fonts/source/PlusJakartaSans-VF.ttf` (font lama sebelum Inter, tidak dibaca skrip mana pun).
- **Sengaja dipertahankan** — string `home_safety_note`/`home_safety_action` (fitur "Saya aman" dibekukan, Keputusan #23); `privacy_sensitive_*_desc` (dipakai Pengaturan gaya kartu, poin 4 #36); field kontrak `UserProfile.homeAreaLabel`; modul Hilt (`@Provides` dipanggil lewat anotasi); fungsi yang hanya dipakai unit test (`SigapFormat.incidentTime`, `MapProjection.toScreen/fromScreen`, `IncidentRepository.observeIncidents`, helper uji `SigapDatabase.inMemory`, `InMemorySessionStore`, `FakeBackend.storedReportIds`).
- **Admin web** — bersih: `noUnusedLocals`/`noUnusedParameters` sudah aktif, tidak ada export/file/kelas CSS/dependency tak terpakai.

### Pengaturan gaya kartu — 2026-12-22 (Keputusan #37)
Pemilik: "lanjut eksekusi point 4 pengaturan gaya kartu". Belum di-build — perlu `:app:assembleMockDebug`, `checkDesignRules`, unit test. (Uji screenshot View belum ada, jadi tidak ada screenshot uji yang perlu direkam ulang.)
- **Baru** — `app/.../ui/settings/SettingsPreferences.kt` (`applySigapCards`, `Preference.setSymbol`, `PreferenceCardDecoration`, `QuietHoursPreference`, `ChoiceListPreference`, `RangeSeekBarPreference`); layout `app/.../layout/sigap_pref_row.xml`, `sigap_pref_seekbar.xml`, `sigap_pref_quiet_hours.xml`, `sigap_pref_choice.xml`, `sigap_pref_info.xml`, `sigap_pref_chevron.xml`; drawable `bg_pref_icon_tile.xml`, `bg_pref_time_box.xml`, `bg_pref_choice.xml`, `bg_pref_info.xml`.
- **Diubah** — `layout/sigap_pref_category.xml` (judul ink title-m, catatan meta, tanpa ruang ikon); `values/styles_settings.xml` (`ThemeOverlay.Sigap.Preference` + `Preference.Sigap*`, `Widget.Sigap.PrefTimeBox*`); `xml/pref_notifications.xml` (jam senyap = `QuietHoursPreference`, jarak = `RangeSeekBarPreference`, Atur area dalam kategori tanpa judul + chevron); `xml/pref_privacy.xml` (Foto sensitif = kategori + `ChoiceListPreference`, Moderasi = `sigap_pref_info`); `notifications/NotifSettingsActivity.kt` (ikon baris, pemilih jam `MaterialTimePicker`, gaya kartu; `EditTextPreference` jam senyap dihapus); `profile/PrivacySettingsActivity.kt`; `values/arrays_privacy.xml` (`privacy_sensitive_descs`); `values/strings_account.xml` (`privacy_sensitive_note`, bukan dari design).
- Pemeriksaan statis: semua rujukan resource ada, kata terlarang & literal warna/ukuran bersih, import bersih. Perilaku library diperiksa dari `preference-1.2.1.aar` (id `seekbar`/`seekbar_value` wajib, judul kosong disembunyikan).

### Layar pembuka, data mock Detail, usulan kartu sekitar — 2026-12-22 (Keputusan #38)
Belum di-build. Perlu Run ulang di emulator (tutup aplikasi dulu agar layar pembuka tampil).
- **Layar pembuka** — baru: `app/src/main/res/drawable/sigap_splash_logo.xml`, `sigap_splash_background.xml`, `app/src/main/res/values-v31/themes.xml`; diubah: `values/themes.xml` (`Theme.Sigap.Launch`), `AndroidManifest.xml` (tema MainActivity), `ui/main/MainActivity.kt` (`setTheme(R.style.Theme_Sigap)` sebelum `super.onCreate`).
- **Data mock** — baru: `tools/fixtures/extra-details.json` (data uji, bukan dari design); diubah: `tools/fixtures/normalize.mjs` (bagian 6: gabung data tambahan; jumlah komentar/media & waktu laporan terakhir ikut; instansi utama = penerbit Informasi Resmi), `android/app/src/mock/assets/fixtures/incidents.json` & `incident_details.json` (14/14 kejadian berdetail). File fixture lain, `content/*.json`, dan `flows.json` sengaja tidak ditulis ulang (dikembalikan setelah generator jalan; `flows.json` hasil generator masih versi sebelum Detail v2).
- **Usulan kartu "Kejadian di sekitarmu"** — kanvas halaman 12 (Sekarang + opsi A/B/C + catatan evaluasi); belum ada perubahan kode.

### Daftar sekitar per status — 2026-12-22 (Keputusan #39)
Pemilik: "terapkan yang dikelompokkan per status". Belum di-build.
- **Baru** — `app/.../ui/CardGroupDecoration.kt` (dipindah dari `PreferenceCardDecoration`, tag `card_row`/`card_row_attached`, id judul bisa diatur), `app/src/main/res/layout/item_nearby_header.xml`, `item_nearby_row.xml`.
- **Diubah** — `feature/home/HomeAdapters.kt` (`NearbyItem` + `NearbyAdapter` menggantikan `IncidentRowAdapter`/`IncidentDivider`), `feature/home/HomeFragment.kt` (daftar per status, padding samping 16, peek = kepala kelompok + kejadian pertama), `ui/settings/SettingsPreferences.kt` (pakai `CardGroupDecoration`), layout `sigap_pref_*.xml`, `styles_settings.xml`, `xml/pref_notifications.xml` (tag `card_row`), `values/strings.xml` (`home_group_count`, `home_group_a11y`, bukan dari design).

### Profil tanpa versi & usulan tag status — 2026-12-22
- **Diubah** — `feature/profile/ProfileFragment.kt`, `ProfileViewModels.kt` (field `version` dihapus), `res/layout/fragment_profile.xml` (TextView `profile_version` dihapus, logo tetap), `res/values/strings_account.xml` (`profile_version` dihapus). Menu debug varian mock tidak diubah.
- **Kanvas** — halaman "Usulan · Tag status" (sekarang + opsi A/B/C), belum ada perubahan kode tag.

### Tag status opsi A — 2026-12-22 (Keputusan #40)
- **Diubah** — `designsystem/.../view/Badges.kt` (`StatusChipView`: warna, garis, glyph cincin/setengah, ukuran), `designsystem/src/main/res/values/styles_text.xml` (`TextAppearance.Sigap.Status` 13 sp). Belum di-build.

### Profil tanpa logo bawah & usulan layar pembuka — 2026-12-22
- **Diubah** — `app/src/main/res/layout/fragment_profile.xml` (blok logo `sigap_logo_mark` di bagian paling bawah dihapus; drawable tetap ada untuk komponen Logo/usulan layar pembuka).
- **Kanvas** — halaman "Usulan · Layar pembuka" (sekarang + opsi A tagline / B merah bata / C bilah memuat), belum ada perubahan kode layar pembuka.

### Layar pembuka opsi A — 2026-12-22 (Keputusan #41)
- **Baru** — `app/src/main/res/drawable/sigap_splash_tagline.xml` (path tagline dari Inter Regular, dibuat dengan fontTools + kerning GPOS).
- **Diubah** — `app/src/main/res/values-v31/themes.xml` (`windowSplashScreenBrandingImage`), `app/src/main/res/drawable/sigap_splash_background.xml` (tagline untuk Android 10–11).

### Pembaruan dokumentasi — 2026-12-22
- **Diubah** — `README.md` (stack XML/View + Retrofit, struktur Activity/Fragment/ViewModel/Adapter, progres ±78% dan daftar perubahan UI #32–#41, data mock Detail, uji screenshot View belum ada, dokumen `rencana-xml.md`/`reference-screens`/`MATERI_MTS.md`), `docs/menjalankan-di-android-studio.md` (hal yang bisa dicoba di mockDebug diperbarui), `docs/progress.md` (catatan Roborazzi yang keliru dikoreksi).

### Perbaikan crash Privasi & konten, kanvas, .gitignore — 2026-12-23
- **Bug** — membuka Profil › Privasi & konten membuat aplikasi tertutup (`NullPointerException` di `ChoiceListPreference.onBindViewHolder`). Penyebab: `Preference.onBindViewHolder` menimpa id `itemView`, jadi `findViewById(R.id.pref_choices)` pada akar layout selalu null. Perbaikan: wadah pilihan = `holder.itemView` langsung.
- **Diubah** — `app/.../ui/settings/SettingsPreferences.kt`, `app/src/main/res/layout/sigap_pref_choice.xml` (id `pref_choices` dihapus), `.gitignore` (`.gradle/` di root). Belum di-build.
- **Kanvas** — 50 papan diganti screenshot emulator terbaru (APK 22 Des 14.32) + papan baru "Layar pembuka" di halaman 1; papan 55 Privasi & konten masih versi lama sampai crash ini di-build ulang. Catatan "menunggu" per halaman diganti daftar papan yang belum diambil ulang.
- **Rapikan lint `DetailViews.kt`** (6 peringatan, tampilan & alur tidak berubah): teks "a · b" kini lewat string `sigap_meta_pair` + helper `metaJoin` (bukan penggabungan `+`), status kotak centang TalkBack lewat `AccessibilityNodeInfoCompat.setChecked(int)` (pengganti `isChecked` yang deprecated), ripple ubin media lewat `AppCompatResources.getDrawable`. Diubah: `designsystem/.../view/DetailViews.kt`, `designsystem/src/main/res/values/strings.xml`. Belum di-build.


### Varian prod memakai sigap-be — 2026-12-27
Permintaan pemilik: sambungkan Android → sigap-be → sigap-ai. Supabase tidak lagi dipanggil dari aplikasi.
- **Baru** — `app/src/prod/.../prod/{SigapBeApi,SigapBeAuth,SigapBeBackend,SigapBeMapping}.kt`, `app/src/prod/.../platform/DevicePlaceSearch.kt`, `app/src/debug/AndroidManifest.xml` (http lokal, debug saja), `app/src/testProd/.../prod/SigapBeBackendTest.kt`.
- **Dihapus** — `prod/{SupabaseApi,SupabaseAuth,SupabaseBackend}.kt` + ujinya, `feature/onboarding/{OtpActivity,OtpSmsConsent}.kt`, `activity_otp.xml`, dependensi `play-services-auth-api-phone`.
- **Diubah, akun** — masuk/daftar email + kata sandi di kedua varian: `LoginActivity`, `OnboardingViewModels`, `activity_login.xml`, `strings_onboarding.xml`, `Backend.kt`, `FakeAuth`, `FakeBackend`, `SessionGate`, `SessionStore` (prod), `Models.kt`, Profil (`ProfileFragment`, `ProfileViewModels`, `fragment_profile.xml`, `strings_account.xml`), `profile.json`, `privacy.json`, `tools/fixtures/normalize.mjs`, `DebugMenu`, `Navigation` (mock), `MainActivity` (prod wajib masuk), `Screens`, `AndroidManifest.xml`, `FormViews`, `SettingsViews`.
- **Diubah, fitur tanpa endpoint** — `FeatureFlags.fullBackend` (`Settings.kt`, `MockModule`, `ProdModule`, `CoreModule`) menyembunyikan tombolnya di `DetailActivity`, `DetailLists`, `PhotoViewerActivity`, `NotificationsActivity`, `ProfileFragment`.
- **Diubah, foto** — `ViewMapping.kt`, `PhotoViewerActivity`, `activity_photo_viewer.xml`, `item_viewer_thumb.xml` memuat foto server lewat Coil ([T3], `coil-network-okhttp`); `PhotoProcessor` 1600 px (batas 2 MB).
- **Diubah, data** — `IncidentRepository` (kejadian yang hilang di server dibuang dari cache), `Daos.kt` + `OutboxWork.kt` (alasan penolakan tampil di Laporan Saya), `ReportRepository`, `ReportFormViewModel` (GPS > 100 m → pilih titik), `HomeViewModel`, `DetailViewModel`, `WatchAreasViewModels` (pesan penolakan server, muat ulang setelah masuk), `Platform.kt` (komentar), `strings.xml`.
- **Konfigurasi** — `app/build.gradle.kts` (`sigap.api.url`; `sigap.supabase.*` tidak dipakai), `libs.versions.toml`, `config/banned-words-allow.txt`, `README.md`, `docs/{api-gaps,visual-diff,menjalankan-di-android-studio,setup-supabase,data-contract}.md`.
- **Uji** — `AccountAndOfficerTest`, `SessionGateTest`, `DataLayerTest`, `EngagementTest`, `OutboxTest`, `ScreenCases`.
- **Dicoba di emulator** (API 37) terhadap sigap-be lokal + sigap-ai live: daftar, peta, kirim laporan + foto, siklus AI, Detail + Ringkasan AI, penampil foto, "Saya lihat", komentar, Laporan Saya, Area Pantau, Notifikasi, Profil.

### Desain ulang kobalt — 2026-12-30 (Keputusan #42)
- Pemilik membebaskan aturan visual CLAUDE.md dan MATERI_MTS.md untuk desain ulang ini. Yang tetap: kata terlarang, label AI, lencana Resmi terpisah, 112, atribusi OSM, kontras ≥ 4,5:1, sentuh ≥ 48 dp.
- Token di `design/tokens/` → `gen-tokens.mjs` dan `gen-styles.mjs` (peta). Warna tambahan (sinyal, navigasi, blok) di `colors_derived.xml`.
- Perbaikan ikut: ikon bagikan/⋮ di toolbar Detail dan Notifikasi hitam di mode gelap (`SymbolDrawable`).
- Rincian: visual-diff V121–V125. Aturan visual di CLAUDE.md belum diperbarui.
- Lanjutan hari yang sama: mode terang dibuat terang, ikon Icons8 dikembalikan, foto pertama tampil di Feed (V126–V128). sigap-be menambah `thumb_url` di daftar kejadian; aplikasi tetap jalan dengan server lama (tanpa foto).
- Foto contoh varian mock (`app/src/mock/assets/foto/`), semua domain publik dari Wikimedia Commons: banjir-1..3 = VOA Indonesian Service (Jakarta, 2013), longsor = BNPB (Sumedang), kebakaran = Pemerintah Kota (Pasar Atas Bukittinggi). Tidak ikut varian prod.

### Satu biru, hitam penuh, perbaikan area & foto — 2027-01-02 (Keputusan #43)
- **Warna** — masukan kelompok: terlalu banyak warna. Token `design/tokens/colors.css` → `gen-tokens.mjs` + `gen-styles.mjs`; tambahan di `colors_derived.xml`. Rincian: visual-diff V129–V132.
- **Area Pantau** — peta digeser, bukan pin; peta pindah begitu alamat ditemukan; alamat isian aplikasi dikosongkan bila titik baru tidak punya alamat (`SigapMapView`, `AreaMapView`, `WatchAreasViewModels`, `WatchAreaEditActivity`).
- **Hapus foto** — `Backend`, `FakeBackend`, `SigapBeApi`, `SigapBeBackend`, `ReportRepository`, `OutboxWork`, Laporan Saya, penampil foto, `ui/Dialogs.kt`. Memakai `DELETE /api/reports/:id/media/:media_id` yang sudah ada di sigap-be; tidak perlu deploy ulang.
- **Bug lama ikut diperbaiki** — tombol Lapor tertutup sheet saat offline (`app:elevation` bukan elevasi View); peta form kosong saat offline (gaya peta ditandai terpasang sebelum peta siap).
- **Uji** — `check` + `assembleMockDebug` + `assembleProdDebug` lulus; uji baru `hapusFoto_memanggilEndpointMedia_danPenolakanDiteruskan`. Dicoba di emulator (mock): geser peta area, ketik alamat, hapus foto draf, hapus foto terkirim, lapor saat offline, huruf 1,5×, kedua mode.
- **Belum dicoba langsung** — hapus foto dari penampil foto, simpan area baru, cubit untuk zoom, varian prod ke server live, huruf 2,0×.
