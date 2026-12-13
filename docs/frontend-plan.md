# Rencana frontend SIGAP RI (Tahap 0)

Disusun dari `design/` (read-only) dan `CLAUDE.md`. Lampiran A–C (token, komponen, FLOWS) **dihasilkan** oleh `node tools/inventory/inventory.mjs` dan divalidasi terhadap `design/_ds_manifest.json` — jangan diedit manual.

Ringkasan angka: **152 token unik + 72 override mode gelap** (= 224 entri manifest), **46 komponen**, **7 alur / 66 layar**, panel admin **7 bagian / 3 peran**. `api/openapi.yaml` belum ada; backend prod = Supabase (proyek belum ada) → kontrak usulan di `docs/data-contract.md`.

---

## 1. Peta token → Compose

Sumber: `design/tokens/colors.css`, `typography.css`, `spacing.css`, `fonts.css`. Nilai disalin persis oleh generator `tools/tokens/gen-tokens.mjs` ke `android/designsystem/src/main/kotlin/id/sigapri/designsystem/theme/generated/SigapTokens.kt`; `TokenParityTest` (parser Kotlin terpisah) memeriksa **semua** token di kedua tema.

### 1.1 Warna
- **`SigapColors`** (data class, `@Immutable`): satu properti per token warna CSS, nama camelCase dari nama CSS (`--brand-800` → `blue800`, `--cat-fire-ink` → `catFireInk`, `--surface-app` → `surfaceApp`, `--on-action` → `onAction`). Dua instans: `LightSigapColors` (blok `:root`) dan `DarkSigapColors` (blok `[data-theme="dark"]`, token yang tidak didefinisikan ulang mewarisi `:root`).
- **Alias semantik** dihitung di blok tempat dideklarasikan (catatan di `colors.css`): alias di gelap memakai nilai dasar gelap. `--text-on-primary` dan `--on-action` berbalik ke `#0B1220` di gelap.
- **rgba** → `Color(r, g, b, alpha)` dengan alpha float persis (`--scrim` .42 / gelap .58; `--overlay-strong` .78 / gelap .72). Uji paritas mentoleransi ±1/255 setelah kuantisasi.
- **Amber** (`--amber-on-light #D98200`, `--amber-on-dark #F5A623`) **tidak** masuk `SigapColors` publik: hanya di `internal object LogoColors` di paket `component/brand`. Uji `AmberNotInScheme` memastikan tidak ada slot ColorScheme/SigapColors bernilai amber. `--logo-*` juga ada di `LogoColors`.
- Akses komponen: `SigapTheme.colors.xxx` (CompositionLocal). Komponen DS tidak membaca slot Material.
- **ColorScheme Material 3 dibuat manual** (semua slot diisi supaya tidak ada ungu default; uji `M3Slots`):

| Slot M3 | Terang | Gelap |
|---|---|---|
| primary / onPrimary | `action-primary` (navy-800) / `on-action` | `#7FA7E8` / `#0B1220` |
| primaryContainer / onPrimaryContainer | `action-tonal` (navy-100) / navy-800 | navy-100 gelap / navy-800 gelap |
| secondary / onSecondary | navy-700 / `on-action` | navy-700 gelap / `on-action` |
| secondaryContainer / onSecondaryContainer | navy-100 / navy-800 (indikator BottomNav) | sama dari blok gelap |
| tertiary(+on/container) | navy-600 / `on-action` / navy-50 / navy-800 | dari blok gelap |
| background / onBackground | `surface-app` (paper) / ink-1 | paper gelap / ink-1 gelap |
| surface / onSurface | `surface-card` (white) / ink-1 | white gelap `#151D28` / ink-1 |
| surfaceVariant / onSurfaceVariant | paper-2 / ink-2 | dari blok gelap |
| surfaceTint | `surface-card` (meniadakan tint) | sama |
| surfaceContainerLowest/Low/–/High/Highest | white / paper / paper-2 / paper-2 / paper-3 | dari blok gelap |
| surfaceBright / surfaceDim | white / paper-2 | dari blok gelap |
| inverseSurface / inverseOnSurface / inversePrimary | `surface-inverse` (navy-900) / `text-on-inverse` / navy-200 | dari blok gelap |
| outline / outlineVariant | line-strong / line | dari blok gelap |
| error / onError / errorContainer / onErrorContainer | error / `on-action` / error-soft / error | dari blok gelap |
| scrim | `--scrim` | `--scrim` gelap |

### 1.2 Tipografi (sp)
Font: **Plus Jakarta Sans** 400/600/700/800 dibundel sebagai 4 TTF statis di `designsystem/src/main/res/font/` (diinstansiasi dari font variabel Google Fonts dengan fonttools; lisensi OFL ikut disimpan). `lineHeightStyle` tengah, tanpa font padding, letter-spacing 0.

| Token | Gaya Compose (`SigapTypography`) | Berat | Ukuran / tinggi baris | Slot M3 |
|---|---|---|---|---|
| `--type-headline-l` | `headlineL` | 800 | 22 / 28 sp | headlineLarge (+ display* dialiaskan ke sini) |
| `--type-headline-m` | `headlineM` | 800 | 20 / 26 sp | headlineMedium |
| `--type-title-l` | `titleL` | 800 | 18 / 24 sp | headlineSmall, titleLarge |
| `--type-title-m` | `titleM` | 700 | 16 / 22 sp | titleMedium |
| `--type-title-s` | `titleS` | 700 | 14 / 20 sp | titleSmall |
| `--type-body-l` | `bodyL` | 400 | 16 / 24 sp | bodyLarge (isi input) |
| `--type-body-m` | `bodyM` | 400 | 14 / 20 sp | bodyMedium |
| `--type-body-s` | `bodyS` | 400 | 12 / 16 sp | bodySmall |
| `--type-label-l` | `labelL` | 600 | 14 / 20 sp | labelLarge |
| `--type-label-m` | `labelM` | 600 | 12 / 16 sp | labelMedium, labelSmall |
| `--type-display` | **tidak diekspor** (hanya poster/cetak) | 800 | 28 / 36 | – |

Uji `TypographyBounds`: setiap gaya 12–22 sp. Ukuran literal di komponen yang di luar skala (mis. 13 px di `EmergencyCallout`/`ReportItem`, 10/11 px) dicatat sebagai pengecualian bersumber atau dinaikkan ke 12 sp (CLAUDE.md » Keputusan tambahan #6).

### 1.3 Dimens, bentuk, elevasi, motion
- **`SigapDimens`**: `space1` 4, `space2` 8, `space3` 12, `space4` 16, `space5` 20, `space6` 24, `space8` 32, `space10` 40 dp (tidak ada 7/9 di sumber), `screenMargin` 16, `touchMin` 48, `frameW` 360, `frameH` 800.
- **`SigapShapes`**: `radiusXs` 4, `radiusSm` 8, `radiusMd` 12, `radiusLg` 16, `radiusXl` 28 dp, `radiusFull` = pill (`RoundedCornerShape(50)`; CSS 999 px). Material `Shapes`: extraSmall=xs, small=sm, medium=md, large=lg, extraLarge=xl. Pemakaian (readme): tombol & chip pill, kartu 16, media 12, snackbar 8, sheet 28 atas, FAB 16.
- **Elevasi**: `--elev-1/2/3/-sheet` adalah box-shadow dua lapis ber-tint navy `rgba(19,41,75,…)` → `Modifier.sigapShadow(SigapElevation.E1…)` di atas `Modifier.dropShadow` (Compose UI 1.10) dengan offset/blur/warna persis per lapis. Dipakai **hanya** di elemen yang melayang di atas peta (chip peta e1; pin & tombol peta e2; FAB & snackbar e3; sheet `elev-sheet`).
- **Motion** (`SigapMotion`): `durShort` 150, `durMedium` 250, `durLong` 350 ms; `easeStandard` `CubicBezierEasing(.2f, 0f, 0f, 1f)`, `easeDecelerate` (0,0,0,1), `easeAccelerate` (.3,0,1,1). Tanpa bounce.
- **State**: `statePressed` 0.12, `stateHover` 0.08 → `SigapIndication` (overlay `LocalContentColor` 12% saat ditekan, fade 150 ms standard) dipasang sebagai `LocalIndication` di `SigapTheme`; ripple dimatikan. Tanpa efek skala pada tombol.

### 1.4 Ikon
**Material Symbols Rounded** font variabel (sumbu FILL, wght, opsz; GRAD 0), di-subset ke ligatur yang dipakai (`tools/fonts/subset.py`, daftar nama dipindai dari `design/`), fallback font penuh. `Icon(name, size = 24.dp, filled = false, weight = 400, tint, contentDescription)`: FontFamily per kombinasi (FILL/wght/opsz di-clamp 20–48) di-cache; glyph digambar sebagai teks berukuran `size` yang **tidak ikut fontScale**; semantics ligatur dihapus (TalkBack tidak membaca "flood"), label hanya dari `contentDescription`. Glyph "Berlangsung" (`design/assets/icon-live.png`) → vector `ic_live` di-tint warna konten.

---

## 2. Inventaris komponen & urutan bangun

Tabel lengkap props & pemakaian: **Lampiran B**. Urutan bangun mengikuti prioritas prompt Tahap 2 (diurutkan ulang di dalam tier menurut pemakaian), dengan `Icon` di Tahap 1.

| Tier | Komponen (urut bangun) |
|---|---|
| 0 (Tahap 1) | `Icon` |
| 1 | `Button`, `IconButton`, `CategoryGlyph`, `CategoryChip`, `StatusChip`, `MapPin`, `ClusterPin`, `IncidentCard`, `OfficialBadge`, `AILabel`, `OfflineBanner`, `TopAppBar`, `BottomNav`, `Fab`, `BottomSheet`, `Snackbar` + **`ButtonRow`** (tambahan: dua tombol berdampingan → menumpuk bila tidak muat) |
| 2 | `AISummaryCard`, `OfficialNotice`, `GuidanceBar`, `ReportItem`, `CommentItem`, `MediaTile`, `IncidentFeedCard`, `SystemNote`, `EmptyState`, `Skeleton`, `TextField`, `TextArea`, `Switch`, `Slider`, `RadioOption`, `PhoneField`, `OtpInput`, `PageDots` |
| 3 | `AccuracyChip`, `EmergencyCallout`, `MediaAddTile`, `UploadProgress`, `ReportStatusTrack`, `MyReportCard`, `NotificationItem`, `WatchAreaItem`, `OfficerModeBar`, `AuditItem`, `Logo` |

**Model visual** (`designsystem/model/`), mengikuti union di `.d.ts`: `CategoryKey { fire, flood, road, landslide, other }` (+ subtipe Lainnya dari `categories.js`), `StatusKey { single_report, active, monitoring, resolved }`, `ButtonVariant`, `ButtonSize`, `IconButtonVariant`, `SystemNoteKind`, `UploadState`, `ReportStep (0–3) + ReportOutcome`, `AuditKind`, `WatchAreaKind`, `EmptyStateVariant/Layout`, `AccuracySource`, `MediaKind`. Pemetaan domain → visual di `:app` (`ui/mapping/DomainToUi.kt`, `when` lengkap).

**Penyimpangan terencana dari sumber** (semua dicatat di `docs/visual-diff.md`):
- Tinggi tetap → tinggi minimum: `Button` 48/56, `StatusChip` 24, `OfficialBadge` 22/26, `CategoryChip` 36 (sentuh 48), `TopAppBar` 64 (judul boleh 2 baris).
- `IconButton` badge 10 px → 12 sp (pill membesar); `Logo` tagline min 11 → 12 sp.
- `CategoryChip` terpilih: teks/ikon `on-action` (bukan `#FFFFFF`).
- `OfficerModeBar` copy "akun instansi resmi"; `MediaAddTile` default "Foto" + petunjuk foto saja.
- `MapPin`/`ClusterPin`: props `x/y` diganti penempatan overlay (`Modifier.anchorAt`) — ujung pin di koordinat (anchor 24, 52 dari kotak 48×52).
- Warna literal di sumber (`#2B3442/#323C4B` garis konten sensitif, putih transparan di `ClusterPin`/`Slider`, putih ikon pin `resolved`) → konstanta bernama di `SigapComponentColors.kt` dengan rujukan file:baris.

### 2.1 Helper layar (composable aplikasi, `:app/ui/common` kecuali disebut)
| Helper | Sumber | Dipakai | Tahap |
|---|---|---|---|
| `SearchBar`, `SheetGrip`, `HomeToggle`, `SheetHead` | home-screen, feed, states | Beranda, Feed, state | 4 |
| `StaticMapSurface`, `UserDot`, `OsmAttribution`, clustering | map-view | semua peta (preview/uji) | 4 (DS `map/`) |
| `MapLibreSurface` | – (pengganti `MapCanvas`) | runtime | 4 |
| `SectionHead`, `SignalRow`, `ReasonSheet` (merge/category/abuse), komposer komentar | detail-screen | Detail | 4 |
| `PhotoViewer` | capture | Detail | 4 |
| `SafetySheet` | safety | "Saya aman" | 4 |
| `InfoNote` (kotak paper-2 r12 ikon + body-s; ±20 salinan; = `DocNote`) | banyak | semua | 4 |
| `HeroIconCircle` (72/64) | permissions, report-saved, agency | 5×20 | 4–6 |
| `LocationPicker`, `FormSection`, `SimilarSheet`, `CameraScreen` | location-picker, report-form, capture | Form | 5 |
| `AreaMap`, `AreaCircle`, `MapHint` | watch-areas | Area Pantau | 6 |
| `SettingsGroup`, `Divider`, `ProfileRow`, `CardGroup` (kartu putih r16 berisi Switch, ±10 salinan) | settings, profile | Profil, pengaturan | 6 |
| `OfficialUpdateForm`, `StatusSheet`, `SplitSheet` | officer | Mode petugas | 6 |
| `DocScreen`, `DocAppBar`, `DocSection`, `DocPoint`, `DocNote`, `Accordion` | docs, rules | Bantuan, aturan, privasi | 6 |
| `StepHeader`, `UploadRow` | agency-apply | Pengajuan instansi | 6 |
| `OnboardVisual`, `MiniReport` | onboarding | Onboarding | 6 |
| Dialog izin sistem | – (dialog OS asli menggantikan `SystemPermissionDialog`) | Izin | 6 |
| `PushCard` | – (notifikasi OS asli menggantikan ilustrasi) | Push | 6 |

---

## 3. Layar per alur

Daftar lengkap id/label/komponen layar/file: **Lampiran C**. Komponen DS per komponen layar:

| Komponen layar (file) | Komponen DS | Helper | Tahap |
|---|---|---|---|
| `HomeScreen` (home-screen, map-view, feed) | MapPin, ClusterPin, CategoryChip(onMap), IncidentCard, BottomSheet, BottomNav, Fab, IconButton(surface, badge), OfflineBanner, Button, Snackbar, Icon | SearchBar, SheetGrip, HomeToggle, map, UserDot, OsmAttribution | 4 |
| `FeedScreen` (feed) | IncidentFeedCard, CategoryChip, BottomNav, Fab, Button, Snackbar, Icon | SearchBar, HomeToggle | 4 |
| `SearchScreen` (search) | IconButton, CategoryChip, EmptyState, Icon | field cari, baris hasil | 4 |
| `HomeStateScreen` (states) | CategoryChip, BottomSheet, BottomNav, Fab, IconButton, Skeleton, EmptyState, Button, EmergencyCallout | SheetHead | 4 |
| `DetailScreen` (detail-screen) | TopAppBar, OfficerModeBar, CategoryGlyph, StatusChip, GuidanceBar, OfficialNotice, AISummaryCard, MediaTile, ReportItem, CommentItem, AuditItem, SystemNote, EmptyState, TextArea, Button, Snackbar, Icon | SectionHead, SignalRow, ReasonSheet, banner redirect, banner petunjuk, komposer | 4 |
| `DetailStateScreen` (states) | TopAppBar, Skeleton, EmptyState, IncidentCard(card) | – | 4 |
| `PhotoViewer` (capture) | Icon, IconButton, Button | – | 4 |
| `StillHappeningScreen` (still-happening) | BottomSheet(modal), CategoryGlyph, StatusChip, Button, Snackbar | – | 4 |
| `SafetyFlow` (safety) | BottomSheet, Switch, TextArea, Button, Icon, EmergencyCallout, CategoryGlyph, Snackbar | SafetySheet | 4 |
| `ReportForm` (report-form, location-picker) | TopAppBar, CategoryChip, TextArea, Switch, MediaTile, MediaAddTile, Button(lg), EmergencyCallout, OfflineBanner, AccuracyChip, MapPin, IconButton | FormSection, SimilarSheet, LocationPicker | 5 |
| `CameraScreen` (capture) | Icon, IconButton | – | 5 |
| `ReportSaved` (report-saved) | TopAppBar, Icon, MyReportCard, Button(lg) | HeroIconCircle | 5 |
| `MyReports` (my-reports) | TopAppBar, MyReportCard(→ReportStatusTrack, UploadProgress, SystemNote), BottomNav, BottomSheet, TextArea, Button, Snackbar | – | 5 |
| `MyReportsEmpty` (empty-states) | TopAppBar, BottomNav, EmptyState | – | 5 |
| `OnboardingScreen` (onboarding) | Button(lg), PageDots, Logo, IncidentCard, OfficialBadge | OnboardVisual, MiniReport | 6 |
| `LoginPhone`, `LoginOtp` (onboarding) | PhoneField, OtpInput, Button, Logo, TopAppBar | – | 6 |
| `PermissionScreen`, `PermissionDeniedScreen` (permissions) | TopAppBar, Icon, Button | HeroIconCircle, dialog OS | 6 |
| `WatchAreasScreen`, `WatchAreasEmpty` (watch-areas, empty-states) | TopAppBar, WatchAreaItem, BottomSheet, TextField, Slider, Button, BottomNav, Snackbar, EmptyState | AreaMap, AreaCircle, MapHint | 6 |
| `NotificationsScreen`, `NotificationsEmpty` (notifications, empty-states) | TopAppBar, NotificationItem, Button, Snackbar, EmptyState | – | 6 |
| `PushShade` (notifications) | → notifikasi sistem asli | pembangun isi push | 6 |
| `NotifSettingsScreen`, `PrivacySettingsScreen` (settings) | TopAppBar, Switch, TextField, Slider, RadioOption, Button | SettingsGroup, Divider | 6 |
| `OfficerFlow` (officer) | DetailScreen + OfficerModeBar, CategoryGlyph, StatusChip, TextArea, TextField, Switch, OfficialNotice, RadioOption, CategoryChip, Button | OfficialUpdateForm, StatusSheet, SplitSheet | 6 |
| `ProfileScreen` (profile) | TopAppBar, BottomNav, Logo, OfficialBadge, BottomSheet, Button, Snackbar | ProfileRow, SettingsGroup | 6 |
| `HistoryScreen` (history) | TopAppBar, CategoryChip, CategoryGlyph, StatusChip, EmptyState | – | 6 |
| `HelpScreen`, `RulesScreen`, `PrivacyScreen` (docs, rules) | MapPin, StatusChip, OfficialBadge, AILabel, GuidanceBar, Button, Icon | DocScreen, DocSection, DocPoint, DocNote, Accordion | 6 |
| `AgencyApplyScreen`, `AgencyPendingScreen` (agency-apply) | TopAppBar, RadioOption, CategoryChip, TextField, Switch, OfficialBadge, AuditItem, Button, Snackbar | StepHeader, UploadRow, DocNote | 6 |

**Variasi state bukan rute**: `home-offline`, `home-dense`, `home-full`, `home-loading/empty/error`, `form-similar/offline/other`, `detail-tip/outside/merged/merge-sheet/abuse/comments/comments-closed/inconsistent/adjusted`, `detail-loading/sparse/error`, `areas-edit`, `officer-*`, `agency-1/2/3`, `search-results/empty` berasal dari data/state jaringan/argumen rute. `push` dan dialog izin adalah UI sistem asli. `FlowCoverageTest` memetakan ke-66 id ke rute + state + screenshot test.

### 3.1 Sepuluh layar terpadat (uji fontScale 1.3 & 2.0)
1. `detail-comments` / `detail-adjusted` — ±17 tipe komponen, action bar dua tombol, `SectionHead` nowrap.
2. `officer-status` / `officer-form` — StatusSheet tanpa tinggi maksimum (wajib bisa digulir).
3. `form-other` — 5 chip kategori + 6 chip subtipe, peta 328×208 dengan 4 overlay, dua kartu switch.
4. `feed` — baris badge StatusChip + OfficialBadge + "Belum sejalan".
5. `home` / `home-full` / `home-offline` — overlay diposisikan dari puncak sheet tetap.
6. `reports` — MyReportCard dengan track status, unggah per file, SystemNote.
7. `privacy-policy` — teks terbanyak, kolom nilai 150.
8. `help` — alur, 4 status, 3 sumber, FAQ.
9. `agency-3` / `agency-1` — tabel tinjauan dengan email panjang, OfficialBadge nama instansi panjang.
10. `notif-settings` — 5 switch, dua field berdampingan, slider dengan 4 label.

---

## 4. Struktur modul & paket

```
android/
├─ settings.gradle.kts  build.gradle.kts  gradle/libs.versions.toml  gradle.properties
├─ designsystem/        (com.android.library, tanpa flavor, tanpa dependensi :core)
│  └─ id.sigapri.designsystem
│     ├─ theme/  (generated/SigapTokens.kt, SigapColors, SigapTypography, SigapDimens, SigapShapes,
│     │           SigapElevation, SigapMotion, SigapIndication, SigapComponentColors, SigapTheme)
│     ├─ icon/   (Icon, SigapIconFont)
│     ├─ component/{core,brand,feedback,forms,incident,navigation,official,report,alerts}/<Nama>.kt
│     ├─ model/  (enum visual)
│     ├─ map/    (MapSurface, StaticMapSurface, overlay anchor, Clustering)
│     ├─ preview/ (SigapPreviews: terang, gelap, fontScale 1.3) · catalog/ (katalog token & komponen)
│     └─ res/font, res/drawable (ic_live), res/values/strings.xml (copy default komponen)
├─ core/                (com.android.library, KSP Room + Hilt)
│  └─ id.sigapri.core
│     ├─ model/ (domain)  ├─ data/{repository,remote/{supabase,fake},local}  ├─ work/  ├─ media/
│     ├─ location/  ├─ connectivity/  ├─ time/  └─ di/
└─ app/                 (com.android.application, flavor env: mock | prod)
   └─ id.sigapri
      ├─ navigation/ (route @Serializable, NavHost, BottomNav, deep link)
      ├─ map/MapLibreSurface.kt
      ├─ feature/{onboarding,home,feed,search,detail,report,myreports,areas,notifications,officer,profile,docs,agency}/
      ├─ ui/common/ (helper layar)  ui/mapping/DomainToUi.kt
      ├─ src/mock/  (BackendModule fake, DebugMenu, assets/fixtures/*.json)
      └─ src/prod/  (BackendModule Supabase)
```

Alasan tiga modul: setiap modul Android menambah waktu konfigurasi/KSP di Windows; tidak ada konsumen model tanpa data; `:designsystem` bebas domain supaya preview & screenshot cepat dan stabil.

---

## 5. Data (ringkas — rinci di `docs/data-contract.md`)
Entitas yang dibutuhkan UI: User, Report, ReportPhoto, Incident, OfficialUpdate, Guidance (imbauan), AiSummary, Corroboration, StillHappeningAnswer, Follow, Comment, WatchArea, Notification, AuditEntry, Agency, OfficerMembership, AgencyApplication, ModerationItem, AbuseFlag, Appeal, CategoryDispute, MergeFeedback, PossibleRelated, CommentThreadControl, SearchResult. `IncidentStatus = SINGLE_REPORT | ACTIVE | MONITORING | RESOLVED`; `ReportSyncState = QUEUED | SENT | MATCHING | MERGED | NEW_INCIDENT`; `PhotoUploadState = WAITING | UPLOADING | RETRYING | DONE`.

Fixture: `tools/fixtures/extract.mjs` + `normalize.mjs` dari `design/ui_kits/**/data*.js` → JSON domain (UUID, ISO-8601 UTC relatif ke waktu jangkar **Jumat 25 Sep 2026 17.15 WIB**, digeser ke "sekarang" saat dimuat; lat/lng dihitung dari posisi prototipe; `reporter_category` ≠ `canonical_category`; override copy terlarang).

---

## 6. Alat & versi (dipin di Tahap 1)
Gradle 9.4.1 · AGP 9.2.1 (Kotlin bawaan) · Kotlin 2.2.10 · Compose BOM 2026.02.01 (UI/foundation 1.10.4, material3 1.4.0) · compile/target SDK 36 · minSdk 26 · Java 17. Hilt + KSP, Room 2.8, WorkManager, Navigation Compose (typed routes), DataStore, kotlinx-serialization, Coil 3, MapLibre Android, CameraX, supabase-kt + Ktor, exifinterface. Uji: JUnit4, Robolectric, Roborazzi, compose-ui-test (+ accessibility), work-testing, Turbine. Tangga fallback bila AGP 9 bermasalah: `android.newDsl=false` → `android.builtInKotlin=false` + kotlin-android + KSP 2.2.10 → tanpa plugin Hilt/Roborazzi → Gradle 8.14 + AGP 8.x.

---

## 7. Pertanyaan terbuka & konflik
Konflik yang sudah diputuskan: `CLAUDE.md` » Keputusan tambahan (2026-10-03). Yang masih terbuka (tidak memblokir; asumsi dipakai sampai dijawab):

| # | Pertanyaan | Asumsi sementara |
|---|---|---|
| Q1 | Tenggat banding **3×24 jam kerja** hanya ada di komponen/admin, tidak di dokumen keputusan. Benar? | Dipakai apa adanya |
| Q2 | Angka yang hanya muncul di layar/admin: tutup komentar 6 jam saat lonjakan, peringatan ke-3 → pembatasan lapor 7 hari, 2FA dikunci 15 menit setelah 4 percobaan, dokumen pengajuan dihapus 30 hari setelah pemeriksaan. Disetujui? | Dipakai apa adanya |
| Q3 | Push notification butuh penyedia (FCM = proyek Firebase + `google-services.json`). Pakai FCM? | Interface `PushTokenRegistrar`; implementasi FCM menunggu proyek |
| Q4 | Area Pantau "Lokasi sekarang" berarti server menerima lokasi saat aplikasi dibuka. Disetujui secara privasi? | Lokasi dikirim hanya saat aplikasi dibuka (bukan latar belakang), sesuai catatan "Diperbarui 16.52 saat aplikasi dibuka" |
| Q5 | Atribusi peta: selain "© OpenStreetMap", perlu "OpenFreeMap © OpenMapTiles"? | Tampilkan "© OpenStreetMap" (wajib) + tautan atribusi lengkap saat diketuk |
| Q6 | Ikon live (Icons8, `assets/icon-live.png`) — lisensi butuh atribusi? | Dicatat di halaman lisensi; perlu konfirmasi |
| Q7 | Label peta memakai font glyph OpenFreeMap (Noto), bukan Plus Jakarta Sans. Bisa diterima? | Ya; dicatat di visual-diff |
| Q8 | Laporan "Lainnya": subtipe enum (`categories.js`) atau teks bebas ("Saluran air mampet" di data admin)? | Enum + "Lain-lain"; teks bebas tidak ada di form |
| Q9 | Admin menyebut foto "ditandai sensitif oleh pelapor", tetapi form tidak punya toggle sensitif. Tambah toggle? | Tidak ditambah (tidak ada di design); sensitif ditandai moderator |
| Q10 | Definisi penggabungan & model auto-merge vs konfirmasi-saat-submit (docx #6); hitungan 24 jam ke Selesai dihitung dari Mereda atau aktivitas terakhir? | Urusan backend; UI menampilkan status dari data |

---

## Lampiran A–C — inventaris (dihasilkan)
<!-- INVENTORY:START -->
<!-- Dihasilkan oleh tools/inventory/inventory.mjs — jangan diedit manual. -->
## Token (152; 72 punya nilai mode gelap)

| Token | File | Terang | Gelap |
|---|---|---|---|
| `--brand-950` | colors.css | `#0A1629` | `#050A12` |
| `--brand-900` | colors.css | `#0E1F3A` | `#1E2A3D` |
| `--brand-800` | colors.css | `#13294B` | `#7FA7E8` |
| `--brand-700` | colors.css | `#1E3A66` | `#93B6F0` |
| `--brand-600` | colors.css | `#2D4F84` | `#A7C4F4` |
| `--brand-200` | colors.css | `#C5CFDF` | `#2B3B55` |
| `--brand-100` | colors.css | `#E1E6EF` | `#1E2A3D` |
| `--brand-50` | colors.css | `#EEF1F6` | `#18222F` |
| `--amber-on-dark` | colors.css | `#F5A623` | – |
| `--amber-on-light` | colors.css | `#D98200` | – |
| `--paper` | colors.css | `#F5F3EE` | `#0F151E` |
| `--paper-2` | colors.css | `#ECE9E1` | `#1A222E` |
| `--paper-3` | colors.css | `#E2DED4` | `#26303D` |
| `--white` | colors.css | `#FFFFFF` | `#151D28` |
| `--ink-1` | colors.css | `#141B26` | `#F1F4F8` |
| `--ink-2` | colors.css | `#434C5B` | `#C3CAD5` |
| `--ink-3` | colors.css | `#5E6673` | `#9AA3B1` |
| `--ink-disabled` | colors.css | `#9BA1AA` | `#6B7583` |
| `--line` | colors.css | `#DAD6CD` | `#2C3643` |
| `--line-strong` | colors.css | `#B5B0A5` | `#465361` |
| `--cat-fire` | colors.css | `#C8322B` | – |
| `--cat-fire-ink` | colors.css | `#A3231D` | `#F09A93` |
| `--cat-fire-soft` | colors.css | `#FBE6E4` | `#2A1614` |
| `--cat-fire-on` | colors.css | `#FFFFFF` | – |
| `--cat-flood` | colors.css | `#E36B0A` | – |
| `--cat-flood-ink` | colors.css | `#9E4700` | `#F0A05C` |
| `--cat-flood-soft` | colors.css | `#FDEBDC` | `#2A1B0E` |
| `--cat-flood-on` | colors.css | `#FFFFFF` | – |
| `--cat-road` | colors.css | `#F0C419` | – |
| `--cat-road-ink` | colors.css | `#6B5500` | `#E3C55E` |
| `--cat-road-soft` | colors.css | `#FCF3CF` | `#262109` |
| `--cat-road-on` | colors.css | `#2B2200` | `#2B2200` |
| `--cat-slide` | colors.css | `#7B4A2A` | – |
| `--cat-slide-ink` | colors.css | `#6A3E22` | `#C79B7C` |
| `--cat-slide-soft` | colors.css | `#F1E6DE` | `#241A14` |
| `--cat-slide-on` | colors.css | `#FFFFFF` | – |
| `--cat-other` | colors.css | `#3F6B6B` | – |
| `--cat-other-ink` | colors.css | `#2F5252` | `#7FB5B5` |
| `--cat-other-soft` | colors.css | `#E3EDED` | `#12241F` |
| `--cat-other-on` | colors.css | `#FFFFFF` | – |
| `--cat-resolved` | colors.css | `#7A808A` | – |
| `--success` | colors.css | `#1D7043` | `#6BC191` |
| `--success-soft` | colors.css | `#E2F1E8` | `#13281D` |
| `--error` | colors.css | `#B3261E` | `#F2A19B` |
| `--error-soft` | colors.css | `#F9DEDC` | `#2C1514` |
| `--user-location` | colors.css | `#1F5FD1` | `#6AA0F0` |
| `--map-land` | colors.css | `#ECE8DF` | `#141B25` |
| `--map-block` | colors.css | `#E3DED3` | `#1B232F` |
| `--map-park` | colors.css | `#DCE3D0` | `#18251F` |
| `--map-water` | colors.css | `#C6D9E4` | `#16283A` |
| `--map-road` | colors.css | `#FFFFFF` | `#2E3A48` |
| `--map-road-casing` | colors.css | `#D3CDC0` | `#1A222D` |
| `--map-label` | colors.css | `#6E685C` | `#8B94A2` |
| `--surface-app` | colors.css | `var(--paper)` | `var(--paper)` |
| `--surface-card` | colors.css | `var(--white)` | `var(--white)` |
| `--surface-sunken` | colors.css | `var(--paper-2)` | `var(--paper-2)` |
| `--surface-inverse` | colors.css | `var(--brand-900)` | `var(--brand-900)` |
| `--surface-official` | colors.css | `var(--brand-50)` | `var(--brand-50)` |
| `--border-official` | colors.css | `var(--brand-100)` | `var(--brand-100)` |
| `--surface-ai` | colors.css | `var(--white)` | `var(--white)` |
| `--border-ai` | colors.css | `var(--line-strong)` | `var(--line-strong)` |
| `--text-primary` | colors.css | `var(--ink-1)` | `var(--ink-1)` |
| `--text-secondary` | colors.css | `var(--ink-2)` | `var(--ink-2)` |
| `--text-tertiary` | colors.css | `var(--ink-3)` | `var(--ink-3)` |
| `--text-on-primary` | colors.css | `#FFFFFF` | `#0B1220` |
| `--text-brand` | colors.css | `var(--brand-800)` | `var(--brand-800)` |
| `--text-on-inverse` | colors.css | `#FFFFFF` | `#FFFFFF` |
| `--text-on-inverse-muted` | colors.css | `var(--brand-200)` | `var(--brand-200)` |
| `--action-primary` | colors.css | `var(--brand-800)` | `var(--brand-800)` |
| `--action-primary-pressed` | colors.css | `var(--brand-900)` | `var(--brand-900)` |
| `--action-tonal` | colors.css | `var(--brand-100)` | `var(--brand-100)` |
| `--border-default` | colors.css | `var(--line)` | `var(--line)` |
| `--border-strong` | colors.css | `var(--line-strong)` | `var(--line-strong)` |
| `--on-action` | colors.css | `#FFFFFF` | `#0B1220` |
| `--pin-ring` | colors.css | `#FFFFFF` | `#151D28` |
| `--overlay-strong` | colors.css | `rgba(10,22,41,.78)` | `rgba(0,0,0,.72)` |
| `--snackbar-bg` | colors.css | `var(--brand-950)` | `#26303D` |
| `--snackbar-fg` | colors.css | `#FFFFFF` | `#F1F4F8` |
| `--snackbar-action` | colors.css | `var(--brand-200)` | `#A7C4F4` |
| `--logo-pin` | colors.css | `var(--brand-800)` | `#FFFFFF` |
| `--logo-amber` | colors.css | `var(--amber-on-light)` | `var(--amber-on-dark)` |
| `--logo-tile` | colors.css | `var(--brand-800)` | `#1E2A3D` |
| `--logo-tile-ink` | colors.css | `#FFFFFF` | `#FFFFFF` |
| `--scrim` | colors.css | `rgba(10,22,41,0.42)` | `rgba(0,0,0,.58)` |
| `--state-pressed` | colors.css | `0.12` | – |
| `--state-hover` | colors.css | `0.08` | – |
| `--font-sans` | typography.css | `'Plus Jakarta Sans',system-ui,-apple-system,'Segoe UI',sans-serif` | – |
| `--fw-regular` | typography.css | `400` | – |
| `--fw-semibold` | typography.css | `600` | – |
| `--fw-bold` | typography.css | `700` | – |
| `--fw-extrabold` | typography.css | `800` | – |
| `--fs-display` | typography.css | `28px` | – |
| `--lh-display` | typography.css | `36px` | – |
| `--fs-headline-l` | typography.css | `22px` | – |
| `--lh-headline-l` | typography.css | `28px` | – |
| `--fs-headline-m` | typography.css | `20px` | – |
| `--lh-headline-m` | typography.css | `26px` | – |
| `--fs-title-l` | typography.css | `18px` | – |
| `--lh-title-l` | typography.css | `24px` | – |
| `--fs-title-m` | typography.css | `16px` | – |
| `--lh-title-m` | typography.css | `22px` | – |
| `--fs-title-s` | typography.css | `14px` | – |
| `--lh-title-s` | typography.css | `20px` | – |
| `--fs-body-l` | typography.css | `16px` | – |
| `--lh-body-l` | typography.css | `24px` | – |
| `--fs-body-m` | typography.css | `14px` | – |
| `--lh-body-m` | typography.css | `20px` | – |
| `--fs-body-s` | typography.css | `12px` | – |
| `--lh-body-s` | typography.css | `16px` | – |
| `--fs-label-l` | typography.css | `14px` | – |
| `--lh-label-l` | typography.css | `20px` | – |
| `--fs-label-m` | typography.css | `12px` | – |
| `--lh-label-m` | typography.css | `16px` | – |
| `--type-display` | typography.css | `800 28px/36px var(--font-sans)` | – |
| `--type-headline-l` | typography.css | `800 22px/28px var(--font-sans)` | – |
| `--type-headline-m` | typography.css | `800 20px/26px var(--font-sans)` | – |
| `--type-title-l` | typography.css | `800 18px/24px var(--font-sans)` | – |
| `--type-title-m` | typography.css | `700 16px/22px var(--font-sans)` | – |
| `--type-title-s` | typography.css | `700 14px/20px var(--font-sans)` | – |
| `--type-body-l` | typography.css | `400 16px/24px var(--font-sans)` | – |
| `--type-body-m` | typography.css | `400 14px/20px var(--font-sans)` | – |
| `--type-body-s` | typography.css | `400 12px/16px var(--font-sans)` | – |
| `--type-label-l` | typography.css | `600 14px/20px var(--font-sans)` | – |
| `--type-label-m` | typography.css | `600 12px/16px var(--font-sans)` | – |
| `--space-1` | spacing.css | `4px` | – |
| `--space-2` | spacing.css | `8px` | – |
| `--space-3` | spacing.css | `12px` | – |
| `--space-4` | spacing.css | `16px` | – |
| `--space-5` | spacing.css | `20px` | – |
| `--space-6` | spacing.css | `24px` | – |
| `--space-8` | spacing.css | `32px` | – |
| `--space-10` | spacing.css | `40px` | – |
| `--screen-margin` | spacing.css | `16px` | – |
| `--touch-min` | spacing.css | `48px` | – |
| `--frame-w` | spacing.css | `360px` | – |
| `--frame-h` | spacing.css | `800px` | – |
| `--radius-xs` | spacing.css | `4px` | – |
| `--radius-sm` | spacing.css | `8px` | – |
| `--radius-md` | spacing.css | `12px` | – |
| `--radius-lg` | spacing.css | `16px` | – |
| `--radius-xl` | spacing.css | `28px` | – |
| `--radius-full` | spacing.css | `999px` | – |
| `--elev-1` | spacing.css | `0 1px 2px rgba(19,41,75,.14),0 1px 3px rgba(19,41,75,.08)` | – |
| `--elev-2` | spacing.css | `0 2px 6px rgba(19,41,75,.16),0 1px 2px rgba(19,41,75,.10)` | – |
| `--elev-3` | spacing.css | `0 6px 16px rgba(19,41,75,.18),0 2px 4px rgba(19,41,75,.10)` | – |
| `--elev-sheet` | spacing.css | `0 -4px 16px rgba(19,41,75,.12)` | – |
| `--ease-standard` | spacing.css | `cubic-bezier(.2,0,0,1)` | – |
| `--ease-decelerate` | spacing.css | `cubic-bezier(0,0,0,1)` | – |
| `--ease-accelerate` | spacing.css | `cubic-bezier(.3,0,1,1)` | – |
| `--dur-short` | spacing.css | `150ms` | – |
| `--dur-medium` | spacing.css | `250ms` | – |
| `--dur-long` | spacing.css | `350ms` | – |

## Komponen (46), urut pemakaian

| # | Komponen | Grup | Props | Android | Admin | Dipakai di (Android) |
|---|---|---|---|---|---|---|
| 1 | `Icon` | core | name, size?, fill?, weight?, color?, label?, style? | 84 | 15 | agency-apply.jsx, capture.jsx, detail-screen.jsx, docs.jsx, empty-states.jsx, feed.jsx, history.jsx, home-screen.jsx, location-picker.jsx, my-reports.jsx, notifications.jsx, officer.jsx, onboarding.jsx, permissions.jsx, profile.jsx, report-form.jsx, report-saved.jsx, rules.jsx, safety.jsx, search.jsx, settings.jsx, watch-areas.jsx |
| 2 | `Button` | core | variant?, size?, icon?, trailingIcon?, fullWidth?, disabled?, children?, onClick?, style? | 66 | 14 | agency-apply.jsx, capture.jsx, detail-screen.jsx, docs.jsx, feed.jsx, home-screen.jsx, my-reports.jsx, notifications.jsx, officer.jsx, onboarding.jsx, permissions.jsx, profile.jsx, prototype-shell.jsx, report-form.jsx, report-saved.jsx, rules.jsx, safety.jsx, settings.jsx, states.jsx, still-happening.jsx, watch-areas.jsx |
| 3 | `TopAppBar` | navigation | title?, onBack?, navIcon?, navLabel?, actions?, background?, divider? | 22 | 0 | agency-apply.jsx, detail-screen.jsx, docs.jsx, empty-states.jsx, history.jsx, my-reports.jsx, notifications.jsx, officer.jsx, onboarding.jsx, permissions.jsx, profile.jsx, report-form.jsx, report-saved.jsx, settings.jsx, states.jsx, watch-areas.jsx |
| 4 | `Skeleton` | feedback | width?, height?, radius?, circle?, style? | 20 | 0 | states.jsx |
| 5 | `IconButton` | core | icon, label, variant?, selected?, disabled?, badge?, color?, onClick?, style? | 19 | 0 | capture.jsx, home-screen.jsx, location-picker.jsx, prototype-shell.jsx, search.jsx, states.jsx |
| 6 | `CategoryChip` | incident | category?, label?, icon?, selected?, onMap?, count?, onClick? | 13 | 2 | agency-apply.jsx, feed.jsx, history.jsx, home-screen.jsx, officer.jsx, report-form.jsx, search.jsx, states.jsx |
| 7 | `CategoryGlyph` | incident | category, status?, size? | 7 | 7 | detail-screen.jsx, history.jsx, notifications.jsx, officer.jsx, safety.jsx, still-happening.jsx |
| 8 | `Logo` | brand | variant?, onDark?, height?, tagline? | 12 | 2 | app-2.jsx, app-3.jsx, app-4.jsx, app-5.jsx, app-6.jsx, app-7.jsx, app.jsx, notifications.jsx, onboarding.jsx, profile.jsx, prototype-shell.jsx |
| 9 | `TextField` | forms | label?, value?, defaultValue?, placeholder?, helper?, error?, leadingIcon?, type?, disabled?, onChange? | 7 | 6 | agency-apply.jsx, officer.jsx, settings.jsx, watch-areas.jsx |
| 10 | `BottomSheet` | navigation | children?, modal?, onDismiss?, style? | 12 | 0 | detail-screen.jsx, home-screen.jsx, my-reports.jsx, officer.jsx, profile.jsx, report-form.jsx, safety.jsx, states.jsx, still-happening.jsx, watch-areas.jsx |
| 11 | `EmptyState` | feedback | variant?, layout?, icon?, title, body?, primaryLabel?, onPrimary?, secondaryLabel?, onSecondary? | 11 | 1 | detail-screen.jsx, empty-states.jsx, history.jsx, search.jsx, states.jsx |
| 12 | `Snackbar` | feedback | message, actionLabel?, onAction?, style? | 10 | 2 | agency-apply.jsx, detail-screen.jsx, feed.jsx, home-screen.jsx, my-reports.jsx, notifications.jsx, profile.jsx, safety.jsx, still-happening.jsx, watch-areas.jsx |
| 13 | `Switch` | forms | checked?, defaultChecked?, onChange?, label?, description?, disabled? | 9 | 2 | agency-apply.jsx, officer.jsx, report-form.jsx, safety.jsx, settings.jsx |
| 14 | `TextArea` | forms | label?, value?, defaultValue?, placeholder?, maxLength?, rows?, helper?, disabled?, onChange? | 8 | 3 | detail-screen.jsx, my-reports.jsx, officer.jsx, report-form.jsx, safety.jsx |
| 15 | `BottomNav` | navigation | items?, active?, onChange? | 8 | 0 | empty-states.jsx, feed.jsx, home-screen.jsx, my-reports.jsx, profile.jsx, states.jsx, watch-areas.jsx |
| 16 | `SystemNote` | feedback | kind?, title, body?, time?, actionLabel?, onAction? | 3 | 5 | detail-screen.jsx |
| 17 | `RadioOption` | forms | label, description?, selected?, disabled?, trailing?, onSelect? | 6 | 1 | agency-apply.jsx, detail-screen.jsx, officer.jsx, settings.jsx |
| 18 | `OfficialBadge` | incident | agency, size? | 5 | 1 | agency-apply.jsx, docs.jsx, onboarding.jsx, profile.jsx |
| 19 | `IncidentCard` | incident | category, status?, statusMeta?, title, subtitle?, reports?, confirmations?, official?, variant?, showStatus?, onClick? | 4 | 1 | home-screen.jsx, onboarding.jsx, report-form.jsx, states.jsx |
| 20 | `MapPin` | incident | category, status?, count?, label?, selected?, x?, y?, onClick? | 5 | 0 | docs.jsx, home-screen.jsx, location-picker.jsx |
| 21 | `StatusChip` | incident | status?, meta?, label? | 5 | 0 | detail-screen.jsx, docs.jsx, history.jsx, officer.jsx, still-happening.jsx |
| 22 | `AuditItem` | official | kind?, actor, official?, action, reason?, time?, last? | 3 | 0 | agency-apply.jsx, detail-screen.jsx |
| 23 | `EmergencyCallout` | report | number? | 3 | 0 | report-form.jsx, safety.jsx, states.jsx |
| 24 | `Fab` | navigation | label?, icon?, extended?, onClick?, style? | 3 | 0 | feed.jsx, home-screen.jsx, states.jsx |
| 25 | `MediaTile` | incident | kind?, sensitive?, duration?, caption?, src?, width?, height?, onOpen? | 2 | 1 | detail-screen.jsx, report-form.jsx |
| 26 | `MyReportCard` | report | category, place, text?, reportedAt, sentAt?, step?, outcome?, incidentTitle?, outcomeDetail?, media?, adjustment?, onDisputeCategory?, moderation?, onModerationInfo?, onAppeal?, highlight?, onOpenIncident? | 3 | 0 | my-reports.jsx, report-saved.jsx |
| 27 | `GuidanceBar` | incident | text, source?, icon?, tone? | 2 | 0 | detail-screen.jsx, docs.jsx |
| 28 | `OfficerModeBar` | official | agency, officer? | 2 | 0 | detail-screen.jsx, officer.jsx |
| 29 | `OfficialNotice` | incident | agency, time?, title?, body, sourceLabel?, onSource? | 2 | 0 | detail-screen.jsx, officer.jsx |
| 30 | `OfflineBanner` | feedback | lastSync, detail?, variant?, onRetry? | 2 | 0 | home-screen.jsx, report-form.jsx |
| 31 | `Slider` | forms | label?, min?, max?, step?, value?, defaultValue?, marks?, format?, onChange? | 2 | 0 | settings.jsx, watch-areas.jsx |
| 32 | `AccuracyChip` | report | meters?, label?, source? | 1 | 0 | location-picker.jsx |
| 33 | `AILabel` | incident | label? | 1 | 0 | docs.jsx |
| 34 | `AISummaryCard` | incident | summary, updatedText?, basis? | 1 | 0 | detail-screen.jsx |
| 35 | `ClusterPin` | incident | count, categories?, x?, y?, selected?, onClick? | 1 | 0 | home-screen.jsx |
| 36 | `CommentItem` | incident | name?, agency?, text, time, distance?, helpfulCount?, helpful?, onHelpful?, onReport? | 1 | 0 | detail-screen.jsx |
| 37 | `IncidentFeedCard` | incident | category, status?, statusMeta?, title, area?, distance?, age?, reports?, confirmations?, comments?, official?, summary?, summaryUpdated?, media?, inconsistent?, confirmed?, onOpen?, onConfirm?, onComment? | 1 | 0 | feed.jsx |
| 38 | `MediaAddTile` | report | label?, hint?, size?, onClick?, disabled? | 1 | 0 | report-form.jsx |
| 39 | `NotificationItem` | alerts | category?, status?, icon?, title, body?, time?, context?, agency?, unread?, onClick? | 1 | 0 | notifications.jsx |
| 40 | `OtpInput` | forms | length?, value?, defaultValue?, error?, disabled?, onChange?, onComplete? | 1 | 0 | onboarding.jsx |
| 41 | `PageDots` | navigation | count?, index? | 1 | 0 | onboarding.jsx |
| 42 | `PhoneField` | forms | label?, value?, defaultValue?, prefix?, placeholder?, helper?, error?, onChange? | 1 | 0 | onboarding.jsx |
| 43 | `ReportItem` | incident | name, distance?, text, reportedAt, sentAt?, media?, onReport? | 1 | 0 | detail-screen.jsx |
| 44 | `WatchAreaItem` | alerts | kind?, name, address?, radiusText?, activeCount?, note?, enabled?, onToggle?, onEdit? | 1 | 0 | watch-areas.jsx |
| 45 | `ReportStatusTrack` | report | step?, outcome? | 0 | 0 | – |
| 46 | `UploadProgress` | report | kind?, name, state?, progress?, sizeText? | 0 | 0 | – |

## FLOWS (7 alur, 66 layar)

### Onboarding & masuk (9)

| id | Label | Catatan | Komponen layar | File |
|---|---|---|---|---|
| `onboard-1` | Onboarding 1 | Lapor walau sinyal lemah | `OnboardingScreen` | onboarding.jsx |
| `onboard-2` | Onboarding 2 | Banyak laporan jadi satu kejadian | `OnboardingScreen` | onboarding.jsx |
| `onboard-3` | Onboarding 3 | Jelas sumbernya | `OnboardingScreen` | onboarding.jsx |
| `login` | Masuk — nomor HP | Prefiks +62 tetap | `LoginPhone` | onboarding.jsx |
| `otp` | Kode OTP | Isi 000000 untuk melihat kode salah | `LoginOtp` | onboarding.jsx |
| `perm-location` | Izin lokasi | Penjelasan sebelum dialog sistem | `PermissionScreen` | permissions.jsx |
| `perm-camera` | Izin kamera | Penjelasan sebelum dialog sistem | `PermissionScreen` | permissions.jsx |
| `denied-location` | Izin lokasi ditolak | Apa yang tetap bisa dipakai | `PermissionDeniedScreen` | permissions.jsx |
| `denied-camera` | Izin kamera ditolak | Alternatif galeri atau teks | `PermissionDeniedScreen` | permissions.jsx |

### Beranda, peta & feed (11)

| id | Label | Catatan | Komponen layar | File |
|---|---|---|---|---|
| `home` | Beranda Map | Satu pin per kejadian · pengalih Peta/Feed di atas | `HomeScreen` | home-screen.jsx |
| `feed` | Beranda Feed | Satu kartu per kejadian · ringkasan AI + aksi | `FeedScreen` | feed.jsx |
| `home-offline` | Beranda — offline | Data cache diurutkan menurut jarak | `HomeScreen` | home-screen.jsx |
| `home-dense` | Peta padat + cluster | Ketuk cluster untuk memisah pin | `HomeScreen` | home-screen.jsx |
| `home-full` | Daftar penuh | Sheet tiga tinggi · ketuk panah di atas sheet | `HomeScreen` | home-screen.jsx |
| `search` | Pencarian | Pencarian terakhir | `SearchScreen` | search.jsx |
| `search-results` | Hasil pencarian | Menandai kejadian berlangsung | `SearchScreen` | search.jsx |
| `search-empty` | Pencarian tanpa hasil | Arahkan memilih titik di peta | `SearchScreen` | search.jsx |
| `home-loading` | Beranda — loading | Skeleton · FAB tetap aktif | `HomeStateScreen` | states.jsx |
| `home-empty` | Beranda — kosong | Tidak menyebut “aman” | `HomeStateScreen` | states.jsx |
| `home-error` | Beranda — error | Lapor tetap bisa | `HomeStateScreen` | states.jsx |

### Membuat laporan (8)

| id | Label | Catatan | Komponen layar | File |
|---|---|---|---|---|
| `form` | Form Lapor | Geser pin dalam lingkaran 150 m | `ReportForm` | report-form.jsx |
| `form-similar` | Ada laporan serupa | Opsional, hanya saat online · boleh dilewati | `ReportForm` | report-form.jsx |
| `form-offline` | Form Lapor — offline | Pin terkunci ke GPS · tanpa pertanyaan kemiripan | `ReportForm` | report-form.jsx |
| `form-other` | Form — kategori Lainnya | Subtipe wajib dipilih | `ReportForm` | report-form.jsx |
| `camera` | Kamera | Foto saja, maks 3 per laporan | `CameraScreen` | capture.jsx |
| `saved` | Laporan tersimpan | Kirim tidak pernah gagal karena jaringan | `ReportSaved` | report-saved.jsx |
| `reports` | Laporan Saya | Status teks & foto terpisah · satu laporan dihapus, bisa banding | `MyReports` | my-reports.jsx |
| `reports-empty` | Laporan Saya — kosong | Menyebut laporan tetap bisa offline | `MyReportsEmpty` | empty-states.jsx |

### Detail kejadian (16)

| id | Label | Catatan | Komponen layar | File |
|---|---|---|---|---|
| `detail` | Detail kejadian | Imbauan instansi di atas · gulir di dalam frame | `DetailScreen` | detail-screen.jsx |
| `detail-tip` | Detail + petunjuk | Cara membaca halaman, sekali tampil | `DetailScreen` | detail-screen.jsx |
| `detail-outside` | Detail — di luar radius | Tombol berganti menjadi Ikuti | `DetailScreen` | detail-screen.jsx |
| `detail-merged` | Kejadian tujuan gabungan | Dibuka dari notifikasi gabungan | `DetailScreen` | detail-screen.jsx |
| `detail-merge-sheet` | Koreksi penggabungan | Bukan kejadian yang sama? | `DetailScreen` | detail-screen.jsx |
| `detail-abuse` | Lapor penyalahgunaan | Per laporan atau komentar | `DetailScreen` | detail-screen.jsx |
| `detail-comments` | Komentar kejadian | Tanya-jawab · tidak menambah jumlah laporan | `DetailScreen` | detail-screen.jsx |
| `detail-comments-closed` | Komentar ditutup sementara | Ditutup moderator saat lonjakan · laporan tetap jalan | `DetailScreen` | detail-screen.jsx |
| `detail-inconsistent` | Laporan belum sejalan | Penanda AI di level kejadian | `DetailScreen` | detail-screen.jsx |
| `detail-adjusted` | Kategori disesuaikan sistem | Tag bukan sumber kebenaran | `DetailScreen` | detail-screen.jsx |
| `viewer` | Penampil foto | Konten sensitif tetap tertutup | `PhotoViewer` | capture.jsx |
| `still-happening` | Prompt “Masih terjadi?” | Untuk kejadian berstatus mereda | `StillHappeningScreen` | still-happening.jsx |
| `safety` | Kabari orang terdekat | “Saya aman” lewat aplikasi pesan sendiri | `SafetyFlow` | safety.jsx |
| `detail-loading` | Detail — loading | Skeleton mengikuti tata letak asli | `DetailStateScreen` | states.jsx |
| `detail-sparse` | Detail — data minim | Belum ada info resmi, AI, atau media | `DetailStateScreen` | states.jsx |
| `detail-error` | Detail — error | Ringkasan tersimpan tetap tampil | `DetailStateScreen` | states.jsx |

### Area Pantau & notifikasi (7)

| id | Label | Catatan | Komponen layar | File |
|---|---|---|---|---|
| `areas` | Area Pantau | Lingkaran di peta · tanpa pelacakan latar belakang | `WatchAreasScreen` | watch-areas.jsx |
| `areas-edit` | Ubah area | Radius langsung terlihat di peta | `WatchAreasScreen` | watch-areas.jsx |
| `areas-empty` | Area Pantau — kosong | Lingkaran contoh | `WatchAreasEmpty` | empty-states.jsx |
| `push` | Push notification | Ilustrasi notifikasi sistem · bisa diketuk | `PushShade` | notifications.jsx |
| `notifs` | Daftar notifikasi | Ketuk “telah digabung” → kejadian tujuan | `NotificationsScreen` | notifications.jsx |
| `notifs-empty` | Notifikasi — kosong | Menjelaskan sumber notifikasi | `NotificationsEmpty` | empty-states.jsx |
| `notif-settings` | Pengaturan notifikasi | Per jenis · jam senyap · jarak | `NotifSettingsScreen` | settings.jsx |

### Mode petugas resmi (5)

| id | Label | Catatan | Komponen layar | File |
|---|---|---|---|---|
| `officer` | Detail — mode petugas | Hanya akun instansi resmi | `OfficerFlow` | officer.jsx |
| `officer-form` | Tulis Update Resmi | Pratinjau sebelum terbit | `OfficerFlow` | officer.jsx |
| `officer-status` | Ubah status | Berlangsung / Mereda / Selesai + alasan | `OfficerFlow` | officer.jsx |
| `officer-split` | Pisahkan laporan | Masuk ke Riwayat perubahan | `OfficerFlow` | officer.jsx |
| `officer-scope` | Di luar kewenangan | BPBD tidak bisa ubah status kebakaran | `OfficerFlow` | officer.jsx |

### Profil & dokumen (10)

| id | Label | Catatan | Komponen layar | File |
|---|---|---|---|---|
| `profile` | Profil | Semua baris punya layar | `ProfileScreen` | profile.jsx |
| `history` | Riwayat kejadian | Filter kategori & laporan saya | `HistoryScreen` | history.jsx |
| `privacy-settings` | Privasi & konten | Konten sensitif · anonim · Wi-Fi | `PrivacySettingsScreen` | settings.jsx |
| `help` | Cara SIGAP RI bekerja | Alur, status, tiga sumber, FAQ | `HelpScreen` | docs.jsx |
| `rules` | Aturan komunitas | Yang berguna dan yang dilarang | `RulesScreen` | rules.jsx |
| `privacy-policy` | Kebijakan privasi | Data, masa simpan, hak kamu | `PrivacyScreen` | rules.jsx |
| `agency-1` | Akun instansi — langkah 1 | Instansi & kewenangan | `AgencyApplyScreen` | agency-apply.jsx |
| `agency-2` | Akun instansi — langkah 2 | Email dinas, NIP, surat tugas | `AgencyApplyScreen` | agency-apply.jsx |
| `agency-3` | Akun instansi — langkah 3 | Periksa & kirim | `AgencyApplyScreen` | agency-apply.jsx |
| `agency-pending` | Pengajuan diperiksa | Tetap bisa dipakai sebagai warga | `AgencyPendingScreen` | agency-apply.jsx |

<!-- INVENTORY:END -->
