import React from 'react';
import { Icon } from '../core/Icon.jsx';

export function EmergencyCallout({ number = '112' }) {
  return (
    <a href={'tel:' + number} style={{ display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 6, minHeight: 48, padding: '0 8px', textDecoration: 'none', fontFamily: 'var(--font-sans)', fontSize: 13, lineHeight: '18px', color: 'var(--ink-2)' }}>
      <Icon name="call" size={16} color="var(--brand-800)" fill />
      <span>Darurat jiwa? <b style={{ color: 'var(--brand-800)', fontWeight: 800, textDecoration: 'underline', textUnderlineOffset: 2 }}>{'Hubungi ' + number}</b></span>
    </a>
  );
}
