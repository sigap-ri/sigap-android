import React from 'react';
import { Icon } from '../core/Icon.jsx';
import { CATEGORIES } from './categories.js';

export function MapPin({ category, status = 'active', count, label, selected = false, x, y, onClick }) {
  const c = CATEGORIES[category] || CATEGORIES.flood;
  const outline = status === 'single_report';
  const faded = status === 'monitoring';
  const resolved = status === 'resolved';
  const tag = label !== undefined ? label : (outline ? 'Belum terkonfirmasi' : null);
  const pos = x != null ? { position: 'absolute', left: x, top: y } : { position: 'relative' };
  return (
    <button type="button" onClick={onClick} aria-label={c.label + (tag ? ', ' + tag : '') + (count ? ', ' + count + ' laporan' : '')}
      style={{ ...pos, width: 48, height: 52, padding: 0, border: 0, background: 'none', cursor: 'pointer', transform: (x != null ? 'translate(-50%,-100%) ' : '') + (selected ? 'scale(1.15)' : ''), transformOrigin: '50% 100%', transition: 'transform var(--dur-medium) var(--ease-standard)', zIndex: selected ? 3 : 1, WebkitTapHighlightColor: 'transparent' }}>
      <span style={{ position: 'absolute', left: 0, top: 0, width: 48, height: 52, opacity: faded ? 0.5 : 1 }}>
        <span style={{ position: 'absolute', left: 4, top: 2, width: 40, height: 40, boxSizing: 'border-box', borderRadius: '50% 50% 50% 0', transform: 'rotate(-45deg)', background: outline ? 'var(--white)' : (resolved ? 'var(--cat-resolved)' : c.color), border: outline ? '3px solid ' + c.color : '2px solid var(--pin-ring)', boxShadow: selected ? 'var(--elev-3)' : 'var(--elev-2)' }}></span>
        <span style={{ position: 'absolute', left: 12, top: 10, width: 24, height: 24, display: 'flex', alignItems: 'center', justifyContent: 'center', color: outline ? c.ink : (resolved ? '#FFFFFF' : c.on) }}>
          <Icon name={c.icon} size={22} fill />
        </span>
      </span>
      {count > 1 ? (
        <span style={{ position: 'absolute', right: -6, top: -6, minWidth: 24, height: 24, padding: '0 6px', boxSizing: 'border-box', borderRadius: 12, background: 'var(--brand-800)', color: 'var(--on-action)', border: '2px solid var(--pin-ring)', fontFamily: 'var(--font-sans)', fontSize: 12, lineHeight: '18px', fontWeight: 700, textAlign: 'center' }}>{count}</span>
      ) : null}
      {tag ? (
        <span style={{ position: 'absolute', top: '100%', left: '50%', transform: 'translateX(-50%)', marginTop: 2, padding: '2px 8px', borderRadius: 'var(--radius-full)', background: 'var(--white)', color: 'var(--ink-2)', boxShadow: 'var(--elev-1)', fontFamily: 'var(--font-sans)', fontSize: 12, lineHeight: '16px', fontWeight: 600, whiteSpace: 'nowrap' }}>{tag}</span>
      ) : null}
    </button>
  );
}
