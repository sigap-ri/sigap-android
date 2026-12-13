import React from 'react';
import { Icon } from '../core/Icon.jsx';

const AUDIT_ICONS = { status: 'swap_vert', update: 'campaign', merge: 'call_merge', split: 'call_split', create: 'add_location' };

export function AuditItem({ kind = 'status', actor, official = false, action, reason, time, last = false }) {
  return (
    <div style={{ display: 'flex', gap: 12, fontFamily: 'var(--font-sans)' }}>
      <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', flexShrink: 0 }}>
        <span style={{ width: 28, height: 28, borderRadius: '50%', background: official ? 'var(--brand-800)' : 'var(--paper-2)', color: official ? 'var(--on-action)' : 'var(--ink-2)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
          <Icon name={AUDIT_ICONS[kind] || 'history'} size={16} />
        </span>
        {!last ? <span style={{ flex: 1, width: 2, background: 'var(--line)', marginTop: 2, minHeight: 12 }}></span> : null}
      </div>
      <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 2, paddingBottom: last ? 0 : 16 }}>
        <span style={{ fontSize: 14, lineHeight: '20px', color: 'var(--ink-1)' }}>{action}</span>
        {reason ? <span style={{ fontSize: 14, lineHeight: '20px', color: 'var(--ink-2)', textWrap: 'pretty' }}>{'Alasan: ' + reason}</span> : null}
        <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)' }}>{actor + (time ? ' · ' + time : '')}</span>
      </div>
    </div>
  );
}
