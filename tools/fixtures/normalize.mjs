// Normalisasi data contoh design (tools/fixtures/raw/*.json) → fixture BENTUK DOMAIN untuk varian mock.
// Pemakaian: node tools/fixtures/extract.mjs && node tools/fixtures/normalize.mjs
// Keluaran:
//   android/app/src/mock/assets/fixtures/*.json  — data mock (FakeSigapRemote / repository mock)
//   android/app/src/main/assets/content/*.json   — konten statis aplikasi (onboarding, bantuan, aturan, privasi, instansi)
//   android/app/src/test/resources/flows.json    — daftar FLOWS untuk FlowCoverageTest
// Prinsip (docs/data-contract.md):
//   - ID = UUID deterministik (dari slug), bukan 'r1'/'n1'.
//   - Waktu = ISO-8601 UTC relatif ke jangkar ANCHOR (Sabtu 26 Sep 2026 17.30 WIB). Repository mock menggeser
//     semua waktu sebesar (sekarang − jangkar) saat dimuat, sehingga "25 mnt lalu" tetap benar.
//   - Teks tampilan ("350 m", "25 mnt lalu", "2 foto") diubah ke angka/waktu; UI yang memformat.
//   - Lokasi lat/lng dihitung dari ARAH piksel prototipe + JARAK berlabel (peta prototipe tidak berskala).
//   - Kategori pelapor ≠ kategori kanonik. Konflik dokumen diselesaikan per CLAUDE.md » Keputusan tambahan.
import fs from 'node:fs';
import path from 'node:path';
import crypto from 'node:crypto';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const RAW = path.join(ROOT, 'tools', 'fixtures', 'raw');
const OUT_MOCK = path.join(ROOT, 'android', 'app', 'src', 'mock', 'assets', 'fixtures');
const OUT_CONTENT = path.join(ROOT, 'android', 'app', 'src', 'main', 'assets', 'content');
const OUT_TEST = path.join(ROOT, 'android', 'app', 'src', 'test', 'resources');
const raw = (n) => JSON.parse(fs.readFileSync(path.join(RAW, `${n}.json`), 'utf8'));

const DATA = raw('SIGAP_DATA'), REPORTS = raw('SIGAP_REPORTS'), T3 = raw('SIGAP_T3'), T4 = raw('SIGAP_T4');
const T5 = raw('SIGAP_T5'), T6 = raw('SIGAP_T6'), T7 = raw('SIGAP_T7');

// ---------- utilitas ----------
const ANCHOR_WIB = { y: 2026, m: 9, d: 26, hh: 17, mm: 30 };
const WIB = 7 * 60;
const toIso = (y, m, d, hh, mm) => new Date(Date.UTC(y, m - 1, d, hh, mm) - WIB * 60000).toISOString();
const ANCHOR = toIso(ANCHOR_WIB.y, ANCHOR_WIB.m, ANCHOR_WIB.d, ANCHOR_WIB.hh, ANCHOR_WIB.mm);
const anchorMs = Date.parse(ANCHOR);
const MONTHS = { jan: 1, feb: 2, mar: 3, apr: 4, mei: 5, jun: 6, jul: 7, agu: 8, sep: 9, okt: 10, nov: 11, des: 12 };

/** Waktu tampilan design → ISO UTC. Mengenali "16.52", "Kemarin, 08.10", "Hari ini, 15.31", "23 Sep, 05.10",
 *  "25 mnt lalu", "3 jam lalu", "kemarin", "26 Sep 2026, 10.14". */
function time(text) {
  if (text == null) return null;
  const s = String(text).trim();
  let m;
  if ((m = s.match(/^(\d+)\s*(?:mnt|menit) lalu$/i))) return new Date(anchorMs - m[1] * 60000).toISOString();
  if ((m = s.match(/^(\d+)\s*jam lalu$/i))) return new Date(anchorMs - m[1] * 3600000).toISOString();
  if (/^kemarin$/i.test(s)) return new Date(anchorMs - 24 * 3600000).toISOString();
  if ((m = s.match(/^(\d{1,2})\.(\d{2})$/))) return toIso(2026, 9, 26, +m[1], +m[2]);
  if ((m = s.match(/^kemarin,\s*(\d{1,2})\.(\d{2})$/i))) return toIso(2026, 9, 25, +m[1], +m[2]);
  if ((m = s.match(/^hari ini,\s*(\d{1,2})\.(\d{2})$/i))) return toIso(2026, 9, 26, +m[1], +m[2]);
  if ((m = s.match(/^(\d{1,2})\s+([a-z]{3})(?:\s+(\d{4}))?,\s*(\d{1,2})\.(\d{2})$/i))) {
    return toIso(+(m[3] || 2026), MONTHS[m[2].toLowerCase()], +m[1], +m[4], +m[5]);
  }
  throw new Error('format waktu tak dikenal: ' + s);
}
const minutesBefore = (iso, min) => new Date(Date.parse(iso) - min * 60000).toISOString();

/** "350 m" / "1,4 km" / "250 m dari lokasi" → meter. */
function meters(text) {
  if (text == null) return null;
  const m = String(text).match(/([\d.,]+)\s*(m|km)\b/);
  if (!m) throw new Error('jarak tak dikenal: ' + text);
  const v = parseFloat(m[1].replace(',', '.'));
  return Math.round(m[2] === 'km' ? v * 1000 : v);
}

/** UUID deterministik (format v4, isi dari SHA-1 nama) supaya fixture stabil antar-generasi. */
function uuid(name) {
  const h = crypto.createHash('sha1').update('sigapri:' + name).digest('hex');
  const v = (parseInt(h[16], 16) & 0x3 | 0x8).toString(16);
  return `${h.slice(0, 8)}-${h.slice(8, 12)}-4${h.slice(13, 16)}-${v}${h.slice(17, 20)}-${h.slice(20, 32)}`;
}

// ---------- lokasi ----------
// Pengguna di Kampung Melayu (dekat Terminal Kampung Melayu). Arah dari piksel prototipe, jarak dari label.
const USER = { lat: -6.2249, lng: 106.8667, x: DATA.user.x, y: DATA.user.y };
function offset(origin, bearingDeg, distM) {
  const R = 6371000, b = bearingDeg * Math.PI / 180;
  const lat1 = origin.lat * Math.PI / 180, lng1 = origin.lng * Math.PI / 180, d = distM / R;
  const lat2 = Math.asin(Math.sin(lat1) * Math.cos(d) + Math.cos(lat1) * Math.sin(d) * Math.cos(b));
  const lng2 = lng1 + Math.atan2(Math.sin(b) * Math.sin(d) * Math.cos(lat1), Math.cos(d) - Math.sin(lat1) * Math.sin(lat2));
  return { lat: +(lat2 * 180 / Math.PI).toFixed(6), lng: +(lng2 * 180 / Math.PI).toFixed(6) };
}
const bearingFromPixels = (x, y) => (Math.atan2(x - USER.x, -(y - USER.y)) * 180 / Math.PI + 360) % 360;
const placeFromPixels = (x, y, distM) => offset(USER, bearingFromPixels(x, y), distM);
// Kemanggisan (Jakarta Barat) dari SIGAP_REPORTS.place.coords "-6,1912, 106,7879".
const KEMANGGISAN = { lat: -6.1912, lng: 106.7879 };

// ---------- kejadian ----------
const AGENCY_SCOPE = { 'BPBD DKI Jakarta': ['flood', 'landslide', 'other'], 'Damkar Jakarta Timur': ['fire'] };
const RELEASE_AGENCIES = new Set(Object.keys(AGENCY_SCOPE)); // CLAUDE.md » Keputusan tambahan, resolusi #5

function aiSummary(ai, basisFallback) {
  if (!ai) return null;
  return { summary: ai.summary, generated_at: time(ai.updated), basis_report_count: parseInt(ai.basis ?? basisFallback, 10) };
}
function changes(list) {
  return (list || []).map((c, i) => ({
    id: uuid('change:' + c.action + c.time + i),
    occurred_at: time(c.time),
    actor_type: c.official ? 'agency' : 'system',
    actor_display: c.actor,
    official: !!c.official,
    kind: c.kind,
    action: c.action,
    reason: c.reason ?? null,
  }));
}
function reportsList(list, incidentKey) {
  return (list || []).map((r, i) => {
    const reported = time(r.reportedAt);
    return {
      id: uuid(`public-report:${incidentKey}:${i}`),
      display_name: r.name,
      distance_m: meters(r.distance),
      text: r.text,
      reported_at: reported,
      received_at: r.sentAt ? time(r.sentAt) : reported,
      photo_count: r.media ? parseInt(r.media, 10) : 0,
    };
  });
}
function media(list, incidentKey, gallery) {
  return (list || []).map((m, i) => ({
    id: uuid(`media:${incidentKey}:${i}`),
    kind: m.kind || 'photo',
    sensitive: !!m.sensitive,
    captured_at: m.caption && /^\d{1,2}\.\d{2}$/.test(m.caption) ? time(m.caption) : null,
    reporter_name: gallery?.[i]?.caption?.match(/^Dilaporkan (.+) · /)?.[1] ?? null,
  }));
}
function officials(list, incidentKey) {
  return (list || []).filter((o) => RELEASE_AGENCIES.has(o.agency)).map((o, i) => ({
    id: uuid(`official:${incidentKey}:${i}`), agency: o.agency, title: o.title ?? null, body: o.body,
    published_at: time(o.time), source_url: null,
  }));
}
function guidance(g) {
  if (!g) return null;
  const m = g.source.match(/^Imbauan (.+) · (\d{1,2}\.\d{2})$/);
  return { text: g.text, agency: m[1], issued_at: time(m[2]) };
}
function startEnd(timeText) {
  let m = timeText.match(/^Mulai (\d{1,2}\.\d{2}) · laporan terakhir (\d{1,2}\.\d{2})$/);
  if (m) return [time(m[1]), time(m[2])];
  m = timeText.match(/^Dilaporkan (\d{1,2}\.\d{2})$/);
  if (m) return [time(m[1]), time(m[1])];
  throw new Error('format waktu kejadian tak dikenal: ' + timeText);
}

const byId = Object.fromEntries(DATA.incidents.map((i) => [i.id, i]));
const feedById = Object.fromEntries(T7.feed.map((f) => [f.id, f]));
const incidents = [];
const details = {};

function addIncident(key, base) {
  const id = uuid('incident:' + key);
  const inc = { id, slug: key, comments_open: true, inconsistency: null, merged_into_id: null, resolved_at: null, resolved_by: null, subtype: null, ...base };
  incidents.push(inc);
  return inc;
}

// 1) Kejadian di peta Beranda (data.js) + feed (data-7.js) + detail yang tersedia.
const DETAIL_SOURCES = { 'flood-jatinegara': DATA.detail, 'road-otista': T3.detailSparse, 'fire-palmeriam': T4.detailFire };
for (const src of DATA.incidents) {
  const feed = feedById[src.id] || {};
  const det = DETAIL_SOURCES[src.id];
  const center = placeFromPixels(src.x, src.y, meters(src.dist));
  const age = time(src.age);
  const [started, lastReport] = det ? startEnd(det.time) : [minutesBefore(age, 60), age];
  const statusChanged = src.statusMeta ? time(src.statusMeta) : started;
  const title = feed.title || det?.title || `${({ flood: 'Banjir', fire: 'Kebakaran', road: 'Jalan tertutup', landslide: 'Longsor', other: 'Lainnya' })[src.category]} di ${src.street}`;
  const ai = det ? aiSummary(det.ai, src.reports) : (feed.summary ? { summary: feed.summary, generated_at: time(feed.summaryUpdated.replace('diperbarui ', '')), basis_report_count: src.reports } : null);
  const inc = addIncident(src.id, {
    title,
    canonical_category: src.category,
    status: src.status,
    status_changed_at: statusChanged,
    center,
    street: src.street,
    area_short: src.area,
    area_long: det?.area ?? null,
    started_at: started,
    last_report_at: lastReport,
    last_activity_at: src.status === 'monitoring' ? statusChanged : age,
    report_count: src.reports,
    corroboration_count: det?.confirmations ?? feed.confirmations ?? 0,
    comment_count: src.id === 'flood-jatinegara' ? T7.comments.length : (feed.comments ?? 0),
    media_count: det?.mediaCount ?? (feed.media?.length ?? 0),
    primary_agency: RELEASE_AGENCIES.has(src.official) ? src.official : null,
    ai_summary: ai,
    media_preview: (feed.media || det?.media || []).map((m) => ({ kind: m.kind || 'photo', sensitive: !!m.sensitive })),
  });
  if (feed.inconsistent || src.id === 'fire-palmeriam') {
    inc.inconsistency = { title: T7.inconsistency.title, body: T7.inconsistency.body, detected_at: time(T7.inconsistency.time) };
  }
  if (src.status === 'resolved') {
    const h = T5.history.find((x) => x.place === src.street);
    const [, end] = h.period.split(' – ');
    inc.resolved_at = time(end.includes(',') ? end : 'Kemarin, ' + end);
    inc.resolved_by = h.closedBy;
    inc.started_at = time(h.period.split(' – ')[0]);
    inc.viewer_participated = !!h.mine;
  }
  if (det) {
    details[inc.id] = {
      guidance: guidance(det.guidance || (src.id === 'flood-jatinegara' ? T4.guidance : null)),
      official_updates: officials(det.official, src.id),
      ai_summary: aiSummary(det.ai, src.reports),
      reports: reportsList(det.reportsList, src.id),
      comments: src.id === 'flood-jatinegara' ? T7.comments.map((c, i) => ({
        id: uuid('comment:' + c.id), author_type: c.agency ? 'agency' : 'citizen', display_name: c.name ?? null,
        agency: c.agency ?? null, text: c.text, created_at: time(c.time), helpful_count: c.helpfulCount,
        author_distance_m: meters(c.distance),
      })) : [],
      changes: changes(det.changes || (src.id === 'flood-jatinegara' ? T4.changes : [])),
      media: media(det.media, src.id, src.id === 'flood-jatinegara' ? T5.gallery.items : null),
      merged_from: null,
    };
  }
}

// 2) Kejadian di feed yang tidak ada di peta prototipe (Pohon tumbang Jl. Matraman Raya).
for (const f of T7.feed.filter((x) => !byId[x.id])) {
  const center = offset(USER, 315, meters(f.distance)); // Palmeriam: barat laut dari Kampung Melayu
  const age = time(f.age);
  addIncident(f.id, {
    title: f.title, canonical_category: f.category, subtype: f.category === 'other' ? 'pohon_tumbang' : null,
    status: f.status, status_changed_at: age, center, street: T4.otherReport.place, area_short: f.area, area_long: null,
    started_at: age, last_report_at: age, last_activity_at: age, report_count: f.reports,
    corroboration_count: f.confirmations, comment_count: f.comments, media_count: f.media.length, primary_agency: null,
    ai_summary: f.summary ? { summary: f.summary, generated_at: time(f.summaryUpdated.replace('diperbarui ', '')), basis_report_count: f.reports } : null,
    media_preview: f.media.map((m) => ({ kind: m.kind || 'photo', sensitive: !!m.sensitive })),
  });
}

// 3) Kejadian tujuan gabungan (Kemanggisan, Jakarta Barat) — dibuka dari notifikasi "telah digabung".
{
  const d = T3.detailMerged;
  const [started, last] = startEnd(d.time);
  const inc = addIncident('flood-kemanggisan', {
    title: d.title, canonical_category: d.category, status: d.status, status_changed_at: started, center: KEMANGGISAN,
    street: 'Jl. Kemanggisan Raya', area_short: 'Kemanggisan', area_long: d.area, started_at: started, last_report_at: last,
    last_activity_at: last, report_count: d.reports, corroboration_count: d.confirmations, comment_count: 0,
    media_count: d.mediaCount, primary_agency: 'BPBD DKI Jakarta', ai_summary: aiSummary(d.ai, d.reports),
    media_preview: d.media.map((m) => ({ kind: m.kind, sensitive: !!m.sensitive })),
  });
  details[inc.id] = {
    guidance: null, official_updates: officials(d.official, 'flood-kemanggisan'), ai_summary: aiSummary(d.ai, d.reports),
    reports: reportsList(d.reportsList, 'flood-kemanggisan'), comments: [], changes: [],
    media: media(d.media, 'flood-kemanggisan'), merged_from: { title: d.redirectFrom },
  };
}

// 4) Kejadian dari Laporan Saya yang membentuk kejadian baru (Jakarta Barat).
for (const r of REPORTS.done.filter((x) => x.outcome === 'new')) {
  const t = time(r.reportedAt);
  addIncident('report-new:' + r.id, {
    title: r.incidentTitle, canonical_category: r.category, status: 'single_report', status_changed_at: t,
    center: offset(KEMANGGISAN, r.category === 'fire' ? 200 : 160, r.category === 'fire' ? 1500 : 1200),
    street: r.place, area_short: 'Palmerah', area_long: null, started_at: t, last_report_at: t, last_activity_at: t,
    report_count: 1, corroboration_count: 0, comment_count: 0, media_count: 0, primary_agency: null, ai_summary: null, media_preview: [],
  });
}

// 5) Riwayat (kejadian selesai) selain yang sudah ada di peta.
for (const h of T5.history.filter((x) => !incidents.some((i) => i.status === 'resolved' && i.street === x.place))) {
  const [a, b] = h.period.split(' – ');
  const start = time(a);
  const end = time(b.includes(',') ? b : a.split(',')[0] + ', ' + b);
  const near = { 'Jl. Jatinegara Barat': [337, 350], 'Jl. Otista Raya': [70, 600], 'Tebing Kali Ciliwung': [190, 700], 'Jl. Matraman Raya': [315, 1100] }[h.place];
  // Kewenangan rilis 1: jalan tertutup belum punya instansi → penutupan oleh sistem (resolusi #5).
  const closedBy = RELEASE_AGENCIES.has(h.closedBy) || h.closedBy === 'Sistem SIGAP' ? h.closedBy : 'Sistem SIGAP';
  addIncident('history:' + h.id, {
    title: `${({ flood: 'Banjir', fire: 'Kebakaran', road: 'Jalan tertutup', landslide: 'Longsor', other: 'Pohon tumbang' })[h.category]} di ${h.place}`,
    canonical_category: h.category, subtype: h.category === 'other' ? 'pohon_tumbang' : null, status: 'resolved',
    status_changed_at: end, center: offset(USER, near[0], near[1]), street: h.place, area_short: h.area, area_long: null,
    started_at: start, last_report_at: end, last_activity_at: end, resolved_at: end, resolved_by: closedBy,
    report_count: h.reports, corroboration_count: 0, comment_count: 0, media_count: 0, primary_agency: null,
    ai_summary: null, media_preview: [], viewer_participated: !!h.mine,
  });
}


// 6) Data uji tambahan — BUKAN dari design (pemilik 2026-12-22: detail kejadian lebih lengkap untuk menguji layar
//    Detail). Sumber: tools/fixtures/extra-details.json. Kejadian tanpa detail mendapat detail; yang sudah ada ditambah
//    di belakang. Jumlah komentar/media di kartu ikut daftar agar konsisten; instansi utama = penerbit Informasi Resmi.
{
  const EXTRA = JSON.parse(fs.readFileSync(path.join(ROOT, 'tools', 'fixtures', 'extra-details.json'), 'utf8')).incidents;
  const newestFirst = (k) => (a, b) => Date.parse(b[k]) - Date.parse(a[k]);
  for (const [slug, x] of Object.entries(EXTRA)) {
    const inc = incidents.find((i) => i.slug === slug);
    if (!inc) throw new Error('extra-details: kejadian tak dikenal ' + slug);
    const d = details[inc.id] ??= {
      guidance: null, official_updates: [], ai_summary: inc.ai_summary, reports: [], comments: [], changes: [], media: [], merged_from: null,
    };
    const key = (kind, i) => uuid(`extra:${slug}:${kind}:${i}`);
    if (x.guidance) d.guidance = { text: x.guidance.text, agency: x.guidance.agency, issued_at: time(x.guidance.time) };
    for (const [i, o] of (x.official || []).entries()) {
      if (!RELEASE_AGENCIES.has(o.agency)) throw new Error('extra-details: instansi di luar rilis 1 ' + o.agency);
      d.official_updates.push({ id: key('official', i), agency: o.agency, title: o.title ?? null, body: o.body, published_at: time(o.time), source_url: null });
    }
    d.official_updates.sort(newestFirst('published_at'));
    for (const [i, r] of (x.reports || []).entries()) {
      d.reports.push({
        id: key('report', i), display_name: r.name, distance_m: r.distance, text: r.text,
        reported_at: time(r.time), received_at: time(r.sent ?? r.time), photo_count: r.photos ?? 0,
      });
    }
    for (const [i, c] of (x.comments || []).entries()) {
      d.comments.push({
        id: key('comment', i), author_type: c.agency ? 'agency' : 'citizen', display_name: c.agency ? null : c.name,
        agency: c.agency ?? null, text: c.text, created_at: time(c.time), helpful_count: c.helpful ?? 0,
        author_distance_m: c.agency ? null : c.distance,
      });
    }
    for (const [i, c] of (x.changes || []).entries()) {
      d.changes.push({
        id: key('change', i), occurred_at: time(c.time), actor_type: c.agency ? 'agency' : 'system', actor_display: c.actor,
        official: !!c.agency, kind: c.kind, action: c.action, reason: c.reason ?? null,
      });
    }
    d.changes.sort(newestFirst('occurred_at'));
    for (const [i, m] of (x.media || []).entries()) {
      d.media.push({ id: key('media', i), kind: 'photo', sensitive: !!m.sensitive, captured_at: m.time ? time(m.time) : null, reporter_name: m.reporter });
    }
    if (x.comments) inc.comment_count = d.comments.length;
    // Laporan tambahan yang lebih baru menggeser waktu laporan terakhir (dan aktivitas terakhir) kejadian.
    const lastReport = d.reports.map((r) => r.reported_at).reduce((a, b) => (Date.parse(b) > Date.parse(a) ? b : a), inc.last_report_at);
    if (Date.parse(lastReport) > Date.parse(inc.last_report_at)) {
      inc.last_report_at = lastReport;
      if (inc.status !== 'resolved' && Date.parse(lastReport) > Date.parse(inc.last_activity_at)) inc.last_activity_at = lastReport;
    }
    if (x.media) {
      inc.media_count = d.media.length;
      inc.media_preview = d.media.map((m) => ({ kind: m.kind, sensitive: m.sensitive }));
    }
    if (d.official_updates.length && !inc.primary_agency) inc.primary_agency = d.official_updates[0].agency;
  }
  // Kejadian baru dari Laporan Saya: laporan pengguna sendiri tampil di Detail (anonim sesuai profil).
  for (const r of REPORTS.done.filter((y) => y.outcome === 'new')) {
    const inc = incidents.find((i) => i.slug === 'report-new:' + r.id);
    const at = time(r.reportedAt);
    details[inc.id] ??= {
      guidance: null, official_updates: [], ai_summary: null, comments: [], media: [], merged_from: null,
      reports: [{
        id: uuid('report:' + r.id), display_name: T5.profile.anonDefault ? 'Warga (anonim)' : T5.profile.name, distance_m: 0,
        text: r.text, reported_at: at, received_at: at, photo_count: 0,
      }],
      changes: [{
        id: uuid('extra:report-new:' + r.id + ':change:0'), occurred_at: at, actor_type: 'system', actor_display: 'Sistem SIGAP',
        official: false, kind: 'create', action: 'Kejadian dibuat dari 1 laporan warga', reason: null,
      }],
    };
  }
}

const incidentId = (key) => incidents.find((i) => i.slug === key).id;

// ---------- Laporan Saya ----------
const STEP_STATE = ['queued', 'sent', 'matching'];
function photos(list, reportKey) {
  const out = [];
  (list || []).forEach((m) => {
    const n = /^(\d+) foto$/.exec(m.name);
    const count = n ? +n[1] : 1;
    for (let k = 0; k < count; k++) {
      const pos = out.length;
      const sizes = m.sizeText ? m.sizeText.match(/(\d+)(?: dari (\d+))? KB/) : null;
      const total = sizes ? +(sizes[2] || sizes[1]) * 1024 : null;
      out.push({
        id: uuid(`photo:${reportKey}:${pos}`), position: pos, name: `Foto ${pos + 1}`, state: m.state,
        progress: m.progress ?? (m.state === 'done' ? 1 : 0),
        bytes_total: total, bytes_uploaded: sizes && sizes[2] ? +sizes[1] * 1024 : (m.state === 'done' ? total : 0),
      });
    }
  });
  return out;
}
const myReports = [...REPORTS.processing, ...REPORTS.done].map((r) => {
  const reported = time(r.reportedAt);
  const received = r.sentAt ? time(/^\d/.test(r.sentAt) && /^Kemarin/i.test(r.reportedAt) ? 'Kemarin, ' + r.sentAt : r.sentAt) : null;
  const done = r.step === 3;
  const reporterCategory = r.id === 'r2' ? 'other' : r.category; // r2: pelapor memilih Lainnya, sistem → Banjir (data-7 adjustment)
  return {
    id: uuid('report:' + r.id),
    reporter_category: reporterCategory,
    reporter_subtype: reporterCategory === 'other' ? 'lain_lain' : null,
    canonical_category: done || r.step === 2 ? r.category : null,
    text: r.text,
    place_street: r.place,
    place_area: REPORTS.place.area,
    location: offset(KEMANGGISAN, 30 * r.text.length % 360, 120),
    reported_at: reported,
    received_at: received,
    sync_state: done ? (r.outcome === 'new' ? 'new_incident' : 'merged') : STEP_STATE[r.step],
    incident_id: done ? (r.outcome === 'new' ? incidentId('report-new:' + r.id) : incidentId('flood-kemanggisan')) : null,
    incident_title: r.incidentTitle ?? null,
    outcome_detail: r.outcomeDetail ?? null,
    photos: photos(r.media, r.id),
    moderation: r.moderation ? {
      state: r.moderation.removed ? 'removed' : 'hidden_pending', at: time(r.moderation.time), due_at: null,
      reason: r.moderation.reason ?? null, appealed: !!r.moderation.appealed,
    } : null,
    adjustment: r.id === 'r2' ? { title: T7.adjustment.title, body: T7.adjustment.body, at: time(T7.adjustment.time) } : null,
  };
});

// ---------- notifikasi ----------
const NOTIF_TYPE = { n1: 'area_new_incident', n2: 'official_update', n3: 'following_merged', n4: 'my_report_merged', n5: 'area_status_change', n6: 'area_status_change' };
const NOTIF_INCIDENT = { n1: 'flood-bidara', n2: 'flood-jatinegara', n3: 'flood-kemanggisan', n4: 'flood-kemanggisan', n5: 'slide-ciliwung', n6: 'fire-kebonpala' };
const notifications = [...T3.notifications.today, ...T3.notifications.yesterday].map((n) => ({
  id: uuid('notification:' + n.id), type: NOTIF_TYPE[n.id], incident_id: incidentId(NOTIF_INCIDENT[n.id]),
  category: n.category ?? null, status: n.status ?? null, icon: n.icon ?? null, agency: n.agency ?? null,
  context: n.context ?? null,
  // Copy warga memakai "kejadian", bukan "Incident" (resolusi #4).
  title: n.title.replace(/^Incident ini/, 'Kejadian ini'),
  body: n.body, created_at: time(n.time), read: !n.unread,
}));

// ---------- Area Pantau, profil, pengaturan, pencarian, kontak ----------
const watchAreas = T3.areas.map((a) => ({
  id: uuid('area:' + a.id), kind: a.kind, name: a.name, address: a.address,
  center: a.x != null ? placeFromPixels(a.x, a.y, a.kind === 'current' ? 0 : 400) : offset(USER, 250, meters(a.far)),
  radius_m: a.radius, enabled: a.enabled, active_incident_count: a.active,
  updated_at: a.note ? time(a.note.match(/(\d{1,2}\.\d{2})/)[1]) : null,
}));
const profile = {
  display_name: T5.profile.name, email: 'rina@contoh.id' /* akun = email, bukan nomor HP di design */, joined_at: '2026-03-01T00:00:00Z',
  home_area_label: T5.profile.area, anon_default: T5.profile.anonDefault,
  stats: Object.fromEntries(T5.profile.stats.map((s) => [{ reports: 'reports_sent', merged: 'reports_merged', confirm: 'confirmations_given' }[s.key], +s.value])),
  roles: ['citizen'],
};
const notifSettings = {
  types: Object.fromEntries(T4.notifSettings.types.map((t) => [t.key, t.on])),
  quiet_enabled: T4.notifSettings.quiet.on,
  quiet_from: T4.notifSettings.quiet.from.replace('.', ':'),
  quiet_to: T4.notifSettings.quiet.to.replace('.', ':'),
  // Nilai awal layar settings.jsx: slider "Beri tahu jika dalam" 2000 m, konten sensitif 'hide', Wi-Fi ON.
  notify_radius_m: 2000,
  sensitive_media: 'hide',
  wifi_only_media: true,
};
// Titik tempat hasil pencarian (api-gaps G18): kejadian berlangsung di jalan itu bila ada; selain itu titik
// PERKIRAAN untuk mock (arah diasumsikan, jarak dari label). Geocoder asli disediakan backend (G5).
const SEARCH_PLACES = {
  'Kampung Melayu': { bearing: 0, dist: 0 },
  'Jl. Jatinegara Timur': { bearing: 150, dist: 900 },
  'Terminal Kampung Melayu': { bearing: 330, dist: 420 },
  'Jatinegara Kaum': { bearing: 45, dist: 5500 },
};
const search = {
  recent: T5.search.recent,
  results: T5.search.results.map((r) => {
    const m = r.detail.match(/^(.*?)(?: · ([\d.,]+ (?:m|km)))?$/);
    const active = r.active ? (r.active.match(/^(\d+) kejadian/) ? +r.active.match(/^(\d+)/)[1] : 1) : 0;
    const incident = active === 1 ? incidents.find((i) => i.street === r.name && i.status !== 'resolved') : null;
    const place = SEARCH_PLACES[r.name];
    const center = incident ? incident.center : place ? offset(USER, place.bearing, place.dist) : null;
    if (!center) throw new Error('titik pencarian tak dikenal: ' + r.name);
    return {
      kind: r.kind, name: r.name, admin_hierarchy: m[1], distance_m: m[2] ? meters(m[2]) : null,
      active_incident_count: active, active_category: active === 1 ? 'flood' : null,
      center, incident_id: incident ? incident.id : null,
    };
  }),
};
const safetyContacts = T4.safety.contacts.map((c) => ({
  name: c.name, channel: /WhatsApp/.test(c.detail) ? 'whatsapp' : 'sms', emergency: /Kontak darurat/.test(c.detail), selected: c.on,
}));
const agencyPending = {
  agency: T6.agency.pending.agency, submitted_at: time(T6.agency.pending.submitted),
  eta_date: '2026-09-29', status: 'pending',
};

// ---------- konten statis (copy dari design, dengan penggantian yang tercatat) ----------
const help = structuredClone(T6.help);
help.sources = help.sources.map((s) => s.kind === 'citizen'
  ? { ...s, body: s.body.replace(/— bukan bahwa kejadian sudah ter[v]erifikasi\./, '— bukan verifikasi resmi.') } // CLAUDE.md » Penggantian copy
  : s);
const rules = structuredClone(T6.rules);
rules.enforcement = rules.enforcement.map((e) => e.body.startsWith('Target pemeriksaan 1×24 jam')
  ? { ...e, body: 'Target pemeriksaan 2×24 jam kerja.' } // resolusi #1 & #10
  : e);
const privacy = JSON.parse(JSON.stringify(T6.privacy).replaceAll('Nomor HP', 'Email')); // akun = email (sigap-be)
privacy.collected = privacy.collected.map((c) => c.title === 'Isi laporan, foto, dan video' ? { ...c, title: 'Isi laporan dan foto' } : c); // resolusi #2
privacy.retention = privacy.retention.map((r) => r.label === 'Foto & video' ? { ...r, label: 'Foto' } : r); // resolusi #2 ("Foto & video")
const agencyForm = { agencies: T6.agency.agencies, scopes: T6.agency.scopes.map((s) => s.key) };

// ---------- tulis ----------
const write = (dir, name, data) => {
  fs.mkdirSync(dir, { recursive: true });
  fs.writeFileSync(path.join(dir, name), JSON.stringify(data, null, 2) + '\n');
};
write(OUT_MOCK, 'meta.json', { anchor: ANCHOR, user_location: { lat: USER.lat, lng: USER.lng }, user_area: DATA.user.area });
write(OUT_MOCK, 'incidents.json', incidents);
write(OUT_MOCK, 'incident_details.json', details);
write(OUT_MOCK, 'my_reports.json', myReports);
write(OUT_MOCK, 'notifications.json', notifications);
write(OUT_MOCK, 'watch_areas.json', watchAreas);
write(OUT_MOCK, 'profile.json', profile);
write(OUT_MOCK, 'notification_settings.json', notifSettings);
write(OUT_MOCK, 'search.json', search);
write(OUT_MOCK, 'safety_contacts.json', safetyContacts);
write(OUT_MOCK, 'agency_application.json', agencyPending);
write(OUT_CONTENT, 'onboarding.json', T3.onboarding);
write(OUT_CONTENT, 'help.json', help);
write(OUT_CONTENT, 'rules.json', rules);
write(OUT_CONTENT, 'privacy.json', privacy);
write(OUT_CONTENT, 'agency_form.json', agencyForm);
fs.copyFileSync(path.join(ROOT, 'tools', 'inventory', 'out', 'flows.json'), path.join((fs.mkdirSync(OUT_TEST, { recursive: true }), OUT_TEST), 'flows.json'));

// ---------- pemeriksaan ----------
const banned = fs.readFileSync(path.join(ROOT, 'config', 'banned-words.txt'), 'utf8').split('\n').map((l) => l.trim())
  .filter((l) => l && !l.startsWith('#')).map((p) => new RegExp(p, 'i'));
for (const dir of [OUT_MOCK, OUT_CONTENT]) {
  for (const f of fs.readdirSync(dir)) {
    const text = fs.readFileSync(path.join(dir, f), 'utf8');
    for (const re of banned) if (re.test(text)) throw new Error(`kata terlarang ${re} di ${f}`);
    if (/\bIncident\b/.test(text)) throw new Error(`"Incident" di copy warga: ${f}`);
  }
}
console.log(`OK: ${incidents.length} kejadian (${Object.keys(details).length} dengan detail), ${myReports.length} laporan saya, ` +
  `${notifications.length} notifikasi, ${watchAreas.length} area, jangkar ${ANCHOR}`);
