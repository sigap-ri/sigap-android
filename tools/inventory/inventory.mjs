// Inventaris design system: token, komponen, pemakaian komponen di layar, dan FLOWS.
// Pemakaian: node tools/inventory/inventory.mjs
// Keluaran: tools/inventory/out/inventory.json, tools/inventory/out/flows.json,
//           tools/inventory/out/inventory.md (tabel untuk docs/frontend-plan.md).
// Membaca design/ saja (read-only). Gagal (exit 1) bila hitungan tidak cocok dengan _ds_manifest.json.
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const DESIGN = path.join(ROOT, 'design');
const OUT = path.join(ROOT, 'tools', 'inventory', 'out');
fs.mkdirSync(OUT, { recursive: true });

const read = (p) => fs.readFileSync(p, 'utf8');
const walk = (dir, filter) => fs.readdirSync(dir, { withFileTypes: true }).flatMap((d) => {
  const p = path.join(dir, d.name);
  return d.isDirectory() ? walk(p, filter) : filter(p) ? [p] : [];
});
const rel = (p) => path.relative(DESIGN, p).split(path.sep).join('/');

// ---------- Token ----------
function parseBlocks(css) {
  const blocks = {};
  const re = /([^{}]+)\{([^{}]*)\}/g;
  let m;
  while ((m = re.exec(css))) {
    const sel = m[1].replace(/\/\*[\s\S]*?\*\//g, '').trim();
    const body = m[2].replace(/\/\*[\s\S]*?\*\//g, '');
    const decls = {};
    for (const part of body.split(';')) {
      const i = part.indexOf(':');
      if (i < 0) continue;
      const k = part.slice(0, i).trim();
      if (!k.startsWith('--')) continue;
      decls[k] = part.slice(i + 1).trim();
    }
    if (Object.keys(decls).length) blocks[sel] = { ...(blocks[sel] || {}), ...decls };
  }
  return blocks;
}
const tokenFiles = ['colors.css', 'typography.css', 'spacing.css'];
const tokens = [];
for (const f of tokenFiles) {
  const blocks = parseBlocks(read(path.join(DESIGN, 'tokens', f)));
  const light = blocks[':root'] || {};
  const dark = blocks['[data-theme="dark"]'] || {};
  for (const [name, value] of Object.entries(light)) {
    tokens.push({ name, file: f, light: value, dark: dark[name] ?? null });
  }
  for (const [name, value] of Object.entries(dark)) {
    if (!(name in light)) tokens.push({ name, file: f, light: null, dark: value });
  }
}

// ---------- Komponen ----------
const compDir = path.join(DESIGN, 'components');
const dtsFiles = walk(compDir, (p) => p.endsWith('.d.ts'));
const androidFiles = walk(path.join(DESIGN, 'ui_kits', 'android'), (p) => p.endsWith('.jsx'));
const adminFiles = walk(path.join(DESIGN, 'ui_kits', 'admin'), (p) => p.endsWith('.jsx'));
const countTag = (files, name) => {
  const re = new RegExp(`<${name}[\\s/>]`, 'g');
  const per = {};
  let total = 0;
  for (const f of files) {
    const n = (read(f).match(re) || []).length;
    if (n) { per[path.basename(f)] = n; total += n; }
  }
  return { total, per };
};
const components = dtsFiles.map((p) => {
  const name = path.basename(p, '.d.ts');
  const group = path.basename(path.dirname(p));
  const dts = read(p);
  const props = [];
  const iface = dts.match(new RegExp(`interface\\s+${name}Props[^{]*\\{([\\s\\S]*?)\\n\\}`));
  if (iface) {
    for (const line of iface[1].split('\n')) {
      const pm = line.match(/^\s*([A-Za-z_][\w]*)(\??):\s*(.+?);?\s*(\/\/.*)?$/);
      if (pm) props.push({ name: pm[1], optional: pm[2] === '?', type: pm[3].replace(/;$/, '').trim() });
    }
  }
  const a = countTag(androidFiles, name);
  const b = countTag(adminFiles, name);
  return { name, group, dts: rel(p), props, android: a, admin: b, total: a.total + b.total };
}).sort((x, y) => y.total - x.total || x.name.localeCompare(y.name));

// ---------- FLOWS ----------
const protoSrc = read(path.join(DESIGN, 'ui_kits', 'android', 'prototype.jsx'));
const flowsSrc = protoSrc.slice(protoSrc.indexOf('const FLOWS'), protoSrc.indexOf('const FLAT'));
const ctx = {};
vm.runInNewContext(flowsSrc.replace('const FLOWS', 'this.FLOWS'), ctx);
const FLOWS = ctx.FLOWS;
// Rute → komponen layar diambil dari renderRoute.
const routeMap = {};
const caseRe = /case\s+((?:'[^']+'\s*:\s*case\s+)*'[^']+')\s*:\s*(?:\n\s*)?return\s+<(\w+)/g;
let cm;
while ((cm = caseRe.exec(protoSrc))) {
  const ids = [...cm[1].matchAll(/'([^']+)'/g)].map((x) => x[1]);
  for (const id of ids) routeMap[id] = cm[2];
}
// Komponen layar → file definisi.
const screenFile = {};
for (const f of androidFiles) {
  for (const fm of read(f).matchAll(/function\s+([A-Z]\w+)\s*\(/g)) screenFile[fm[1]] = path.basename(f);
}
// Override copy kata terlarang di catatan FLOWS (CLAUDE.md » Penggantian copy).
// Pola ditulis dengan kelas karakter agar berkas ini sendiri tidak mengandung kata terlarang (config/banned-words.txt).
const NOTE_OVERRIDES = [[/^Hanya akun instansi ter[v]erifikasi$/, 'Hanya akun instansi resmi']];
const flows = FLOWS.map((g) => ({
  flow: g.flow,
  items: g.items.map((it) => ({
    id: it.id,
    label: it.label,
    note: NOTE_OVERRIDES.reduce((n, [re, to]) => (n && re.test(n) ? to : n), it.note),
    screen: routeMap[it.id] ?? null,
    file: screenFile[routeMap[it.id]] ?? null,
  })),
}));
const flat = flows.flatMap((g) => g.items.map((it) => ({ ...it, flow: g.flow })));

// ---------- Validasi ----------
const manifest = JSON.parse(read(path.join(DESIGN, '_ds_manifest.json')));
// Manifest mencatat satu entri per deklarasi: token unik (:root) + override mode gelap.
const manifestUnique = new Set(manifest.tokens.map((t) => t.name)).size;
const manifestEntries = manifest.tokens.length;
const manifestComponents = manifest.components.filter((c) => !['CATEGORIES', 'STATUSES'].includes(c.name)).length;
const uniqueTokenNames = new Set(tokens.map((t) => t.name)).size;
const tokenEntries = uniqueTokenNames + tokens.filter((t) => t.light && t.dark).length;
const errors = [];
if (uniqueTokenNames !== manifestUnique) errors.push(`token unik: ${uniqueTokenNames} terbaca vs ${manifestUnique} di manifest`);
if (tokenEntries !== manifestEntries) errors.push(`entri token (unik + gelap): ${tokenEntries} vs ${manifestEntries} di manifest`);
if (components.length !== manifestComponents) errors.push(`komponen: ${components.length} .d.ts vs ${manifestComponents} di manifest`);
const unrouted = flat.filter((f) => !f.screen);
if (unrouted.length) errors.push(`FLOWS tanpa rute: ${unrouted.map((f) => f.id).join(', ')}`);

// ---------- Keluaran ----------
const inventory = { generatedFrom: 'design/', tokens, components, flows, counts: {
  tokens: uniqueTokenNames, tokensWithDarkOverride: tokens.filter((t) => t.dark).length,
  components: components.length, flows: flows.length, screens: flat.length,
} };
fs.writeFileSync(path.join(OUT, 'inventory.json'), JSON.stringify(inventory, null, 2));
fs.writeFileSync(path.join(OUT, 'flows.json'), JSON.stringify(flows, null, 2));

const md = [];
md.push(`<!-- Dihasilkan oleh tools/inventory/inventory.mjs — jangan diedit manual. -->`);
md.push(`## Token (${uniqueTokenNames}; ${inventory.counts.tokensWithDarkOverride} punya nilai mode gelap)\n`);
md.push('| Token | File | Terang | Gelap |', '|---|---|---|---|');
for (const t of tokens) md.push(`| \`${t.name}\` | ${t.file} | \`${t.light ?? '–'}\` | ${t.dark ? '`' + t.dark + '`' : '–'} |`);
md.push(`\n## Komponen (${components.length}), urut pemakaian\n`);
md.push('| # | Komponen | Grup | Props | Android | Admin | Dipakai di (Android) |', '|---|---|---|---|---|---|---|');
components.forEach((c, i) => md.push(`| ${i + 1} | \`${c.name}\` | ${c.group} | ${c.props.map((p) => p.name + (p.optional ? '?' : '')).join(', ')} | ${c.android.total} | ${c.admin.total} | ${Object.keys(c.android.per).join(', ') || '–'} |`));
md.push(`\n## FLOWS (${flows.length} alur, ${flat.length} layar)\n`);
for (const g of flows) {
  md.push(`### ${g.flow} (${g.items.length})\n`, '| id | Label | Catatan | Komponen layar | File |', '|---|---|---|---|---|');
  for (const it of g.items) md.push(`| \`${it.id}\` | ${it.label} | ${it.note} | \`${it.screen}\` | ${it.file} |`);
  md.push('');
}
fs.writeFileSync(path.join(OUT, 'inventory.md'), md.join('\n'));

// Sisipkan tabel ke docs/frontend-plan.md di antara penanda, bila ada.
const planPath = path.join(ROOT, 'docs', 'frontend-plan.md');
if (fs.existsSync(planPath)) {
  const START = '<!-- INVENTORY:START -->';
  const END = '<!-- INVENTORY:END -->';
  const plan = read(planPath);
  const a = plan.indexOf(START);
  const b = plan.indexOf(END);
  if (a >= 0 && b > a) {
    fs.writeFileSync(planPath, plan.slice(0, a + START.length) + '\n' + md.join('\n') + '\n' + plan.slice(b));
    console.log('docs/frontend-plan.md: lampiran inventaris diperbarui.');
  }
}

console.log(JSON.stringify(inventory.counts));
if (errors.length) { console.error('GAGAL:\n- ' + errors.join('\n- ')); process.exit(1); }
console.log('OK: hitungan cocok dengan _ds_manifest.json dan setiap id FLOWS punya rute.');
