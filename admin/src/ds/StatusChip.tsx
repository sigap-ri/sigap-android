import liveGlyph from '@design/assets/icon-live.png';
import type { ReactNode } from 'react';
import { Icon } from './Icon';
import type { StatusKey } from './categories';

/**
 * Port dari design/components/incident/StatusChip.jsx. Ikon "live" dipakai dari berkas yang sama
 * (design/assets/icon-live.png) lewat import aset Vite, bukan data URI yang disalin — tampilan identik (mask CSS).
 */
export interface StatusChipProps {
  status?: StatusKey;
  meta?: string;
  label?: string;
}

const STATUS_STYLES: Record<StatusKey, { label: string; bg: string; fg: string; bd: string; glyph: 'outline' | 'live' | 'faded' | 'check' }> = {
  single_report: { label: 'Belum terkonfirmasi', bg: 'var(--white)', fg: 'var(--ink-2)', bd: '1px dashed var(--line-strong)', glyph: 'outline' },
  active: { label: 'Berlangsung', bg: 'var(--brand-800)', fg: 'var(--on-action)', bd: '1px solid var(--brand-800)', glyph: 'live' },
  monitoring: { label: 'Mereda', bg: 'var(--paper-2)', fg: 'var(--ink-2)', bd: '1px solid var(--paper-3)', glyph: 'faded' },
  resolved: { label: 'Selesai', bg: 'var(--success-soft)', fg: 'var(--success)', bd: '1px solid var(--success-soft)', glyph: 'check' },
};

export function StatusChip({ status = 'active', meta, label }: StatusChipProps) {
  const s = STATUS_STYLES[status] || STATUS_STYLES.active;
  let glyph: ReactNode;
  if (s.glyph === 'check') glyph = <Icon name="check" size={14} weight={600} />;
  else if (s.glyph === 'live') glyph = <span aria-hidden="true" style={{ width: 14, height: 14, flexShrink: 0, background: 'currentColor', WebkitMaskImage: 'url(' + liveGlyph + ')', maskImage: 'url(' + liveGlyph + ')', WebkitMaskSize: 'contain', maskSize: 'contain', WebkitMaskRepeat: 'no-repeat', maskRepeat: 'no-repeat', WebkitMaskPosition: 'center', maskPosition: 'center' }}></span>;
  else glyph = <span style={{ width: 8, height: 8, borderRadius: '50%', boxSizing: 'border-box', background: s.glyph === 'outline' ? 'transparent' : 'currentColor', border: s.glyph === 'outline' ? '1.5px solid currentColor' : 'none', opacity: s.glyph === 'faded' ? 0.5 : 1 }}></span>;
  return (
    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, height: 24, padding: '0 10px', boxSizing: 'border-box', borderRadius: 'var(--radius-full)', background: s.bg, color: s.fg, border: s.bd, fontFamily: 'var(--font-sans)', fontSize: 12, lineHeight: '16px', fontWeight: 600, whiteSpace: 'nowrap', flexShrink: 0 }}>
      {glyph}
      {(label || s.label) + (meta ? ' · ' + meta : '')}
    </span>
  );
}
