// Port dari design/components/incident/categories.js (nilai sama persis).
export type CategoryKey = 'fire' | 'flood' | 'road' | 'landslide' | 'other';
export type StatusKey = 'single_report' | 'active' | 'monitoring' | 'resolved';

export interface CategoryDef {
  key: CategoryKey;
  label: string;
  icon: string;
  /** Ilustrasi berwarna Icons8 Fluency (design/assets/categories/, 2026-12-07). */
  art: string;
  color: string;
  ink: string;
  soft: string;
  on: string;
  subtypes?: string[];
}

export const CATEGORIES: Record<CategoryKey, CategoryDef> = {
  fire: { key: 'fire', label: 'Kebakaran', icon: 'local_fire_department', art: new URL('../../../design/assets/categories/cat_fire.png', import.meta.url).href, color: 'var(--cat-fire)', ink: 'var(--cat-fire-ink)', soft: 'var(--cat-fire-soft)', on: 'var(--cat-fire-on)' },
  flood: { key: 'flood', label: 'Banjir', icon: 'flood', art: new URL('../../../design/assets/categories/cat_flood.png', import.meta.url).href, color: 'var(--cat-flood)', ink: 'var(--cat-flood-ink)', soft: 'var(--cat-flood-soft)', on: 'var(--cat-flood-on)' },
  road: { key: 'road', label: 'Jalan tertutup', icon: 'remove_road', art: new URL('../../../design/assets/categories/cat_road.png', import.meta.url).href, color: 'var(--cat-road)', ink: 'var(--cat-road-ink)', soft: 'var(--cat-road-soft)', on: 'var(--cat-road-on)' },
  landslide: { key: 'landslide', label: 'Longsor', icon: 'landslide', art: new URL('../../../design/assets/categories/cat_landslide.png', import.meta.url).href, color: 'var(--cat-slide)', ink: 'var(--cat-slide-ink)', soft: 'var(--cat-slide-soft)', on: 'var(--cat-slide-on)' },
  other: { key: 'other', label: 'Lainnya', icon: 'report', art: new URL('../../../design/assets/categories/cat_other.png', import.meta.url).href, color: 'var(--cat-other)', ink: 'var(--cat-other-ink)', soft: 'var(--cat-other-soft)', on: 'var(--cat-other-on)', subtypes: ['Pohon tumbang', 'Listrik padam', 'Gempa', 'Angin kencang', 'Kecelakaan', 'Lain-lain'] },
};

export const STATUSES: Record<StatusKey, { key: StatusKey; label: string }> = {
  single_report: { key: 'single_report', label: 'Belum terkonfirmasi' },
  active: { key: 'active', label: 'Berlangsung' },
  monitoring: { key: 'monitoring', label: 'Mereda' },
  resolved: { key: 'resolved', label: 'Selesai' },
};
