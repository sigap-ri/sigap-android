export const CATEGORIES = {
  fire: { key: 'fire', label: 'Kebakaran', icon: 'local_fire_department', color: 'var(--cat-fire)', ink: 'var(--cat-fire-ink)', soft: 'var(--cat-fire-soft)', on: 'var(--cat-fire-on)' },
  flood: { key: 'flood', label: 'Banjir', icon: 'flood', color: 'var(--cat-flood)', ink: 'var(--cat-flood-ink)', soft: 'var(--cat-flood-soft)', on: 'var(--cat-flood-on)' },
  road: { key: 'road', label: 'Jalan tertutup', icon: 'remove_road', color: 'var(--cat-road)', ink: 'var(--cat-road-ink)', soft: 'var(--cat-road-soft)', on: 'var(--cat-road-on)' },
  landslide: { key: 'landslide', label: 'Longsor', icon: 'landslide', color: 'var(--cat-slide)', ink: 'var(--cat-slide-ink)', soft: 'var(--cat-slide-soft)', on: 'var(--cat-slide-on)' },
  other: { key: 'other', label: 'Lainnya', icon: 'report', color: 'var(--cat-other)', ink: 'var(--cat-other-ink)', soft: 'var(--cat-other-soft)', on: 'var(--cat-other-on)', subtypes: ['Pohon tumbang', 'Listrik padam', 'Gempa', 'Angin kencang', 'Kecelakaan', 'Lain-lain'] },
};
export const STATUSES = {
  single_report: { key: 'single_report', label: 'Belum terkonfirmasi' },
  active: { key: 'active', label: 'Berlangsung' },
  monitoring: { key: 'monitoring', label: 'Mereda' },
  resolved: { key: 'resolved', label: 'Selesai' },
};
