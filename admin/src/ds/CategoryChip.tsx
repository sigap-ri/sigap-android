import { Icon } from './Icon';
import { CATEGORIES, type CategoryKey } from './categories';

/**
 * Port dari design/components/incident/CategoryChip.jsx. Penyimpangan tercatat (CLAUDE.md » Keputusan tambahan, resolusi
 * #7): teks dan cincin di atas chip navy terpilih memakai `var(--on-action)`, bukan `#FFFFFF`.
 */
export interface CategoryChipProps {
  category?: CategoryKey;
  label?: string;
  icon?: string;
  selected?: boolean;
  onMap?: boolean;
  count?: number;
  onClick?: () => void;
}

export function CategoryChip({ category, label, icon, selected = false, onMap = false, count, onClick }: CategoryChipProps) {
  const c = category ? CATEGORIES[category] : null;
  const text = label || (c ? c.label : '');
  return (
    <button type="button" aria-pressed={selected} onClick={onClick}
      style={{ minHeight: 48, padding: 0, border: 0, background: 'none', display: 'inline-flex', alignItems: 'center', cursor: 'pointer', flexShrink: 0, WebkitTapHighlightColor: 'transparent' }}>
      <span style={{ height: 36, display: 'inline-flex', alignItems: 'center', gap: 6, padding: c ? '0 14px 0 6px' : '0 14px 0 10px', boxSizing: 'border-box', borderRadius: 'var(--radius-full)', background: selected ? 'var(--navy-800)' : 'var(--white)', color: selected ? 'var(--on-action)' : 'var(--ink-1)', border: '1px solid ' + (selected ? 'var(--navy-800)' : 'var(--line)'), boxShadow: onMap ? 'var(--elev-1)' : 'none', fontFamily: 'var(--font-sans)', fontSize: 14, lineHeight: '20px', fontWeight: 600, whiteSpace: 'nowrap', transition: 'background var(--dur-short) var(--ease-standard)' }}>
        {c ? (
          <span style={{ width: 24, height: 24, borderRadius: '50%', background: c.color, color: c.on, display: 'inline-flex', alignItems: 'center', justifyContent: 'center', boxShadow: selected ? '0 0 0 1.5px var(--on-action)' : 'none' }}>
            <Icon name={c.icon} size={16} fill />
          </span>
        ) : (icon ? <Icon name={selected ? 'check' : icon} size={18} /> : null)}
        {text}
        {count != null ? <span style={{ fontWeight: 400, opacity: 0.8 }}>{count}</span> : null}
      </span>
    </button>
  );
}
