import fs from 'node:fs';
import path from 'node:path';
import { screen, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { ACCOUNTS, renderSignedIn } from './test/helpers';

/**
 * Aturan visual CLAUDE.md untuk panel (Tahap 8 poin 2–3): teks ≥ 12 px, target sentuh ≥ 48 px, tanpa warna hardcode
 * di luar komponen design system (src/ds/ = port design/components, literalnya bersumber dari sana).
 */
function px(v: string): number | null {
  const m = /(\d+(?:\.\d+)?)px/.exec(v);
  return m ? Number(m[1]) : null;
}

/** Ukuran huruf dari style inline (`font-size` atau shorthand `font: 700 12px/22px …`). Token var(--type-*) ≥ 12 px. */
function fontSizes(root: HTMLElement): { el: Element; size: number }[] {
  const out: { el: Element; size: number }[] = [];
  root.querySelectorAll<HTMLElement>('*').forEach(el => {
    // Glyph ikon (Material Symbols) bukan teks — ukuran ikon tidak ikut aturan 12 px.
    if (el.classList.contains('material-symbols-rounded')) return;
    const s = el.style;
    const fs = s.fontSize ? px(s.fontSize) : null;
    const short = s.font && !s.font.startsWith('var(') ? px(s.font) : null;
    for (const size of [fs, short]) if (size != null) out.push({ el, size });
  });
  return out;
}

/** Elemen yang bisa diketuk & tingginya: min-height/height inline, atau baris antrean (padding 14 px + judul 20 px). */
function targets(root: HTMLElement) {
  return [...root.querySelectorAll<HTMLElement>('button, [role="radio"], [role="switch"]')].map(el => {
    const s = el.style;
    const h = px(s.minHeight || '') ?? px(s.height || '');
    const padded = s.padding === '14px 16px' ? 14 * 2 + 20 : null; // QueueRow
    return { el, h: h ?? padded };
  });
}

async function visitAll(email: string, check: () => void) {
  const { user } = await renderSignedIn(email);
  const nav = screen.getByRole('navigation', { name: 'Bagian' });
  const count = within(nav).getAllByRole('button').length;
  for (let i = 0; i < count; i++) {
    await user.click(within(nav).getAllByRole('button')[i]);
    await screen.findByRole('heading', { level: 1 });
    check();
  }
}

describe('Aturan visual panel', () => {
  for (const [role, email] of [['moderator', ACCOUNTS.sari], ['petugas', ACCOUNTS.andi], ['admin', ACCOUNTS.dewi]] as const) {
    it(`${role}: semua teks ≥ 12 px dan semua target ≥ 48 px di setiap bagian`, async () => {
      await visitAll(email, () => {
        const small = fontSizes(document.body).filter(f => f.size < 12);
        expect(small.map(f => f.el.textContent?.slice(0, 40) + ' = ' + f.size)).toEqual([]);
        const tiny = targets(document.body).filter(t => t.h == null || t.h < 48);
        expect(tiny.map(t => (t.el.getAttribute('aria-label') || t.el.textContent || '').slice(0, 40) + ' = ' + t.h)).toEqual([]);
      });
    });
  }

  it('tanpa warna hex di luar src/ds/ (halaman & rangka memakai token CSS)', () => {
    const offenders: string[] = [];
    const walk = (dir: string) => {
      for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
        const p = path.join(dir, e.name);
        if (e.isDirectory()) {
          if (!['ds', 'fixtures'].includes(e.name)) walk(p);
        } else if (/\.(tsx?|css)$/.test(e.name) && !e.name.endsWith('.test.tsx') && !e.name.endsWith('.test.ts')) {
          fs.readFileSync(p, 'utf8').split('\n').forEach((l, i) => { if (/#[0-9a-f]{3,8}\b/i.test(l)) offenders.push(`${path.relative(import.meta.dirname, p)}:${i + 1}`); });
        }
      }
    };
    walk(import.meta.dirname);
    expect(offenders).toEqual([]);
  });
});
