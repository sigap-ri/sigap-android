// Ekstraksi data contoh design → JSON mentah (tanpa menyalin kode JS ke aplikasi).
// Pemakaian: node tools/fixtures/extract.mjs
// Menjalankan design/ui_kits/android/data*.js dan design/ui_kits/admin/data.js di sandbox node:vm dengan `window`
// palsu, lalu menulis setiap global window.SIGAP_* ke tools/fixtures/raw/<NAMA>.json (tidak di-commit).
import fs from 'node:fs';
import path from 'node:path';
import vm from 'node:vm';
import { fileURLToPath } from 'node:url';

const ROOT = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..', '..');
const RAW = path.join(ROOT, 'tools', 'fixtures', 'raw');
fs.mkdirSync(RAW, { recursive: true });

const sources = [
  ...fs.readdirSync(path.join(ROOT, 'design/ui_kits/android')).filter((f) => /^data(-\d+)?\.js$/.test(f)).sort()
    .map((f) => path.join(ROOT, 'design/ui_kits/android', f)),
  path.join(ROOT, 'design/ui_kits/admin/data.js'),
];

const window = {};
const context = vm.createContext({ window });
for (const file of sources) {
  vm.runInContext(fs.readFileSync(file, 'utf8'), context, { filename: path.relative(ROOT, file) });
}
const names = Object.keys(window).filter((k) => k.startsWith('SIGAP_')).sort();
for (const name of names) {
  fs.writeFileSync(path.join(RAW, `${name}.json`), JSON.stringify(window[name], null, 2));
}
console.log(`OK: ${names.length} global dari ${sources.length} file → tools/fixtures/raw/ (${names.join(', ')})`);
