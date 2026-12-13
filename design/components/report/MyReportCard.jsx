import React from 'react';
import { Icon } from '../core/Icon.jsx';
import { CATEGORIES } from '../incident/categories.js';
import { CategoryGlyph } from '../incident/CategoryGlyph.jsx';
import { ReportStatusTrack } from './ReportStatusTrack.jsx';
import { UploadProgress } from './UploadProgress.jsx';
import { SystemNote } from '../feedback/SystemNote.jsx';

export function MyReportCard({ category, place, text, reportedAt, sentAt, step = 0, outcome = 'merged', incidentTitle, outcomeDetail, media = [], highlight = false, adjustment, moderation, onOpenIncident, onDisputeCategory, onModerationInfo, onAppeal }) {
  const c = CATEGORIES[category] || CATEGORIES.flood;
  const meta = 'Dilaporkan ' + reportedAt + (sentAt ? ' · terkirim ' + sentAt : '');
  return (
    <article style={{ background: 'var(--white)', border: '1px solid ' + (highlight ? 'var(--brand-200)' : 'var(--line)'), borderRadius: 'var(--radius-lg)', padding: 16, display: 'flex', flexDirection: 'column', gap: 14, fontFamily: 'var(--font-sans)' }}>
      <div style={{ display: 'flex', gap: 12, alignItems: 'flex-start' }}>
        <CategoryGlyph category={category} status="active" size={32} />
        <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 2 }}>
          <span style={{ fontSize: 14, lineHeight: '20px', fontWeight: 700, color: 'var(--ink-1)' }}>{c.label + ' · ' + place}</span>
          <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)' }}>{meta}</span>
        </div>
      </div>
      {text ? <p style={{ margin: 0, fontSize: 14, lineHeight: '20px', color: 'var(--ink-2)', display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}>{text}</p> : null}
      <ReportStatusTrack step={step} outcome={outcome} />
      {moderation ? (moderation.removed
        ? <SystemNote kind="moderation" title={moderation.appealed ? 'Dihapus moderator · banding sedang ditinjau' : 'Dihapus moderator'} body={(moderation.reason ? 'Alasan: ' + moderation.reason + '. ' : '') + (moderation.appealed ? 'Ditinjau moderator lain paling lambat 3×24 jam kerja.' : 'Kalau menurutmu keliru, ajukan banding satu kali.')} time={moderation.time} actionLabel={moderation.appealed ? undefined : 'Ajukan banding'} onAction={onAppeal} />
        : <SystemNote kind="moderation" title="Disembunyikan sementara dari warga lain" body={'Beberapa warga melaporkan konten ini. Kamu masih bisa melihatnya. Hasil tinjauan paling lambat ' + (moderation.due || '2×24 jam kerja') + '.'} time={moderation.time} actionLabel="Kenapa ini terjadi?" onAction={onModerationInfo} />) : null}
      {adjustment ? <SystemNote kind="adjustment" title={adjustment.title} body={adjustment.body} time={adjustment.time} actionLabel="Kategori ini keliru" onAction={onDisputeCategory} /> : null}
      {step === 3 ? (
        <div style={{ background: 'var(--paper)', borderRadius: 'var(--radius-md)', padding: '12px 4px 4px 12px', display: 'flex', flexDirection: 'column', gap: 2 }}>
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-start', paddingRight: 8 }}>
            <Icon name={outcome === 'new' ? 'add_location' : 'call_merge'} size={18} color="var(--brand-800)" />
            <span style={{ fontSize: 14, lineHeight: '20px', color: 'var(--ink-1)' }}>
              {outcome === 'new' ? 'Membentuk kejadian baru ' : 'Tergabung ke '}<b style={{ fontWeight: 700 }}>{'“' + incidentTitle + '”'}</b>
            </span>
          </div>
          {outcomeDetail ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)', paddingLeft: 26 }}>{outcomeDetail}</span> : null}
          <button type="button" onClick={onOpenIncident} style={{ alignSelf: 'flex-start', minHeight: 48, marginLeft: 18, padding: '0 8px', border: 0, background: 'none', display: 'inline-flex', alignItems: 'center', gap: 2, color: 'var(--brand-800)', fontFamily: 'var(--font-sans)', fontSize: 14, fontWeight: 700, cursor: 'pointer' }}>Lihat kejadian<Icon name="chevron_right" size={20} /></button>
        </div>
      ) : null}
      {media.length ? (
        <div style={{ borderTop: '1px solid var(--line)', paddingTop: 12, display: 'flex', flexDirection: 'column', gap: 10 }}>
          <span style={{ fontSize: 12, lineHeight: '16px', fontWeight: 700, color: 'var(--ink-3)' }}>Media</span>
          {media.map(function (m, i) { return <UploadProgress key={i} {...m} />; })}
        </div>
      ) : null}
    </article>
  );
}
