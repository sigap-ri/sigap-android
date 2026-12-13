import React from 'react';
import { Icon } from '../core/Icon.jsx';
import { CATEGORIES } from './categories.js';
import { CategoryGlyph } from './CategoryGlyph.jsx';
import { StatusChip } from './StatusChip.jsx';
import { OfficialBadge } from './OfficialBadge.jsx';
import { AILabel } from './AILabel.jsx';

export function IncidentFeedCard({ category, status = 'active', statusMeta, title, area, distance, age, reports, confirmations, comments = 0, official, summary, summaryUpdated, media = [], inconsistent = false, confirmed = false, onOpen, onConfirm, onComment }) {
  const c = CATEGORIES[category] || CATEGORIES.flood;
  const meta = [distance, age].filter(Boolean).join(' · ');
  return (
    <article style={{ flexShrink: 0, background: 'var(--surface-card)', border: '1px solid var(--line)', borderRadius: 'var(--radius-lg)', overflow: 'hidden', fontFamily: 'var(--font-sans)' }}>
      <button type="button" onClick={onOpen} style={{ width: '100%', textAlign: 'left', border: 0, background: 'none', padding: '14px 14px 12px', display: 'flex', flexDirection: 'column', gap: 10, cursor: 'pointer' }}>
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start' }}>
          <CategoryGlyph category={category} status={status} size={36} />
          <span style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 3 }}>
            <span style={{ fontSize: 12, lineHeight: '16px', fontWeight: 700, color: c.ink }}>{c.label}</span>
            <span style={{ fontSize: 16, lineHeight: '22px', fontWeight: 700, color: 'var(--ink-1)', textWrap: 'pretty' }}>{title}</span>
            {(area || meta) ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)' }}>{[area, meta].filter(Boolean).join(' · ')}</span> : null}
          </span>
        </div>
        <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
          <StatusChip status={status} meta={statusMeta} />
          {official ? <OfficialBadge agency={official} size="sm" /> : null}
          {inconsistent ? <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4, height: 22, padding: '0 8px 0 6px', boxSizing: 'border-box', borderRadius: 'var(--radius-full)', background: 'var(--white)', border: '1px dashed var(--line-strong)', color: 'var(--ink-2)', fontSize: 12, lineHeight: '16px', fontWeight: 600, whiteSpace: 'nowrap' }}><Icon name="help" size={14} />Belum sejalan</span> : null}
        </div>
        {summary ? (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 6, padding: '10px 12px', borderRadius: 'var(--radius-md)', background: 'var(--paper)' }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
              <AILabel />
              {summaryUpdated ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)', whiteSpace: 'nowrap' }}>{summaryUpdated}</span> : null}
            </div>
            <p style={{ margin: 0, fontSize: 14, lineHeight: '20px', color: 'var(--ink-1)', display: '-webkit-box', WebkitLineClamp: 3, WebkitBoxOrient: 'vertical', overflow: 'hidden', textWrap: 'pretty' }}>{summary}</p>
          </div>
        ) : null}
        {media.length ? (
          <div style={{ display: 'flex', gap: 6 }}>
            {media.slice(0, 3).map(function (m, i) {
              const hidden = m.sensitive;
              return (
                <span key={i} style={{ flex: 1, height: 72, borderRadius: 'var(--radius-sm)', background: hidden ? 'repeating-linear-gradient(135deg,#2B3442 0 8px,#323C4B 8px 16px)' : 'repeating-linear-gradient(135deg,var(--paper-2) 0 8px,var(--paper-3) 8px 16px)', color: hidden ? '#FFFFFF' : 'var(--ink-3)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                  <Icon name={hidden ? 'visibility_off' : (m.kind === 'video' ? 'play_circle' : 'image')} size={20} />
                </span>
              );
            })}
            {media.length > 3 ? <span style={{ width: 52, height: 72, flexShrink: 0, borderRadius: 'var(--radius-sm)', background: 'var(--paper-2)', color: 'var(--ink-2)', display: 'flex', alignItems: 'center', justifyContent: 'center', fontSize: 12, fontWeight: 700 }}>{'+' + (media.length - 3)}</span> : null}
          </div>
        ) : null}
        <div style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12, lineHeight: '16px', color: 'var(--ink-2)' }}>
          <Icon name="groups" size={16} />
          <span>{[reports != null ? reports + ' laporan' : null, confirmations != null ? confirmations + ' orang di sekitar mengonfirmasi' : null].filter(Boolean).join(' · ')}</span>
        </div>
      </button>
      <div style={{ display: 'flex', borderTop: '1px solid var(--line)' }}>
        <button type="button" aria-pressed={confirmed} onClick={onConfirm}
          style={{ flex: 1, minHeight: 48, border: 0, borderRight: '1px solid var(--line)', background: confirmed ? 'var(--brand-50)' : 'none', color: confirmed ? 'var(--brand-800)' : 'var(--ink-2)', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', gap: 6, fontFamily: 'var(--font-sans)', fontSize: 14, fontWeight: 700, cursor: 'pointer' }}>
          <Icon name={confirmed ? 'check' : 'visibility'} size={18} />{confirmed ? 'Dikonfirmasi' : 'Saya melihat ini'}
        </button>
        <button type="button" onClick={onComment}
          style={{ flex: 1, minHeight: 48, border: 0, background: 'none', color: 'var(--ink-2)', display: 'inline-flex', alignItems: 'center', justifyContent: 'center', gap: 6, fontFamily: 'var(--font-sans)', fontSize: 14, fontWeight: 700, cursor: 'pointer' }}>
          <Icon name="chat_bubble" size={18} />{comments > 0 ? 'Komentar · ' + comments : 'Komentar'}
        </button>
      </div>
    </article>
  );
}
