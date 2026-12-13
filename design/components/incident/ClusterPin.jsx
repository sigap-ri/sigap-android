import React from 'react';
import { Icon } from '../core/Icon.jsx';
import { CATEGORIES } from './categories.js';

export function ClusterPin({ count, categories = [], x, y, selected = false, onClick }) {
  const list = categories.slice(0, 3);
  const pos = x != null ? { position: 'absolute', left: x, top: y } : { position: 'relative' };
  return (
    <button type="button" onClick={onClick} aria-label={count + ' kejadian berdekatan, ketuk untuk memperbesar'}
      style={{ ...pos, width: 56, height: 56, padding: 0, border: 0, background: 'none', cursor: 'pointer', transform: (x != null ? 'translate(-50%,-50%) ' : '') + (selected ? 'scale(1.1)' : ''), transition: 'transform var(--dur-medium) var(--ease-standard)', zIndex: 2, WebkitTapHighlightColor: 'transparent' }}>
      <span style={{ position: 'absolute', inset: 4, borderRadius: '50%', boxSizing: 'border-box', background: 'var(--brand-800)', border: '2.5px solid var(--pin-ring)', boxShadow: 'var(--elev-2)', color: 'var(--on-action)', display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', gap: 1, fontFamily: 'var(--font-sans)' }}>
        <span style={{ fontSize: 16, lineHeight: '18px', fontWeight: 800 }}>{count}</span>
        <span style={{ display: 'flex', gap: 2 }}>
          {list.map(function (k) {
            const c = CATEGORIES[k] || CATEGORIES.other;
            return <span key={k} style={{ width: 6, height: 6, borderRadius: '50%', background: c.color, boxShadow: '0 0 0 1px rgba(255,255,255,.65)' }}></span>;
          })}
        </span>
      </span>
      <span style={{ position: 'absolute', top: '100%', left: '50%', transform: 'translateX(-50%)', marginTop: -2, padding: '2px 8px', borderRadius: 'var(--radius-full)', background: 'var(--white)', color: 'var(--ink-2)', boxShadow: 'var(--elev-1)', fontFamily: 'var(--font-sans)', fontSize: 12, lineHeight: '16px', fontWeight: 600, whiteSpace: 'nowrap' }}>
        {count + ' kejadian'}
      </span>
    </button>
  );
}
