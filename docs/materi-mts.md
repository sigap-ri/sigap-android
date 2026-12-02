# Materi MTS di SIGAP RI

Pemetaan materi kelas *Mobile Technology Solution* (BINUS, 13 sesi; file `MATERI_MTS.md` milik pemilik proyek) ke kode
SIGAP RI, dengan format tabel §0.4 materi. Dipakai untuk presentasi project (S13) dan sebagai acuan saat menambah fitur.

**Prinsip penerapan** (disepakati 2026-11-29):
- **UI tidak diubah.** Materi mewajibkan layout XML, sedangkan aplikasi ini 66 layarnya sudah Compose (design system +
  203 screenshot uji). Menulis ulang ke XML berarti merusak UI yang sudah lulus uji. Materi sendiri menyatakan
  "ikuti konvensi project yang sudah ada dulu" (§0.2 no. 4), jadi konsep tiap sesi diterapkan dengan padanan Compose.
- Hanya perubahan yang membuat aplikasi lebih baik yang diterapkan. Yang merusak atau tidak menambah nilai tidak dipakai.
- Tier: **T1** = pola persis dari slide · **T2** = satu konteks dengan slide · **T3** = di luar materi (alasannya ditulis).

## Pemetaan per sesi
| Sesi | Materi | Tier | Di SIGAP RI | Catatan |
|---|---|---|---|---|
| S1 | Kotlin, Android Studio, emulator | T1 | Seluruh aplikasi Kotlin; dijalankan di emulator AVD | |
| S2 | Activity lifecycle | T2 | `ViewModel` + `SavedStateHandle` (form laporan & kamera bertahan saat rotasi / proses dimatikan), `collectAsStateWithLifecycle` (berhenti mengumpulkan data saat layar di latar) | Padanan Compose dari callback lifecycle |
| S3 | Intent implisit | T1/T2 | `ACTION_DIAL` 112 (`platform/EmergencyCall.kt`), `ACTION_SEND` "Saya aman", `ACTION_SENDTO` email privasi, `ACTION_VIEW` sumber info resmi | |
| S3 | Activity Result API | T2 | Izin kamera/lokasi/notifikasi, Photo Picker, pemilih dokumen (`CameraRoute.kt`, `OnboardingRoutes.kt`, `ProfileRoutes.kt`) | `registerForActivityResult` versi Compose: `rememberLauncherForActivityResult` |
| S3 | App structure (UI / Data / Domain layer) | T1 | Tiga modul: `:designsystem` (UI), `:core` (data + domain), `:app` (layar) | Aturan lapisan: `docs/tinjauan-teknis.md` §8 |
| S4 | Layout XML, ConstraintLayout | **T3** | Jetpack Compose (`Column`, `Row`, `Box`) | Alasan: lihat prinsip di atas |
| S5 | RecyclerView + Adapter | **T3** | `LazyColumn` (Feed, Laporan Saya, notifikasi) | Padanan Compose; tanpa Adapter/ViewHolder |
| S6 | Styles & Themes, dark mode | T2 | `SigapTheme` dari `design/tokens`, `darkColorScheme` dari blok `[data-theme="dark"]` | Warna lewat tema, tidak hardcode (diperiksa `checkDesignRules`) |
| S6 | Settings | T2 | Layar Privasi & konten, Pengaturan notifikasi | Disimpan DataStore (S7), bukan Preference library |
| S7 | DataStore | T1 | `core/.../settings/Settings.kt` (anonim bawaan, unggah Wi-Fi, media sensitif) | |
| S7 | Room | T1 | Outbox laporan + cache kejadian (`core/.../data/local/`), migrasi skema v1→v2 | KSP, bukan kapt (lebih cepat, kapt sudah usang) |
| S7 | App-specific storage | T1 | Foto draf di `filesDir` (`CoreModule.kt`) | |
| S7 | SharedPreferences | T2 | Token sesi **terenkripsi** Android Keystore (`prod/auth/EncryptedTokenStore.kt`) | Sesuai §7: hanya token, tidak pernah kata sandi |
| S8 | Fragment | **T3** | Navigation Compose (`navigation/SigapNavHost.kt`) | Padanan Compose; bottom nav di Beranda |
| S9 | WorkManager | T1 | Kirim laporan & foto saat ada sinyal, constraint jaringan + backoff eksponensial (`core/.../work/OutboxWork.kt`) | Inti offline-first |
| S9 | Coroutines / `Dispatchers.IO` | T2 | Semua akses jaringan & database di luar main thread | |
| S9 | Foreground service | — | **Sengaja tidak dipakai** | Aturan produk: tanpa pelacakan lokasi di latar; unggahan cukup WorkManager |
| S10 | REST + JSON | T2 | Klien REST ke backend NestJS (`prod/api/*`) | |
| S10 | Retrofit + Gson | **T3** | Ktor + kotlinx.serialization | Alasan: tanpa refleksi (aman untuk R8), satu pustaka JSON dengan backend & uji; keputusan proyek di CLAUDE.md » Stack |
| S10 | Upload foto `@Multipart` | **T3** | Protokol tus (`prod/api/TusUploader.kt`) | Unggahan bisa dilanjutkan setelah sinyal putus — wajib untuk aplikasi darurat |
| S11 | Izin lokasi coarse + fine, jelaskan dulu, tetap jalan bila ditolak | T1 | Layar izin + layar "izin ditolak" (`OnboardingRoutes.kt`); `ACCESS_BACKGROUND_LOCATION` tidak dideklarasikan (diuji `ManifestPermissionsTest`) | Persis prinsip §3.1 no. 9 |
| S11 | FusedLocationProviderClient | **T3** | `LocationManager` (`prod/.../platform/DeviceLocation.kt`) | Alasan: tetap jalan di HP tanpa Google Play Services |
| S11 | Maps SDK + marker | **T3** | MapLibre + tile OpenFreeMap, pin per status | Alasan: tanpa API key & biaya; atribusi © OpenStreetMap |
| S12 | Channel + `NotificationCompat` + `POST_NOTIFICATIONS` | T1 | `platform/PushNotifier.kt` | |
| S12 | Notifikasi bisa diklik + action button + teks panjang | T2 | `PendingIntent` immutable ke deep link, tombol "Lihat di peta" / "Area Pantau", `BigTextStyle` | Persis snippet T2 materi |
| S12 | FCM | T2 | Data message → `SigapMessagingService` → `PushNotifier`; token dikirim ke backend (`PushTokenSync`) | Firebase diinisialisasi dari `local.properties` (tanpa `google-services.json` di repo) — aturan §0.2 no. 7 |
| S13 | Build rilis: R8, shrink resources, signing, versionCode | T2 | `app/build.gradle.kts` + `app/proguard-rules.pro`; kunci di `android/keystore.properties` (tidak di-commit) | Ditambahkan 2026-11-29 |
| §3 | UI guideline M3 | T1 | Hierarki tombol, state disabled/loading, target sentuh ≥ 48 dp, teks dalam sp, deskripsi aksesibilitas | Diaudit otomatis di uji screenshot |
| §7 | Anti-pattern | T1 | Tanpa `GlobalScope`, `AsyncTask`, `startActivityForResult`, query di main thread, API key di kode; `!!` dirapikan 2026-11-29 | `allowMainThreadQueries` hanya di uji |

## Checklist publikasi (S13)
- [x] `applicationId` tetap (`id.sigapri`), `versionCode`/`versionName` lewat `-Psigap.versionCode` / `-Psigap.versionName`.
- [x] R8 + shrink resources di build rilis; cleartext HTTP dilarang di rilis.
- [ ] Buat keystore rilis + `android/keystore.properties` (pemilik proyek, jangan di-commit).
- [ ] Generate Signed App Bundle (`.aab`) dan uji build rilis di emulator/HP.
- [ ] Play Console: store listing, kebijakan privasi, **Data safety**, tautan web hapus akun, content rating, closed testing.
