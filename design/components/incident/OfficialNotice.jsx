import React from 'react';
import { Icon } from '../core/Icon.jsx';
import { OfficialBadge } from './OfficialBadge.jsx';

export function OfficialNotice({ agency, time, title, body, sourceLabel = 'Lihat sumber', onSource }) {
  return (
    <article style={{ background: 'var(--surface-official)', border: '1px solid var(--border-official)', borderRadius: 'var(--radius-lg)', padding: '14px 16px 4px', display: 'flex', flexDirection: 'column', gap: 8, fontFamily: 'var(--font-sans)' }}>
      <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8 }}>
        <OfficialBadge agency={agency} />
        {time ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)', whiteSpace: 'nowrap' }}>{time}</span> : null}
      </div>
      {title ? <h4 style={{ margin: 0, fontSize: 14, lineHeight: '20px', fontWeight: 700, color: 'var(--ink-1)' }}>{title}</h4> : null}
      <p style={{ margin: 0, fontSize: 14, lineHeight: '20px', color: 'var(--ink-1)', textWrap: 'pretty' }}>{body}</p>
      <button type="button" onClick={onSource} style={{ alignSelf: 'flex-start', minHeight: 48, padding: 0, marginLeft: 0, border: 0, background: 'none', display: 'inline-flex', alignItems: 'center', gap: 4, color: 'var(--brand-800)', fontFamily: 'var(--font-sans)', fontSize: 14, fontWeight: 700, cursor: 'pointer' }}>
        {sourceLabel}<Icon name="open_in_new" size={16} />
      </button>
    </article>
  );
}
