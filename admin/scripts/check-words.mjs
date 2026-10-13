// `npm run check:words` — kata terlarang (CLAUDE.md » Aturan produk) di seluruh admin/, kecuali node_modules & dist.
// Pola: config/banned-words.txt (sama dengan task Gradle `checkDesignRules`). Pengecualian persis per identifier pihak
// ketiga: config/banned-words-allow.txt (Keputusan tambahan #16) — dibuang dari baris sebelum pola dicocokkan.
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const ADMIN = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const CONFIG = path.join(ADMIN, '..', 'config');
const lines = (f) => fs.readFileSync(path.join(CONFIG, f), 'utf8').split(/\r?\n/).map((l) => l.trim()).filter((l) => l && !l.startsWith('#'));
const patterns = lines('banned-words.txt').map((p) => new RegExp(p, 'i'));
const allowed = lines('banned-words-allow.txt');
const SKIP_DIRS = new Set(['node_modules', 'dist', 'coverage', '.vite']);
const TEXT = /\.(ts|tsx|js|jsx|mjs|cjs|json|css|html|md|txt|env|example|svg)$/i;

const problems = [];
function walk(dir) {
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) {
      if (!SKIP_DIRS.has(e.name)) walk(p);
    } else if (TEXT.test(e.name) || e.name.startsWith('.env')) {
      fs.readFileSync(p, 'utf8').split(/\r?\n/).forEach((line, i) => {
        // Nama berkas/path juga diperiksa (nama ikon, field, rute).
        let checked = `${path.relative(ADMIN, p)} ${line}`;
        for (const id of allowed) checked = checked.split(id).join('');
        for (const re of patterns) if (re.test(checked)) problems.push(`${path.relative(ADMIN, p)}:${i + 1}: ${line.trim().slice(0, 120)}`);
      });
    }
  }
}
walk(ADMIN);
if (problems.length) {
  console.error(`Kata terlarang ditemukan (${problems.length}):\n` + problems.join('\n'));
  process.exit(1);
}
console.log(`OK: tanpa kata terlarang (${patterns.length} pola, ${allowed.length} pengecualian pihak ketiga).`);
