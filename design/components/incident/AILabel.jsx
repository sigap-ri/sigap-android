import React from 'react';
import { Icon } from '../core/Icon.jsx';

export function AILabel({ label = 'Ringkasan SIGAP AI' }) {
  return (
    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 5, height: 26, padding: '0 10px 0 8px', boxSizing: 'border-box', borderRadius: 'var(--radius-full)', background: 'var(--paper)', color: 'var(--ink-1)', border: '1px solid var(--line-strong)', fontFamily: 'var(--font-sans)', fontSize: 12, lineHeight: '16px', fontWeight: 700, whiteSpace: 'nowrap', flexShrink: 0 }}>
      <Icon name="auto_awesome" size={16} color="var(--brand-700)" />
      {label}
    </span>
  );
}
