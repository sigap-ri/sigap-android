#!/usr/bin/env node
// Menghasilkan supabase/seed.sql (data CONTOH untuk proyek Supabase uji) dari fixture mock.
//   node tools/fixtures/seed-supabase.mjs
// Isi: kejadian + imbauan instansi + ringkasan AI. Waktu dibuat relatif terhadap now() (selisih dari jangkar fixture),
// sehingga data tetap tampak "baru" kapan pun seed dijalankan. Laporan, komentar, dan foto TIDAK di-seed karena
// membutuhkan akun warga nyata (auth.users) — buat lewat aplikasi setelah masuk.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const FIX = path.join(ROOT, 'android/app/src/mock/assets/fixtures');
const read = (n) => JSON.parse(fs.readFileSync(path.join(FIX, n), 'utf8'));
const meta = read('meta.json');
const incidents = read('incidents.json');
const details = read('incident_details.json');
const anchor = Date.parse(meta.anchor);

const q = (v) => (v === null || v === undefined ? 'null' : `'${String(v).replace(/'/g, "''")}'`);
const ago = (iso) => {
  if (!iso) return 'null';
  const min = Math.round((anchor - Date.parse(iso)) / 60000);
  return min >= 0 ? `now() - interval '${min} minutes'` : `now() + interval '${-min} minutes'`;
};
const agency = (name) => (name ? `(select id from public.agencies where name = ${q(name)})` : 'null');

const lines = [
  '-- SIGAP RI — data CONTOH untuk proyek Supabase uji (dihasilkan tools/fixtures/seed-supabase.mjs dari fixture mock).',
  '-- Jalankan SETELAH supabase/migrations/0001_proposal.sql. Aman diulang (ON CONFLICT DO NOTHING).',
  '-- Jangan dijalankan di proyek produksi.',
  'begin;',
];
for (const i of incidents) {
  const incJson = i.inconsistency
    ? `jsonb_build_object('title', ${q(i.inconsistency.title)}, 'body', ${q(i.inconsistency.body)}, 'detected_at', ${ago(i.inconsistency.detected_at)})`
    : 'null';
  lines.push(
    `insert into public.incidents (id, slug, title, canonical_category, subtype, status, status_changed_at, center, street, area_short, area_long, started_at, last_report_at, last_activity_at, resolved_at, resolved_by, report_count, corroboration_count, comment_count, media_count, primary_agency_id, comments_open, inconsistency) values (` +
      [
        q(i.id), q(i.slug), q(i.title), q(i.canonical_category), q(i.subtype), q(i.status), ago(i.status_changed_at),
        `public.make_point(${i.center.lat}, ${i.center.lng})`, q(i.street), q(i.area_short), q(i.area_long),
        ago(i.started_at), ago(i.last_report_at), ago(i.last_activity_at), ago(i.resolved_at), q(i.resolved_by),
        i.report_count, i.corroboration_count, 0, 0, agency(i.primary_agency), i.comments_open ? 'true' : 'false', incJson,
      ].join(', ') +
      ') on conflict (id) do nothing;',
  );
  if (i.ai_summary && i.ai_summary.basis_report_count >= 3) {
    lines.push(
      `insert into public.ai_summaries (incident_id, summary, generated_at, basis_report_count, model_version) values (${q(i.id)}, ${q(i.ai_summary.summary)}, ${ago(i.ai_summary.generated_at)}, ${i.ai_summary.basis_report_count}, 'contoh') on conflict (incident_id) do nothing;`,
    );
  }
  const g = details[i.id]?.guidance;
  if (g) {
    lines.push(
      `insert into public.guidance (incident_id, agency_id, text, issued_at) select ${q(i.id)}, a.id, ${q(g.text)}, ${ago(g.issued_at)} from public.agencies a where a.name = ${q(g.agency)} on conflict (incident_id) do nothing;`,
    );
  }
}
// Tempat untuk Pencarian (search_places) — dari fixture search.json (titik perkiraan, lihat normalize.mjs SEARCH_PLACES).
for (const p of read('search.json').results) {
  lines.push(
    `insert into public.places (kind, name, admin_hierarchy, center) values (${q(p.kind)}, ${q(p.name)}, ${q(p.admin_hierarchy)}, public.make_point(${p.center.lat}, ${p.center.lng})) on conflict (kind, name, admin_hierarchy) do nothing;`,
  );
}
lines.push('commit;', '');
const out = path.join(ROOT, 'supabase/seed.sql');
fs.writeFileSync(out, lines.join('\n'));
console.log(`OK: ${incidents.length} kejadian → ${path.relative(ROOT, out)}`);
