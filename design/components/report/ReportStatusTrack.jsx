import React from 'react';
import { Icon } from '../core/Icon.jsx';

export function ReportStatusTrack({ step = 0, outcome = 'merged' }) {
  const labels = ['Menunggu jaringan', 'Terkirim', 'Sedang dicocokkan', outcome === 'new' ? 'Kejadian baru' : 'Tergabung'];
  const last = labels.length - 1;
  const fill = (Math.min(step, last) / last) * 75;
  return (
    <div role="list" aria-label={'Status laporan: ' + labels[step]} style={{ position: 'relative', display: 'grid', gridTemplateColumns: 'repeat(4, 1fr)', fontFamily: 'var(--font-sans)' }}>
      <span aria-hidden="true" style={{ position: 'absolute', top: 9, left: '12.5%', width: '75%', height: 2, background: 'var(--line)' }}></span>
      <span aria-hidden="true" style={{ position: 'absolute', top: 9, left: '12.5%', width: fill + '%', height: 2, background: 'var(--brand-800)', transition: 'width var(--dur-long) var(--ease-standard)' }}></span>
      {labels.map(function (l, i) {
        const done = i < step || (i === last && step === last);
        const current = i === step && !done;
        return (
          <div key={i} role="listitem" aria-current={i === step ? 'step' : undefined} style={{ position: 'relative', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 6, padding: '0 2px' }}>
            <span style={{ width: 20, height: 20, borderRadius: '50%', boxSizing: 'border-box', display: 'flex', alignItems: 'center', justifyContent: 'center', background: done ? 'var(--brand-800)' : 'var(--white)', border: done ? 'none' : (current ? '2px solid var(--brand-800)' : '1.5px solid var(--line-strong)'), color: 'var(--on-action)' }}>
              {done ? <Icon name="check" size={14} weight={600} /> : (current ? <span style={{ width: 8, height: 8, borderRadius: '50%', background: 'var(--brand-800)' }}></span> : null)}
            </span>
            <span style={{ fontSize: 12, lineHeight: '15px', textAlign: 'center', fontWeight: i === step ? 700 : 400, color: i === step ? 'var(--ink-1)' : (i < step ? 'var(--ink-2)' : 'var(--ink-3)') }}>{l}</span>
          </div>
        );
      })}
    </div>
  );
}
