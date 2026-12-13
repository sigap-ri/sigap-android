import React from 'react';
import { Icon } from '../core/Icon.jsx';

export function GuidanceBar({ text, source, icon = 'priority_high', tone = 'official' }) {
  const official = tone === 'official';
  return (
    <div role="note" style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '12px 14px', borderRadius: 'var(--radius-md)', background: official ? 'var(--brand-800)' : 'var(--paper-2)', color: official ? 'var(--on-action)' : 'var(--ink-1)', fontFamily: 'var(--font-sans)' }}>
      <Icon name={icon} size={20} />
      <span style={{ display: 'flex', flexDirection: 'column', gap: 2, minWidth: 0 }}>
        <span style={{ fontSize: 14, lineHeight: '20px', fontWeight: 700, textWrap: 'pretty' }}>{text}</span>
        {source ? <span style={{ fontSize: 12, lineHeight: '16px', color: official ? 'var(--brand-200)' : 'var(--ink-3)' }}>{source}</span> : null}
      </span>
    </div>
  );
}
