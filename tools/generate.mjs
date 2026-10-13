#!/usr/bin/env node
// Menjalankan semua generator berbasis design/ dengan urutan yang benar. Jalankan setelah design/ berubah.
//   node tools/generate.mjs
// Urutan: token → inventaris (flows.json) → ekstraksi data contoh → fixture Android → fixture panel → seed Supabase →
// gaya peta. Font (tools/fonts/build_fonts.py) dibangun terpisah karena butuh Python + fonttools dan font sumber.
import { execFileSync } from 'node:child_process';
import path from 'node:path';

const ROOT = path.resolve(import.meta.dirname, '..');
const steps = [
  'tools/tokens/gen-tokens.mjs',
  'tools/inventory/inventory.mjs',
  'tools/fixtures/extract.mjs',
  'tools/fixtures/normalize.mjs',
  'tools/fixtures/admin.mjs',
  'tools/fixtures/seed-supabase.mjs',
  'tools/map-style/gen-styles.mjs',
];
for (const step of steps) {
  console.log(`\n▶ ${step}`);
  execFileSync(process.execPath, [path.join(ROOT, step)], { cwd: ROOT, stdio: 'inherit' });
}
console.log('\nSelesai. Periksa perubahan lalu jalankan uji (.\\scripts\\gw.ps1 check, npm --prefix admin run check).');
