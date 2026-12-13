import { CATEGORIES, type CategoryKey, type StatusKey } from './categories';

/** Port dari design/components/incident/CategoryGlyph.jsx — gaya mengikuti status pin (penuh/garis/pudar/abu). */
export interface CategoryGlyphProps {
  category: CategoryKey;
  status?: StatusKey;
  /** Diameter px. Default 40 */
  size?: number;
}

export function CategoryGlyph({ category, status = 'active', size = 40 }: CategoryGlyphProps) {
  const c = CATEGORIES[category] || CATEGORIES.flood;
  const outline = status === 'single_report';
  const resolved = status === 'resolved';
  const bw = Math.max(1.5, Math.round(size / 24));
  // 2026-12-07: ilustrasi Icons8 Fluency di atas tile squircle lembut. Status lewat gaya: garis (belum terkonfirmasi),
  // pudar 50% (mereda), abu/grayscale (selesai).
  return (
    <span aria-hidden="true" style={{ width: size, height: size, flexShrink: 0, borderRadius: Math.round(size * 0.3), boxSizing: 'border-box', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', background: outline ? 'var(--white)' : (resolved ? 'var(--paper-2)' : c.soft), border: outline ? bw + 'px solid ' + c.color : 'none', opacity: status === 'monitoring' ? 0.5 : 1 }}>
      <img src={c.art} alt="" width={Math.round(size * 0.68)} height={Math.round(size * 0.68)} style={{ display: 'block', filter: resolved ? 'grayscale(1)' : 'none' }} />
    </span>
  );
}
