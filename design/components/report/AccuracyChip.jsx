import React from 'react';
import { Icon } from '../core/Icon.jsx';

export function AccuracyChip({ meters, label, source = 'gps' }) {
  const good = meters != null && meters <= 25;
  const text = label || ('Akurasi ±' + meters + ' m');
  return (
    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5, height: 26, padding: '0 10px 0 7px', boxSizing: 'border-box', borderRadius: 'var(--radius-full)', background: good ? 'var(--brand-50)' : 'var(--white)', border: '1px solid ' + (good ? 'var(--brand-100)' : 'var(--line-strong)'), color: good ? 'var(--brand-800)' : 'var(--ink-2)', fontFamily: 'var(--font-sans)', fontSize: 12, lineHeight: '16px', fontWeight: 700, whiteSpace: 'nowrap', flexShrink: 0 }}>
      <Icon name={source === 'gps' ? (good ? 'gps_fixed' : 'gps_not_fixed') : 'cell_tower'} size={16} />
      {text}
    </span>
  );
}
