import React from 'react';
import { Icon } from '../core/Icon.jsx';

export function ReportItem({ name, distance, text, reportedAt, sentAt, media, onReport }) {
  const initials = (name || 'W').replace(/[^A-Za-z ]/g, '').split(' ').filter(Boolean).map(function (w) { return w[0]; }).join('').slice(0, 2).toUpperCase();
  const delayed = sentAt && sentAt !== reportedAt;
  return (
    <article style={{ display: 'flex', gap: 12, padding: '12px 0', fontFamily: 'var(--font-sans)' }}>
      <span aria-hidden="true" style={{ width: 36, height: 36, borderRadius: '50%', background: 'var(--paper-2)', color: 'var(--ink-2)', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', fontSize: 13, fontWeight: 700, flexShrink: 0 }}>{initials}</span>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 4, minWidth: 0, flex: 1 }}>
        <div style={{ fontSize: 14, lineHeight: '20px' }}>
          <span style={{ fontWeight: 700, color: 'var(--ink-1)' }}>{name}</span>
          {distance ? <span style={{ color: 'var(--ink-3)', fontSize: 12 }}>{' · ' + distance}</span> : null}
        </div>
        <p style={{ margin: 0, fontSize: 14, lineHeight: '20px', color: 'var(--ink-1)', textWrap: 'pretty' }}>{text}</p>
        <div style={{ display: 'flex', alignItems: 'center', gap: 4, flexWrap: 'wrap', fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)' }}>
          {delayed ? <Icon name="schedule_send" size={14} /> : null}
          <span>{'Dilaporkan ' + reportedAt + (delayed ? ' · terkirim ' + sentAt : '')}</span>
          {media ? <span>{' · ' + media}</span> : null}
        </div>
      </div>
      {onReport ? (
        <button type="button" onClick={onReport} aria-label={'Laporkan penyalahgunaan pada laporan ' + name} title="Laporkan penyalahgunaan"
          style={{ width: 48, height: 48, flexShrink: 0, marginTop: -6, marginRight: -10, border: 0, background: 'none', borderRadius: '50%', color: 'var(--ink-3)', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer' }}>
          <Icon name="flag" size={18} />
        </button>
      ) : null}
    </article>
  );
}
