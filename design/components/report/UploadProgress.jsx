import React from 'react';
import { Icon } from '../core/Icon.jsx';

const UPLOAD_STATES = {
  waiting: { icon: 'cloud_off', text: 'Menunggu jaringan', color: 'var(--ink-3)' },
  uploading: { icon: 'cloud_upload', text: 'Mengunggah', color: 'var(--brand-800)' },
  retrying: { icon: 'sync_problem', text: 'Terputus · dicoba lagi otomatis', color: 'var(--ink-2)' },
  done: { icon: 'check_circle', text: 'Terunggah', color: 'var(--success)' },
};

export function UploadProgress({ kind = 'photo', name, state = 'waiting', progress = 0, sizeText }) {
  const s = UPLOAD_STATES[state] || UPLOAD_STATES.waiting;
  const pct = Math.round(Math.max(0, Math.min(1, progress)) * 100);
  const showBar = state !== 'done';
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 10, fontFamily: 'var(--font-sans)' }}>
      <span aria-hidden="true" style={{ width: 36, height: 36, flexShrink: 0, borderRadius: 8, background: 'repeating-linear-gradient(135deg,var(--paper-2) 0 6px,var(--paper-3) 6px 12px)', color: 'var(--ink-3)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        <Icon name={kind === 'video' ? 'videocam' : 'image'} size={18} />
      </span>
      <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 5 }}>
        <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, fontSize: 12, lineHeight: '16px' }}>
          <span style={{ flexShrink: 0, fontWeight: 700, color: 'var(--ink-1)', whiteSpace: 'nowrap' }}>{name}</span>
          <span style={{ display: 'inline-flex', alignItems: 'center', gap: 3, minWidth: 0, color: s.color, fontWeight: 600 }}>
            <Icon name={s.icon} size={14} fill={state === 'done'} />
            {state === 'uploading' ? s.text + ' ' + pct + '%' : s.text}
          </span>
        </div>
        {showBar ? (
          <div role="progressbar" aria-valuenow={pct} aria-valuemin={0} aria-valuemax={100} style={{ height: 4, borderRadius: 2, background: 'var(--paper-2)', overflow: 'hidden' }}>
            <div style={{ width: pct + '%', height: '100%', background: state === 'retrying' ? 'var(--ink-3)' : 'var(--brand-800)', borderRadius: 2, transition: 'width var(--dur-long) var(--ease-standard)' }}></div>
          </div>
        ) : null}
        {sizeText ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)' }}>{sizeText}</span> : null}
      </div>
    </div>
  );
}
