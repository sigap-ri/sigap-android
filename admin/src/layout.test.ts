import fs from 'node:fs';
import path from 'node:path';
import { describe, expect, it } from 'vitest';

/**
 * Tata letak cair (prompt Tahap 7): sidebar + daftar + panel detail; di bawah 1180 px daftar dan detail menumpuk; di
 * bawah 860 px sidebar ikut menumpuk. jsdom tidak menghitung layout — aturan CSS diperiksa di sini, tampilan diperiksa di
 * browser (docs/progress.md Tahap 7).
 */
const css = fs.readFileSync(path.join(import.meta.dirname, 'styles', 'admin.css'), 'utf8').replace(/\s+/g, ' ');

function block(query: string): string {
  const start = css.indexOf(`@media (max-width: ${query})`);
  expect(start, `media query ${query}`).toBeGreaterThan(-1);
  let depth = 0;
  for (let i = css.indexOf('{', start); i < css.length; i++) {
    if (css[i] === '{') depth++;
    if (css[i] === '}' && --depth === 0) return css.slice(start, i + 1);
  }
  throw new Error('blok tidak tertutup');
}

describe('Tata letak panel', () => {
  it('lebar: dua kolom daftar + detail (detail 380–480 px)', () => {
    expect(css).toContain('.adm-split { grid-template-columns: minmax(0, 1fr) minmax(380px, 480px); }');
    expect(css).toContain('.adm-root { display: grid; grid-template-columns: 264px minmax(0, 1fr);');
  });

  it('< 1180 px: daftar dan detail menumpuk, detail tidak lagi lengket', () => {
    const b = block('1180px');
    expect(b).toContain('.adm-split { grid-template-columns: minmax(0, 1fr); }');
    expect(b).toContain('.adm-detail { position: static; }');
  });

  it('< 860 px: sidebar menumpuk di atas isi', () => {
    const b = block('860px');
    expect(b).toContain('.adm-root { grid-template-columns: minmax(0, 1fr); }');
    expect(b).toContain('.adm-side { position: static; height: auto; }');
  });
});
