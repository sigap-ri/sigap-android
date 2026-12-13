import React from 'react';
import { Icon } from '../core/Icon.jsx';
import { CategoryGlyph } from '../incident/CategoryGlyph.jsx';
import { OfficialBadge } from '../incident/OfficialBadge.jsx';

export function NotificationItem({ category, status = 'active', icon = 'notifications', title, body, time, context, agency, unread = false, onClick }) {
  return (
    <button type="button" onClick={onClick}
      style={{ width: '100%', minHeight: 72, display: 'flex', gap: 12, alignItems: 'flex-start', padding: '14px 16px', boxSizing: 'border-box', textAlign: 'left', border: 0, borderRadius: 0, background: unread ? 'var(--white)' : 'transparent', cursor: 'pointer', fontFamily: 'var(--font-sans)', WebkitTapHighlightColor: 'transparent' }}>
      {category ? <CategoryGlyph category={category} status={status} size={40} /> : (
        <span style={{ width: 40, height: 40, flexShrink: 0, borderRadius: '50%', background: 'var(--brand-100)', color: 'var(--brand-800)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}><Icon name={icon} size={22} fill={icon === 'account_balance'} /></span>
      )}
      <span style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 3 }}>
        {context ? <span style={{ fontSize: 12, lineHeight: '16px', fontWeight: 600, color: 'var(--ink-3)' }}>{context}</span> : null}
        {agency ? <span style={{ marginBottom: 2 }}><OfficialBadge agency={agency} size="sm" /></span> : null}
        <span style={{ fontSize: 14, lineHeight: '20px', fontWeight: unread ? 800 : 700, color: 'var(--ink-1)' }}>{title}</span>
        {body ? <span style={{ fontSize: 14, lineHeight: '20px', color: 'var(--ink-2)', display: '-webkit-box', WebkitLineClamp: 3, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}>{body}</span> : null}
        {time ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)', marginTop: 1 }}>{time}</span> : null}
      </span>
      {unread ? <span aria-label="Belum dibaca" style={{ width: 10, height: 10, borderRadius: '50%', background: 'var(--brand-800)', flexShrink: 0, marginTop: 6 }}></span> : null}
    </button>
  );
}
