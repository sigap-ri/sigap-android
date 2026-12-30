# Menyiapkan Supabase untuk SIGAP RI (varian `prod`)

> **Sejak 2026-12-27 aplikasi Android tidak memakai Supabase langsung.** Varian prod memanggil sigap-be (`sigap-be/openapi.yaml`). Dokumen ini tersisa untuk panel admin dan catatan rancangan.

Panduan untuk pemilik proyek. Kredensial **tidak pernah** ditulis oleh Claude dan **tidak pernah** di-commit.

> **Status skema:** `supabase/migrations/0001_proposal.sql` adalah **usulan** frontend yang belum pernah dijalankan di
> Postgres sungguhan (tidak ada Postgres di mesin pengembang). Jalankan dulu di proyek **uji**, bukan produksi.
> Bila ada error saat menjalankannya, salin pesan error-nya ke Claude untuk diperbaiki.

## 1. Buat proyek
1. Masuk ke <https://supabase.com/dashboard> › **New project**.
2. Isi nama (mis. `sigap-ri-uji`), **Database password** (simpan di password manager), dan **Region: Southeast Asia (Singapore)** — terdekat dengan Jakarta.
3. Tunggu proyek selesai dibuat (± 1–2 menit).

## 2. Jalankan skema
1. Menu **SQL Editor** › **New query**.
2. Buka `supabase/migrations/0001_proposal.sql` di repo, salin **seluruh** isinya, tempel, klik **Run**.
   Skrip ini membuat: ekstensi PostGIS, enum, tabel, fungsi/RPC, trigger (penggabungan laporan, profil otomatis saat akun baru, batas 5 Area Pantau, riwayat perubahan yang tidak bisa diubah), RLS, bucket Storage `report-photos` & `agency-docs`, dan Realtime untuk tabel `reports`.
3. (Opsional, hanya proyek uji) **New query** lagi › tempel isi `supabase/seed.sql` › **Run**. Ini mengisi 14 kejadian contoh di Jakarta Timur/Barat (dengan imbauan & ringkasan AI contoh) supaya peta tidak kosong. Waktu dibuat relatif terhadap saat seed dijalankan. Bisa dibuat ulang kapan saja: `node tools/fixtures/seed-supabase.mjs`.
4. Periksa:
   - **Table Editor** › `incidents` berisi baris (bila seed dijalankan), `agencies` berisi "BPBD DKI Jakarta" & "Damkar Jakarta Timur".
   - **Storage** › ada bucket privat `report-photos`.
   - **Database › Extensions** › `postgis` aktif.

Alternatif lewat **Supabase CLI** (bila terpasang): `supabase login`, lalu di folder repo `supabase link --project-ref <ref-proyek>` dan `supabase db push`. (CLI membutuhkan `supabase/config.toml` — buat dengan `supabase init` bila belum ada; jangan menimpa folder `migrations`.)

## 3. Aktifkan masuk dengan nomor HP (OTP)
1. **Authentication › Sign In / Providers › Phone** › aktifkan.
2. Pilih penyedia SMS (Twilio, MessageBird, Vonage, Textlocal, atau Twilio Verify) dan isi kredensial akun penyedia tersebut. Biaya SMS ditanggung akun penyedia.
3. Untuk uji tanpa SMS sungguhan: di pengaturan Phone yang sama, isi **Test phone numbers and OTPs**, mis. `6281234567890=123456`.
4. Catatan: **layar masuk OTP di aplikasi dibangun di Tahap 6.** Sampai saat itu aplikasi `prod` belum bisa masuk, sehingga:
   - Peta, Feed, Pencarian, dan Detail **bisa dibaca** (RPC baca boleh untuk pengguna anonim).
   - Laporan yang dikirim **menunggu di outbox** dan otomatis terkirim setelah pengguna masuk (tidak hilang, tidak gagal permanen).
   - Aksi yang butuh akun (konfirmasi, ikuti, komentar) menampilkan "Belum terkirim…".

## 4. Ambil URL & kunci publik
**Project Settings › API Keys** (dan **Data API** untuk URL):
- **Project URL** — `https://<ref-proyek>.supabase.co`
- **Kunci publik (anon)** — di tab *Legacy API keys* bernama `anon` `public` (JWT panjang). Bila proyek hanya menampilkan **Publishable key** (`sb_publishable_…`), coba itu; bila server menolak (HTTP 401), aktifkan/ambil kunci *legacy* `anon`.

> **Jangan pernah** memakai kunci `service_role` / *secret key* di aplikasi Android atau di repo. Kunci itu melewati RLS.
> Kunci anon/publishable memang publik; keamanan data dijaga RLS + RPC `security definer` di skema.

## 5. Isi kredensial di proyek Android
Buka `SIGAPRI_FE/android/local.properties` (dibuat otomatis oleh Android Studio; sudah di `.gitignore`) dan tambahkan:
```properties
sigap.supabase.url=https://<ref-proyek>.supabase.co
sigap.supabase.anonKey=<kunci anon / publishable>
```
Lalu di Android Studio: **Build Variants › app = `prodDebug`** › **Build › Rebuild Project** (nilai dibaca saat build ke `BuildConfig`) › **Run ▶**.

## 6. Uji cepat varian prod
1. Lokasi: layar izin lokasi baru ada di Tahap 6, jadi beri izin manual (App info › Permissions › Location › *Allow only while using the app*) atau
   `adb shell pm grant id.sigapri android.permission.ACCESS_FINE_LOCATION`.
2. Di emulator, set lokasi ke Jakarta Timur: **Extended controls (⋯) › Location** › cari "Kampung Melayu" atau isi `-6.2249, 106.8667` › **Set location**.
3. Buka aplikasi: Beranda menampilkan kejadian dari seed dalam radius 10 km; ketuk pin → Detail memuat imbauan & ringkasan AI dari Supabase.
4. Bila Beranda menampilkan "Kejadian belum bisa dimuat": periksa URL/kunci di `local.properties`, lalu Rebuild. Log jaringan: **Logcat** dengan filter `id.sigapri`.

## 7. Untuk panel moderasi web (Tahap 7, nanti)
Panel memakai `admin/.env.local` (tidak di-commit) dengan URL & kunci anon yang sama. Peran panel (`moderator`, `agency`, `account_admin`) diberikan lewat tabel `panel_members`, dan RPC panel mensyaratkan **MFA (aal2)** — aktifkan **Authentication › Multi-Factor › TOTP**.

## Ringkas: apa yang dibuat skema
| Bagian | Isi |
|---|---|
| Tabel inti | `incidents`, `reports` (ID dari HP = kunci idempotensi), `report_photos`, `official_updates`, `guidance` (hanya teks instansi), `ai_summaries`, `corroborations`, `follows`, `watch_areas`, `notifications`, `comments`, moderasi & banding, `audit_entries` (append-only) |
| Aturan di server | gabung ≤ 300 m & ≤ 90 menit (kategori `other` tidak pernah digabung otomatis), status naik setelah 3 akun berbeda, konfirmasi ≤ 500 m, geser pin ≤ 150 m, maks 3 foto, komentar 5/jam tanpa tautan/nomor HP, disembunyikan setelah 3 laporan dari akun beragam (tinjauan 2×24 jam kerja), maks 5 Area Pantau 500 m–3 km, akun instansi butuh 2 admin berbeda |
| RPC dipakai aplikasi | `nearby_incidents`, `incident_summary`, `incident_detail`, `submit_report`, `register_report_photo`, `report_status`, `my_reports`, `my_profile`, `my_watch_areas`, `my_notifications`, `my_notification_settings`, `my_agency_application`, `corroborate`/`uncorroborate`, `follow`/`unfollow`, `post_comment`, `mark_helpful`, `flag_content`, `send_merge_feedback`, `dispute_category`, `answer_still_happening` · terjadwal (pg_cron, bukan klien): `send_reporter_reminders` |
| Storage | `report-photos/{user_id}/{report_id}/{posisi}.jpg` (privat, unggah TUS resumable, tanpa upsert) |

Detail kontrak: `docs/data-contract.md`. Celah yang masih terbuka: `docs/api-gaps.md`.
