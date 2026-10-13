// Fixture panel moderasi (MSW, admin/) dari design/ui_kits/admin/data.js — data contoh disesuaikan ke kontrak
// (CLAUDE.md: "kontrak menang dan data contoh yang disesuaikan").
// Pemakaian: node tools/fixtures/extract.mjs && node tools/fixtures/admin.mjs
// Keluaran: admin/src/mocks/fixtures/admin.json
//
// Penyesuaian (dicatat di docs/visual-diff.md bagian Panel moderasi):
//   - Kewenangan BPBD tanpa `road` (Keputusan tambahan #5); wilayah Andi Pratama = scopeText design (Jakarta Timur &
//     Jakarta Pusat) dan dipakai menyaring antrean di server mock.
//   - Email pengajuan wajib .go.id (Keputusan tambahan #9) → pengajuan Damkar memakai email dinas.
//   - Setiap item "Mungkin terkait" & "Sengketa kategori" diberi `region` (dari lokasi kejadian di data Android) agar
//     kewenangan wilayah bisa ditegakkan; `disputesOutOfScope` (1 sengketa Kebakaran) menjadi item nyata yang tidak
//     pernah dikirim ke petugas BPBD.
//   - "Mungkin terkait" tanpa jawaban sheet "Ada laporan serupa" (dihapus, Keputusan tambahan #22): item `skipped`
//     dibuang; `different` kini berasal dari "Bukan kejadian yang sama?" pelapor di halaman kejadian.
//   - Akun panel mock (2 moderator, 1 petugas, 2 admin): nama dari data design; email selain Sari mengikuti pola
//     `nama@sigap.id` / email dinas pengajuan.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const A = JSON.parse(fs.readFileSync(path.join(ROOT, 'tools', 'fixtures', 'raw', 'SIGAP_ADMIN.json'), 'utf8'));
const OUT = path.join(ROOT, 'admin', 'src', 'mocks', 'fixtures');

const BPBD_SCOPE = ['flood', 'landslide', 'other'];
const BPBD_REGIONS = ['Jakarta Timur', 'Jakarta Pusat'];
const role = (k) => A.roles.find((r) => r.key === k);

const accounts = [
  { id: 'u-sari', email: 'sari.wulandari@sigap.id', ...pick(role('moderator')) },
  { id: 'u-yoga', email: 'yoga.pratama@sigap.id', ...pick(role('moderator')), name: 'Yoga Pratama', initials: 'YP' },
  {
    id: 'u-andi', email: 'andi.pratama@bpbd.jakarta.go.id', ...pick(role('agency')), scope: BPBD_SCOPE, regions: BPBD_REGIONS,
    scopeText: 'Banjir, Longsor, Lainnya · Jakarta Timur & Jakarta Pusat',
  },
  { id: 'u-dewi', email: 'dewi.lestari@sigap.id', ...pick(role('admin')) },
  { id: 'u-budi', email: 'budi.santika@sigap.id', ...pick(role('admin')), name: 'Budi Santika', initials: 'BS' },
];

function pick(r) {
  return { role: r.key, name: r.name, initials: r.initials, title: r.title, org: r.org, sections: r.sections, scopeText: r.scopeText };
}

// Wilayah kejadian (kota administrasi) — dari area_long kejadian yang sama di fixture Android.
const REGION = {
  'Jl. Kampung Melayu Kecil': 'Jakarta Timur', 'Jl. Kemanggisan Utama': 'Jakarta Barat', 'Jl. Matraman Raya': 'Jakarta Timur',
  'Jl. Jatinegara Timur': 'Jakarta Timur', 'Laporan Rina S. · Jl. Kemanggisan Ilir': 'Jakarta Barat',
  'Kejadian: Jalan tertutup di Jl. Otista Raya': 'Jakarta Timur',
};
const related = A.related
  .filter((r) => r.answer !== 'skipped')
  .map((r) => ({
    ...r,
    region: req(REGION[r.place], r.place),
    note: r.answer === 'different' ? 'Pelapor mengirim "Bukan kejadian yang sama?" dari halaman kejadian.' : r.note,
  }));
const disputes = A.disputes.map((d) => ({ ...d, region: req(REGION[d.subject], d.subject) }));
// data.js `disputesOutOfScope: 1` — "1 sengketa kategori Kebakaran ditangani Damkar Jakarta Timur".
for (let i = 0; i < A.disputesOutOfScope; i++) {
  disputes.push({
    id: `d-fire-${i + 1}`, subject: 'Kejadian: Kebakaran rumah tinggal di Jl. Tegalan', citizenCategory: 'fire', canonical: 'fire',
    suggested: 'other', by: 'Warga (anonim)', reason: 'Api berasal dari tumpukan sampah di samping rumah.', at: 'Hari ini, 16.30',
    systemReason: 'Kategori dari laporan pertama.', region: 'Jakarta Timur', handledBy: 'Damkar Jakarta Timur',
  });
}

function req(v, what) {
  if (!v) throw new Error(`wilayah belum dipetakan: ${what}`);
  return v;
}

const applications = A.accounts.map((a) => {
  const out = { ...a, scope: a.agency === 'BPBD DKI Jakarta' ? a.scope.filter((c) => c !== 'road') : a.scope };
  if (!a.emailOk) out.email = 'rizal.hakim@damkar.jakarta.go.id';
  out.emailOk = true;
  // Nomor HP akun pemohon (dari pengajuan) — konfirmasi telepon TIDAK boleh memakai nomor ini.
  out.applicantPhone = { a1: '+62 813 2244 5566', a2: '+62 857 1100 2233', a3: '+62 812 9988 7766' }[a.id];
  return out;
});

const fixture = {
  accounts,
  content: A.content,
  related,
  disputes,
  appeals: A.appeals,
  incidents: A.incidents,
  applications,
  audit: A.audit,
};

fs.mkdirSync(OUT, { recursive: true });
const text = JSON.stringify(fixture, null, 2) + '\n';
const banned = fs.readFileSync(path.join(ROOT, 'config', 'banned-words.txt'), 'utf8').split('\n').map((l) => l.trim())
  .filter((l) => l && !l.startsWith('#')).map((p) => new RegExp(p, 'i'));
for (const re of banned) if (re.test(text)) throw new Error(`kata terlarang ${re} di admin.json`);
fs.writeFileSync(path.join(OUT, 'admin.json'), text);
console.log(`OK admin.json: ${accounts.length} akun panel, ${fixture.content.length} konten, ${related.length} mungkin terkait, ` +
  `${disputes.length} sengketa, ${fixture.appeals.length} banding, ${applications.length} pengajuan, ${fixture.audit.length} log`);
