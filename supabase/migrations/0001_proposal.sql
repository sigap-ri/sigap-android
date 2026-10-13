-- =====================================================================================================================
-- SIGAP RI — USULAN skema Supabase dari tim frontend (docs/data-contract.md).
-- Status: USULAN, BELUM PERNAH DIJALANKAN. Backend pemilik skema final; bila berbeda, skema backend menang dan klien
-- (android/core, admin/) disesuaikan. Angka ambang diambil dari design/daftar-kesepakatan.md & CLAUDE.md:
--   gabung: kategori kanonik sama + ≤ 300 m dari titik pusat + ≤ 90 menit dari aktivitas terakhir; `other` tidak pernah
--   digabung otomatis · radius konfirmasi 500 m · geser pin ≤ 150 m · status naik setelah 3 akun berbeda · konten
--   disembunyikan setelah 3 laporan dari akun beragam, tinjauan 2×24 jam kerja · banding 3×24 jam kerja · komentar maks
--   5/jam tanpa tautan/nomor HP · Area Pantau maks 5, radius 500 m–3 km · akun instansi butuh 2 persetujuan admin berbeda.
-- Kata terlarang (config/banned-words.txt) tidak dipakai di nama tabel, kolom, enum, maupun RPC (CLAUDE.md » Aturan produk).
-- =====================================================================================================================

create extension if not exists postgis with schema extensions;
create extension if not exists pgcrypto with schema extensions;

-- ---------------------------------------------------------------------------------------------------------------------
-- 1. Enum
-- ---------------------------------------------------------------------------------------------------------------------
create type public.category as enum ('fire', 'flood', 'road', 'landslide', 'other');
create type public.other_subtype as enum ('pohon_tumbang', 'listrik_padam', 'gempa', 'angin_kencang', 'kecelakaan', 'lain_lain');
create type public.incident_status as enum ('single_report', 'active', 'monitoring', 'resolved');
create type public.report_processing_state as enum ('received', 'matching', 'merged', 'new_incident');
create type public.moderation_state as enum ('visible', 'hidden_pending', 'removed', 'restored');
create type public.actor_type as enum ('system', 'agency', 'moderator', 'account_admin', 'citizen');
create type public.watch_area_kind as enum ('current', 'home', 'work', 'other');
create type public.notification_type as enum (
  'area_new_incident', 'area_status_change', 'official_update', 'following_merged', 'following_status',
  'my_report_merged', 'my_report_new_incident', 'still_happening_ask', 'my_report_still_happening'
);
create type public.abuse_reason as enum ('misleading', 'spam', 'victim_face_or_child', 'abusive', 'other');
create type public.merge_feedback_reason as enum ('different_event', 'too_far', 'wrong_category', 'irrelevant_report');
create type public.still_happening_answer as enum ('yes', 'no', 'unknown');
create type public.sensitive_media_mode as enum ('hide', 'ask', 'show');
create type public.author_type as enum ('citizen', 'agency');
create type public.content_target as enum ('report', 'comment', 'photo');
create type public.application_status as enum ('pending', 'approved', 'rejected');
create type public.panel_role as enum ('moderator', 'agency', 'account_admin');

-- ---------------------------------------------------------------------------------------------------------------------
-- 2. Tabel — pengguna & instansi
-- ---------------------------------------------------------------------------------------------------------------------
create table public.profiles (
  id                uuid primary key references auth.users (id) on delete cascade,
  display_name      text not null check (char_length(display_name) between 2 and 40),
  joined_at         timestamptz not null default now(),
  home_area_label   text,
  -- Default mengikuti design: anonim ON (privacy.json "Mode Anonim aktif secara default"), "Masih terjadi?" OFF,
  -- jarak 2 km & konten sensitif 'hide' (settings.jsx).
  anon_default      boolean not null default true,
  notify_types      jsonb not null default '{"area": true, "official": true, "following": true, "mine": true, "ask": false}',
  quiet_enabled     boolean not null default false,
  quiet_from        time not null default '22:00',
  quiet_to          time not null default '05:00',
  notify_radius_m   int not null default 2000 check (notify_radius_m between 500 and 3000 and notify_radius_m % 500 = 0),
  sensitive_media   public.sensitive_media_mode not null default 'hide',
  -- Global "Unggah via Wi-Fi" (Keputusan tambahan #8): foto < 1 MB tetap lewat data seluler (diatur klien).
  wifi_only_media   boolean not null default true,
  violation_count   int not null default 0,
  restricted_until  timestamptz
);
comment on table public.profiles is 'Nomor HP hanya di auth.users.phone; tidak pernah terlihat warga lain.';

-- Profil dibuat otomatis saat akun baru terdaftar (OTP telepon). Nama tampilan awal "Warga" — diubah pengguna di Profil.
create or replace function public.handle_new_user() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  insert into profiles (id, display_name) values (new.id, 'Warga') on conflict (id) do nothing;
  return new;
end $$;
create trigger on_auth_user_created after insert on auth.users
  for each row execute function public.handle_new_user();

create table public.agencies (
  id                     uuid primary key default gen_random_uuid(),
  name                   text not null unique,
  scope_categories       public.category[] not null,
  regions                text[] not null default '{}',
  official_phone         text,
  official_phone_source  text
);
-- Kewenangan rilis 1 (Keputusan tambahan #5). `road` belum punya instansi. `regions` kosong = seluruh DKI Jakarta;
-- selain itu dicocokkan dengan `incidents.area_long` ("…, Jakarta Timur") — sama dengan OfficerRole.inRegion klien.
insert into public.agencies (name, scope_categories, regions) values
  ('BPBD DKI Jakarta', '{flood,landslide,other}', '{}'),
  ('Damkar Jakarta Timur', '{fire}', '{Jakarta Timur}');

create table public.officer_memberships (
  user_id    uuid not null references auth.users (id) on delete cascade,
  agency_id  uuid not null references public.agencies (id),
  scope      public.category[] not null,
  regions    text[] not null,
  active     boolean not null default true,
  primary key (user_id, agency_id)
);

create table public.panel_members (
  user_id  uuid not null references auth.users (id) on delete cascade,
  role     public.panel_role not null,
  primary key (user_id, role)
);

create table public.agency_applications (
  id                uuid primary key default gen_random_uuid(),
  applicant_id      uuid not null references auth.users (id),
  -- Nama sesuai pilihan pemohon; `agency_id` diisi bila instansi sudah terdaftar (admin mengaitkan sebelum menyetujui).
  agency_name       text not null,
  agency_id         uuid references public.agencies (id),
  scope             public.category[] not null,
  regions           text[] not null,
  email             text not null check (email ~* '^[^@\s]+@([a-z0-9-]+\.)+go\.id$'),  -- Keputusan tambahan #9
  nip               text,
  document_path     text,
  submitted_at      timestamptz not null default now(),
  status            public.application_status not null default 'pending',
  rejection_reason  text,
  -- Nomor konfirmasi diambil dari sumber publik, bukan dari pemohon.
  phone_check       jsonb,
  document_checked_by  uuid references auth.users (id),
  document_checked_at  timestamptz
);

create table public.agency_application_approvals (
  application_id  uuid not null references public.agency_applications (id) on delete cascade,
  admin_id        uuid not null references auth.users (id),
  approved_at     timestamptz not null default now(),
  primary key (application_id, admin_id)
);

-- ---------------------------------------------------------------------------------------------------------------------
-- 3. Tabel — inti
-- ---------------------------------------------------------------------------------------------------------------------
create table public.incidents (
  id                   uuid primary key default gen_random_uuid(),
  slug                 text unique,
  title                text not null,
  canonical_category   public.category not null,
  subtype              public.other_subtype,
  status               public.incident_status not null default 'single_report',
  status_changed_at    timestamptz not null default now(),
  center               extensions.geography(point, 4326) not null,
  street               text not null default '',
  area_short           text not null default '',
  area_long            text,
  started_at           timestamptz not null,
  last_report_at       timestamptz not null,
  last_activity_at     timestamptz not null,
  resolved_at          timestamptz,
  resolved_by          text,
  report_count         int not null default 0,
  corroboration_count  int not null default 0,
  comment_count        int not null default 0,
  media_count          int not null default 0,
  primary_agency_id    uuid references public.agencies (id),
  merged_into_id       uuid references public.incidents (id),
  comments_open        boolean not null default true,
  -- Penanda inkonsistensi di level kejadian (netral), tidak pernah per laporan.
  inconsistency        jsonb
);
create index incidents_center_idx on public.incidents using gist (center);
create index incidents_active_idx on public.incidents (canonical_category, last_activity_at) where merged_into_id is null;

create table public.reports (
  id                    uuid primary key,  -- UUID v4 dari klien = kunci idempotensi
  user_id               uuid not null references auth.users (id),
  is_anonymous          boolean not null default false,
  reporter_category     public.category not null,  -- pilihan pelapor, tidak pernah ditimpa
  reporter_subtype      public.other_subtype,
  canonical_category    public.category not null,  -- dipakai logika sistem (docx #18)
  text                  text not null check (char_length(text) between 1 and 500),
  location              extensions.geography(point, 4326) not null,
  gps_location          extensions.geography(point, 4326),
  gps_accuracy_m        int,
  pin_shift_m           numeric not null default 0 check (pin_shift_m between 0 and 150),
  place_street          text,
  place_area            text,
  reported_at           timestamptz not null,  -- jam HP (UTC)
  received_at           timestamptz not null default now(),  -- jam server
  processing_state      public.report_processing_state not null default 'received',
  incident_id           uuid references public.incidents (id),
  photo_count           smallint not null default 0 check (photo_count between 0 and 3),
  moderation_state      public.moderation_state not null default 'visible',
  hidden_at             timestamptz,
  review_due_at         timestamptz,
  removed_at            timestamptz,
  removal_reason        text,
  appealed              boolean not null default false,
  check (reporter_category <> 'other' or reporter_subtype is not null)
);
create index reports_user_idx on public.reports (user_id, reported_at desc);
create index reports_incident_idx on public.reports (incident_id);

create table public.report_photos (
  id            uuid primary key,  -- dari klien
  report_id     uuid not null references public.reports (id) on delete cascade,
  position      smallint not null check (position between 0 and 2),
  storage_path  text not null,
  bytes         int not null,
  sensitive     boolean not null default false,
  uploaded_at   timestamptz not null default now(),
  unique (report_id, position)
);

create table public.official_updates (
  id            uuid primary key default gen_random_uuid(),
  incident_id   uuid not null references public.incidents (id),
  agency_id     uuid not null references public.agencies (id),
  officer_id    uuid not null references auth.users (id),
  title         text,
  body          text not null check (char_length(body) between 20 and 500),
  source_url    text,
  notify        boolean not null default false,
  urgent        boolean not null default false,
  published_at  timestamptz not null default now()
);

-- Imbauan: HANYA teks instansi (sumber GuidanceBar). Ringkasan AI tidak pernah masuk tabel ini.
create table public.guidance (
  incident_id  uuid primary key references public.incidents (id),
  agency_id    uuid not null references public.agencies (id),
  text         text not null,
  issued_at    timestamptz not null default now()
);

-- Ringkasan SIGAP AI: tidak pernah dipakai untuk imbauan maupun isi push notification.
create table public.ai_summaries (
  incident_id         uuid primary key references public.incidents (id),
  summary             text not null,
  generated_at        timestamptz not null default now(),
  basis_report_count  int not null check (basis_report_count >= 3),
  model_version       text not null
);

create table public.corroborations (
  incident_id  uuid not null references public.incidents (id),
  user_id      uuid not null references auth.users (id),
  created_at   timestamptz not null default now(),
  distance_m   numeric not null check (distance_m <= 500),
  primary key (incident_id, user_id)
);

create table public.still_happening_answers (
  incident_id  uuid not null references public.incidents (id),
  user_id      uuid not null references auth.users (id),
  answer       public.still_happening_answer not null,
  created_at   timestamptz not null default now(),
  primary key (incident_id, user_id, created_at)
);

-- Pengingat "Masih terjadi?" untuk pelapor tiap 3 jam (Keputusan tambahan #22, 2026-10-11). Satu baris per pelapor
-- per kejadian; berhenti setelah pelapor menjawab "Sudah selesai" atau 3 pengingat berturut-turut tidak dijawab.
create table public.reporter_reminders (
  incident_id     uuid not null references public.incidents (id),
  user_id         uuid not null references auth.users (id) on delete cascade,
  last_asked_at   timestamptz,
  unanswered      smallint not null default 0,
  stopped         boolean not null default false,
  primary key (incident_id, user_id)
);

create table public.follows (
  user_id      uuid not null references auth.users (id) on delete cascade,
  incident_id  uuid not null references public.incidents (id),
  primary key (user_id, incident_id)
);

create table public.watch_areas (
  id          uuid primary key default gen_random_uuid(),
  user_id     uuid not null references auth.users (id) on delete cascade,
  kind        public.watch_area_kind not null,
  name        text not null,
  address     text,
  center      extensions.geography(point, 4326) not null,
  radius_m    int not null check (radius_m between 500 and 3000 and radius_m % 500 = 0),
  enabled     boolean not null default true,
  updated_at  timestamptz not null default now()
);

-- Tempat untuk Pencarian (jalan / kelurahan / patokan). Diisi backend dari geocoder/OSM (api-gaps G5); data contoh
-- lewat supabase/seed.sql.
create table public.places (
  id               uuid primary key default gen_random_uuid(),
  kind             text not null check (kind in ('street', 'area', 'place')),
  name             text not null,
  admin_hierarchy  text not null,
  center           extensions.geography(point, 4326) not null,
  unique (kind, name, admin_hierarchy)
);
create index places_center_idx on public.places using gist (center);

create table public.notifications (
  id             uuid primary key default gen_random_uuid(),
  user_id        uuid not null references auth.users (id) on delete cascade,
  type           public.notification_type not null,
  incident_id    uuid references public.incidents (id),
  watch_area_id  uuid references public.watch_areas (id) on delete set null,
  agency_id      uuid references public.agencies (id),
  category       public.category,
  status         public.incident_status,
  title          text not null,  -- hanya fakta mekanis / kutipan resmi
  body           text,
  context        text,
  created_at     timestamptz not null default now(),
  read_at        timestamptz
);
create index notifications_user_idx on public.notifications (user_id, created_at desc);

create table public.push_tokens (
  user_id     uuid not null references auth.users (id) on delete cascade,
  token       text not null,
  platform    text not null,
  updated_at  timestamptz not null default now(),
  primary key (user_id, token)
);

-- ---------------------------------------------------------------------------------------------------------------------
-- 4. Tabel — komentar, moderasi, koreksi, audit
-- ---------------------------------------------------------------------------------------------------------------------
create table public.comments (
  id                 uuid primary key default gen_random_uuid(),
  incident_id        uuid not null references public.incidents (id),
  author_type        public.author_type not null,
  user_id            uuid not null references auth.users (id),
  agency_id          uuid references public.agencies (id),
  is_anonymous       boolean not null default false,
  text               text not null check (char_length(text) between 3 and 280),
  created_at         timestamptz not null default now(),
  helpful_count      int not null default 0,
  author_distance_m  int,
  moderation_state   public.moderation_state not null default 'visible'
);
create index comments_incident_idx on public.comments (incident_id, created_at);

create table public.comment_helpful (
  comment_id  uuid not null references public.comments (id) on delete cascade,
  user_id     uuid not null references auth.users (id),
  primary key (comment_id, user_id)
);

create table public.abuse_flags (
  id           uuid primary key default gen_random_uuid(),
  target_type  public.content_target not null,
  target_id    uuid not null,
  user_id      uuid not null references auth.users (id),
  reason       public.abuse_reason not null,
  note         text check (char_length(note) <= 200),
  created_at   timestamptz not null default now(),
  unique (target_type, target_id, user_id)
);

create table public.moderation_items (
  id                 uuid primary key default gen_random_uuid(),
  target_type        public.content_target not null,
  target_id          uuid not null,
  incident_id        uuid references public.incidents (id),
  priority           text not null default 'normal' check (priority in ('high', 'review', 'normal', 'low')),
  flag_count         int not null default 0,
  reasons            jsonb not null default '{}',
  flagger_diversity  text not null default 'ok' check (flagger_diversity in ('ok', 'suspect')),
  hidden_at          timestamptz,
  due_at             timestamptz,  -- 2×24 jam kerja
  decision           text check (decision in ('restore', 'remove', 'remove_warn')),
  decided_by         uuid references auth.users (id),
  decided_at         timestamptz,
  reason             text,
  unique (target_type, target_id)
);

create table public.appeals (
  id                  uuid primary key default gen_random_uuid(),
  moderation_item_id  uuid not null unique references public.moderation_items (id),  -- satu kali per item
  user_id             uuid not null references auth.users (id),
  text                text not null check (char_length(text) between 10 and 400),
  created_at          timestamptz not null default now(),
  due_at              timestamptz not null,  -- 3×24 jam kerja
  new_evidence        boolean not null default false,
  decision            text check (decision in ('accept', 'reject')),
  decided_by          uuid references auth.users (id),
  decided_at          timestamptz,
  reason              text
);

create table public.category_disputes (
  id                  uuid primary key default gen_random_uuid(),
  target_type         text not null check (target_type in ('report', 'incident')),
  target_id           uuid not null,
  reporter_category   public.category,
  reporter_subtype    public.other_subtype,
  canonical_category  public.category not null,
  suggested_category  public.category not null,
  by_user_id          uuid not null references auth.users (id),
  reason              text,
  system_reason       text,
  created_at          timestamptz not null default now(),
  decision            text check (decision in ('keep', 'change')),
  decided_by          uuid references auth.users (id),
  decision_reason     text
);

create table public.merge_feedback (
  id           uuid primary key default gen_random_uuid(),
  incident_id  uuid not null references public.incidents (id),
  report_id    uuid references public.reports (id),
  user_id      uuid not null references auth.users (id),
  reason       public.merge_feedback_reason not null,
  note         text check (char_length(note) <= 200),
  created_at   timestamptz not null default now()
);

create table public.possible_related (
  id                     uuid not null default gen_random_uuid() unique,  -- id item antrean panel
  report_id              uuid not null references public.reports (id),
  candidate_incident_id  uuid not null references public.incidents (id),
  distance_m             numeric not null,
  gap_min                numeric not null,
  same_category          boolean not null,
  -- 'different' = pelapor mengirim "Bukan kejadian yang sama?" untuk kejadian tempat laporannya digabung.
  reporter_answer        text not null default 'none' check (reporter_answer in ('different', 'none')),
  note                   text,
  decision               text check (decision in ('merge', 'keep')),
  decided_by             uuid references auth.users (id),
  decided_at             timestamptz,
  primary key (report_id, candidate_incident_id)  -- pasangan yang ditolak tidak diusulkan lagi
);

-- Riwayat perubahan: APPEND-ONLY. `public = true` tampil ke warga di Detail » Riwayat perubahan.
create table public.audit_entries (
  id               uuid primary key default gen_random_uuid(),
  occurred_at      timestamptz not null default now(),
  actor_type       public.actor_type not null,
  actor_user_id    uuid references auth.users (id),
  actor_agency_id  uuid references public.agencies (id),
  actor_display    text not null,
  action           text not null check (action in (
    'incident_created', 'reports_merged', 'manual_merge', 'kept_separate', 'report_split', 'status_changed',
    'official_update_published', 'content_flagged', 'content_auto_hidden', 'content_restored', 'content_removed',
    'content_removed_warn', 'appeal_accepted', 'appeal_rejected', 'comments_closed', 'comments_reopened',
    'category_disputed', 'category_kept', 'category_changed', 'pin_moved', 'account_approval_1', 'account_approval_2',
    'account_rejected'
  )),
  target_type      text not null,
  target_id        uuid not null,
  payload          jsonb not null default '{}',
  reason           text,
  rule_id          text,
  public           boolean not null default false,
  -- Setiap perubahan oleh manusia wajib alasan; transisi otomatis memakai aturan sebagai alasan.
  check (actor_type = 'system' and rule_id is not null or actor_type <> 'system' and nullif(trim(reason), '') is not null
         or action in ('content_flagged', 'category_disputed', 'official_update_published'))
);
create index audit_entries_target_idx on public.audit_entries (target_type, target_id, occurred_at);

create or replace function public.audit_entries_immutable() returns trigger language plpgsql as $$
begin
  raise exception 'audit_entries tidak dapat diubah atau dihapus' using errcode = '42501';
end $$;
create trigger audit_entries_no_update before update or delete on public.audit_entries
  for each row execute function public.audit_entries_immutable();

-- Hari libur nasional & cuti bersama untuk hitungan "jam kerja" (diisi backend tiap tahun).
create table public.public_holidays (day date primary key, name text not null);

-- ---------------------------------------------------------------------------------------------------------------------
-- 5. Fungsi bantu
-- ---------------------------------------------------------------------------------------------------------------------
create or replace function public.add_working_days(start_at timestamptz, days int) returns timestamptz
language plpgsql stable set search_path = public as $$
declare
  t timestamptz := start_at;
  remaining int := days;
begin
  while remaining > 0 loop
    t := t + interval '1 day';
    if extract(isodow from t at time zone 'Asia/Jakarta') < 6
       and not exists (select 1 from public_holidays h where h.day = (t at time zone 'Asia/Jakarta')::date) then
      remaining := remaining - 1;
    end if;
  end loop;
  return t;
end $$;

create or replace function public.make_point(lat float8, lng float8) returns extensions.geography
language sql immutable set search_path = public, extensions as $$
  select st_setsrid(st_makepoint(lng, lat), 4326)::geography
$$;

create or replace function public.point_json(g extensions.geography) returns jsonb
language sql immutable set search_path = public, extensions as $$
  select jsonb_build_object('lat', st_y(g::geometry), 'lng', st_x(g::geometry))
$$;

create or replace function public.category_label(c public.category, s public.other_subtype) returns text
language sql immutable as $$
  select case
    when c = 'other' and s is not null then case s
      when 'pohon_tumbang' then 'Pohon tumbang' when 'listrik_padam' then 'Listrik padam' when 'gempa' then 'Gempa'
      when 'angin_kencang' then 'Angin kencang' when 'kecelakaan' then 'Kecelakaan' else 'Kejadian lain' end
    else case c
      when 'fire' then 'Kebakaran' when 'flood' then 'Banjir' when 'road' then 'Jalan tertutup'
      when 'landslide' then 'Longsor' else 'Kejadian lain' end
  end
$$;

create or replace function public.status_label(s public.incident_status) returns text
language sql immutable as $$
  select case s when 'single_report' then 'Belum terkonfirmasi' when 'active' then 'Berlangsung'
                when 'monitoring' then 'Mereda' else 'Selesai' end
$$;

-- Teks "Riwayat perubahan" untuk warga (= `AuditEntry.action` klien, contoh di data-4.js) dari kode aksi + payload.
create or replace function public.audit_display(e public.audit_entries) returns text
language sql immutable as $$
  select coalesce(e.payload ->> 'display', case e.action
    when 'status_changed' then 'Status diubah ' || status_label((e.payload ->> 'from_status')::public.incident_status)
                               || ' → ' || status_label((e.payload ->> 'to_status')::public.incident_status)
    when 'official_update_published' then 'Update resmi diterbitkan'
                               || case when (e.payload ->> 'notify')::boolean then ' dan dikirim ke warga sekitar' else '' end
    when 'reports_merged' then coalesce(e.payload ->> 'count', '1') || ' laporan baru digabung ke kejadian ini'
    when 'report_split' then coalesce(e.payload ->> 'count', '1') || ' laporan dipisahkan menjadi kejadian baru'
    when 'incident_created' then 'Kejadian dibuat dari ' || coalesce(e.payload ->> 'count', '1') || ' laporan warga'
    else e.action end)
$$;

-- Keanggotaan instansi aktif pengguna (mode petugas). Satu akun = satu instansi di rilis 1.
create or replace function public.current_officer()
returns table (agency_id uuid, agency_name text, officer_name text, scope public.category[], regions text[])
language sql stable security definer set search_path = public as $$
  select o.agency_id, a.name, p.display_name, o.scope, o.regions
  from officer_memberships o join agencies a on a.id = o.agency_id join profiles p on p.id = o.user_id
  where o.user_id = auth.uid() and o.active
  order by a.name limit 1
$$;

-- Ubah status & pisahkan laporan hanya dalam kategori DAN wilayah kewenangan (OfficerRole.canChangeStatus klien).
-- Wilayah kejadian tidak diketahui → ditolak bila kewenangan dibatasi wilayah.
create or replace function public.officer_can_manage(scope public.category[], regions text[], i public.incidents)
returns boolean language sql immutable as $$
  select i.canonical_category = any(scope) and (
    cardinality(regions) = 0
    or exists (select 1 from unnest(regions) r where i.area_long ilike '%' || r || '%'))
$$;

create or replace function public.is_panel(r public.panel_role) returns boolean
language sql stable security definer set search_path = public as $$
  select exists (select 1 from panel_members m where m.user_id = auth.uid() and m.role = r)
$$;

create or replace function public.require_aal2() returns void language plpgsql stable as $$
begin
  if coalesce(auth.jwt() ->> 'aal', '') <> 'aal2' then
    raise exception 'Panel membutuhkan MFA (aal2)' using errcode = '42501';
  end if;
end $$;

create or replace function public.require_reason(reason text) returns void language plpgsql immutable as $$
begin
  if nullif(trim(reason), '') is null then
    raise exception 'Alasan wajib diisi' using errcode = 'P0001';
  end if;
end $$;

-- Bentuk JSON satu kejadian = model `Incident` klien (android/core model/Models.kt), kunci snake_case.
create or replace function public.incident_json(i public.incidents, viewer uuid) returns jsonb
language sql stable security definer set search_path = public, extensions as $$
  select jsonb_strip_nulls(jsonb_build_object(
    'id', i.id, 'slug', i.slug, 'title', i.title, 'canonical_category', i.canonical_category, 'subtype', i.subtype,
    'status', i.status, 'status_changed_at', i.status_changed_at, 'center', point_json(i.center),
    'street', i.street, 'area_short', i.area_short, 'area_long', i.area_long, 'started_at', i.started_at,
    'last_report_at', i.last_report_at, 'last_activity_at', i.last_activity_at, 'resolved_at', i.resolved_at,
    'resolved_by', i.resolved_by, 'report_count', i.report_count, 'corroboration_count', i.corroboration_count,
    'comment_count', i.comment_count, 'media_count', i.media_count,
    'primary_agency', (select a.name from agencies a where a.id = i.primary_agency_id),
    'merged_into_id', i.merged_into_id, 'comments_open', i.comments_open, 'inconsistency', i.inconsistency,
    'ai_summary', (select jsonb_build_object('summary', s.summary, 'generated_at', s.generated_at,
                                            'basis_report_count', s.basis_report_count)
                   from ai_summaries s where s.incident_id = i.id),
    'media_preview', coalesce((select jsonb_agg(jsonb_build_object('kind', 'photo', 'sensitive', p.sensitive)
                                                order by p.uploaded_at desc)
                               from (select p.* from report_photos p join reports r on r.id = p.report_id
                                     where r.incident_id = i.id and r.moderation_state in ('visible', 'restored')
                                     order by p.uploaded_at desc limit 3) p), '[]'::jsonb),
    'viewer_participated', viewer is not null and (
      exists (select 1 from reports r where r.incident_id = i.id and r.user_id = viewer)
      or exists (select 1 from corroborations c where c.incident_id = i.id and c.user_id = viewer))
  ))
$$;

-- Status naik single_report → active setelah 3 akun berbeda (pelapor + yang mengonfirmasi).
create or replace function public.refresh_incident_status(target uuid) returns void
language plpgsql security definer set search_path = public as $$
declare
  accounts int;
  current_status public.incident_status;
begin
  select status into current_status from incidents where id = target for update;
  if current_status <> 'single_report' then return; end if;
  select count(*) into accounts from (
    select user_id from reports where incident_id = target
    union
    select user_id from corroborations where incident_id = target
  ) u;
  if accounts >= 3 then
    update incidents set status = 'active', status_changed_at = now() where id = target;
    insert into audit_entries (actor_type, actor_display, action, target_type, target_id, payload, rule_id, public)
    values ('system', 'Sistem SIGAP · aturan otomatis', 'status_changed', 'incident', target,
            jsonb_build_object('from_status', 'single_report', 'to_status', 'active', 'count', accounts),
            '3 akun berbeda melaporkan atau mengonfirmasi', true);
  end if;
end $$;

-- ---------------------------------------------------------------------------------------------------------------------
-- 6. Penggabungan (rujukan; definisi akhir urusan backend — api-gaps G4/G6, Keputusan tambahan #14)
--    AFTER INSERT sehingga kirim ulang (ON CONFLICT DO NOTHING) tidak pernah membuat kejadian ganda.
-- ---------------------------------------------------------------------------------------------------------------------
create or replace function public.match_report() returns trigger
language plpgsql security definer set search_path = public, extensions as $$
declare
  target public.incidents;
begin
  -- Penggabungan otomatis (Keputusan tambahan #22): kategori sama, ≤ 300 m, ≤ 90 menit; Lainnya tidak pernah digabung.
  if new.canonical_category <> 'other' then
    select * into target from incidents i
    where i.canonical_category = new.canonical_category
      and i.merged_into_id is null and i.status <> 'resolved'
      and st_dwithin(i.center, new.location, 300)
      and abs(extract(epoch from (new.reported_at - i.last_activity_at))) <= 90 * 60
    order by st_distance(i.center, new.location)
    limit 1
    for update;
  end if;

  if target.id is not null then
    update incidents set
      report_count = report_count + 1,
      last_report_at = greatest(last_report_at, new.reported_at),
      last_activity_at = greatest(last_activity_at, new.reported_at)
    where id = target.id;
    update reports set incident_id = target.id, processing_state = 'merged' where id = new.id;
    perform refresh_incident_status(target.id);
  else
    insert into incidents (title, canonical_category, subtype, center, street, area_short, started_at,
                           last_report_at, last_activity_at, report_count, primary_agency_id)
    values (category_label(new.canonical_category, new.reporter_subtype) || ' di '
              || coalesce(new.place_street, new.place_area, 'lokasi pelapor'),
            new.canonical_category, new.reporter_subtype, new.location, coalesce(new.place_street, ''),
            coalesce(new.place_area, ''), new.reported_at, new.reported_at, new.reported_at, 1,
            (select a.id from agencies a where new.canonical_category = any (a.scope_categories) limit 1))
    returning * into target;
    update reports set incident_id = target.id, processing_state = 'new_incident' where id = new.id;
    insert into audit_entries (actor_type, actor_display, action, target_type, target_id, rule_id, public)
    values ('system', 'Sistem SIGAP · aturan otomatis', 'incident_created', 'incident', target.id,
            case when new.canonical_category = 'other' then 'Kategori lainnya tidak digabung otomatis'
                 else 'Tidak ada kejadian sejenis ≤ 300 m dan ≤ 90 menit' end, true);
    -- Nyaris cocok (kategori sama ≤ 600 m dan ≤ 3 jam, termasuk Lainnya) → antrean petugas "Mungkin terkait".
    insert into possible_related (report_id, candidate_incident_id, distance_m, gap_min, same_category)
    select new.id, i.id, st_distance(i.center, new.location),
           abs(extract(epoch from (new.reported_at - i.last_activity_at))) / 60, true
    from incidents i
    where i.id <> target.id and i.canonical_category = new.canonical_category
      and i.merged_into_id is null and i.status <> 'resolved'
      and st_dwithin(i.center, new.location, 600)
      and abs(extract(epoch from (new.reported_at - i.last_activity_at))) <= 180 * 60
    order by st_distance(i.center, new.location)
    limit 1
    on conflict do nothing;
  end if;
  return null;
end $$;
create trigger reports_match after insert on public.reports for each row execute function public.match_report();

-- Maks 5 Area Pantau per pengguna.
create or replace function public.watch_areas_limit() returns trigger language plpgsql as $$
begin
  if (select count(*) from public.watch_areas w where w.user_id = new.user_id) >= 5 then
    raise exception 'Maksimal 5 Area Pantau' using errcode = 'P0001';
  end if;
  return new;
end $$;
create trigger watch_areas_max before insert on public.watch_areas for each row execute function public.watch_areas_limit();

-- ---------------------------------------------------------------------------------------------------------------------
-- 7. RPC warga (dipanggil klien Android lewat supabase-kt, admin lewat supabase-js)
-- ---------------------------------------------------------------------------------------------------------------------

-- Satu parameter jsonb tanpa nama: PostgREST meneruskan seluruh body JSON (SubmitReportPayload, snake_case).
create or replace function public.submit_report(jsonb) returns jsonb
language plpgsql security definer set search_path = public, extensions as $$
declare
  p jsonb := $1;
  rid uuid := (p ->> 'id')::uuid;
  r public.reports;
begin
  if auth.uid() is null then raise exception 'Sesi berakhir' using errcode = '28000'; end if;
  if exists (select 1 from profiles where id = auth.uid() and restricted_until > now()) then
    raise exception 'Akun sedang dibatasi' using errcode = 'P0001';
  end if;
  insert into reports (id, user_id, is_anonymous, reporter_category, reporter_subtype, canonical_category, text,
                       location, gps_accuracy_m, pin_shift_m, place_street, reported_at, photo_count)
  values (rid, auth.uid(), coalesce((p ->> 'is_anonymous')::boolean, false),
          (p ->> 'reporter_category')::public.category, (p ->> 'reporter_subtype')::public.other_subtype,
          (p ->> 'reporter_category')::public.category, p ->> 'text',
          make_point((p -> 'location' ->> 'lat')::float8, (p -> 'location' ->> 'lng')::float8),
          (p ->> 'gps_accuracy_m')::int, coalesce((p ->> 'pin_shift_m')::numeric, 0), p ->> 'place_street',
          (p ->> 'reported_at')::timestamptz, coalesce((p ->> 'photo_count')::smallint, 0))
  on conflict (id) do nothing;

  select * into r from reports where id = rid;
  if r.user_id <> auth.uid() then raise exception 'ID laporan sudah dipakai' using errcode = 'P0001'; end if;
  -- Kirim ulang selalu mengembalikan baris tersimpan dengan received_at asli.
  return jsonb_build_object('id', r.id, 'received_at', r.received_at, 'processing_state', r.processing_state);
end $$;

create or replace function public.register_report_photo(report_id uuid, photo_id uuid, "position" int, storage_path text, bytes int)
returns void language plpgsql security definer set search_path = public as $$
begin
  if not exists (select 1 from reports r where r.id = register_report_photo.report_id and r.user_id = auth.uid()) then
    raise exception 'Laporan tidak ditemukan' using errcode = 'P0001';
  end if;
  if split_part(register_report_photo.storage_path, '/', 1) <> auth.uid()::text then
    raise exception 'Path foto tidak sah' using errcode = 'P0001';
  end if;
  insert into report_photos (id, report_id, position, storage_path, bytes)
  values (photo_id, register_report_photo.report_id, register_report_photo."position"::smallint,
          register_report_photo.storage_path, register_report_photo.bytes)
  on conflict (report_id, position) do nothing;
  update incidents i set media_count = (
    select count(*) from report_photos p join reports r on r.id = p.report_id where r.incident_id = i.id)
  where i.id = (select r.incident_id from reports r where r.id = register_report_photo.report_id);
end $$;

create or replace function public.report_status(ids uuid[]) returns jsonb
language sql stable security definer set search_path = public as $$
  select coalesce(jsonb_agg(jsonb_strip_nulls(jsonb_build_object(
    'id', r.id, 'processing_state', r.processing_state, 'incident_id', r.incident_id,
    'incident_title', i.title,
    'canonical_category', r.canonical_category,
    'moderation', case when r.moderation_state <> 'visible' then jsonb_build_object(
        'state', r.moderation_state, 'at', coalesce(r.removed_at, r.hidden_at), 'due_at', r.review_due_at,
        'reason', r.removal_reason, 'appealed', r.appealed) end,
    'adjustment', case when r.canonical_category <> r.reporter_category then jsonb_build_object(
        'title', 'Kategori disesuaikan menjadi ' || category_label(r.canonical_category, null)) end,
    -- Melengkapi alamat laporan yang dikirim tanpa alamat (form offline): "Alamat dilengkapi otomatis saat laporan terkirim".
    'place_street', r.place_street, 'place_area', r.place_area
  ))), '[]'::jsonb)
  from reports r left join incidents i on i.id = r.incident_id
  where r.id = any (ids) and r.user_id = auth.uid()
$$;

create or replace function public.nearby_incidents(lat float8, lng float8, radius_m int, include_resolved boolean default false)
returns jsonb language sql stable security definer set search_path = public, extensions as $$
  select coalesce(jsonb_agg(incident_json(i, auth.uid()) || jsonb_build_object(
           'distance_m', round(st_distance(i.center, make_point(lat, lng))),
           'bearing_deg', round(degrees(st_azimuth(make_point(lat, lng), i.center))))
         order by st_distance(i.center, make_point(lat, lng))), '[]'::jsonb)
  from incidents i
  where i.merged_into_id is null
    and st_dwithin(i.center, make_point(lat, lng), radius_m)
    and (include_resolved or i.status <> 'resolved')
$$;

create or replace function public.incident_summary(incident_id uuid) returns jsonb
language sql stable security definer set search_path = public as $$
  select coalesce(jsonb_agg(incident_json(i, auth.uid())), '[]'::jsonb)
  from incidents i where i.id = incident_summary.incident_id
$$;

-- Bentuk = model `IncidentDetail` klien. Laporan publik tanpa user_id; nama "Warga" bila anonim.
create or replace function public.incident_detail(incident_id uuid, lat float8 default null, lng float8 default null)
returns jsonb language sql stable security definer set search_path = public, extensions as $$
  select coalesce(jsonb_agg(jsonb_strip_nulls(jsonb_build_object(
    'guidance', (select jsonb_build_object('text', g.text, 'agency', a.name, 'issued_at', g.issued_at)
                 from guidance g join agencies a on a.id = g.agency_id where g.incident_id = i.id),
    'official_updates', coalesce((select jsonb_agg(jsonb_build_object('id', u.id, 'agency', a.name, 'title', u.title,
                                   'body', u.body, 'published_at', u.published_at, 'source_url', u.source_url)
                                   order by u.published_at desc)
                                  from official_updates u join agencies a on a.id = u.agency_id
                                  where u.incident_id = i.id), '[]'::jsonb),
    'ai_summary', (select jsonb_build_object('summary', s.summary, 'generated_at', s.generated_at,
                                            'basis_report_count', s.basis_report_count)
                   from ai_summaries s where s.incident_id = i.id),
    'reports', coalesce((select jsonb_agg(jsonb_build_object(
                           'id', r.id,
                           'display_name', case when r.is_anonymous then 'Warga' else pr.display_name end,
                           'distance_m', case when lat is not null then round(st_distance(r.location, make_point(lat, lng))) end,
                           'text', r.text, 'reported_at', r.reported_at, 'received_at', r.received_at,
                           'photo_count', r.photo_count) order by r.reported_at desc)
                         from reports r join profiles pr on pr.id = r.user_id
                         where r.incident_id = i.id and r.moderation_state in ('visible', 'restored')), '[]'::jsonb),
    -- Komentar instansi selalu di atas.
    'comments', coalesce((select jsonb_agg(jsonb_build_object(
                            'id', c.id, 'author_type', c.author_type,
                            'display_name', case when c.author_type = 'agency' then null
                                                 when c.is_anonymous then 'Warga' else pr.display_name end,
                            'agency', a.name, 'text', c.text, 'created_at', c.created_at,
                            'helpful_count', c.helpful_count, 'author_distance_m', c.author_distance_m)
                            order by (c.author_type = 'agency') desc, c.created_at)
                          from comments c join profiles pr on pr.id = c.user_id
                          left join agencies a on a.id = c.agency_id
                          where c.incident_id = i.id and c.moderation_state in ('visible', 'restored')), '[]'::jsonb),
    'changes', coalesce((select jsonb_agg(jsonb_build_object(
                           'id', e.id, 'occurred_at', e.occurred_at, 'actor_type', e.actor_type,
                           'actor_display', e.actor_display, 'official', e.actor_type = 'agency',
                           'kind', case
                             when e.action = 'status_changed' then 'status'
                             when e.action = 'official_update_published' then 'update'
                             when e.action in ('reports_merged', 'manual_merge') then 'merge'
                             when e.action = 'report_split' then 'split'
                             else 'create' end,
                           'action', audit_display(e), 'reason', coalesce(e.reason, e.rule_id)) order by e.occurred_at desc)
                         from audit_entries e
                         where e.target_type = 'incident' and e.target_id = i.id and e.public), '[]'::jsonb),
    'media', coalesce((select jsonb_agg(jsonb_build_object(
                         'id', p.id, 'kind', 'photo', 'sensitive', p.sensitive, 'captured_at', r.reported_at,
                         'reporter_name', case when r.is_anonymous then 'Warga' else pr.display_name end)
                         order by p.uploaded_at desc)
                       from report_photos p join reports r on r.id = p.report_id join profiles pr on pr.id = r.user_id
                       where r.incident_id = i.id and r.moderation_state in ('visible', 'restored')), '[]'::jsonb),
    'merged_from', (select jsonb_build_object('title', m.title) from incidents m
                    where m.merged_into_id = i.id order by m.last_activity_at desc limit 1),
    -- Keadaan pengguna (api-gaps G16). Jarak dihitung klien; server memeriksa 500 m saat `corroborate`.
    'viewer', jsonb_build_object(
      'following', exists (select 1 from follows f where f.incident_id = i.id and f.user_id = auth.uid()),
      'corroborated', exists (select 1 from corroborations c where c.incident_id = i.id and c.user_id = auth.uid()),
      'helpful_comments', coalesce((select jsonb_agg(h.comment_id) from comment_helpful h join comments c on c.id = h.comment_id
                                    where c.incident_id = i.id and h.user_id = auth.uid()), '[]'::jsonb))
  ))), '[]'::jsonb)
  from incidents i where i.id = incident_detail.incident_id
$$;

create or replace function public.my_reports() returns jsonb
language sql stable security definer set search_path = public, extensions as $$
  select coalesce(jsonb_agg(jsonb_strip_nulls(jsonb_build_object(
    'id', r.id, 'reporter_category', r.reporter_category, 'reporter_subtype', r.reporter_subtype,
    'canonical_category', r.canonical_category, 'text', r.text, 'place_street', r.place_street,
    'place_area', r.place_area, 'location', point_json(r.location), 'reported_at', r.reported_at,
    'received_at', r.received_at,
    'sync_state', case r.processing_state when 'received' then 'sent' else r.processing_state::text end,
    'incident_id', r.incident_id, 'incident_title', i.title,
    'photos', coalesce((select jsonb_agg(jsonb_build_object('id', p.id, 'position', p.position,
                          'name', 'Foto ' || (p.position + 1), 'state', 'done', 'progress', 1,
                          'bytes_total', p.bytes, 'bytes_uploaded', p.bytes) order by p.position)
                        from report_photos p where p.report_id = r.id), '[]'::jsonb),
    'moderation', case when r.moderation_state <> 'visible' then jsonb_build_object(
        'state', r.moderation_state, 'at', coalesce(r.removed_at, r.hidden_at), 'due_at', r.review_due_at,
        'reason', r.removal_reason, 'appealed', r.appealed) end
  )) order by r.reported_at desc), '[]'::jsonb)
  from reports r left join incidents i on i.id = r.incident_id
  where r.user_id = auth.uid()
$$;

create or replace function public.my_profile() returns jsonb
language sql stable security definer set search_path = public as $$
  select jsonb_build_object(
    'display_name', p.display_name, 'phone', u.phone, 'joined_at', p.joined_at,
    'home_area_label', p.home_area_label, 'anon_default', p.anon_default,
    'stats', jsonb_build_object(
      'reports_sent', (select count(*) from reports r where r.user_id = p.id),
      'reports_merged', (select count(*) from reports r where r.user_id = p.id and r.processing_state = 'merged'),
      'confirmations_given', (select count(*) from corroborations c where c.user_id = p.id)),
    'roles', case when exists (select 1 from officer_memberships o where o.user_id = p.id and o.active)
                  then '["citizen", "officer"]'::jsonb else '["citizen"]'::jsonb end,
    'officer', (select jsonb_build_object('agency', o.agency_name, 'officer_name', o.officer_name,
                                          'scope', to_jsonb(o.scope), 'regions', to_jsonb(o.regions))
                from current_officer() o)
  )
  from profiles p join auth.users u on u.id = p.id
  where p.id = auth.uid()
$$;

create or replace function public.watch_area_json(w public.watch_areas) returns jsonb
language sql stable security definer set search_path = public, extensions as $$
  select jsonb_build_object(
    'id', w.id, 'kind', w.kind, 'name', w.name, 'address', w.address, 'center', point_json(w.center),
    'radius_m', w.radius_m, 'enabled', w.enabled, 'updated_at', w.updated_at,
    'active_incident_count', (select count(*) from incidents i where i.merged_into_id is null
                              and i.status in ('single_report', 'active', 'monitoring')
                              and st_dwithin(i.center, w.center, w.radius_m)))
$$;

create or replace function public.my_watch_areas() returns jsonb
language sql stable security definer set search_path = public, extensions as $$
  select coalesce(jsonb_agg(watch_area_json(w) order by w.kind, w.name), '[]'::jsonb)
  from watch_areas w where w.user_id = auth.uid()
$$;

create or replace function public.my_notifications() returns jsonb
language sql stable security definer set search_path = public as $$
  select coalesce(jsonb_agg(jsonb_strip_nulls(jsonb_build_object(
    'id', n.id, 'type', n.type, 'incident_id', n.incident_id, 'category', n.category, 'status', n.status,
    'agency', a.name, 'context', n.context, 'title', n.title, 'body', n.body, 'created_at', n.created_at,
    'read', n.read_at is not null)) order by n.created_at desc), '[]'::jsonb)
  from (select * from notifications where user_id = auth.uid() order by created_at desc limit 100) n
  left join agencies a on a.id = n.agency_id
$$;

create or replace function public.my_notification_settings() returns jsonb
language sql stable security definer set search_path = public as $$
  select jsonb_build_object(
    'types', p.notify_types, 'quiet_enabled', p.quiet_enabled,
    'quiet_from', to_char(date '2000-01-01' + p.quiet_from, 'HH24:MI'), 'quiet_to', to_char(date '2000-01-01' + p.quiet_to, 'HH24:MI'),
    'notify_radius_m', p.notify_radius_m, 'sensitive_media', p.sensitive_media, 'wifi_only_media', p.wifi_only_media)
  from profiles p where p.id = auth.uid()
$$;

create or replace function public.my_agency_application() returns jsonb
language sql stable security definer set search_path = public as $$
  select coalesce(jsonb_agg(jsonb_build_object(
    'agency', coalesce(a.name, x.agency_name), 'submitted_at', x.submitted_at,
    -- agency-apply.jsx: "Verifikasi manual · perkiraan 2–3 hari kerja" → batas atas 3 hari kerja.
    'eta_date', to_char(add_working_days(x.submitted_at, 3) at time zone 'Asia/Jakarta', 'YYYY-MM-DD'),
    'status', x.status)), '[]'::jsonb)
  from (select * from agency_applications where applicant_id = auth.uid() order by submitted_at desc limit 1) x
  left join agencies a on a.id = x.agency_id
$$;

-- Pencarian (search.jsx): bentuk = model `SearchResult` klien. Kejadian berlangsung dihitung dalam 500 m dari tempat;
-- bila tepat satu, `incident_id` diisi agar memilih hasil langsung membuka Detail (api-gaps G18).
create or replace function public.search_places(query text, lat float8, lng float8) returns jsonb
language sql stable security definer set search_path = public, extensions as $$
  select coalesce(jsonb_agg(s.item order by s.dist nulls last, s.name), '[]'::jsonb)
  from (
    select p.name,
           case when p.kind <> 'area' then round(st_distance(p.center, make_point(search_places.lat, search_places.lng))) end as dist,
           jsonb_strip_nulls(jsonb_build_object(
             'kind', p.kind, 'name', p.name, 'admin_hierarchy', p.admin_hierarchy,
             'distance_m', case when p.kind <> 'area' then round(st_distance(p.center, make_point(search_places.lat, search_places.lng))) end,
             'active_incident_count', a.n,
             'active_category', case when a.n = 1 then a.nearest_category end,
             'center', point_json(p.center),
             'incident_id', case when a.n = 1 then a.nearest_id end)) as item
    from places p
    left join lateral (
      select count(*) as n,
             (array_agg(i.id order by st_distance(i.center, p.center)))[1] as nearest_id,
             (array_agg(i.canonical_category order by st_distance(i.center, p.center)))[1] as nearest_category
      from incidents i
      where i.merged_into_id is null and i.status <> 'resolved' and st_dwithin(i.center, p.center, 500)
    ) a on true
    where p.name ilike '%' || search_places.query || '%' or p.admin_hierarchy ilike '%' || search_places.query || '%'
    limit 10
  ) s
$$;

-- "Saya melihat ini": hanya ≤ 500 m dari titik pusat (dicek server).
create or replace function public.corroborate(incident_id uuid, lat float8, lng float8) returns void
language plpgsql security definer set search_path = public, extensions as $$
declare
  d numeric;
begin
  select st_distance(i.center, make_point(lat, lng)) into d from incidents i where i.id = corroborate.incident_id;
  if d is null then raise exception 'Kejadian tidak ditemukan' using errcode = 'P0001'; end if;
  if d > 500 then raise exception 'Lokasi kamu lebih dari 500 m dari kejadian' using errcode = 'P0001'; end if;
  insert into corroborations (incident_id, user_id, distance_m) values (corroborate.incident_id, auth.uid(), d)
  on conflict do nothing;
  update incidents i set corroboration_count = (select count(*) from corroborations c where c.incident_id = i.id),
                         last_activity_at = greatest(last_activity_at, now())
  where i.id = corroborate.incident_id;
  perform refresh_incident_status(corroborate.incident_id);
end $$;

create or replace function public.uncorroborate(incident_id uuid) returns void
language sql security definer set search_path = public as $$
  delete from corroborations c where c.incident_id = uncorroborate.incident_id and c.user_id = auth.uid();
  update incidents i set corroboration_count = (select count(*) from corroborations c where c.incident_id = i.id)
  where i.id = uncorroborate.incident_id;
$$;

create or replace function public.follow(incident_id uuid) returns void
language sql security definer set search_path = public as $$
  insert into follows (user_id, incident_id) values (auth.uid(), follow.incident_id) on conflict do nothing;
$$;

create or replace function public.unfollow(incident_id uuid) returns void
language sql security definer set search_path = public as $$
  delete from follows f where f.user_id = auth.uid() and f.incident_id = unfollow.incident_id;
$$;

create or replace function public.answer_still_happening(incident_id uuid, answer public.still_happening_answer) returns void
language plpgsql security definer set search_path = public as $$
declare
  target uuid := answer_still_happening.incident_id;
  is_reporter boolean;
  reporters int;
  done_reporters int;
  current_status public.incident_status;
begin
  insert into still_happening_answers (incident_id, user_id, answer) values (target, auth.uid(), answer);
  is_reporter := exists (select 1 from reports r where r.incident_id = target and r.user_id = auth.uid());
  if not is_reporter then return; end if;

  -- Pengingat pelapor: jawaban apa pun mengatur ulang hitungan tidak dijawab; "Sudah selesai" menghentikannya.
  update reporter_reminders m set unanswered = 0, stopped = m.stopped or answer = 'no'
  where m.incident_id = target and m.user_id = auth.uid();
  if answer <> 'no' then return; end if;

  -- Mereda bila 3 pelapor berbeda menjawab "Sudah selesai" (jawaban terakhir masing-masing), atau pelapornya hanya satu.
  select count(distinct r.user_id) into reporters from reports r where r.incident_id = target;
  select count(*) into done_reporters from (
    select distinct on (a.user_id) a.user_id, a.answer
    from still_happening_answers a join reports r on r.incident_id = a.incident_id and r.user_id = a.user_id
    where a.incident_id = target order by a.user_id, a.created_at desc
  ) last_answer where last_answer.answer = 'no';
  select status into current_status from incidents where id = target for update;
  if current_status in ('single_report', 'active') and (done_reporters >= 3 or reporters = 1) then
    update incidents set status = 'monitoring', status_changed_at = now(), last_activity_at = now() where id = target;
    insert into audit_entries (actor_type, actor_display, action, target_type, target_id, payload, rule_id, public)
    values ('system', 'Sistem SIGAP · aturan otomatis', 'status_changed', 'incident', target,
            jsonb_build_object('from_status', current_status, 'to_status', 'monitoring', 'count', done_reporters),
            case when reporters = 1 then 'Pelapor tunggal menjawab "Sudah selesai"' else '3 pelapor menjawab "Sudah selesai"' end, true);
  end if;
end $$;

-- Dijalankan terjadwal (mis. pg_cron tiap 15 menit: select public.send_reporter_reminders();). Mengirim "Masih terjadi?"
-- ke setiap pelapor kejadian yang belum Selesai, paling cepat 3 jam setelah laporan/pengingat terakhir, di luar jam
-- tenang pengguna (zona Asia/Jakarta). Isi hanya fakta mekanis (jenis + jalan), tanpa Ringkasan SIGAP AI.
create or replace function public.send_reporter_reminders() returns int
language plpgsql security definer set search_path = public as $$
declare
  sent int;
  local_now time := (now() at time zone 'Asia/Jakarta')::time;
begin
  insert into reporter_reminders (incident_id, user_id)
  select distinct r.incident_id, r.user_id from reports r join incidents i on i.id = r.incident_id
  where i.status <> 'resolved' and i.merged_into_id is null
  on conflict do nothing;

  with due as (
    select m.incident_id, m.user_id, i.canonical_category, i.subtype, i.street, i.status
    from reporter_reminders m
    join incidents i on i.id = m.incident_id
    join profiles p on p.id = m.user_id
    where not m.stopped and m.unanswered < 3 and i.status <> 'resolved' and i.merged_into_id is null
      and coalesce(m.last_asked_at, (select max(r.reported_at) from reports r
                                     where r.incident_id = m.incident_id and r.user_id = m.user_id)) <= now() - interval '3 hours'
      and not (p.quiet_enabled and case when p.quiet_from <= p.quiet_to
                                        then local_now >= p.quiet_from and local_now < p.quiet_to
                                        else local_now >= p.quiet_from or local_now < p.quiet_to end)
  ), asked as (
    update reporter_reminders m set last_asked_at = now(), unanswered = m.unanswered + 1
    from due where m.incident_id = due.incident_id and m.user_id = due.user_id
    returning due.*
  )
  insert into notifications (user_id, type, incident_id, category, status, title, body, context)
  select a.user_id, 'my_report_still_happening', a.incident_id, a.canonical_category, a.status, 'Masih terjadi?',
         category_label(a.canonical_category, a.subtype) || ' di ' || a.street || ' yang kamu laporkan. Bagaimana kondisinya sekarang?',
         'Laporan kamu'
  from asked a;
  get diagnostics sent = row_count;
  return sent;
end $$;
revoke all on function public.send_reporter_reminders() from public, anon, authenticated;

-- Komentar warga (flag klien `citizenComments`): wajib nomor HP, maks 5/jam, tanpa tautan/nomor HP, tidak menambah
-- report_count. Komentar instansi ditulis lewat officer RPC.
create or replace function public.post_comment(incident_id uuid, body text, is_anonymous boolean default false,
                                               lat float8 default null, lng float8 default null)
returns jsonb language plpgsql security definer set search_path = public, extensions as $$
declare
  clean text := trim(post_comment.body);
  c public.comments;
begin
  if (select u.phone from auth.users u where u.id = auth.uid()) is null then
    raise exception 'Komentar membutuhkan akun bernomor HP' using errcode = 'P0001';
  end if;
  if not (select i.comments_open from incidents i where i.id = post_comment.incident_id) then
    raise exception 'Komentar sedang ditutup' using errcode = 'P0001';
  end if;
  if (select count(*) from comments x where x.user_id = auth.uid() and x.created_at > now() - interval '1 hour') >= 5 then
    raise exception 'Maksimal 5 komentar per jam' using errcode = 'P0001';
  end if;
  if clean ~* '(https?://|www\.|[a-z0-9-]+\.(com|id|net|org|co|io|me|ly|xyz)(/|\s|$))' then
    raise exception 'Komentar tidak boleh berisi tautan' using errcode = 'P0001';
  end if;
  -- Sama dengan klien (CommentRules): 08… / +62 8… diikuti 8–11 digit setelah pemisah dibuang; jam "08.00 - 12.00" lolos.
  if regexp_replace(clean, '[\s.\-()]', '', 'g') ~ '(^|[^0-9])(\+?62|0)8[0-9]{8,11}([^0-9]|$)' then
    raise exception 'Komentar tidak boleh berisi nomor HP' using errcode = 'P0001';
  end if;
  insert into comments (incident_id, author_type, user_id, is_anonymous, text, author_distance_m)
  values (post_comment.incident_id, 'citizen', auth.uid(), post_comment.is_anonymous, clean,
          case when lat is not null then round(st_distance((select i.center from incidents i
                                                            where i.id = post_comment.incident_id), make_point(lat, lng))) end)
  returning * into c;
  update incidents i set comment_count = comment_count + 1 where i.id = post_comment.incident_id;
  -- Bentuk = model `Comment` klien.
  return jsonb_strip_nulls(jsonb_build_object(
    'id', c.id, 'author_type', c.author_type,
    'display_name', case when c.is_anonymous then 'Warga (anonim)'
                         else (select p.display_name from profiles p where p.id = c.user_id) end,
    'text', c.text, 'created_at', c.created_at, 'helpful_count', 0, 'author_distance_m', c.author_distance_m));
end $$;

create or replace function public.mark_helpful(comment_id uuid, helpful boolean) returns void
language plpgsql security definer set search_path = public as $$
begin
  if helpful then
    insert into comment_helpful (comment_id, user_id) values (mark_helpful.comment_id, auth.uid()) on conflict do nothing;
  else
    delete from comment_helpful h where h.comment_id = mark_helpful.comment_id and h.user_id = auth.uid();
  end if;
  update comments c set helpful_count = (select count(*) from comment_helpful h where h.comment_id = c.id)
  where c.id = mark_helpful.comment_id;
end $$;

-- "Kategori ini keliru?": masuk antrean petugas, kategori tidak langsung berubah.
create or replace function public.dispute_category(incident_id uuid, suggested public.category, note text default null)
returns void language sql security definer set search_path = public as $$
  insert into category_disputes (target_type, target_id, canonical_category, suggested_category, by_user_id, reason)
  select 'incident', i.id, i.canonical_category, dispute_category.suggested, auth.uid(), dispute_category.note
  from incidents i where i.id = dispute_category.incident_id;
$$;

-- Laporan penyalahgunaan: 3 laporan dari akun beragam → disembunyikan otomatis, tinjauan 2×24 jam kerja.
-- "Beragam" (heuristik usulan): tidak semua pelapor berumur akun < 7 hari. Selain itu masuk antrean sebagai suspect.
create or replace function public.flag_content(target_type public.content_target, target_id uuid, reason public.abuse_reason,
                                               note text default null)
returns void language plpgsql security definer set search_path = public as $$
declare
  flags int;
  diverse boolean;
  item public.moderation_items;
begin
  insert into abuse_flags (target_type, target_id, user_id, reason, note)
  values (flag_content.target_type, flag_content.target_id, auth.uid(), flag_content.reason, flag_content.note)
  on conflict do nothing;

  select count(*), bool_or(p.joined_at < now() - interval '7 days') into flags, diverse
  from abuse_flags f join profiles p on p.id = f.user_id
  where f.target_type = flag_content.target_type and f.target_id = flag_content.target_id;

  insert into moderation_items (target_type, target_id, incident_id, flag_count, reasons, flagger_diversity, priority)
  values (flag_content.target_type, flag_content.target_id,
          case flag_content.target_type
            when 'report' then (select r.incident_id from reports r where r.id = flag_content.target_id)
            when 'photo' then (select r.incident_id from report_photos p join reports r on r.id = p.report_id
                               where p.id = flag_content.target_id)
            else (select c.incident_id from comments c where c.id = flag_content.target_id) end,
          flags, jsonb_build_object(flag_content.reason::text, 1), case when diverse then 'ok' else 'suspect' end,
          case when flag_content.reason = 'victim_face_or_child' then 'high' else 'normal' end)
  on conflict on constraint moderation_items_target_type_target_id_key do update set
    flag_count = excluded.flag_count,
    reasons = moderation_items.reasons || jsonb_build_object(flag_content.reason::text,
                coalesce((moderation_items.reasons ->> flag_content.reason::text)::int, 0) + 1),
    flagger_diversity = excluded.flagger_diversity
  returning * into item;

  if flags >= 3 and diverse and item.hidden_at is null then
    update moderation_items set hidden_at = now(), due_at = add_working_days(now(), 2) where id = item.id;
    if flag_content.target_type = 'report' then
      update reports set moderation_state = 'hidden_pending', hidden_at = now(), review_due_at = add_working_days(now(), 2)
      where id = flag_content.target_id;
    elsif flag_content.target_type = 'photo' then
      -- Foto ditutup sebagai konten sensitif selama pemeriksaan (tetap bisa dibuka dengan sengaja).
      update report_photos set sensitive = true where id = flag_content.target_id;
    else
      update comments set moderation_state = 'hidden_pending' where id = flag_content.target_id;
    end if;
    insert into audit_entries (actor_type, actor_display, action, target_type, target_id, payload, rule_id)
    values ('system', 'Sistem SIGAP · aturan otomatis', 'content_auto_hidden', flag_content.target_type::text,
            flag_content.target_id, jsonb_build_object('count', flags), '3 laporan dari akun beragam');
  end if;
end $$;

create or replace function public.send_merge_feedback(incident_id uuid, reason public.merge_feedback_reason,
                                                      report_id uuid default null, note text default null)
returns void language plpgsql security definer set search_path = public, extensions as $$
begin
  insert into merge_feedback (incident_id, report_id, user_id, reason, note)
  values (send_merge_feedback.incident_id, send_merge_feedback.report_id, auth.uid(), send_merge_feedback.reason,
          send_merge_feedback.note);
  -- Pelapor yang laporannya digabung ke kejadian ini menyatakan "kejadian lain" → antrean petugas "Mungkin terkait".
  insert into possible_related (report_id, candidate_incident_id, distance_m, gap_min, same_category, reporter_answer, note)
  select r.id, i.id, st_distance(r.location, i.center), abs(extract(epoch from (r.reported_at - i.last_activity_at))) / 60,
         r.canonical_category = i.canonical_category, 'different', send_merge_feedback.note
  from reports r join incidents i on i.id = r.incident_id
  where i.id = send_merge_feedback.incident_id and r.user_id = auth.uid()
  on conflict (report_id, candidate_incident_id) do update set reporter_answer = 'different';
end $$;

create or replace function public.submit_appeal(moderation_item_id uuid, body text, new_evidence boolean default false)
returns void language plpgsql security definer set search_path = public as $$
begin
  if not exists (select 1 from moderation_items m join reports r on r.id = m.target_id
                 where m.id = submit_appeal.moderation_item_id and m.target_type = 'report' and r.user_id = auth.uid()) then
    raise exception 'Banding tidak tersedia' using errcode = 'P0001';
  end if;
  insert into appeals (moderation_item_id, user_id, text, new_evidence, due_at)
  values (submit_appeal.moderation_item_id, auth.uid(), submit_appeal.body, submit_appeal.new_evidence,
          add_working_days(now(), 3));
  update reports r set appealed = true
  from moderation_items m where m.id = submit_appeal.moderation_item_id and r.id = m.target_id;
end $$;

-- Banding dari "Laporan Saya": aplikasi hanya tahu id laporan; item moderasi dicari di server. Sekali per laporan.
create or replace function public.submit_report_appeal(report_id uuid, body text)
returns void language plpgsql security definer set search_path = public as $$
declare
  item uuid;
begin
  select m.id into item from moderation_items m join reports r on r.id = m.target_id
  where m.target_type = 'report' and m.target_id = submit_report_appeal.report_id and r.user_id = auth.uid()
    and r.moderation_state = 'removed' and not r.appealed;
  if item is null then
    raise exception 'Banding tidak tersedia' using errcode = 'P0001';
  end if;
  perform submit_appeal(item, submit_report_appeal.body, false);
end $$;

-- ---------------------------------------------------------------------------------------------------------------------
-- 7b. RPC akun, Area Pantau, notifikasi, pengajuan instansi & mode petugas (Tahap 6). Klien: SupabaseBackend (prod).
--     Argumen bernama snake_case sesuai JSON klien (SigapJson).
-- ---------------------------------------------------------------------------------------------------------------------
create or replace function public.require_user() returns uuid language plpgsql stable as $$
begin
  if auth.uid() is null then raise exception 'Sesi berakhir' using errcode = '28000'; end if;
  return auth.uid();
end $$;

-- Simpan area baru / ubah area sendiri. Maks 5 (trigger watch_areas_max, hanya di jalur INSERT — mengubah area saat
-- sudah 5 tetap boleh), radius 500 m–3 km kelipatan 500.
create or replace function public.save_watch_area(area jsonb) returns jsonb
language plpgsql security definer set search_path = public, extensions as $$
declare
  uid uuid := require_user();
  aid uuid := coalesce((area ->> 'id')::uuid, gen_random_uuid());
  r int := (area ->> 'radius_m')::int;
  nm text := trim(coalesce(area ->> 'name', ''));
  c extensions.geography := make_point((area -> 'center' ->> 'lat')::float8, (area -> 'center' ->> 'lng')::float8);
  w public.watch_areas;
begin
  if r is null or r not between 500 and 3000 or r % 500 <> 0 then
    raise exception 'Radius Area Pantau 500 m–3 km' using errcode = 'P0001';
  end if;
  if nm = '' or char_length(nm) > 40 then raise exception 'Nama area 1–40 karakter' using errcode = 'P0001'; end if;
  if exists (select 1 from watch_areas x where x.id = aid) then
    update watch_areas x set kind = (area ->> 'kind')::public.watch_area_kind, name = nm,
      address = nullif(trim(area ->> 'address'), ''), center = c, radius_m = r,
      enabled = coalesce((area ->> 'enabled')::boolean, x.enabled), updated_at = now()
    where x.id = aid and x.user_id = uid
    returning * into w;
    if w.id is null then raise exception 'Area tidak ditemukan' using errcode = 'P0001'; end if;
  else
    insert into watch_areas (id, user_id, kind, name, address, center, radius_m, enabled)
    values (aid, uid, (area ->> 'kind')::public.watch_area_kind, nm, nullif(trim(area ->> 'address'), ''), c, r,
            coalesce((area ->> 'enabled')::boolean, true))
    returning * into w;
  end if;
  return watch_area_json(w);
end $$;

create or replace function public.delete_watch_area(area_id uuid) returns void
language plpgsql security definer set search_path = public as $$
declare
  uid uuid := require_user();
begin
  delete from watch_areas w where w.id = delete_watch_area.area_id and w.user_id = uid;
end $$;

create or replace function public.set_watch_area_enabled(area_id uuid, enabled boolean) returns void
language plpgsql security definer set search_path = public as $$
declare
  uid uuid := require_user();
begin
  update watch_areas w set enabled = set_watch_area_enabled.enabled
  where w.id = set_watch_area_enabled.area_id and w.user_id = uid;
end $$;

create or replace function public.mark_notifications_read(ids uuid[]) returns void
language plpgsql security definer set search_path = public as $$
declare
  uid uuid := require_user();
begin
  update notifications n set read_at = now()
  where n.user_id = uid and n.id = any(mark_notifications_read.ids) and n.read_at is null;
end $$;

-- Bentuk = NotificationSettings klien. Jenis yang tidak dikenal diabaikan; jam "HH:MM" 24 jam.
create or replace function public.save_notification_settings(settings jsonb) returns void
language plpgsql security definer set search_path = public as $$
declare
  uid uuid := require_user();
  r int := (settings ->> 'notify_radius_m')::int;
  t jsonb := settings -> 'types';
begin
  if r is not null and (r not between 500 and 3000 or r % 500 <> 0) then
    raise exception 'Jarak notifikasi 500 m–3 km' using errcode = 'P0001';
  end if;
  if coalesce(settings ->> 'quiet_from', '00:00') !~ '^([01]\d|2[0-3]):[0-5]\d$'
     or coalesce(settings ->> 'quiet_to', '00:00') !~ '^([01]\d|2[0-3]):[0-5]\d$' then
    raise exception 'Jam senyap tidak valid' using errcode = 'P0001';
  end if;
  update profiles p set
    notify_types = p.notify_types || coalesce((select jsonb_object_agg(k, v) from jsonb_each(t) as e(k, v)
                                               where k in ('area', 'official', 'following', 'mine', 'ask')
                                                 and jsonb_typeof(v) = 'boolean'), '{}'::jsonb),
    quiet_enabled = coalesce((settings ->> 'quiet_enabled')::boolean, p.quiet_enabled),
    quiet_from = coalesce((settings ->> 'quiet_from')::time, p.quiet_from),
    quiet_to = coalesce((settings ->> 'quiet_to')::time, p.quiet_to),
    notify_radius_m = coalesce(r, p.notify_radius_m),
    sensitive_media = coalesce((settings ->> 'sensitive_media')::public.sensitive_media_mode, p.sensitive_media),
    wifi_only_media = coalesce((settings ->> 'wifi_only_media')::boolean, p.wifi_only_media)
  where p.id = uid;
end $$;

-- Nama tampilan 2–40 karakter, tanpa tautan atau nomor HP (sama dengan aturan komentar).
create or replace function public.save_display_name(name text) returns void
language plpgsql security definer set search_path = public as $$
declare
  uid uuid := require_user();
  n text := regexp_replace(trim(coalesce(save_display_name.name, '')), '\s+', ' ', 'g');
begin
  if char_length(n) not between 2 and 40 then raise exception 'Nama 2–40 karakter' using errcode = 'P0001'; end if;
  if n ~* '(https?://|www\.|\.[a-z]{2,}/)' or n ~ '(\+?62|0)8[0-9 -]{7,}' then
    raise exception 'Nama tidak boleh memuat tautan atau nomor HP' using errcode = 'P0001';
  end if;
  update profiles set display_name = n where id = uid;
end $$;

-- Pengajuan akun instansi (agency-apply.jsx). Lampiran sudah diunggah klien ke agency-docs/{uid}/…; email wajib
-- .go.id (Keputusan tambahan #9); satu pengajuan menunggu per akun. Disetujui 2 admin berbeda (application_approve).
create or replace function public.submit_agency_application(application jsonb, document_path text default null)
returns jsonb language plpgsql security definer set search_path = public as $$
declare
  uid uuid := require_user();
  ag public.agencies;
  sc public.category[] := array(select jsonb_array_elements_text(application -> 'scopes')::public.category);
  em text := lower(trim(coalesce(application ->> 'email', '')));
  x public.agency_applications;
begin
  if cardinality(sc) = 0 then raise exception 'Pilih minimal satu kategori kewenangan' using errcode = 'P0001'; end if;
  if em !~ '^[^@\s]+@([a-z0-9-]+\.)+go\.id$' then raise exception 'Email dinas wajib .go.id' using errcode = 'P0001'; end if;
  if char_length(trim(coalesce(application ->> 'employee_id', ''))) < 8 then
    raise exception 'NIP atau nomor ID pegawai minimal 8 karakter' using errcode = 'P0001';
  end if;
  if document_path is null or split_part(document_path, '/', 1) <> uid::text then
    raise exception 'Lampiran surat tugas wajib' using errcode = 'P0001';
  end if;
  if exists (select 1 from agency_applications a where a.applicant_id = uid and a.status = 'pending') then
    raise exception 'Pengajuan sebelumnya masih diperiksa' using errcode = 'P0001';
  end if;
  select * into ag from agencies a where a.name = application ->> 'agency';
  insert into agency_applications (applicant_id, agency_name, agency_id, scope, regions, email, nip, document_path)
  values (uid, trim(application ->> 'agency'), ag.id, sc, coalesce(ag.regions, '{}'), em,
          trim(application ->> 'employee_id'), document_path)
  returning * into x;
  return jsonb_build_object(
    'agency', x.agency_name, 'submitted_at', x.submitted_at,
    'eta_date', to_char(add_working_days(x.submitted_at, 3) at time zone 'Asia/Jakarta', 'YYYY-MM-DD'),
    'status', x.status);
end $$;

-- Penerima notifikasi kejadian: pemilik Area Pantau aktif yang mencakup titik pusat + pengikut kejadian, sesuai jenis
-- notifikasi yang dinyalakan. Isi notifikasi hanya fakta mekanis / kutipan resmi — tidak pernah ringkasan AI.
create or replace function public.incident_audience(i public.incidents, type_key text) returns table (user_id uuid, area_id uuid)
language sql stable security definer set search_path = public, extensions as $$
  select distinct on (u.user_id) u.user_id, u.area_id from (
    select w.user_id, w.id as area_id from watch_areas w
    where w.enabled and st_dwithin(i.center, w.center, w.radius_m)
    union all
    select f.user_id, null::uuid from follows f where f.incident_id = i.id
  ) u join profiles p on p.id = u.user_id
  where coalesce((p.notify_types ->> type_key)::boolean, true) and u.user_id <> coalesce(auth.uid(), '00000000-0000-0000-0000-000000000000')
  order by u.user_id, u.area_id nulls last
$$;

-- Nama ringkas petugas untuk Riwayat perubahan: "Andi Pratama" → "Andi P." (sama dengan SigapFormat.shortName).
create or replace function public.short_name(full_name text) returns text
language sql immutable as $$
  select case when array_length(p, 1) >= 2 then p[1] || ' ' || left(p[array_length(p, 1)], 1) || '.' else btrim(full_name) end
  from (select regexp_split_to_array(btrim(full_name), '\s+') as p) x
$$;

create or replace function public.require_officer() returns table (agency_id uuid, agency_name text, officer_name text,
                                                                     scope public.category[], regions text[])
language plpgsql stable security definer set search_path = public as $$
begin
  return query select * from current_officer();
  if not found then raise exception 'Khusus akun instansi' using errcode = '42501'; end if;
end $$;

-- Update resmi: boleh untuk semua kategori (agency-1: "Update resmi tetap bisa ditulis untuk semua kategori").
create or replace function public.officer_publish_update(incident_id uuid, body text, source_url text default null,
                                                        notify boolean default false) returns void
language plpgsql security definer set search_path = public as $$
declare
  o record;
  i public.incidents;
  txt text := trim(coalesce(officer_publish_update.body, ''));
begin
  select * into o from require_officer();
  select * into i from incidents x where x.id = officer_publish_update.incident_id for update;
  if i.id is null then raise exception 'Kejadian tidak ditemukan' using errcode = 'P0001'; end if;
  if char_length(txt) not between 20 and 500 then raise exception 'Isi update 20–500 karakter' using errcode = 'P0001'; end if;
  if nullif(trim(source_url), '') is not null and source_url !~* '^https://' then
    raise exception 'Tautan sumber harus https' using errcode = 'P0001';
  end if;
  insert into official_updates (incident_id, agency_id, officer_id, body, source_url, notify)
  values (i.id, o.agency_id, auth.uid(), txt, nullif(trim(source_url), ''), officer_publish_update.notify);
  update incidents x set primary_agency_id = coalesce(x.primary_agency_id, o.agency_id), last_activity_at = now()
  where x.id = i.id;
  insert into audit_entries (actor_type, actor_user_id, actor_agency_id, actor_display, action, target_type, target_id,
                             payload, public)
  values ('agency', auth.uid(), o.agency_id, o.agency_name || ' · ' || public.short_name(o.officer_name), 'official_update_published',
          'incident', i.id, jsonb_build_object('notify', officer_publish_update.notify), true);
  if officer_publish_update.notify then
    insert into notifications (user_id, type, incident_id, watch_area_id, agency_id, title, body)
    select a.user_id, 'official_update', i.id, a.area_id, o.agency_id, 'Update resmi: ' || i.title, txt
    from incident_audience(i, 'official') a;
  end if;
end $$;

-- Ubah status (officer.jsx StatusSheet): dalam kewenangan, alasan 5–200 karakter, tercatat sebagai update resmi +
-- Riwayat perubahan, pengikut diberi tahu.
create or replace function public.officer_change_status(incident_id uuid, status public.incident_status, reason text)
returns void language plpgsql security definer set search_path = public as $$
declare
  o record;
  i public.incidents;
  why text := trim(coalesce(officer_change_status.reason, ''));
begin
  select * into o from require_officer();
  select * into i from incidents x where x.id = officer_change_status.incident_id for update;
  if i.id is null then raise exception 'Kejadian tidak ditemukan' using errcode = 'P0001'; end if;
  if not officer_can_manage(o.scope, o.regions, i) then
    raise exception 'Di luar kewenangan %', o.agency_name using errcode = '42501';
  end if;
  if char_length(why) not between 5 and 200 then raise exception 'Alasan 5–200 karakter' using errcode = 'P0001'; end if;
  if officer_change_status.status = i.status or officer_change_status.status = 'single_report' then
    raise exception 'Status tidak berubah' using errcode = 'P0001';
  end if;
  update incidents x set status = officer_change_status.status, status_changed_at = now(), last_activity_at = now(),
    resolved_at = case when officer_change_status.status = 'resolved' then now() end,
    resolved_by = case when officer_change_status.status = 'resolved' then o.agency_name else x.resolved_by end,
    primary_agency_id = coalesce(x.primary_agency_id, o.agency_id)
  where x.id = i.id;
  insert into official_updates (incident_id, agency_id, officer_id, body)
  values (i.id, o.agency_id, auth.uid(),
          'Status diubah menjadi ' || status_label(officer_change_status.status) || '. Alasan: ' || why || '.');
  insert into audit_entries (actor_type, actor_user_id, actor_agency_id, actor_display, action, target_type, target_id,
                             payload, reason, public)
  values ('agency', auth.uid(), o.agency_id, o.agency_name || ' · ' || public.short_name(o.officer_name), 'status_changed', 'incident', i.id,
          jsonb_build_object('from_status', i.status, 'to_status', officer_change_status.status), why, true);
  insert into notifications (user_id, type, incident_id, agency_id, category, status, context, title, body)
  select f.user_id, 'following_status', i.id, o.agency_id, i.canonical_category, officer_change_status.status,
         'Kejadian yang kamu ikuti', i.title || ' · ' || status_label(officer_change_status.status),
         'Status diubah ' || o.agency_name || '.'
  from follows f join profiles p on p.id = f.user_id
  where f.incident_id = i.id and coalesce((p.notify_types ->> 'following')::boolean, true);
end $$;

-- Pisahkan laporan (officer.jsx SplitSheet): dalam kewenangan, alasan wajib, minimal satu laporan tersisa. Kejadian
-- baru mulai dari "Belum terkonfirmasi" lalu naik lewat aturan 3 akun; dicatat di Riwayat perubahan KEDUA kejadian.
create or replace function public.officer_split(incident_id uuid, report_ids uuid[], reason text) returns void
language plpgsql security definer set search_path = public, extensions as $$
declare
  o record;
  i public.incidents;
  why text := trim(coalesce(officer_split.reason, ''));
  moved int;
  total int;
  new_id uuid := gen_random_uuid();
begin
  select * into o from require_officer();
  select * into i from incidents x where x.id = officer_split.incident_id for update;
  if i.id is null then raise exception 'Kejadian tidak ditemukan' using errcode = 'P0001'; end if;
  if not officer_can_manage(o.scope, o.regions, i) then
    raise exception 'Di luar kewenangan %', o.agency_name using errcode = '42501';
  end if;
  if char_length(why) not between 5 and 200 then raise exception 'Alasan 5–200 karakter' using errcode = 'P0001'; end if;
  select count(*) filter (where r.id = any(officer_split.report_ids)), count(*) into moved, total
  from reports r where r.incident_id = i.id and r.moderation_state in ('visible', 'restored');
  if moved = 0 or moved <> cardinality(officer_split.report_ids) then
    raise exception 'Pilih laporan dari kejadian ini' using errcode = 'P0001';
  end if;
  if moved >= total then raise exception 'Minimal satu laporan tetap di kejadian ini' using errcode = 'P0001'; end if;
  insert into incidents (id, title, canonical_category, subtype, status, status_changed_at, center, street, area_short,
                         area_long, started_at, last_report_at, last_activity_at, report_count, primary_agency_id)
  select new_id, i.title, i.canonical_category, i.subtype, 'single_report', now(),
         st_centroid(st_collect(r.location::geometry))::geography, i.street, i.area_short, i.area_long,
         min(r.reported_at), max(r.reported_at), now(), count(*), i.primary_agency_id
  from reports r where r.id = any(officer_split.report_ids);
  update reports r set incident_id = new_id where r.id = any(officer_split.report_ids);
  update incidents x set report_count = (select count(*) from reports r where r.incident_id = x.id),
    media_count = (select coalesce(sum(r.photo_count), 0) from reports r where r.incident_id = x.id),
    last_activity_at = now()
  where x.id in (i.id, new_id);
  insert into audit_entries (actor_type, actor_user_id, actor_agency_id, actor_display, action, target_type, target_id,
                             payload, reason, public)
  select 'agency', auth.uid(), o.agency_id, o.agency_name || ' · ' || public.short_name(o.officer_name), 'report_split', 'incident', t,
         jsonb_build_object('count', moved, 'from_incident', i.id, 'to_incident', new_id), why, true
  from unnest(array[i.id, new_id]) t;
  perform refresh_incident_status(new_id);
end $$;

-- ---------------------------------------------------------------------------------------------------------------------
-- 8. RPC panel (contoh aturan yang wajib ditegakkan server; lengkap di Tahap 7). Semua butuh aal2 + alasan.
-- ---------------------------------------------------------------------------------------------------------------------
create or replace function public.appeal_decide(appeal_id uuid, decision text, reason text) returns void
language plpgsql security definer set search_path = public as $$
declare
  remover uuid;
begin
  perform require_aal2();
  perform require_reason(reason);
  if not is_panel('moderator') then raise exception 'Khusus moderator' using errcode = '42501'; end if;
  select m.decided_by into remover from appeals a join moderation_items m on m.id = a.moderation_item_id
  where a.id = appeal_decide.appeal_id;
  if remover = auth.uid() then
    raise exception 'Banding ditinjau moderator lain, bukan yang menghapus' using errcode = '42501';
  end if;
  update appeals set decision = appeal_decide.decision, decided_by = auth.uid(), decided_at = now(),
                     reason = appeal_decide.reason
  where id = appeal_decide.appeal_id and appeals.decision is null;
  if appeal_decide.decision = 'accept' then
    update reports r set moderation_state = 'restored', removed_at = null, removal_reason = null
    from appeals a join moderation_items m on m.id = a.moderation_item_id
    where a.id = appeal_decide.appeal_id and m.target_type = 'report' and r.id = m.target_id;
    update comments c set moderation_state = 'restored'
    from appeals a join moderation_items m on m.id = a.moderation_item_id
    where a.id = appeal_decide.appeal_id and m.target_type = 'comment' and c.id = m.target_id;
  end if;
  insert into audit_entries (actor_type, actor_user_id, actor_display, action, target_type, target_id, reason)
  values ('moderator', auth.uid(), 'Moderator SIGAP',
          case when appeal_decide.decision = 'accept' then 'appeal_accepted' else 'appeal_rejected' end,
          'appeal', appeal_decide.appeal_id, appeal_decide.reason);
end $$;

-- Akun instansi aktif setelah 2 admin BERBEDA menyetujui (PK approval mencegah admin yang sama dua kali).
create or replace function public.application_approve(application_id uuid, reason text) returns text
language plpgsql security definer set search_path = public as $$
declare
  approvals int;
  app public.agency_applications;
begin
  perform require_aal2();
  perform require_reason(reason);
  if not is_panel('account_admin') then raise exception 'Khusus admin akun' using errcode = '42501'; end if;
  select * into app from agency_applications where id = application_approve.application_id for update;
  if app.status <> 'pending' then raise exception 'Pengajuan sudah diputuskan' using errcode = 'P0001'; end if;
  if app.agency_id is null then
    raise exception 'Instansi belum terdaftar — tambahkan data instansi lalu kaitkan pengajuan' using errcode = 'P0001';
  end if;
  if app.document_checked_by is null then
    raise exception 'Periksa dokumen dulu' using errcode = 'P0001';
  end if;
  if app.phone_check is null then
    raise exception 'Konfirmasi telepon dari sumber publik belum dicatat' using errcode = 'P0001';
  end if;
  begin
    insert into agency_application_approvals (application_id, admin_id) values (app.id, auth.uid());
  exception when unique_violation then
    raise exception 'Persetujuan kedua harus dari admin lain' using errcode = '23505';
  end;
  select count(*) into approvals from agency_application_approvals where agency_application_approvals.application_id = app.id;
  insert into audit_entries (actor_type, actor_user_id, actor_display, action, target_type, target_id, reason)
  values ('account_admin', auth.uid(), 'Admin akun SIGAP',
          case when approvals >= 2 then 'account_approval_2' else 'account_approval_1' end,
          'agency_application', app.id, application_approve.reason);
  if approvals >= 2 then
    update agency_applications set status = 'approved' where id = app.id;
    insert into officer_memberships (user_id, agency_id, scope, regions)
    values (app.applicant_id, app.agency_id, app.scope, app.regions)
    on conflict (user_id, agency_id) do update set scope = excluded.scope, regions = excluded.regions, active = true;
    return 'approved';
  end if;
  return 'pending_second_approval';
end $$;

-- ---------------------------------------------------------------------------------------------------------------------
-- 8b. RPC panel moderasi (Tahap 7; klien admin/src/api/supabaseApi.ts). Semua: AAL2 (TOTP) + peran dari panel_members,
--     keputusan wajib alasan ≥ 5 karakter dan menulis audit_entries. Keluaran snake_case; klien mengubah ke camelCase.
--     Waktu tampilan dihitung di server (zona Asia/Jakarta, format design: "Hari ini, 15.48", "Senin, 15.48").
-- ---------------------------------------------------------------------------------------------------------------------
create or replace function public.panel_time(t timestamptz) returns text
language sql stable as $$
  select case
    when (t at time zone 'Asia/Jakarta')::date = (now() at time zone 'Asia/Jakarta')::date then 'Hari ini, '
    when (t at time zone 'Asia/Jakarta')::date = (now() at time zone 'Asia/Jakarta')::date - 1 then 'Kemarin, '
    when t > now() and t < now() + interval '6 days' then
      (array['Minggu','Senin','Selasa','Rabu','Kamis','Jumat','Sabtu'])[extract(dow from t at time zone 'Asia/Jakarta')::int + 1] || ', '
    else to_char(t at time zone 'Asia/Jakarta', 'FMDD ') ||
      (array['Jan','Feb','Mar','Apr','Mei','Jun','Jul','Agu','Sep','Okt','Nov','Des'])[extract(month from t at time zone 'Asia/Jakarta')::int] || ', '
  end || to_char(t at time zone 'Asia/Jakarta', 'HH24.MI')
$$;

create or replace function public.panel_reason(reason text) returns text language plpgsql immutable as $$
begin
  if char_length(trim(coalesce(reason, ''))) < 5 then
    raise exception 'Alasan wajib diisi (minimal 5 karakter)' using errcode = 'P0001';
  end if;
  return trim(reason);
end $$;

-- Peran panel pengguna (satu peran per akun panel di rilis 1).
create or replace function public.panel_role_of(uid uuid) returns public.panel_role
language sql stable security definer set search_path = public as $$
  select role from panel_members where user_id = uid order by role limit 1
$$;

create or replace function public.require_panel(r public.panel_role) returns void
language plpgsql stable security definer set search_path = public as $$
begin
  perform require_aal2();
  if not is_panel(r) then raise exception 'Bagian ini tidak tersedia untuk peranmu' using errcode = '42501'; end if;
end $$;

-- Nama aktor di audit (app.jsx `log`): tim → "Nama · Jabatan", instansi → "Instansi · Nama".
create or replace function public.panel_actor() returns text
language sql stable security definer set search_path = public as $$
  select case panel_role_of(auth.uid())
    when 'moderator' then p.display_name || ' · Moderator konten'
    when 'account_admin' then p.display_name || ' · Admin akun'
    else coalesce((select o.agency_name from current_officer() o), 'Instansi') || ' · ' || p.display_name end
  from profiles p where p.id = auth.uid()
$$;

create or replace function public.panel_me() returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare
  r public.panel_role;
  o record;
  p public.profiles;
begin
  perform require_aal2();
  r := panel_role_of(auth.uid());
  if r is null then raise exception 'Bukan akun panel' using errcode = '42501'; end if;
  select * into p from profiles where id = auth.uid();
  select * into o from current_officer();  -- tanpa baris → kolom null (peran selain petugas)
  return jsonb_strip_nulls(jsonb_build_object(
    'id', auth.uid(), 'email', (select email from auth.users where id = auth.uid()),
    'role', case r when 'account_admin' then 'admin' else r::text end,
    'name', p.display_name,
    'initials', upper(left(split_part(p.display_name, ' ', 1), 1) || left(split_part(p.display_name, ' ', 2), 1)),
    'title', case r when 'moderator' then 'Moderator konten' when 'agency' then 'Petugas instansi' else 'Admin akun' end,
    'org', case when r = 'agency' then o.agency_name else 'Tim SIGAP RI' end,
    'sections', case r when 'moderator' then '["content","appeals","controls","audit"]'::jsonb
                       when 'agency' then '["related","disputes","audit"]'::jsonb else '["accounts","audit"]'::jsonb end,
    'scope_text', case r
      when 'moderator' then 'Semua kategori · DKI Jakarta'
      when 'agency' then (select string_agg(category_label(c, null), ', ') from unnest(o.scope) c) || ' · ' ||
                         case when cardinality(o.regions) = 0 then 'DKI Jakarta' else array_to_string(o.regions, ' & ') end
      else 'Pengajuan akun instansi' end,
    'scope', case when r = 'agency' then to_jsonb(o.scope) end,
    'regions', case when r = 'agency' then to_jsonb(o.regions) end));
end $$;

-- ---- Moderator: antrean konten (disembunyikan otomatis), banding, kontrol komentar ----
create or replace function public.panel_content_queue() returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform require_panel('moderator');
  return (select coalesce(jsonb_agg(jsonb_strip_nulls(jsonb_build_object(
      'id', m.id, 'type', m.target_type, 'category', i.canonical_category, 'priority', m.priority,
      'incident', i.title, 'area', coalesce(i.area_long, i.area_short),
      'author', case when coalesce(r.is_anonymous, c.is_anonymous) then 'Warga (anonim)' else pr.display_name end,
      'author_meta', 'Akun ' || greatest(1, (now()::date - pr.joined_at::date)) || ' hari · nomor HP terdaftar · '
                     || pr.violation_count || ' pelanggaran',
      'posted_at', panel_time(coalesce(r.received_at, c.created_at)), 'text', coalesce(r.text, c.text),
      'flags', m.flag_count,
      'reasons', (select jsonb_agg(jsonb_build_array(k, v::int) order by v::int desc) from jsonb_each_text(m.reasons) as x(k, v)),
      'diversity', m.flagger_diversity,
      'diversity_text', case m.flagger_diversity when 'ok' then m.flag_count || ' akun berbeda'
                             else 'Akun pelapor dibuat berdekatan atau dari perangkat yang mirip' end,
      'hidden_at', panel_time(m.hidden_at), 'due', panel_time(m.due_at),
      'due_left', greatest(0, round(extract(epoch from (m.due_at - now())) / 3600)) || ' jam lagi'
    )) order by array_position(array['high','review','normal','low'], m.priority), m.due_at), '[]'::jsonb)
    from moderation_items m
    left join reports r on m.target_type = 'report' and r.id = m.target_id
    left join comments c on m.target_type = 'comment' and c.id = m.target_id
    left join incidents i on i.id = coalesce(m.incident_id, r.incident_id, c.incident_id)
    left join profiles pr on pr.id = coalesce(r.user_id, c.user_id)
    where m.decision is null and m.hidden_at is not null);
end $$;

create or replace function public.moderation_decide(item_id uuid, decision text, reason text) returns void
language plpgsql security definer set search_path = public as $$
declare
  why text := panel_reason(reason);
  m public.moderation_items;
  t text;
begin
  perform require_panel('moderator');
  if decision not in ('restore', 'remove', 'remove_warn') then raise exception 'Pilih keputusan' using errcode = 'P0001'; end if;
  update moderation_items x set decision = moderation_decide.decision, decided_by = auth.uid(), decided_at = now(), reason = why
  where x.id = item_id and x.decision is null returning * into m;
  if m.id is null then raise exception 'Item tidak ditemukan atau sudah diputuskan' using errcode = 'P0001'; end if;
  if m.target_type = 'report' then
    update reports set moderation_state = case when decision = 'restore' then 'restored'::public.moderation_state else 'removed' end,
      removed_at = case when decision = 'restore' then null else now() end,
      removal_reason = case when decision = 'restore' then null else why end
    where id = m.target_id;
  elsif m.target_type = 'comment' then
    update comments set moderation_state = case when decision = 'restore' then 'restored'::public.moderation_state else 'removed' end
    where id = m.target_id;
  end if;
  if decision = 'remove_warn' then
    update profiles set violation_count = violation_count + 1,
      restricted_until = case when violation_count + 1 >= 3 then now() + interval '7 days' else restricted_until end
    where id = (select coalesce(r.user_id, c.user_id) from (select 1) d
                left join reports r on m.target_type = 'report' and r.id = m.target_id
                left join comments c on m.target_type = 'comment' and c.id = m.target_id);
  end if;
  t := case decision when 'restore' then 'content_restored' when 'remove' then 'content_removed' else 'content_removed_warn' end;
  insert into audit_entries (actor_type, actor_user_id, actor_display, action, target_type, target_id, reason)
  values ('moderator', auth.uid(), panel_actor(), t, m.target_type::text, m.target_id, why);
end $$;

create or replace function public.panel_appeals() returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform require_panel('moderator');
  return (select coalesce(jsonb_agg(jsonb_strip_nulls(jsonb_build_object(
      'id', a.id, 'type', m.target_type, 'category', i.canonical_category, 'incident', i.title,
      'author', pa.display_name, 'removed_by', pd.display_name, 'removed_at', panel_time(m.decided_at),
      'removed_reason', m.reason, 'text', coalesce(r.text, c.text), 'appeal', a.text, 'appeal_at', panel_time(a.created_at),
      'due', panel_time(a.due_at), 'new_evidence', a.new_evidence)) order by a.due_at), '[]'::jsonb)
    from appeals a join moderation_items m on m.id = a.moderation_item_id
    left join reports r on m.target_type = 'report' and r.id = m.target_id
    left join comments c on m.target_type = 'comment' and c.id = m.target_id
    left join incidents i on i.id = coalesce(m.incident_id, r.incident_id, c.incident_id)
    join profiles pa on pa.id = a.user_id
    left join profiles pd on pd.id = m.decided_by
    where a.decision is null);
end $$;
-- appeal_decide (§8) menolak penghapus yang sama; aksi audit appeal_accepted/appeal_rejected.

create or replace function public.panel_comment_controls() returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform require_panel('moderator');
  return (select coalesce(jsonb_agg(jsonb_strip_nulls(jsonb_build_object(
      'id', i.id, 'category', i.canonical_category, 'title', i.title, 'area', i.area_short,
      'comments_per_hour', st.last_hour, 'normal', st.normal, 'flagged_rate', st.flagged_rate,
      'open', i.comments_open, 'surge', i.comments_open and st.last_hour >= greatest(30, 4 * st.normal),
      'closed_by', case when not i.comments_open then split_part(e.actor_display, ' · ', 1) end,
      'closed_at', case when not i.comments_open then panel_time(e.occurred_at) end,
      'closed_reason', case when not i.comments_open then e.reason end)) order by st.last_hour desc), '[]'::jsonb)
    from incidents i
    cross join lateral (
      select count(*) filter (where c.created_at > now() - interval '1 hour') as last_hour,
             greatest(1, round(count(*) filter (where c.created_at > now() - interval '24 hours') / 24.0)) as normal,
             coalesce(round(100.0 * count(distinct f.target_id) / nullif(count(distinct c.id), 0)), 0) as flagged_rate
      from comments c left join abuse_flags f on f.target_type = 'comment' and f.target_id = c.id
      where c.incident_id = i.id) st
    left join lateral (select * from audit_entries a where a.target_type = 'incident' and a.target_id = i.id
                       and a.action in ('comments_closed', 'comments_reopened') order by a.occurred_at desc limit 1) e on true
    where i.merged_into_id is null and i.status <> 'resolved');
end $$;

-- Tutup 6 jam saat lonjakan / buka lagi — keduanya wajib alasan (prompt Tahap 7).
create or replace function public.comments_toggle(incident_id uuid, open boolean, reason text) returns void
language plpgsql security definer set search_path = public as $$
declare
  why text := panel_reason(reason);
begin
  perform require_panel('moderator');
  update incidents set comments_open = comments_toggle.open where id = comments_toggle.incident_id;
  if not found then raise exception 'Kejadian tidak ditemukan' using errcode = 'P0001'; end if;
  insert into audit_entries (actor_type, actor_user_id, actor_display, action, target_type, target_id, reason)
  values ('moderator', auth.uid(), panel_actor(), case when open then 'comments_reopened' else 'comments_closed' end,
          'incident', comments_toggle.incident_id, why);
end $$;

-- ---- Petugas instansi: mungkin terkait & sengketa kategori (kategori + wilayah, sama dengan admin/src/api/rules.ts) ----
create or replace function public.dispute_in_scope(scope public.category[], regions text[], canonical public.category,
                                                   suggested public.category, area_long text) returns boolean
language sql immutable as $$
  select (canonical = any(scope) or (canonical = 'road' and suggested = any(scope)))  -- `road` belum punya instansi (#5)
     and (cardinality(regions) = 0 or exists (select 1 from unnest(regions) r where area_long ilike '%' || r || '%'))
$$;

create or replace function public.panel_related() returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare
  o record;
begin
  perform require_panel('agency');
  select * into o from current_officer();
  return (
    with q as (
      select pr.*, r.text, r.reporter_category, r.reported_at, r.place_street, r.is_anonymous, u.display_name, i.title,
             i.report_count, i.status, i.area_short, i.area_long, i.canonical_category,
             officer_can_manage(o.scope, o.regions, i) as ok, r.reporter_category = any(o.scope) as cat_ok
      from possible_related pr join reports r on r.id = pr.report_id join incidents i on i.id = pr.candidate_incident_id
      join profiles u on u.id = r.user_id
      where pr.decision is null)
    select jsonb_build_object(
      'items', coalesce((select jsonb_agg(jsonb_strip_nulls(jsonb_build_object(
          'id', id, 'category', reporter_category, 'text', text, 'place', place_street,
          'reporter', case when is_anonymous then 'Warga (anonim)' else display_name end,
          'reported_at', to_char(reported_at at time zone 'Asia/Jakarta', 'HH24.MI'),
          'incident', title, 'incident_reports', report_count, 'incident_status', status, 'incident_place', area_short,
          'distance', round(distance_m), 'gap', round(gap_min), 'same_category', same_category,
          'answer', reporter_answer,
          'note', note, 'region', split_part(area_long, ', ', 3)))) from q where ok), '[]'::jsonb),
      'out_of_scope', jsonb_build_object(
        'category', coalesce((select jsonb_agg(jsonb_build_object('category', reporter_category, 'count', n))
                              from (select reporter_category, count(*) n from q where not cat_ok group by 1) g), '[]'::jsonb),
        'region', (select count(*) from q where cat_ok and not ok))));
end $$;

create or replace function public.related_decide(item_id uuid, decision text, reason text) returns void
language plpgsql security definer set search_path = public as $$
declare
  why text := panel_reason(reason);
  o record;
  pr public.possible_related;
  i public.incidents;
begin
  perform require_panel('agency');
  select * into o from current_officer();
  select * into pr from possible_related x where x.id = item_id and x.decision is null for update;
  if pr.id is null then raise exception 'Item tidak ditemukan atau sudah diputuskan' using errcode = 'P0001'; end if;
  select * into i from incidents where id = pr.candidate_incident_id;
  if not officer_can_manage(o.scope, o.regions, i) then
    raise exception 'Di luar kategori atau wilayah kewenanganmu' using errcode = '42501';
  end if;
  if decision not in ('merge', 'keep') then raise exception 'Pilih keputusan' using errcode = 'P0001'; end if;
  update possible_related set decision = related_decide.decision, decided_by = auth.uid(), decided_at = now() where id = pr.id;
  if decision = 'merge' then
    update reports set incident_id = i.id, processing_state = 'merged' where id = pr.report_id;
    update incidents set report_count = (select count(*) from reports where incident_id = i.id), last_activity_at = now() where id = i.id;
  end if;
  insert into audit_entries (actor_type, actor_user_id, actor_agency_id, actor_display, action, target_type, target_id, reason, public)
  values ('agency', auth.uid(), o.agency_id, panel_actor(), case when decision = 'merge' then 'manual_merge' else 'kept_separate' end,
          'incident', i.id, why, decision = 'merge');
end $$;

create or replace function public.panel_disputes() returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare
  o record;
begin
  perform require_panel('agency');
  select * into o from current_officer();
  return (
    with q as (
      select d.*, u.display_name, coalesce(i.title, r.place_street) as subj, coalesce(i.area_long, ir.area_long) as area_long,
             dispute_in_scope(o.scope, o.regions, d.canonical_category, d.suggested_category, coalesce(i.area_long, ir.area_long)) as ok,
             dispute_in_scope(o.scope, '{}', d.canonical_category, d.suggested_category, null) as cat_ok
      from category_disputes d join profiles u on u.id = d.by_user_id
      left join incidents i on d.target_type = 'incident' and i.id = d.target_id
      left join reports r on d.target_type = 'report' and r.id = d.target_id
      left join incidents ir on ir.id = r.incident_id
      where d.decision is null)
    select jsonb_build_object(
      'items', coalesce((select jsonb_agg(jsonb_strip_nulls(jsonb_build_object(
          'id', id, 'subject', case when target_type = 'incident' then 'Kejadian: ' || subj else 'Laporan ' || display_name || ' · ' || subj end,
          'citizen_category', coalesce(reporter_category, canonical_category), 'canonical', canonical_category,
          'suggested', suggested_category, 'by', display_name, 'reason', reason, 'at', panel_time(created_at),
          'system_reason', system_reason, 'region', split_part(area_long, ', ', 3)))) from q where ok), '[]'::jsonb),
      'out_of_scope', jsonb_build_object(
        'category', coalesce((select jsonb_agg(jsonb_build_object('category', canonical_category, 'count', n,
                                     'handled_by', (select name from agencies a where canonical_category = any(a.scope_categories) limit 1)))
                              from (select canonical_category, count(*) n from q where not cat_ok group by 1) g), '[]'::jsonb),
        'region', (select count(*) from q where cat_ok and not ok))));
end $$;

create or replace function public.dispute_decide(dispute_id uuid, decision text, reason text) returns void
language plpgsql security definer set search_path = public as $$
declare
  why text := panel_reason(reason);
  o record;
  d public.category_disputes;
  area text;
begin
  perform require_panel('agency');
  select * into o from current_officer();
  select * into d from category_disputes x where x.id = dispute_id and x.decision is null for update;
  if d.id is null then raise exception 'Item tidak ditemukan atau sudah diputuskan' using errcode = 'P0001'; end if;
  select coalesce(i.area_long, ir.area_long) into area from (select 1) z
    left join incidents i on d.target_type = 'incident' and i.id = d.target_id
    left join reports r on d.target_type = 'report' and r.id = d.target_id left join incidents ir on ir.id = r.incident_id;
  if not dispute_in_scope(o.scope, o.regions, d.canonical_category, d.suggested_category, area) then
    raise exception 'Di luar kategori atau wilayah kewenanganmu' using errcode = '42501';
  end if;
  if decision not in ('keep', 'change') then raise exception 'Pilih keputusan' using errcode = 'P0001'; end if;
  update category_disputes set decision = dispute_decide.decision, decided_by = auth.uid(), decision_reason = why where id = d.id;
  -- Pilihan pelapor tidak pernah ditimpa; yang berubah hanya kategori kanonik.
  if decision = 'change' then
    if d.target_type = 'incident' then update incidents set canonical_category = d.suggested_category where id = d.target_id;
    else update reports set canonical_category = d.suggested_category where id = d.target_id; end if;
  end if;
  insert into audit_entries (actor_type, actor_user_id, actor_agency_id, actor_display, action, target_type, target_id, payload, reason, public)
  values ('agency', auth.uid(), o.agency_id, panel_actor(), case when decision = 'keep' then 'category_kept' else 'category_changed' end,
          d.target_type, d.target_id, jsonb_build_object('from_category', d.canonical_category, 'to_category', d.suggested_category),
          why, decision = 'change');
end $$;

-- ---- Admin akun: pengajuan akun instansi ----
create or replace function public.panel_applications() returns jsonb
language plpgsql stable security definer set search_path = public as $$
begin
  perform require_panel('account_admin');
  return (select coalesce(jsonb_agg(jsonb_strip_nulls(jsonb_build_object(
      'id', x.id, 'agency', coalesce(a.name, x.agency_name), 'applicant', p.display_name, 'email', x.email,
      'email_ok', x.email ~* '\.go\.id$', 'nip', x.nip, 'scope', to_jsonb(x.scope),
      'areas', case when cardinality(x.regions) = 0 then 'DKI Jakarta' else array_to_string(x.regions, ', ') end,
      'submitted', panel_time(x.submitted_at), 'doc', split_part(x.document_path, '/', 2),
      'phone_check', x.phone_check, 'document_checked_by', dc.display_name,
      'approvals', coalesce((select jsonb_agg(jsonb_build_object('by', pa.display_name, 'at', panel_time(ap.approved_at)) order by ap.approved_at)
                             from agency_application_approvals ap join profiles pa on pa.id = ap.admin_id
                             where ap.application_id = x.id), '[]'::jsonb))) order by x.submitted_at), '[]'::jsonb)
    from agency_applications x join profiles p on p.id = x.applicant_id
    left join agencies a on a.id = x.agency_id left join profiles dc on dc.id = x.document_checked_by
    where x.status = 'pending');
end $$;

create or replace function public.application_record_document_check(application_id uuid) returns void
language plpgsql security definer set search_path = public as $$
begin
  perform require_panel('account_admin');
  update agency_applications set document_checked_by = auth.uid(), document_checked_at = now()
  where id = application_record_document_check.application_id and status = 'pending';
  if not found then raise exception 'Pengajuan tidak ditemukan' using errcode = 'P0001'; end if;
end $$;

-- accounts.jsx: "Ambil nomor dari sumber publik … Jangan pakai nomor dari pemohon." Nomor dibandingkan tanpa pemisah.
create or replace function public.application_record_phone_check(application_id uuid, number text, source text, result text)
returns void language plpgsql security definer set search_path = public as $$
declare
  app public.agency_applications;
  norm text := regexp_replace(coalesce(number, ''), '\D', '', 'g');
  applicant text;
begin
  perform require_panel('account_admin');
  select * into app from agency_applications x where x.id = application_id and x.status = 'pending' for update;
  if app.id is null then raise exception 'Pengajuan tidak ditemukan' using errcode = 'P0001'; end if;
  if char_length(norm) < 6 or char_length(trim(coalesce(source, ''))) < 4 or char_length(trim(coalesce(result, ''))) < 4 then
    raise exception 'Isi nomor, sumber, dan hasil konfirmasi' using errcode = 'P0001';
  end if;
  select regexp_replace(coalesce(phone, ''), '\D', '', 'g') into applicant from auth.users where id = app.applicant_id;
  if regexp_replace(norm, '^62', '0') = regexp_replace(applicant, '^62', '0') then
    raise exception 'Jangan pakai nomor dari pemohon' using errcode = 'P0001';
  end if;
  update agency_applications set phone_check = jsonb_build_object(
    'number', trim(number), 'source', trim(source), 'result', trim(result),
    'by', (select display_name from profiles where id = auth.uid()), 'at', panel_time(now()), 'checked_by', auth.uid())
  where id = app.id;
end $$;

create or replace function public.application_reject(application_id uuid, reason text) returns void
language plpgsql security definer set search_path = public as $$
declare
  why text := panel_reason(reason);
begin
  perform require_panel('account_admin');
  update agency_applications set status = 'rejected', rejection_reason = why
  where id = application_reject.application_id and status = 'pending';
  if not found then raise exception 'Pengajuan tidak ditemukan atau sudah diputuskan' using errcode = 'P0001'; end if;
  insert into audit_entries (actor_type, actor_user_id, actor_display, action, target_type, target_id, reason)
  values ('account_admin', auth.uid(), panel_actor(), 'account_rejected', 'agency_application', application_reject.application_id, why);
end $$;

-- ---- Log audit (semua peran; petugas tanpa aksi admin akun). Tabel tanpa UPDATE/DELETE + trigger penolak. ----
create or replace function public.panel_audit() returns jsonb
language plpgsql stable security definer set search_path = public as $$
declare
  r public.panel_role := panel_role_of(auth.uid());
begin
  perform require_aal2();
  if r is null then raise exception 'Bukan akun panel' using errcode = '42501'; end if;
  return (select coalesce(jsonb_agg(jsonb_build_object(
      'id', e.id, 'time', to_char(e.occurred_at at time zone 'Asia/Jakarta', 'HH24.MI'),
      'actor_type', case e.actor_type when 'system' then 'sistem' when 'agency' then 'instansi' when 'moderator' then 'moderator'
                                      when 'account_admin' then 'admin' else 'warga' end,
      'actor', e.actor_display, 'action', audit_display(e),
      'target', coalesce((select i.title from incidents i where i.id = e.target_id), e.target_type),
      'reason', coalesce(e.reason, e.rule_id, '')) order by e.occurred_at desc), '[]'::jsonb)
    from audit_entries e
    where (r <> 'agency' or e.actor_type <> 'account_admin') and e.occurred_at > now() - interval '30 days');
end $$;

-- ---------------------------------------------------------------------------------------------------------------------
-- 9. RLS & hak akses. Warga menulis hanya lewat RPC (security definer); tabel tidak bisa diubah langsung.
-- ---------------------------------------------------------------------------------------------------------------------
do $$
declare t text;
begin
  foreach t in array array[
    'profiles', 'agencies', 'officer_memberships', 'panel_members', 'agency_applications', 'agency_application_approvals',
    'incidents', 'reports', 'report_photos', 'official_updates', 'guidance', 'ai_summaries', 'corroborations',
    'still_happening_answers', 'reporter_reminders', 'follows', 'watch_areas', 'places', 'notifications', 'push_tokens', 'comments', 'comment_helpful',
    'abuse_flags', 'moderation_items', 'appeals', 'category_disputes', 'merge_feedback', 'possible_related',
    'audit_entries', 'public_holidays'
  ] loop
    execute format('alter table public.%I enable row level security', t);
    execute format('revoke all on public.%I from anon, authenticated', t);
  end loop;
end $$;

-- Baca publik
grant select on public.incidents, public.agencies, public.official_updates, public.guidance, public.ai_summaries
  to anon, authenticated;
create policy incidents_read on public.incidents for select using (true);
create policy agencies_read on public.agencies for select using (true);
create policy official_updates_read on public.official_updates for select using (true);
create policy guidance_read on public.guidance for select using (true);
create policy ai_summaries_read on public.ai_summaries for select using (true);
grant select on public.audit_entries to anon, authenticated;
create policy audit_public_read on public.audit_entries for select using (public or is_panel('moderator') or is_panel('account_admin'));
-- Tidak ada policy UPDATE/DELETE untuk audit_entries (ditambah trigger audit_entries_no_update).

-- Milik sendiri
grant select on public.reports, public.report_photos, public.notifications, public.follows to authenticated;
create policy reports_own on public.reports for select using (user_id = auth.uid());  -- termasuk hidden/removed + alasan
create policy report_photos_own on public.report_photos for select
  using (exists (select 1 from public.reports r where r.id = report_id and r.user_id = auth.uid()));
create policy notifications_own on public.notifications for select using (user_id = auth.uid());
create policy follows_own on public.follows for select using (user_id = auth.uid());
grant select, update (display_name, home_area_label, anon_default, notify_types, quiet_enabled, quiet_from, quiet_to,
                      notify_radius_m, sensitive_media, wifi_only_media) on public.profiles to authenticated;
create policy profiles_own on public.profiles for select using (id = auth.uid());
create policy profiles_own_update on public.profiles for update using (id = auth.uid()) with check (id = auth.uid());
grant select, insert, update, delete on public.watch_areas to authenticated;
create policy watch_areas_own on public.watch_areas for all using (user_id = auth.uid()) with check (user_id = auth.uid());
grant select, insert, delete on public.push_tokens to authenticated;
create policy push_tokens_own on public.push_tokens for all using (user_id = auth.uid()) with check (user_id = auth.uid());

-- RPC
revoke execute on all functions in schema public from public, anon;
-- Dipakai policy RLS (dievaluasi sebagai pengguna yang membaca).
grant execute on function public.is_panel(public.panel_role) to anon, authenticated;
grant execute on function public.nearby_incidents(float8, float8, int, boolean), public.incident_summary(uuid),
  public.incident_detail(uuid, float8, float8), public.search_places(text, float8, float8) to anon, authenticated;
grant execute on function public.submit_report(jsonb), public.register_report_photo(uuid, uuid, int, text, int),
  public.report_status(uuid[]), public.my_reports(), public.my_profile(),
  public.my_watch_areas(), public.my_notifications(), public.my_notification_settings(), public.my_agency_application(),
  public.corroborate(uuid, float8, float8), public.uncorroborate(uuid), public.follow(uuid), public.unfollow(uuid),
  public.answer_still_happening(uuid, public.still_happening_answer),
  public.post_comment(uuid, text, boolean, float8, float8), public.mark_helpful(uuid, boolean),
  public.dispute_category(uuid, public.category, text),
  public.flag_content(public.content_target, uuid, public.abuse_reason, text),
  public.send_merge_feedback(uuid, public.merge_feedback_reason, uuid, text),
  public.submit_appeal(uuid, text, boolean), public.submit_report_appeal(uuid, text), public.appeal_decide(uuid, text, text),
  public.application_approve(uuid, text),
  public.save_watch_area(jsonb), public.delete_watch_area(uuid), public.set_watch_area_enabled(uuid, boolean),
  public.mark_notifications_read(uuid[]), public.save_notification_settings(jsonb), public.save_display_name(text),
  public.submit_agency_application(jsonb, text), public.officer_publish_update(uuid, text, text, boolean),
  public.officer_change_status(uuid, public.incident_status, text), public.officer_split(uuid, uuid[], text),
  public.panel_me(), public.panel_content_queue(), public.moderation_decide(uuid, text, text), public.panel_appeals(),
  public.panel_comment_controls(), public.comments_toggle(uuid, boolean, text), public.panel_related(),
  public.related_decide(uuid, text, text), public.panel_disputes(), public.dispute_decide(uuid, text, text),
  public.panel_applications(), public.application_record_document_check(uuid),
  public.application_record_phone_check(uuid, text, text, text), public.application_reject(uuid, text), public.panel_audit()
  to authenticated;
-- Lampiran pengajuan dibaca admin akun lewat signed URL dari panel; pemohon tidak bisa membaca ulang/mengganti.

-- ---------------------------------------------------------------------------------------------------------------------
-- 10. Storage — bucket privat, path {user_id}/{report_id}/{position}.jpg, tanpa upsert (409 = sudah ada = selesai).
-- ---------------------------------------------------------------------------------------------------------------------
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('report-photos', 'report-photos', false, 10485760, array['image/jpeg']),
       ('agency-docs', 'agency-docs', false, 5242880, array['application/pdf', 'image/jpeg', 'image/png'])
on conflict (id) do nothing;

create policy report_photos_insert_own on storage.objects for insert to authenticated
  with check (bucket_id = 'report-photos' and (storage.foldername(name))[1] = auth.uid()::text);
create policy report_photos_read_own on storage.objects for select to authenticated
  using (bucket_id = 'report-photos' and (storage.foldername(name))[1] = auth.uid()::text);
-- Foto laporan publik dibaca lewat signed URL yang dibuat backend (laporan visible/restored saja); tidak ada UPDATE.
create policy agency_docs_insert_own on storage.objects for insert to authenticated
  with check (bucket_id = 'agency-docs' and (storage.foldername(name))[1] = auth.uid()::text);

-- ---------------------------------------------------------------------------------------------------------------------
-- 11. Realtime — status laporan sendiri saat aplikasi terbuka (di latar belakang: ReportStatusWorker ber-backoff).
-- ---------------------------------------------------------------------------------------------------------------------
alter publication supabase_realtime add table public.reports;
