import React from 'react';
import { Icon } from '../core/Icon.jsx';

export function OfflineBanner({ lastSync, detail, variant = 'bar', onRetry }) {
  const floating = variant === 'floating';
  return (
    <div role="status" style={{ display: 'flex', alignItems: 'center', gap: 12, minHeight: 48, padding: onRetry ? '6px 4px 6px 16px' : '6px 16px', boxSizing: 'border-box', background: 'var(--surface-inverse)', color: 'var(--text-on-inverse)', borderRadius: floating ? 'var(--radius-md)' : 0, boxShadow: floating ? 'var(--elev-2)' : 'none', fontFamily: 'var(--font-sans)' }}>
      <Icon name="cloud_off" size={20} />
      <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column' }}>
        <span style={{ fontSize: 14, lineHeight: '20px', fontWeight: 700 }}>{'Offline · data terakhir ' + lastSync}</span>
        {detail ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--text-on-inverse-muted)' }}>{detail}</span> : null}
      </div>
      {onRetry ? (
        <button type="button" onClick={onRetry} style={{ minHeight: 48, padding: '0 12px', border: 0, background: 'none', color: '#FFFFFF', fontFamily: 'var(--font-sans)', fontSize: 14, fontWeight: 700, cursor: 'pointer' }}>Coba lagi</button>
      ) : null}
    </div>
  );
}
