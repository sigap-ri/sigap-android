# Kontrak data SIGAP RI — usulan frontend untuk Supabase

> **Sejak 2026-12-27 aplikasi Android tidak memakai Supabase langsung.** Varian prod memanggil sigap-be (`sigap-be/openapi.yaml`). Dokumen ini tersisa untuk panel admin dan catatan rancangan.

> **Status: USULAN.** Ditulis tim frontend dari kebutuhan layar di `design/` karena `api/openapi.yaml` dan proyek Supabase belum ada. Backend memiliki skema final; bila berbeda, skema backend menang dan fixture/klien disesuaikan (CLAUDE.md » Sumber kebenaran). SQL rujukan: `supabase/migrations/0001_proposal.sql`.

Prinsip yang dikunci keputusan produk (`design/daftar-kesepakatan.md` A, `keputusan-produk.md` §2–§9):
1. Report dan Incident entitas terpisah, masing-masing punya status.
2. `incidents.status ∈ single_report | active | monitoring | resolved`.
3. `reports.id` = UUID v4 dari klien, kunci idempotensi.
4. Dua waktu: `reported_at` (jam HP, UTC) dan `received_at` (server, `now()`).
5. Foto diunggah terpisah dari teks; status per file.
6. Ada operasi **split**, bukan hanya merge.
7. Tidak ada kata `verified` di nama tabel, kolom, enum, RPC.
8. Kategori pelapor (`reporter_category`) tidak pernah ditimpa; `canonical_category` kolom terpisah. Logika sistem memakai kanonik (docx #18).
9. Imbauan instansi dan ringkasan AI di tabel terpisah (docx #15).

Semua waktu `timestamptz` (UTC); klien menampilkan dalam WIB (`Asia/Jakarta`). Lokasi `geography(Point, 4326)`; klien mengirim/menerima `lat`/`lng` desimal.

---

## 1. Enum
| Enum | Nilai |
|---|---|
| `category` | `fire`, `flood`, `road`, `landslide`, `other` |
| `other_subtype` | `pohon_tumbang`, `listrik_padam`, `gempa`, `angin_kencang`, `kecelakaan`, `lain_lain` (label dari `components/incident/categories.js`) |
| `incident_status` | `single_report`, `active`, `monitoring`, `resolved` |
| `report_processing_state` (server) | `received`, `matching`, `merged`, `new_incident` |
| `moderation_state` | `visible`, `hidden_pending`, `removed`, `restored` |
| `actor_type` | `system`, `agency`, `moderator`, `account_admin`, `citizen` |
| `watch_area_kind` | `current`, `home`, `work`, `other` |
| `notification_type` | `area_new_incident`, `area_status_change`, `official_update`, `following_merged`, `following_status`, `my_report_merged`, `my_report_new_incident`, `still_happening_ask`, `my_report_still_happening` (pengingat pelapor tiap 3 jam) |
| `abuse_reason` | `misleading`, `spam`, `victim_face_or_child`, `abusive`, `other` |
| `merge_feedback_reason` | `different_event`, `too_far`, `wrong_category`, `irrelevant_report` |
| `still_happening_answer` | `yes`, `no`, `unknown` |
| `sensitive_media_mode` | `hide`, `ask`, `show` |

Status sinkron **klien** (`ReportSyncState`): `queued` (hanya lokal) → `sent` (server menerima, `received_at` terisi) → `matching` → `merged` | `new_incident` (dari `processing_state`). Status unggah foto klien: `waiting | uploading | retrying | done`.

## 2. Tabel
### 2.1 Pengguna & instansi
| Tabel | Kolom utama | Catatan |
|---|---|---|
| `profiles` | `id uuid PK = auth.users.id`, `display_name`, `joined_at`, `home_area_label`, `anon_default bool default true`, `notify_types jsonb {area, official, following, mine, ask}` (default `ask` OFF), `quiet_enabled`, `quiet_from time`, `quiet_to time`, `notify_radius_m int default 2000`, `sensitive_media sensitive_media_mode default 'hide'`, `wifi_only_media bool default true`, `violation_count int`, `restricted_until timestamptz` | Nomor HP hanya di `auth.users.phone`, tidak pernah terlihat warga lain. Default mengikuti design (settings.jsx, privacy.json "Mode Anonim aktif secara default"). Statistik dihitung di `my_profile` |
| `agencies` | `id`, `name`, `scope_categories category[]`, `regions text[]`, `official_phone`, `official_phone_source` | Rilis 1: BPBD DKI Jakarta (`flood, landslide, other`, wilayah kosong = seluruh DKI), Damkar Jakarta Timur (`fire`, `{Jakarta Timur}`). Wilayah dicocokkan dengan `incidents.area_long` |
| `officer_memberships` | `user_id`, `agency_id`, `scope category[]`, `regions text[]`, `active` | Kewenangan many-to-many, terikat kategori + wilayah (docx #19) |
| `agency_applications` | `id`, `applicant_id`, `agency_name` (pilihan pemohon), `agency_id` (null bila instansi belum terdaftar — admin mengaitkan sebelum menyetujui), `scope category[]`, `regions text[]`, `email`, `email_domain_ok bool`, `nip`, `document_path`, `submitted_at`, `status (pending/approved/rejected)`, `rejection_reason`, `phone_check jsonb {number, source, checked_by, checked_at, result}` | Domain `.go.id`; nomor konfirmasi dari sumber publik |
| `agency_application_approvals` | `application_id`, `admin_id`, `approved_at`, `PK(application_id, admin_id)` | Aktif setelah **2 admin berbeda** |

### 2.2 Inti
| Tabel | Kolom utama | Catatan |
|---|---|---|
| `incidents` | `id uuid`, `title`, `canonical_category`, `subtype`, `status incident_status`, `status_changed_at`, `center geography`, `street`, `area_short`, `area_long`, `started_at`, `last_report_at`, `last_activity_at`, `resolved_at`, `report_count`, `corroboration_count`, `comment_count`, `media_count`, `primary_agency_id`, `merged_into_id`, `comments_open bool`, `inconsistency jsonb {title, body, detected_at}` | Hitungan dipelihara trigger. `inconsistency` level kejadian, netral |
| `reports` | `id uuid PK (klien)`, `user_id`, `is_anonymous`, `reporter_category`, `reporter_subtype`, `canonical_category`, `text`, `location geography`, `gps_location geography`, `gps_accuracy_m`, `location_source (gps/network)`, `pin_shift_m numeric check (≤ 150)`, `place_street`, `place_area`, `reported_at` (klien), `received_at default now()`, `processing_state`, `incident_id`, `photo_count smallint check (≤ 3)`, `moderation_state`, `hidden_at`, `review_due_at`, `removed_at`, `removal_reason`, `appealed bool` | `INSERT … ON CONFLICT (id) DO NOTHING` → kirim ulang aman; respons selalu mengembalikan baris tersimpan (dengan `received_at` asli) |
| `report_photos` | `id uuid (klien)`, `report_id`, `position smallint check (0–2)`, `storage_path`, `bytes`, `sensitive bool`, `uploaded_at`, `UNIQUE(report_id, position)` | EXIF sudah dihapus di HP |
| `official_updates` | `id`, `incident_id`, `agency_id`, `officer_id`, `title`, `body check (20–500)`, `source_url`, `notify bool`, `urgent bool`, `published_at` | Badge "Resmi · [Instansi]" |
| `guidance` | `incident_id PK`, `agency_id`, `text`, `issued_at`, `tone (official/neutral)` | **Hanya teks instansi** — sumber `GuidanceBar` |
| `ai_summaries` | `incident_id PK`, `summary`, `generated_at`, `basis_report_count check (≥ 3)`, `model_version` | Diperbarui tiap 10 menit / 5 laporan baru. Tidak pernah dipakai push/imbauan |
| `corroborations` | `incident_id`, `user_id`, `created_at`, `distance_m check (≤ 500)`, `PK(incident_id, user_id)` | "Saya melihat ini"; anti-sybil: OTP + umur akun minimum |
| `still_happening_answers` | `incident_id`, `user_id`, `answer`, `created_at` | |
| `follows` | `user_id`, `incident_id` | "Ikuti" |
| `watch_areas` | `id`, `user_id`, `kind`, `name`, `address`, `center geography`, `radius_m check (500–3000, kelipatan 500)`, `enabled`, `updated_at` | Maks 5 per pengguna (trigger) |
| `places` | `id`, `kind (street/area/place)`, `name`, `admin_hierarchy`, `center geography` | Sumber `search_places`; diisi dari geocoder/OSM oleh backend (G5) |
| `notifications` | `id`, `user_id`, `type`, `incident_id`, `watch_area_id`, `agency_id`, `category`, `status`, `title`, `body`, `context`, `created_at`, `read_at` | Isi hanya fakta mekanis / kutipan resmi |
| `push_tokens` | `user_id`, `token`, `platform`, `updated_at` | Penyedia push belum diputuskan (api-gaps) |

### 2.3 Komentar, moderasi, koreksi
| Tabel | Kolom utama | Catatan |
|---|---|---|
| `comments` | `id`, `incident_id`, `author_type (citizen/agency)`, `user_id`, `agency_id`, `is_anonymous`, `text check (3–280)`, `created_at`, `helpful_count`, `author_distance_m`, `moderation_state` | 5/jam, tanpa tautan/nomor HP (ditegakkan server juga), instansi di atas; tidak menambah `report_count` |
| `comment_helpful` | `comment_id`, `user_id` | |
| `comment_thread_controls` | `incident_id PK`, `open`, `closed_by`, `closed_at`, `closed_reason`, `reopen_at` | Tutup 6 jam saat lonjakan |
| `abuse_flags` | `id`, `target_type (report/comment)`, `target_id`, `user_id`, `reason abuse_reason`, `note check (≤ 200)`, `created_at` | 3 laporan dari akun beragam → disembunyikan otomatis |
| `moderation_items` | `id`, `target_type`, `target_id`, `incident_id`, `priority (high/review/normal/low)`, `flag_count`, `reasons jsonb`, `flagger_diversity (ok/suspect)`, `hidden_at`, `due_at` (2×24 jam kerja), `decision (restore/remove/remove_warn)`, `decided_by`, `decided_at`, `reason` | Jam kerja mengikuti kalender libur nasional & cuti bersama |
| `appeals` | `id`, `moderation_item_id`, `user_id`, `text check (10–400)`, `created_at`, `due_at` (3×24 jam kerja), `new_evidence bool`, `decision (accept/reject)`, `decided_by ≠ moderation_items.decided_by`, `reason` | Satu kali per item |
| `category_disputes` | `id`, `target_type (report/incident)`, `target_id`, `reporter_category`, `reporter_subtype`, `canonical_category`, `suggested_category`, `by_user_id`, `reason`, `system_reason`, `created_at`, `decision (keep/change)`, `decided_by`, `decision_reason` | Masuk antrean petugas; tidak langsung berubah |
| `merge_feedback` | `id`, `incident_id`, `report_id`, `user_id`, `reason merge_feedback_reason`, `note`, `created_at` | "Bukan kejadian yang sama?" |
| `possible_related` | `report_id`, `candidate_incident_id`, `distance_m`, `gap_min`, `same_category`, `reporter_answer (different/none)`, `note`, `decision (merge/keep)`, `decided_by`, `decided_at` | Antrean "Mungkin terkait"; pasangan yang ditolak tidak diusulkan lagi |
| `audit_entries` | `id`, `occurred_at`, `actor_type`, `actor_user_id`, `actor_agency_id`, `actor_display`, `action`, `target_type`, `target_id`, `payload jsonb {from_status, to_status, count, notify, from_category, to_category, gps_from, gps_to, distance_m, display?}`, `reason`, `rule_id`, `public bool` | **Append-only** (tanpa UPDATE/DELETE). `public = true` tampil di "Riwayat perubahan" dengan teks dari `audit_display()` ("Status diubah Berlangsung → Mereda", "2 laporan dipisahkan menjadi kejadian baru"). Perubahan oleh manusia wajib alasan, kecuali update resmi (isinya sendiri keterangan). Transisi otomatis: aktor "Sistem SIGAP · aturan otomatis" + aturan sebagai alasan |

Nilai `audit_entries.action`: `incident_created`, `reports_merged`, `manual_merge`, `kept_separate`, `report_split`, `status_changed`, `official_update_published`, `content_flagged`, `content_auto_hidden`, `content_restored`, `content_removed`, `content_removed_warn`, `appeal_accepted`, `appeal_rejected`, `comments_closed`, `comments_reopened`, `category_disputed`, `category_kept`, `category_changed`, `pin_moved`, `account_approval_1`, `account_approval_2`, `account_rejected`.

## 3. RPC (Postgres function, dipanggil via `supabase.postgrest.rpc`)
Konvensi (diterapkan di `android/app/src/prod/.../SupabaseBackend.kt`, diuji `SupabaseBackendTest`):
- Body & respons JSON **snake_case**; waktu ISO-8601 UTC; lokasi `{lat, lng}`. Bentuk keluaran = model klien di `android/core/.../model/Models.kt` (`Incident`, `IncidentDetail`, `OwnReport`, …); kunci tambahan diabaikan klien.
- RPC yang mengembalikan daftar atau "satu-atau-tidak-ada" mengembalikan **satu nilai `jsonb` berupa array** (bukan `setof`) agar bentuk respons PostgREST pasti. RPC aksi `returns void`.
- Penolakan aturan memakai `raise exception … using errcode = 'P0001'` dengan pesan untuk manusia → klien `BackendException(code, pesan)`, tidak dicoba ulang (kecuali foto & cek status). 5xx/408/429/jaringan → `IOException`, dicoba ulang WorkManager dengan backoff.

| RPC | Masukan → Keluaran | Dipakai layar |
|---|---|---|
| `nearby_incidents` | `lat, lng, radius_m, include_resolved` → `Incident[]` + `distance_m`, `bearing_deg` | Beranda peta/daftar, Feed |
| `incident_summary` | `incident_id` → `Incident[]` (0–1) | Kejadian dari notifikasi di luar radius cache |
| `feed_incidents` | `lat, lng, sort (nearest/most_reports), category[]` → kartu feed (ringkasan AI, thumbnail, hitungan, flag viewer) | Feed |
| `incident_detail` | `incident_id, lat?, lng?` → `IncidentDetail[]` (0–1): guidance + official_updates + ai_summary + laporan publik + komentar (instansi di atas) + riwayat publik + media + `viewer {following, corroborated, helpful_comments[]}`. Jarak ke lokasi dihitung klien; server memeriksa 500 m saat `corroborate` | Detail |
| `submit_report` | **satu parameter `jsonb` tanpa nama** = seluruh `SubmitReportPayload` (`id` klien, `reported_at`, `location`, `pin_shift_m`, `place_street` petunjuk, …) → `{id, received_at, processing_state}`. `ON CONFLICT (id) DO NOTHING`; kirim ulang mengembalikan baris tersimpan | Outbox (`SendReportWorker`) |
| `register_report_photo` | `report_id, photo_id, position, storage_path, bytes` (setelah unggah TUS selesai/409) | `UploadPhotoWorker` |
| `report_status` | `ids uuid[]` → `[{id, processing_state, incident_id, incident_title, canonical_category, moderation?, adjustment?}]` | Laporan Saya, `ReportStatusWorker` |
| `my_reports` | – → `OwnReport[]` | Laporan Saya di perangkat baru |
| `my_profile`, `my_watch_areas`, `my_notifications`, `my_notification_settings`, `my_agency_application` | – → `UserProfile` (+ `officer {agency, officer_name, scope[], regions[]}` bila akun instansi aktif), `WatchArea[]` (urut Lokasi saat ini → Rumah → Kantor → lainnya), `AppNotification[]`, `NotificationSettings`, `AgencyApplicationStatus[]` (0–1, tenggat 3 hari kerja) | Profil, Area Pantau, Notifikasi, Pengaturan, Pengajuan instansi, mode petugas |
| `save_watch_area` | `area` (`WatchArea`: `id` klien, `kind`, `name` 1–40, `address?`, `center`, `radius_m` 500–3000 kelipatan 500, `enabled`) → `WatchArea`. Maks 5 hanya di jalur tambah; mengubah area saat sudah 5 tetap boleh | Tambah/ubah area |
| `delete_watch_area` / `set_watch_area_enabled` | `area_id` / `area_id, enabled` (milik sendiri) | Area Pantau |
| `mark_notifications_read` | `ids uuid[]` | Notifikasi (ketuk, "tandai semua dibaca") |
| `save_notification_settings` | `settings` (`NotificationSettings`; jenis tak dikenal diabaikan, jam `HH:MM`, jarak 500–3000) | Pengaturan notifikasi |
| `save_display_name` | `name` 2–40, tanpa tautan/nomor HP | Profil » Nama tampilan |
| `submit_agency_application` | `application {agency, scopes[], email .go.id, employee_id ≥ 8, document_name}`, `document_path` (`agency-docs/{uid}/…`, wajib) → `AgencyApplicationStatus`; satu pengajuan menunggu per akun | Pengajuan akun instansi |
| `corroborate` / `uncorroborate` | `incident_id, lat, lng` (server cek ≤ 500 m) | Detail, Feed |
| `answer_still_happening` | `incident_id, answer` — jawaban pelapor mengatur ulang/menghentikan pengingat; "Sudah selesai" dari 3 pelapor (atau pelapor tunggal) → Mereda | "Masih terjadi?" |
| `send_reporter_reminders` | – (terjadwal, bukan untuk klien) → jumlah notifikasi; tabel `reporter_reminders` | Pengingat pelapor |
| `follow` / `unfollow` | `incident_id` | Detail |
| `post_comment` | `incident_id, body, is_anonymous, lat?, lng?` → `Comment`; wajib nomor HP, 5/jam, tanpa tautan/nomor HP (`08…`/`+62 8…` + 8–11 digit setelah pemisah dibuang — sama dengan klien `CommentRules`), `comments_open` | Detail » Komentar |
| `mark_helpful` | `comment_id, helpful` | Detail » Komentar |
| `flag_content` | `target_type (report/comment/photo), target_id, reason, note?`; 3 laporan dari akun beragam → `hidden_pending`, `due_at` = 2 hari kerja; foto → ditandai sensitif selama pemeriksaan | Sheet Detail, penampil foto |
| `send_merge_feedback` | `incident_id, reason, report_id?, note?` | Sheet "Laporan tidak cocok?" |
| `dispute_category` | `incident_id, suggested, note?` → antrean petugas (kategori tidak langsung berubah) | Sheet "Kategori ini keliru?" |
| `submit_appeal` | `moderation_item_id, body, new_evidence` → `due_at` = 3 hari kerja; sekali per item | Laporan Saya |
| `search_places` | `query, lat, lng` → `SearchResult[]` (jalan/kelurahan/tempat, `distance_m`, `active_incident_count`, `active_category`, `center {lat,lng}`, `incident_id?` kejadian berlangsung utama) | Pencarian (butuh geocoder — api-gaps G5, G18) |
| `officer_publish_update` | `incident_id, body (20–500), source_url? (https), notify` — semua kategori (agency-1: "Update resmi tetap bisa ditulis untuk semua kategori"); `notify` → notifikasi `official_update` (kutipan resmi) ke pemilik Area Pantau + pengikut | Tulis Update Resmi |
| `officer_change_status` | `incident_id, status (active/monitoring/resolved), reason (5–200)`; hanya dalam kategori **dan** wilayah kewenangan (42501 bila di luar); menulis update resmi "Status diubah menjadi … Alasan: …" + `audit_entries status_changed` + notifikasi pengikut | Ubah status |
| `officer_split` | `incident_id, report_ids uuid[], reason (5–200)`; dalam kewenangan; minimal satu laporan tersisa; kejadian baru mulai `single_report` lalu naik lewat aturan 3 akun; `audit_entries report_split` di **kedua** kejadian | Pisahkan laporan |
| `panel_me` | – → akun panel `{id, email, role (moderator/agency/admin), name, initials, title, org, sections[], scope_text, scope?, regions?}`; peran dari `panel_members`, kewenangan petugas dari `officer_memberships` | Panel: semua |
| `panel_content_queue` / `moderation_decide` | antrean `moderation_items` belum diputuskan (urut risiko lalu tenggat) / `item_id, decision (restore/remove/remove_warn), reason` → status konten + peringatan akun (ke-3 = batas lapor 7 hari) + audit | Antrean konten |
| `panel_appeals` / `appeal_decide` | banding menunggu / `appeal_id, decision (accept/reject), reason`; peninjau ≠ penghapus (42501) | Banding |
| `panel_comment_controls` / `comments_toggle` | kejadian aktif + komentar/jam, rata-rata, % dilaporkan, status / `incident_id, open, reason` (buka & tutup wajib alasan) | Kontrol komentar |
| `panel_related` / `related_decide` | `{items, out_of_scope {category[], region}}` disaring kategori + wilayah petugas / `item_id, decision (merge/keep), reason` | Mungkin terkait |
| `panel_disputes` / `dispute_decide` | sama; sengketa milik instansi pemilik kategori kanonik (Jalan tertutup → instansi kategori usulan) / `dispute_id, decision (keep/change), reason` — pilihan pelapor tidak pernah ditimpa | Sengketa kategori |
| `panel_applications`, `application_record_document_check`, `application_record_phone_check`, `application_approve`, `application_reject` | pengajuan menunggu / dokumen diperiksa / nomor resmi + sumber + hasil (nomor HP pemohon ditolak) / persetujuan (dokumen + telepon wajib, 2 admin berbeda) / tolak dengan alasan | Akun instansi |
| `panel_audit` | 30 hari terakhir; petugas tanpa aksi admin akun; tabel tanpa UPDATE/DELETE | Log audit |
| Semua RPC panel | AAL2 (TOTP) wajib; keputusan wajib alasan ≥ 5 karakter dan menulis `audit_entries`; keluaran snake_case (klien → camelCase) | Panel |
| `register_push_token` | `token, platform` | Masuk |

## 4. Storage, Realtime, Auth
- **Storage:** bucket privat `report-photos`, path `{user_id}/{report_id}/{position}.jpg`, unggah `POST …/storage/v1/object/report-photos/{path}` (Retrofit, X9 2026-12-13; sebelumnya TUS lewat supabase-kt) dengan `x-upsert: false`, `Content-Type image/jpeg`; jawaban "sudah ada" (409 / `Duplicate`) dianggap selesai (idempoten). Baris `report_photos` ditulis lewat `register_report_photo` setelah unggah. Batas waktu OkHttp 30 detik tanpa kemajuan → IOException, lalu WorkManager menjadwalkan ulang dengan backoff; foto dikompres < ~1 MB sehingga unggah ulang dari awal dapat diterima. Bucket privat `agency-docs` untuk surat tugas (≤ 5 MB, dihapus 30 hari setelah pemeriksaan). Pembersihan file yatim oleh pg_cron (docx #5).
- **Realtime:** tidak dipakai klien Android (Q-X2, 2026-12-13). `processing_state` diambil `report_status` saat layar dibuka / tarik-untuk-muat-ulang dan oleh `ReportStatusWorker` ber-backoff. Publikasi Realtime di skrip SQL boleh tetap ada untuk panel web.
- **Auth:** warga — OTP telepon (SMS; kirim ulang via WhatsApp butuh penyedia). Panel — email + kata sandi + **TOTP MFA** (tanpa SMS); RPC admin mensyaratkan `aal2`. Peran panel (`moderator`, `agency`, `account_admin`) dari tabel keanggotaan, bukan dari klien.

## 5. RLS (ringkas)
- Warga membaca kejadian publik, laporan publik (nama tampilan/anonim, tanpa `user_id`), komentar `visible`; menulis hanya miliknya lewat RPC.
- `reports` milik sendiri terlihat penuh oleh pelapor termasuk saat `hidden_pending`/`removed` (dengan alasan).
- `audit_entries`: SELECT `public = true` untuk semua; penuh untuk panel; **tidak ada** UPDATE/DELETE untuk peran apa pun.
- RPC petugas/admin memeriksa keanggotaan + kategori + wilayah di server; UI hanya mencerminkan.

## 6. Pemetaan fixture design → kontrak
| Fixture design | Kontrak |
|---|---|
| `id: 'r1'…` | UUID v4 |
| `step 0–3` + `outcome 'merged'/'new'` | `ReportSyncState` + `processing_state` (`new` → `new_incident`) |
| `reportedAt '16.52'`, `sentAt '16.40'` | `reported_at`, `received_at` ISO-8601 UTC |
| `confirmations` | `corroboration_count` |
| `official: 'BPBD …'` (string) / `official: [...]` (array) | `primary_agency_id` + `official_updates[]` |
| `dist '350 m'`, `dir 'ke barat laut'`, `age '25 mnt lalu'` | dihitung klien dari `center`, lokasi pengguna, dan waktu |
| `x/y` piksel | `lat`/`lng` |
| `category` laporan yang sudah dikanonikkan | `reporter_category` + `canonical_category` |
| `guidance {text, source}` | `guidance` + `agencies.name` + `issued_at` |
| `changes[]` / `audit[]` | `audit_entries` |
