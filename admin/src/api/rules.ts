// Aturan panel yang dipakai bersama UI (mencerminkan) dan server mock (menegakkan). Server Supabase menegakkan versi
// SQL-nya (supabase/migrations/0001_proposal.sql §8).
import type { CategoryKey } from '../ds';
import type { DisputeItem, Me, RelatedItem } from './types';

/** Alasan keputusan minimal 5 karakter (shell.jsx `DecisionForm`). */
export const REASON_MIN = 5;
export const reasonOk = (reason: string | undefined | null) => (reason ?? '').trim().length >= REASON_MIN;

/** Instansi pemilik kategori di rilis 1 (Keputusan tambahan #5). `road` belum punya instansi. */
export const CATEGORY_OWNER: Partial<Record<CategoryKey, string>> = {
  flood: 'BPBD DKI Jakarta',
  landslide: 'BPBD DKI Jakarta',
  other: 'BPBD DKI Jakarta',
  fire: 'Damkar Jakarta Timur',
};

const inRegion = (me: Me, region: string) => !me.regions || me.regions.length === 0 || me.regions.includes(region);

/** "Mungkin terkait": kategori laporan dalam kewenangan DAN wilayah kejadian dalam wilayah petugas. */
export const relatedCategoryOk = (me: Me, r: RelatedItem) => !me.scope || me.scope.includes(r.category);
export const relatedInScope = (me: Me, r: RelatedItem) => relatedCategoryOk(me, r) && inRegion(me, r.region);

/**
 * Sengketa kategori ditangani instansi pemilik kategori kanonik; bila kategori itu belum punya instansi (jalan
 * tertutup di rilis 1), oleh instansi pemilik kategori usulan. Ditambah batas wilayah.
 */
export const disputeCategoryOk = (me: Me, d: DisputeItem) => {
  if (!me.scope) return true;
  if (CATEGORY_OWNER[d.canonical]) return me.scope.includes(d.canonical);
  return me.scope.includes(d.suggested);
};
export const disputeInScope = (me: Me, d: DisputeItem) => disputeCategoryOk(me, d) && inRegion(me, d.region);

/** Nomor telepon dibandingkan tanpa pemisah; "08…" setara "+62 8…". */
export function normalizePhone(n: string): string {
  const d = n.replace(/\D/g, '');
  return d.startsWith('62') ? '0' + d.slice(2) : d;
}
