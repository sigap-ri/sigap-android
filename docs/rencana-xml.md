# Rencana porting UI Compose → XML murni (MATERI_MTS.md)

Keputusan pemilik proyek 2026-12-10 (CLAUDE.md, Keputusan tambahan #31): seluruh UI Android memakai **layout XML
(View system)** sesuai `MATERI_MTS.md` §0.2, tanpa Jetpack Compose. Tampilan harus tetap sama/mirip dengan versi
Compose. Google Maps **tidak** wajib (MapLibre `MapView` tetap dipakai — sudah berbasis View).

## Prinsip
- **Yang tetap:** `:core` (Room, WorkManager, repository, model), semua `*ViewModel.kt` (tidak memakai Compose),
  `strings*.xml`, token desain, aset (ikon kategori, logo, font Inter, Material Symbols), aturan produk di CLAUDE.md.
- **Yang diganti:** semua `@Composable` di `:app` dan `:designsystem` → layout XML + custom View + style/tema.
- **Acuan tampilan:** screenshot Roborazzi versi Compose (`app/src/test/screenshots`, `designsystem/src/test/screenshots`)
  disalin ke `docs/reference-screens/` sebelum dihapus; versi XML dibandingkan terhadapnya per layar.
- Pola kode mengikuti materi: `findViewById`/ViewBinding, Activity + Intent (S3), Fragment + FragmentManager (S8),
  RecyclerView + Adapter + ViewHolder (S5), Option/Popup menu (S6), Preference (S6), Room/DataStore (S7),
  WorkManager (S9), Retrofit + Gson + `enqueue` (S10), izin `registerForActivityResult` (S11), NotificationCompat (S12).
  Kode yang bukan T1 ditandai `// [T2] mirip: …` atau `// [T3] di luar materi: …`.

## Pemetaan Compose → XML

| Compose sekarang | XML |
|---|---|
| `SigapTheme`, `SigapColors`, `SigapTypography`, `SigapDimens` | `colors.xml` + `values-night/colors.xml`, `dimens.xml`, `TextAppearance.Sigap.*`, `Theme.Sigap` (Material3 DayNight NoActionBar) — dihasilkan `tools/tokens/gen-tokens.mjs` |
| `Icon(name)` (Material Symbols, ligatur) | `SigapIconView` (TextView, `fontVariationSettings` FILL/wght/opsz) |
| `Button`, `IconButton`, `Fab` | `MaterialButton` + style `Widget.Sigap.Button.{Filled,Outlined,Text,Tonal}`, FAB |
| `TopAppBar` | `MaterialToolbar` + option menu (S6) |
| `BottomNav` kapsul kaca | `BottomNavigationView` dalam kapsul `MaterialCardView` melayang + latar kaca fallback |
| `GlassScaffold`, `glass()` (Haze) | Latar `--glass-fallback`/`--glass-tint-thick` + hairline (blur RenderEffect di Android 12+ bila memungkinkan) — dicatat di `visual-diff.md` |
| `LazyColumn` (Feed, Laporan Saya, Notifikasi, …) | `RecyclerView` + Adapter + ViewHolder |
| `IncidentFeedCard`, `MyReportCard`, `ReportItem` | layout item `item_*.xml` |
| `StatusChip`, `CategoryChip`, `OfficialBadge`, `AILabel` | `Chip`/`TextView` ber-style + drawable bentuk |
| `CategoryGlyph`, `MapPin`, `ClusterPin` | custom View (`Canvas`) — pin dirender ke bitmap untuk MapLibre |
| `BottomSheet`, sheet Beranda | `BottomSheetBehavior` / `BottomSheetDialogFragment` |
| `TextFields`, `Controls`, `OtpInput` | `TextInputLayout`, `MaterialSwitch`, `CheckBox`, `RadioButton`, `MaterialButtonToggleGroup` |
| Navigation Compose (`SigapNavHost`, route) | `MainActivity` + 4 Fragment tab (FragmentManager), layar lain = Activity + Intent extra |
| Pengaturan (`SettingsParts`) | `PreferenceFragmentCompat` dengan layout preferensi ber-style |
| `CameraFrame` (camera-compose) | CameraX `PreviewView` |
| Coil Compose | Coil `ImageView` (`coil-core`, T3) |
| Animasi Compose | `ViewPropertyAnimator`, Fragment transition, `TransitionManager` |

## Tahap (satu tahap = satu gerbang "Selesai jika")

| # | Tahap | Selesai jika |
|---|---|---|
| X0 | Keputusan & rencana; screenshot acuan disalin | dokumen ini + CLAUDE.md #31 + `docs/reference-screens/` |
| X1 | Fondasi: minSdk 29, dependensi View (appcompat, material, fragment, recyclerview, constraintlayout, preference), generator token → resource XML, tema, gaya teks, `SigapIconView` | `:designsystem:assembleDebug` hijau, tema & token XML lengkap |
| X2 | Komponen design system XML (tombol, chip, kartu, banner, empty state, field, pin, glyph, toolbar, bottom nav, sheet) + katalog komponen (Activity debug) | katalog tampil terang/gelap, dibandingkan dengan screenshot acuan |
| X3 | Kerangka: `MainActivity` + Fragment tab + navigasi Intent, deep link, notifikasi | aplikasi mock jalan, pindah tab & layar |
| X4 | Beranda (peta + sheet) & Feed (RecyclerView), Pencarian | sama dengan acuan |
| X5 | Detail kejadian, penampil foto, sheet konfirmasi/komentar | sama dengan acuan |
| X6 | Form Lapor, kamera, Laporan tersimpan, Laporan Saya | sama dengan acuan |
| X7 | Area Pantau, Notifikasi, Profil, Pengaturan (Preference), dokumen, instansi | sama dengan acuan |
| X8 | Onboarding, Masuk/OTP, izin, mode petugas, menu debug mock | sama dengan acuan |
| X9 | Retrofit + Gson menggantikan supabase-kt (PostgREST, Auth OTP, Storage) | varian prod terkompilasi, uji Retrofit dengan MockWebServer |
| X10 | Hapus Compose & Haze, uji dipindah (Robolectric + Roborazzi View), `checkDesignRules` untuk XML, tabel tier §0.4 | `check` hijau, tidak ada dependensi `androidx.compose` |

## Status (2026-12-12)
X0–X8 selesai; X10 sebagian: seluruh kode & dependensi Compose/Haze/Navigation Compose dihapus, `:app` (mock & prod) terkompilasi tanpa Compose. Uji screenshot Compose dihapus; `FlowCoverageTest` kini memeriksa setiap id FLOWS menunjuk kelas layar View yang ada, `ComponentCoverageTest` memeriksa padanan View tiap komponen design, `TokenParityTest` membandingkan resource XML dengan token CSS. Belum: X9 (Retrofit menggantikan supabase-kt), uji screenshot View (Roborazzi + Robolectric) dan verifikasi di emulator.

## Status (2026-12-13)
Verifikasi emulator seluruh layar selesai (mock, terang/gelap, font 1,3) + perbaikan; sisa UI yang dibangun dari kode dipindah ke XML. **X9 selesai**: Retrofit + Gson menggantikan supabase-kt (uji MockWebServer). Sisa: uji screenshot View (Roborazzi), uji dengan proyek Supabase sungguhan (menunggu kredensial pemilik).

## Pertanyaan terbuka
- Q-X1: Push dari server (FCM, S12) ikut ditambahkan? Butuh proyek Firebase + `google-services.json` dari pemilik.
- Q-X2: Realtime Supabase tidak punya padanan Retrofit — **diputuskan pemilik 2026-12-13**: muat ulang saat layar dibuka / tarik-untuk-muat-ulang + WorkManager periodik (T2), tanpa FCM.
