# Tinjauan teknis SIGAP RI — 2026-10-16

Tinjauan menyeluruh atas frontend (Android + panel web), rencana backend, dan usulan SQL lama sebelum backend NestJS
dibangun. Setiap temuan punya bukti (file:baris) dan tindakan. Kolom **Status** diperbarui di akhir pengerjaan
(B1–B11, 2026-10-16).

> **Catatan 2026-10-18:** backend pindah ke repo terpisah `SIGAPRI_BE` (CLAUDE.md » Keputusan tambahan #26). Jalur
> `backend/…` di dokumen ini = akar repo itu (mis. `backend/src/` → `SIGAPRI_BE/src/`).

Tingkat: **Tinggi** = bug/risiko yang terasa pengguna atau keamanan · **Sedang** = berisiko saat produksi / sulit
dirawat · **Rendah** = kerapian.

Status: **Selesai** = diperbaiki dan diuji · **Sebagian** = sebagian diperbaiki, sisanya butuh keputusan/data ·
**Rekomendasi** = sengaja tidak dikerjakan di tahap backend (di luar cakupan), dicatat untuk tahap berikut.

## 1. Aplikasi Android
| ID | Tingkat | Temuan | Bukti | Tindakan | Status |
|---|---|---|---|---|---|
| A1 | Tinggi | **Cache kejadian tidak pernah dibersihkan.** Kejadian yang sudah digabung/dihapus server tetap tampil sebagai pin ganda selamanya; `retainOnly` ada tetapi tidak pernah dipanggil (kode mati). | `core/.../repository/IncidentRepository.kt:69`, `core/.../local/Daos.kt:142` | Setelah refresh berhasil, buang kejadian di dalam radius yang tidak dikembalikan server; hapus kode mati | **Selesai** — `IncidentRepository.staleIds`, uji `DataLayerTest.cacheKejadian_yangTidakDikembalikanServerLagi_…` |
| A2 | Tinggi | **Lapisan data prod satu kelas 374 baris** (`SupabaseBackend`) yang mengimplementasikan 4 antarmuka sekaligus, nama RPC berupa string, dan pemetaan error keliru: 401/403 dari Auth dianggap "kode OTP salah". | `app/src/prod/.../SupabaseBackend.kt`, `SupabaseAuth.kt:46` | Diganti klien REST per domain di atas satu klien yang memetakan status HTTP di satu tempat | **Selesai** — `prod/net` (`HttpTransport`, `HttpFailures`, `ApiClient`), `prod/auth`, `prod/api` (`IncidentApi`, `ReportApi`+`TusUploader`, `UserApi`, `OfficerApi`); 27 uji MockEngine + uji asap ke backend sungguhan |
| A3 | Sedang | **Outbox tidak terikat akun.** Laporan yang belum terkirim milik akun A ikut terkirim atas nama akun B bila B masuk di HP yang sama. | `ReportRepository.kt:59`, `ProfileRoutes.kt:104` | Rekomendasi: simpan `owner_id` di baris outbox; kirim hanya bila sesi = pemilik. Butuh keputusan produk (design: "laporan menunggu dikirim setelah masuk lagi") | **Sebagian** — saat akun dihapus, outbox & foto akun itu dibuang (`ReportRepository.clearForDeletedAccount`). Keluar lalu masuk dengan akun lain masih menunggu keputusan produk |
| A4 | Sedang | **Lapisan tidak konsisten.** Kejadian & laporan lewat repository, sedangkan profil, Area Pantau, dan notifikasi dipanggil langsung dari ViewModel ke antarmuka backend; beberapa ViewModel tinggal dalam satu file `*Routes.kt`. | `feature/profile/ProfileRoutes.kt`, `feature/notifications/NotificationsRoutes.kt` | Satu ViewModel per file; aturan lapisan tertulis | **Selesai (2026-10-18)** — 18 ViewModel dipindah ke `XViewModel.kt` dan aturannya diperiksa `checkDesignRules` (#4). Lapisan **diputuskan**: repository hanya untuk data ber-cache/outbox (kejadian, laporan); data online-saja (profil, Area Pantau, notifikasi, pengajuan) dipanggil ViewModel langsung lewat antarmuka `*Backend` — repository yang hanya meneruskan panggilan = kode mati. Tipe bersama keluar dari fitur Beranda: `UiMessage` → `ui/`, `DEFAULT_CENTER` → `LocationProvider`, format radius/koordinat → `SigapFormat`, `dialEmergency` → `platform/` (ketergantungan melingkar `report` ↔ `reports` hilang) |
| A5 | Sedang | **Build rilis belum disiapkan:** tanpa R8/minify, tanpa signing config, `versionCode` tetap 1. | `app/build.gradle.kts` | Aktifkan R8 + aturan kotlinx.serialization/Ktor, signing dari `keystore.properties` | **Sebagian (2026-11-29)** — R8 + shrink resources, signing dari `keystore.properties`, versionCode lewat properti; menunggu keystore rilis dari pemilik proyek dan uji build rilis di emulator |
| A6 | Sedang | **Tanpa pelaporan crash.** | `gradle/libs.versions.toml` | Firebase Crashlytics (proyek Firebase sudah dibutuhkan untuk push) | **Rekomendasi** |
| A7 | Sedang | **Foto laporan tidak pernah tampil** (placeholder), karena belum ada URL foto (api-gaps G15). | `DetailSections.kt`, `MediaTile` | Endpoint foto (V44) + tampilan foto nyata di varian prod | **Selesai** — `remotePhoto` + `PhotoUrls` per flavor; foto sensitif tetap tertutup |
| A8 | Rendah | `FakeBackend` 721 baris memuat semua domain sekaligus. | `core/.../fake/FakeBackend.kt` | Pecah per domain bila disentuh lagi | **Diterima** — sudah dibagi per antarmuka dengan pembatas bagian; domainnya berbagi satu state tiruan (laporan & aksi petugas mengubah kejadian yang sama), jadi memecah ke beberapa kelas tetap butuh satu penyimpan bersama tanpa mengurangi kerumitan. Hanya dipakai varian mock & uji |
| A9 | Rendah | Beberapa layar Compose panjang (`HomeScreen` 576, `DetailScreen` 543, `OnboardingScreens` 485 baris). | `feature/home`, `feature/detail` | Pecah per bagian seperti `DetailSections.kt` | **Diterima** — layar sudah dipecah Route / Screen / Sections / Sheets / ViewModel; ±100 baris tiap file adalah impor dan fungsi terpanjang ±200 baris (`DetailContent`). Dipecah lagi saat bagian itu diubah, bukan sekadar mengurangi jumlah baris |
| A10 | Rendah | Token sesi prod disimpan supabase-kt tanpa enkripsi tambahan. | `SupabaseBackend.kt:82` | Token REST disimpan terenkripsi (Android Keystore, AES-GCM) | **Selesai** — `EncryptedTokenStore` + `KeystoreTokenCipher`; refresh token ditulis sinkron agar tidak dipakai ulang |

## 2. Panel moderasi (web)
| ID | Tingkat | Temuan | Bukti | Tindakan | Status |
|---|---|---|---|---|---|
| W1 | Tinggi | **Token sesi panel disimpan di `sessionStorage`**, bisa dibaca skrip bila terjadi XSS. | `admin/src/api/httpApi.ts:4` | Sesi lewat cookie httpOnly + header anti-CSRF | **Selesai** — cookie `sigap_panel` httpOnly/SameSite=Strict + `X-Sigap-Panel: 1` + cek Origin; dibuktikan di browser (`document.cookie` kosong) |
| W2 | Sedang | Dua klien API (`httpApi` mock, `supabaseApi` prod) dengan bentuk data berbeda. | `admin/src/api/supabaseApi.ts` | Satu klien `httpApi` untuk mock (MSW) dan NestJS | **Selesai** — supabase-js dan `supabaseApi.ts` dihapus |
| W3 | Sedang | Copy "Kode verifikasi sudah dikonfirmasi" padahal tidak ada langkah kode email. | `admin/src/pages/AccountsQueue.tsx:133` | "Domain .go.id cocok dengan instansi." (opsi B) | **Selesai** |
| W4 | Rendah | Gaya inline (`style={{…}}`) tersebar di halaman. | `admin/src/pages/*.tsx` | Pindahkan ke kelas di `styles/admin.css` saat halaman disentuh | **Rekomendasi** |

## 3. Usulan SQL lama (`supabase/migrations/0001_proposal.sql`, kini dihapus) — bug yang tidak boleh terbawa
| ID | Tingkat | Temuan | Tindakan | Status |
|---|---|---|---|---|
| S1 | Tinggi | `reports.text` wajib 1–500 karakter, padahal form boleh tanpa teks | Backend: teks 0–500 | **Selesai** (`reports.service.ts`, hanya batas atas) |
| S2 | Tinggi | Gabung manual "Mungkin terkait" tidak memperbarui kejadian asal | Hitung ulang kedua kejadian; kejadian kosong ditandai `merged_into_id` | **Selesai** (`panel-agency.service.ts` P12) |
| S3 | Sedang | Laporan penyalahgunaan ganda dari akun yang sama tetap menambah hitungan | Hitung dari `abuse_flags` (unik per akun) | **Selesai** (`flags.service.ts`) |
| S4 | Sedang | Tidak ada transisi otomatis Mereda (6 jam) dan Selesai (24 jam) | Pekerjaan terjadwal #1–#2 | **Selesai** (`jobs/`, uji jam tiruan) |
| S5 | Sedang | Nama anonim tidak konsisten ("Warga" vs "Warga (anonim)") | Satu fungsi `publicName()` | **Selesai** (`domain/names.ts`) |
| S6 | Rendah | Banyak waktu memakai `now()` SQL, sulit diuji | Semua aturan waktu memakai `Clock` | **Selesai** (`common/clock.ts`, FakeClock di uji) |

## 4. Rencana backend — penyesuaian setelah ditinjau
| ID | Rencana | Diubah menjadi | Alasan |
|---|---|---|---|
| P1 | Prisma | **SQL migrasi biasa + Kysely** (query builder bertipe) | Logika inti berbentuk SQL (jarak, kunci baris, advisory lock, trigger, RLS). Migrasi `.sql` bisa dibaca dan dijalankan langsung di Supabase. Prisma sedang menuju versi 8 (RC per Oktober 2026). |
| P2 | `@tus/server` + `@tus/s3-store` | **Server tus minimal milik sendiri** (POST/HEAD/PATCH, potongan di Postgres) | Foto maks 5 MB; ±150 baris yang teruji penuh lebih mudah dipahami dan aman untuk banyak instance |
| P3 | NestJS 11 | **Tetap NestJS 11** | NestJS 12 (27 Agustus 2026) hanya ESM; ekosistem uji belum matang. Upgrade = pekerjaan terpisah |
| P4 | Antrean push di job #5 | Notifikasi dibuat **saat kejadian berubah** (transaksi yang sama); job #5 hanya mengirim push | Tanpa jeda dan tanpa notifikasi ganda |
| P5 | JWT access token | **Token acak 256-bit, hash SHA-256 di DB** | Bisa dicabut seketika (keluar, hapus akun, refresh dipakai ulang) tanpa daftar hitam dan tanpa kunci tanda tangan yang harus dirotasi |
| P6 | Foto/dokumen lewat URL bertanda tangan | **Dialirkan backend** dari bucket privat | Hak akses diperiksa setiap permintaan; URL tidak bisa dibagikan ulang |
| P7 | Firebase lewat `google-services.json` | **Nilai `sigap.firebase.*` di `local.properties`**, inisialisasi manual | Tidak ada file konfigurasi di repo; varian mock tidak butuh proyek Firebase |

## 5. Prinsip struktur kode backend (sesuai kode yang dibangun)
- **Satu folder per domain** di `backend/src/modules/<domain>/`:
  - `*.controller.ts` — HTTP saja: rute, skema zod request, aturan akses.
  - `*.service.ts` — aturan bisnis + query Kysely bertipe milik domain itu.
  - `*.repository.ts` / `*.mapper.ts` — **hanya bila dipakai lintas modul** (`incidents`, `users`).
  Koreksi dari versi awal dokumen ini, yang menyebut repository di setiap modul: modul terbesar ±350 baris dan query
  Kysely sudah bertipe dan mudah dibaca, sehingga lapisan repository untuk query sekali pakai hanya menambah lompatan
  file. Bila sebuah service melewati ±400 baris atau query-nya mulai dipakai modul lain, query dipindah ke repository.
- **Aturan bisnis murni** (ambang 300 m, 90 menit, jam kerja, nama ringkas, deteksi tautan/nomor HP) ada di `src/domain/` tanpa ketergantungan NestJS/DB, diuji di tepi ambangnya.
- **Satu katalog error** (`src/common/errors.ts`): 77 kode, status HTTP, dan pesan.
- **Tidak ada `now()` tersembunyi**: waktu selalu dari `Clock`.
- **Kontrak = uji**: setiap respons di uji e2e divalidasi terhadap `backend/openapi.yaml`, dan daftar rute NestJS harus sama dengan isi OpenAPI.

## 6. Temuan baru saat pengerjaan (untuk pemilik proyek)
| ID | Tingkat | Temuan | Tindakan |
|---|---|---|---|
| N1 | Sedang | Tabel `public_holidays` belum berisi data → tenggat "jam kerja" belum mengecualikan libur nasional & cuti bersama | Isi tiap tahun (SKB libur nasional & cuti bersama), api-gaps G10 |
| N2 | Sedang | Gazetteer `places` kosong di produksi → pencarian tempat kosong, nama tempat laporan bergantung petunjuk HP | Impor jalan/kelurahan Jakarta (mis. OpenStreetMap), api-gaps G5 |
| N3 | Rendah | Folder `.data/test-storage` repo backend berisi file sisa uji (sudah di-.gitignore) | Boleh dihapus kapan saja; uji membuat ulang |

## 7. Evaluasi terhadap rencana (B0–B11) dan permintaan pemilik proyek
| Butir rencana | Target | Hasil | Status |
|---|---|---|---|
| Endpoint REST | 64 | 67 (+3 foto/dokumen sesuai keputusan default), daftar rute = OpenAPI (diuji) | Sesuai |
| Fungsi FE tersambung | 56 + 3 baru | Android 36/38 + 4 baru, panel 22/22 | Sesuai |
| Pekerjaan terjadwal | 9 | 9, diuji dengan jam tiruan | Sesuai |
| Kode error | ±40 | 77 dalam satu katalog | Sesuai (lebih rinci) |
| Keamanan OWASP API Top 10 + kontrol komunitas | Uji otomatis per kontrol | Uji BOLA, peran, CSRF, CORS, pembatas request, field asing, unggahan berbahaya, refresh token dipakai ulang; gitleaks + semgrep + `npm audit` di CI | Sesuai — Dependabot & branch protection diaktifkan pemilik proyek |
| Gerbang mutu backend | TS strict, lint 0, cakupan ≥ 85% | 289 uji, cakupan baris 95,01%, lint & typecheck bersih | Sesuai |
| B8 push sampai ke emulator | Push nyata | Pengirim FCM + penerima Android + daftar token diuji dengan tiruan; **belum** dicoba dengan proyek Firebase sungguhan | Sebagian — butuh proyek Firebase |
| B9 Ringkasan AI | Generator Claude + penjaga | Penjaga isi & aturan "tidak pernah push/imbauan" diuji; **belum** dicoba dengan kunci API sungguhan | Sebagian — butuh `ANTHROPIC_API_KEY` |
| B10 Android | REST + Keystore + tus + network config, supabase-kt dibuang | Selesai, 29 uji klien prod | Sesuai |
| B10 Panel | httpApi + cookie, supabase-js dibuang | Selesai, 48 uji + bukti browser | Sesuai |
| B11 uji asap emulator | Alur lengkap di emulator | Diganti uji asap JVM yang menjalankan **kode klien prod yang sama** ke backend lokal (37 permintaan nyata) + panel di browser. Alur di **UI emulator** belum dijalankan Claude → `docs/panduan-uji-manual.md` | Sebagian — uji manual pemilik proyek |
| B11 uji beban ringan (k6, usulan) | 50 req/dtk Beranda | Tidak dikerjakan (opsional) | Belum |
| Checklist ASVS L2 di laporan akhir | Ditandai | Kontrol dipetakan di rencana §8 dan diuji; checklist formal per butir ASVS belum dibuat | Belum |

Penyimpangan yang disengaja (alasan di §4): Kysely alih-alih Prisma, tus milik sendiri, token acak alih-alih JWT, foto
dialirkan backend, Firebase tanpa `google-services.json`, repository hanya untuk query lintas modul (§5).

Permintaan pemilik proyek: (1) laporan kekurangan FE/BE → §1–§3 dan §6; (2) kode mudah dirawat dan tersegmentasi →
backend per domain + aturan murni di `domain/`, Android prod per lapisan (`net`/`auth`/`api`/`push`), satu tempat untuk
aturan status HTTP, error, dan ambang; sisa perapian FE lama (A4, A8, A9, W4) dicatat sebagai rekomendasi (diperbarui di §8); (3) rencana
dijalankan → tabel di atas; (4) evaluasi → bagian ini.

## 8. Perapian & pengaman kode mati (2026-10-18)
Permintaan pemilik proyek: kode FE & BE mudah dirawat jangka panjang, tanpa kode mati, strukturnya mudah dipahami.
Prinsipnya: setiap aturan struktur **diperiksa mesin**, supaya tetap berlaku setelah tim bertambah.

**Pengaman kode mati (gerbang wajib, gagal = merah):**
| Bagian | Pemeriksa | Yang ditangkap |
|---|---|---|
| Android | Kotlin `allWarningsAsErrors` (`android/build.gradle.kts`) | variabel/parameter tak terpakai, API usang, cast tak aman |
| Android | lint `UnusedResources` + `UnusedIds` = error (`android/lint.xml`) | string, warna, drawable yang tidak dipakai |
| Android | `checkDesignRules` #4 | ViewModel di luar file `XViewModel.kt` |
| Panel | `npm run check:unused` (knip) | file, export, dan dependensi npm yang tidak dipakai |
| Backend | `npm run check:unused` (knip) di `npm run check` | file, export, dan dependensi npm yang tidak dipakai |

**Kode mati yang dibuang:**
- Backend: `zQueryNumber`, 9 export yang hanya dipakai di filenya sendiri, `@nestjs/testing`, kolom `users.home_area_label` (migrasi `0003`, field `UserProfile.home_area_label`).
- Panel: `STATUSES` dan 8 export lokal.
- Android:
  - `UserProfile.homeAreaLabel` dan `SigapDatabase.inMemory()` (uji memakai `Room.inMemoryDatabaseBuilder`);
  - API FCM usang `getToken`/`onNewToken`, diganti `register`/`onRegistered`.

**Struktur Android (aturan, berlaku untuk kode baru):**
- Per layar: `XScreen.kt` (UI tanpa state, dipakai preview/screenshot), `XViewModel.kt` (state + aksi, satu ViewModel per file), `XRoute.kt`/`XRoutes.kt` (sambungan ViewModel ↔ layar + navigasi). Layar besar dipecah ke `XSections.kt`/`XSheets.kt`.
- Lapisan data: ViewModel → `*Repository` (`:core`) bila data punya cache Room/outbox (kejadian, laporan). Data online-saja → ViewModel langsung ke antarmuka `*Backend`. Implementasinya per flavor: `FakeBackend` (mock) / `prod/api/*` (prod).
- Fitur tidak saling meminjam helper. Yang dipakai lebih dari satu fitur tinggal di `ui/` (`UiMessage`, pemetaan model → komponen), `platform/` (intent, notifikasi), atau `:core` (`SigapFormat`, `LocationProvider`). Rujukan antar-fitur yang tersisa hanya komposisi satu arah (Detail memakai lembar aksi petugas; "Laporan tersimpan" memakai kartu laporan).
- Prod: `prod/net` (HTTP + aturan status) → `prod/auth` (sesi) → `prod/api` (satu kelas per domain) → `prod/push`.

**Sisa yang sengaja tidak diubah:** A8 dan A9 (alasan di tabel §1), W4 (gaya inline panel memakai token CSS; dipindah ke kelas saat halaman disentuh, karena panel belum punya uji screenshot).

## 9. Evaluasi keamanan (2026-11-26) dan perbaikannya (2026-11-30)
Ditinjau langsung di kode backend, panel, dan Android. Yang sudah kuat: akses tolak-semua + uji rute = kontrak, token
acak ter-hash + refresh sekali pakai, argon2id + TOTP anti-pakai-ulang, cookie httpOnly/Secure/SameSite=Strict, anti-CSRF
dua lapis, log tanpa data pribadi, SQL berparameter, EXIF dihapus di HP & server, log audit append-only.

| # | Tingkat | Temuan | Status |
|---|---|---|---|
| S1 | Sedang | Panel build tanpa `VITE_API_URL` diam-diam jatuh ke mode tiruan; kode & kata sandi uji ikut `dist` | **Selesai** — mock hanya saat pengembangan (`import.meta.env.DEV`), build produksi tanpa URL menolak jalan; `dist` diperiksa bebas mock |
| S2 | Sedang | `npm start` tanpa `NODE_ENV` = `development` → pengaman produksi mati, kode OTP ke log | **Selesai** — `main.ts` menolak jalan tanpa `NODE_ENV` |
| S3 | Sedang | Titik pusat kejadian = titik tepat pelapor pertama (publik), bertentangan dengan keputusan #25 | **Menunggu keputusan** pemilik proyek (pilihan: bulatkan titik publik untuk kejadian "Belum terkonfirmasi" / titik pusat rata-rata) |
| S4 | Sedang | Tanpa batas OTP jangka panjang (±12 tebakan/jam terus-menerus) | **Selesai (angka usulan)** — maks 10 kode/nomor/24 jam; uji `auth.e2e` |
| S5 | Sedang | Syarat deploy belum tertulis (panel & API satu domain induk, header keamanan panel) | **Selesai** — `SIGAPRI_BE/docs/setup.md` §2.3 "Syarat deploy" |
| S6 | Rendah | Celah dependensi baru | **Selesai** — runtime backend & panel 0 celah; sisa 18 moderate hanya di rantai `jest` (alat uji, perbaikan butuh turun versi mayor) |
| S7 | Rendah | `TRUST_PROXY` tidak wajib di produksi | **Selesai** — wajib ditulis eksplisit; uji `env.spec` |
| S8 | Rendah | Pembatas request per IP di memori (per instance) | **Didokumentasikan** — `docs/setup.md` §2.3; batas bisnis sudah di DB |
| S9 | Rendah | Pesan "terkunci" panel membocorkan email terdaftar | **Selesai** — "dikunci" hanya untuk yang tahu kata sandi; penebak mendapat jawaban sama dengan email tak terdaftar |
| S10 | Rendah | Kunci enkripsi tidak bisa dirotasi | **Selesai** — `npm run keys:rotate` (satu transaksi; uji `key-rotation.e2e`); prosedur di `docs/setup.md` |
| S11 | Info | Foto bertanda sensitif bisa diunduh utuh lewat API (buram hanya di aplikasi) | **Menunggu keputusan** — sesuai design (ketuk untuk melihat); opsi: server mengirim versi buram |
| S12 | Rendah | Uji panel bisa gagal di CI lambat (batas 5 dtk) | **Selesai** — `testTimeout` 15 dtk |
