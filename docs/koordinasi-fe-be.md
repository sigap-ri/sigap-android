# Koordinasi FE ↔ BE — SIGAP RI

> Salinan identik ada di kedua repo (`SIGAPRI_FE/docs/` dan `SIGAPRI_BE/docs/`); ubah keduanya sekaligus.
> Status terakhir: 2026-12-01. Serah terima backend: `SIGAPRI_BE/docs/serah-terima-be.md`.

## 1. Dua repo, siapa memiliki apa
| Repo | Isi | Pemilik |
|---|---|---|
| `SIGAPRI_FE` | `android/` (aplikasi warga & petugas), `admin/` (panel moderasi web), `design/` (design system dari tim desain, read-only), `tools/` (generator data contoh), **keputusan produk** (`CLAUDE.md` » Keputusan tambahan) | Tim FE |
| `SIGAPRI_BE` | `src/` (NestJS), `migrations/` (PostgreSQL), **kontrak API** (`openapi.yaml` + `docs/api.md`), `fixtures/fe/` (snapshot data contoh FE) | Tim BE |

Clone keduanya **berdampingan** (`Documents/SIGAPRI_FE`, `Documents/SIGAPRI_BE`): skrip lintas repo mengandalkannya.
Operasi git (branch, commit, push) dilakukan pemilik proyek / anggota tim, bukan Claude.

## 2. Titik sambung — tidak boleh berubah diam-diam
| Titik sambung | Sisi BE | Sisi FE |
|---|---|---|
| Kontrak 67 endpoint (`/v1` Android snake_case, `/api` panel camelCase) | `openapi.yaml`, `docs/api.md` | Android `app/src/prod/.../prod/api/*`, model `core/.../model/Models.kt`; panel `admin/src/api/{types,httpApi}.ts`, mock `admin/src/mocks/handlers.ts` |
| Error `{code, message}` + kode stabil (mis. `otp_invalid`, `too_far`, `out_of_scope`, `officer_account`, `offset_mismatch`) | `src/common/errors.ts` | Android memeriksa `BackendException.code`; panel `ApiError.code` |
| Arti status HTTP: 4xx (kecuali 401/408/429) permanen; 401/408/429/5xx dicoba ulang; batas bisnis = 422 | filter error + katalog | `android/.../prod/net/HttpFailures.kt` (satu tempat) |
| Sesi warga: token acak Bearer 15 mnt + refresh berputar (V3) | `src/modules/auth/` | `prod/auth/SessionManager.kt` (perpanjangan satu-jalur) |
| Sesi panel: cookie httpOnly `sigap_panel` + header `X-Sigap-Panel: 1` | `src/modules/panel-auth/`, `src/security/panel-csrf.middleware.ts` | `admin/src/api/httpApi.ts` |
| Unggah foto tus 1.0 (`/v1/uploads`) | `src/modules/uploads/` | `prod/api/TusUploader.kt` |
| Push FCM data-only: `notification` = JSON `AppNotification` (tanpa teks AI) | `src/modules/push/` | `prod/push/SigapMessagingService.kt` → `PushContentBuilder` |
| Data contoh (seed dev & uji kontrak) | `fixtures/fe/` (snapshot) | `tools/fixtures/` → `android/app/src/mock/assets/fixtures`, `admin/src/mocks/fixtures` |
| Kata terlarang | `config/banned-words.txt` | `config/banned-words.txt` (isi identik) |

**Aturan kompatibilitas** (aplikasi Android versi lama tetap dipakai warga):
- **BE boleh menambah field respons kapan saja** — klien mengabaikan field tak dikenal.
- **FE tidak boleh mengirim field request baru sebelum BE menerimanya** — server menolak field tak dikenal (400).
- Mengganti nama, menghapus, atau mewajibkan field = **merusak** → endpoint baru di `/v2`, `/v1` tetap hidup.

## 3. Alur perubahan kontrak
1. **Usul** — siapa pun membuka isu "kontrak: …" berisi endpoint, contoh JSON, dan alasan.
2. **BE** — ubah `openapi.yaml` + `docs/api.md` lebih dulu, lalu kode + uji e2e (`expectContract`). `npm run check` hijau.
3. **FE** — sesuaikan model/klien (Android `Models.kt` + `prod/api/*`, panel `types.ts` + `httpApi.ts` + MSW) dan data contoh (`node tools/generate.mjs`). Gerbang FE hijau.
4. **Sinkron data contoh** — BE: `npm run fixtures:check` → `npm run fixtures:sync` → `npm run check` (uji `fe-contract` memastikan data contoh FE lolos skema).
5. **Uji integrasi** — backend lokal + Android `prodDebug` / panel `npm run dev:backend` + uji asap `LiveBackendSmokeTest` (perintah di `SIGAPRI_BE/docs/setup.md` §1).
6. **Rilis** — BE di-deploy lebih dulu (tambahan bersifat kompatibel), baru aplikasi/panel.

Perubahan **keputusan produk** (angka ambang, copy, aturan) dicatat di `SIGAPRI_FE/CLAUDE.md` » Keputusan tambahan, lalu
BE memperbarui `src/domain/thresholds.ts` dan ringkasan di `SIGAPRI_BE/CLAUDE.md`.

## 4. Status (2026-12-01)
| Bagian | Status | Bukti |
|---|---|---|
| Aplikasi Android (66 layar, varian mock & prod) | Selesai | `check` hijau (30 Nov): 457 uji mock + 41 prod + core 43 + designsystem 133; 203 screenshot identik; build rilis R8 diuji di emulator |
| Klien REST Android (prod) | Selesai | 29 uji MockEngine + uji asap ke backend sungguhan (38 permintaan) |
| Panel moderasi web | Selesai, tersambung backend | 48 uji + build; diuji di browser ke backend lokal |
| Backend (67 endpoint, 9 pekerjaan terjadwal, push, AI) | Selesai | 297 uji, cakupan baris ±96%, OpenAPI valid; 66 panggilan klien cocok dengan kontrak |
| Pengaman kode mati & struktur (kedua repo) | Selesai | knip (BE + panel), peringatan Kotlin = error, lint resource tak terpakai = error, satu ViewModel per file — semua di gerbang & CI |
| Integrasi lokal FE ↔ BE | Terbukti | uji asap otomatis + panel di browser |
| Uji manual di emulator/HP oleh tim | **Belum** | `SIGAPRI_FE/docs/panduan-uji-manual.md` |
| Supabase (database) | **Sebagian** | skema `app` terpasang dan diuji dari laptop; masih kosong; bucket Storage belum |
| Produksi (hosting, domain, Twilio, Firebase) | **Belum** | `SIGAPRI_BE/docs/setup.md` §2 |
| Keamanan S1–S12 | Selesai kecuali S3 & S11 (butuh keputusan) | `SIGAPRI_FE/docs/tinjauan-teknis.md` §9 |

## 5. AI — perlu membangun model?
**Tidak untuk rilis 1.** Tidak ada model yang dilatih atau di-hosting sendiri, dan tidak perlu GPU (keputusan "AI mulai dari aturan,
bukan model", daftar-kesepakatan #28).

| Fitur | Pendekatan | Status |
|---|---|---|
| Ringkasan SIGAP AI | LLM siap pakai (Claude) lewat API, tiap 10 mnt / 5 laporan baru, minimal 3 laporan; keluaran disaring penjaga (tanpa imbauan, tautan, nomor HP) | Sudah dibangun; aktif setelah `ANTHROPIC_API_KEY` diisi |
| Penggabungan laporan, "Mungkin terkait", status, moderasi otomatis | Aturan dengan angka yang disepakati | Sudah dibangun |
| Kategori kanonik, foto sensitif | Petugas / laporan warga; AI hanya **menyarankan** di fase 2 | Tanpa AI di rilis 1 |
| Penanda inkonsistensi | Belum ada pengisi (G31): aturan, LLM, atau hanya petugas | Butuh keputusan |
| Model pencocokan | Dilatih **setelah** data nyata terkumpul, dari label yang sudah direkam sistem; kontrak API tidak berubah | Fase 2 |

AI tidak pernah menyatakan kejadian benar/palsu, tidak pernah menjadi imbauan, dan tidak pernah masuk push. Data yang
dikirim ke penyedia AI tanpa nama, nomor HP, foto, atau koordinat tepat. Biaya per model ada di `SIGAPRI_BE/docs/ai.md`.

## 6. Struktur kode & pengaman kode mati
| Repo | Struktur | Pengaman otomatis (gerbang + CI) |
|---|---|---|
| BE | Satu folder per domain (`modules/<domain>/` controller + service); aturan murni di `domain/`; satu katalog error; waktu dari `Clock` | knip (file/export/dependensi tak terpakai), ESLint strict, tsc, kontrak OpenAPI = uji |
| Android | `designsystem` → `core` → `app`; per layar Screen / Route / ViewModel (satu per file); repository hanya untuk data ber-cache; helper lintas fitur di `ui/`, `platform/`, `core` | peringatan Kotlin = error, lint resource tak terpakai = error, `checkDesignRules` (kata terlarang, literal warna/ukuran, ViewModel per file) |
| Panel | `pages/` per bagian, `ds/` komponen, satu klien `httpApi` + MSW | knip, ESLint, tsc, uji paritas komponen |

## 7. Tugas terbuka
**Tim BE**
- Daftar lengkap dan prioritas: `SIGAPRI_BE/docs/serah-terima-be.md` §14.
- Produksi: bucket privat `report-photos`, `agency-docs` di Supabase, `.env` produksi, hosting Node 24 + HTTPS (panel & API satu domain induk), Twilio berbayar (rotasi token lama), service account Firebase, akun panel produksi (`npm run panel:create-user`).
- Data operasional: isi `app.public_holidays` (libur nasional tiap tahun) dan gazetteer `app.places` (jalan/kelurahan Jakarta).
- Aktifkan CI repo BE, Dependabot, branch protection; tinjau hasil pertama semgrep lalu jadikan wajib.
- Belum dikerjakan (opsional/fase berikut): uji beban ringan, checklist ASVS L2 formal, layar pengelolaan akun panel (G27), endpoint daftar laporan ber-halaman (G20, bersama FE).

**Tim FE**
- Uji manual lengkap (`docs/panduan-uji-manual.md`) dan laporkan per nomor langkah.
- Isi `sigap.firebase.*` di `android/local.properties` setelah proyek Firebase ada; uji push di emulator.
- Sebelum Play Store: keystore rilis (R8 sudah aktif, tinjauan A5), Crashlytics (A6).
- Layar masuk menampilkan pesan umum untuk semua kegagalan minta OTP; pertimbangkan pesan khusus untuk `otp_limit` / `locked`.
- Ikuti aturan struktur (`SIGAPRI_FE/docs/tinjauan-teknis.md` §8); gerbang menolak kode mati dan ViewModel di luar `XViewModel.kt`.

**Tim AI** (rinci di `SIGAPRI_BE/docs/ai.md`)
- Nyalakan `AI_DRIVER=anthropic` di staging, buat set evaluasi 30–50 kejadian, bandingkan model → usulan `AI_MODEL`.
- Pantau rasio "Ringkasan AI ditolak penjaga"; perbaiki instruksi, jangan melonggarkan penjaga.
- Setelah satu musim hujan: model pencocokan dalam mode bayangan dari label nyata (antrean "Mungkin terkait", pemisahan petugas, sengketa kategori).

**Keputusan produk (pemilik proyek)**
- Pengisi penanda inkonsistensi (G31): aturan / LLM / hanya petugas (`docs/ai.md`).
- Model ringkasan AI: tetap Opus 5.5 (bawaan) atau model lebih murah setelah evaluasi — keputusan biaya.
- Laporan belum terkirim saat ganti akun di HP yang sama (A3).
- "Simpan ke galeri" di penampil foto (G30) dan daftar semua laporan satu kejadian (G20).

Rujukan rinci: `SIGAPRI_FE/docs/tinjauan-teknis.md` (temuan & status, §8 struktur), `SIGAPRI_FE/docs/api-gaps.md` (celah data),
`SIGAPRI_BE/docs/api.md` (kontrak), `SIGAPRI_BE/docs/ai.md` (AI).
