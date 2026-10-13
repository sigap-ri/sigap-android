import React from 'react';
import { Icon } from '../core/Icon.jsx';
import { CATEGORIES } from './categories.js';

export function CategoryGlyph({ category, status = 'active', size = 40 }) {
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
