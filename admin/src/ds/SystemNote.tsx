import { Icon } from './Icon';

/** Port dari design/components/feedback/SystemNote.jsx — catatan sistem netral (bukan peringatan). */
export interface SystemNoteProps {
  kind?: 'adjustment' | 'inconsistency' | 'merge' | 'moderation';
  title: string;
  body?: string;
  time?: string;
  actionLabel?: string;
  onAction?: () => void;
}

const SYSTEM_NOTE_KINDS = {
  adjustment: { icon: 'published_with_changes', label: 'Disesuaikan sistem' },
  inconsistency: { icon: 'help', label: 'Laporan belum sejalan' },
  merge: { icon: 'call_merge', label: 'Digabung sistem' },
  moderation: { icon: 'visibility_off', label: 'Sedang ditinjau' },
};

export function SystemNote({ kind = 'adjustment', title, body, time, actionLabel, onAction }: SystemNoteProps) {
  const k = SYSTEM_NOTE_KINDS[kind] || SYSTEM_NOTE_KINDS.adjustment;
  return (
    <div role="note" style={{ background: 'var(--white)', border: '1px solid var(--line-strong)', borderLeft: '1px solid var(--line-strong)', borderRadius: 'var(--radius-md)', padding: '12px 14px', display: 'flex', flexDirection: 'column', gap: 8, fontFamily: 'var(--font-sans)' }}>
      <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start' }}>
        <Icon name={k.icon} size={20} color="var(--ink-2)" />
        <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 2 }}>
          <span style={{ fontSize: 12, lineHeight: '16px', fontWeight: 700, color: 'var(--ink-3)' }}>{'Sistem SIGAP · ' + k.label + (time ? ' · ' + time : '')}</span>
          <span style={{ fontSize: 14, lineHeight: '20px', fontWeight: 700, color: 'var(--ink-1)', textWrap: 'pretty' }}>{title}</span>
          {body ? <span style={{ fontSize: 14, lineHeight: '20px', color: 'var(--ink-2)', textWrap: 'pretty' }}>{body}</span> : null}
        </div>
      </div>
      {actionLabel ? (
        <button type="button" onClick={onAction} style={{ alignSelf: 'flex-start', minHeight: 48, padding: '0 8px', marginLeft: 20, border: 0, background: 'none', display: 'inline-flex', alignItems: 'center', gap: 2, color: 'var(--brand-800)', fontFamily: 'var(--font-sans)', fontSize: 14, fontWeight: 700, whiteSpace: 'nowrap', cursor: 'pointer' }}>
          {actionLabel}<Icon name="chevron_right" size={20} />
        </button>
      ) : null}
    </div>
  );
}
