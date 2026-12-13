import React from 'react';
import { Icon } from '../core/Icon.jsx';

export function OfficerModeBar({ agency, officer }) {
  return (
    <div role="status" style={{ display: 'flex', alignItems: 'center', gap: 12, minHeight: 52, padding: '8px 16px', boxSizing: 'border-box', background: 'var(--brand-800)', color: 'var(--on-action)', fontFamily: 'var(--font-sans)', flexShrink: 0 }}>
      <Icon name="shield_person" size={22} fill />
      <span style={{ display: 'flex', flexDirection: 'column', minWidth: 0 }}>
        <span style={{ fontSize: 14, lineHeight: '20px', fontWeight: 700 }}>{'Mode petugas · ' + agency}</span>
        {officer ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--brand-200)' }}>{'Masuk sebagai ' + officer + ' · akun instansi terverifikasi'}</span> : null}
      </span>
    </div>
  );
}
