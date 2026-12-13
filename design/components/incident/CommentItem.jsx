import React from 'react';
import { Icon } from '../core/Icon.jsx';
import { OfficialBadge } from './OfficialBadge.jsx';

export function CommentItem({ name, agency, text, time, distance, helpfulCount = 0, helpful = false, onHelpful, onReport }) {
  const initials = (name || 'W').replace(/[^A-Za-z ]/g, '').split(' ').filter(Boolean).map(function (w) { return w[0]; }).join('').slice(0, 2).toUpperCase();
  return (
    <article style={{ display: 'flex', gap: 12, padding: '12px 0', fontFamily: 'var(--font-sans)' }}>
      <span aria-hidden="true" style={{ width: 32, height: 32, flexShrink: 0, borderRadius: '50%', background: agency ? 'var(--brand-800)' : 'var(--paper-2)', color: agency ? 'var(--on-action)' : 'var(--ink-2)', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', fontSize: 12, fontWeight: 700 }}>
        {agency ? <Icon name="account_balance" size={18} fill /> : initials}
      </span>
      <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 4 }}>
        {agency ? <OfficialBadge agency={agency} size="sm" /> : (
          <div style={{ fontSize: 14, lineHeight: '20px' }}>
            <span style={{ fontWeight: 700, color: 'var(--ink-1)' }}>{name}</span>
            {distance ? <span style={{ color: 'var(--ink-3)', fontSize: 12 }}>{' · ' + distance}</span> : null}
          </div>
        )}
        <p style={{ margin: 0, fontSize: 14, lineHeight: '20px', color: 'var(--ink-1)', textWrap: 'pretty' }}>{text}</p>
        <div style={{ display: 'flex', alignItems: 'center', gap: 4, marginLeft: -8 }}>
          <button type="button" aria-pressed={helpful} onClick={onHelpful}
            style={{ minHeight: 48, padding: '0 8px', border: 0, background: 'none', display: 'inline-flex', alignItems: 'center', gap: 5, color: helpful ? 'var(--brand-800)' : 'var(--ink-3)', fontFamily: 'var(--font-sans)', fontSize: 12, fontWeight: helpful ? 700 : 600, cursor: 'pointer' }}>
            <Icon name="thumb_up" size={16} fill={helpful} />
            {helpfulCount > 0 ? 'Membantu · ' + helpfulCount : 'Membantu'}
          </button>
          <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)' }}>{time}</span>
          <span style={{ flex: 1 }}></span>
          {onReport ? (
            <button type="button" onClick={onReport} aria-label={'Laporkan penyalahgunaan pada komentar ' + (agency || name)}
              style={{ width: 48, height: 48, flexShrink: 0, border: 0, background: 'none', borderRadius: '50%', color: 'var(--ink-3)', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer' }}>
              <Icon name="flag" size={16} />
            </button>
          ) : null}
        </div>
      </div>
    </article>
  );
}
