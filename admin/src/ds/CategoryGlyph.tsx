import { Icon } from './Icon';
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
  const bw = Math.max(2, Math.round(size / 16));
  return (
    <span aria-hidden="true" style={{ width: size, height: size, flexShrink: 0, borderRadius: '50%', boxSizing: 'border-box', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', background: outline ? 'var(--white)' : (resolved ? 'var(--cat-resolved)' : c.color), border: outline ? bw + 'px solid ' + c.color : 'none', color: outline ? c.ink : (resolved ? '#FFFFFF' : c.on), opacity: status === 'monitoring' ? 0.5 : 1 }}>
      <Icon name={c.icon} size={Math.round(size * 0.55)} fill />
    </span>
  );
}
