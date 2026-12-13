import { useState, type ReactNode } from 'react';
import type { Me, Section } from '../api/types';
import { Button, EmptyState, Icon, Logo, RadioOption, TextArea } from '../ds';
import { reasonOk } from '../api/rules';
import { ADMIN_SECTIONS } from './sections';

/**
 * Rangka panel (design/ui_kits/admin/shell.jsx). Penyimpangan tercatat (docs/visual-diff.md, panel): pengalih "Lihat
 * sebagai" dihapus — peran berasal dari sesi — dan diganti tombol "Keluar".
 */
export function AdminSidebar({ me, section, counts, onSection, onSignOut }: {
  me: Me;
  section: Section;
  counts: Partial<Record<Section, number>>;
  onSection: (s: Section) => void;
  onSignOut: () => void;
}) {
  return (
    <aside className="adm-side" style={{ background: 'var(--white)', borderRight: '1px solid var(--line)', display: 'flex', flexDirection: 'column', gap: 20, padding: '20px 12px 16px', boxSizing: 'border-box' }}>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 4, padding: '0 8px' }}>
        <Logo height={26} />
        <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>Panel moderasi</span>
      </div>
      <nav aria-label="Bagian" style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
        {/* Target sentuh 48 px (CLAUDE.md; design: 44). */}
        {me.sections.map(k => {
          const s = ADMIN_SECTIONS[k], on = k === section, n = counts[k];
          return (
            <button key={k} type="button" aria-current={on ? 'page' : undefined} onClick={() => onSection(k)}
              style={{ minHeight: 48, display: 'flex', alignItems: 'center', gap: 12, padding: '0 10px 0 12px', border: 0, borderRadius: 10, background: on ? 'var(--brand-100)' : 'transparent', color: on ? 'var(--brand-800)' : 'var(--ink-1)', font: on ? 'var(--type-label-l)' : 'var(--type-body-m)', textAlign: 'left', cursor: 'pointer' }}>
              <Icon name={s.icon} size={20} fill={on} />
              <span style={{ flex: 1 }}>{s.label}</span>
              {n ? <span style={{ minWidth: 22, height: 22, padding: '0 7px', boxSizing: 'border-box', borderRadius: 11, background: on ? 'var(--brand-800)' : 'var(--paper-2)', color: on ? 'var(--on-action)' : 'var(--ink-2)', font: '700 12px/22px var(--font-sans)', textAlign: 'center' }}>{n}</span> : null}
            </button>
          );
        })}
      </nav>
      <div style={{ marginTop: 'auto', display: 'flex', flexDirection: 'column', gap: 10 }}>
        <div style={{ padding: 12, borderRadius: 12, background: 'var(--paper)', display: 'flex', flexDirection: 'column', gap: 6 }}>
          <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
            <span aria-hidden="true" style={{ width: 32, height: 32, borderRadius: '50%', background: 'var(--brand-800)', color: 'var(--on-action)', display: 'flex', alignItems: 'center', justifyContent: 'center', font: '700 12px var(--font-sans)', flexShrink: 0 }}>{me.initials}</span>
            <span style={{ display: 'flex', flexDirection: 'column', minWidth: 0 }}>
              <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{me.name}</span>
              <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{me.title + ' · ' + me.org}</span>
            </span>
          </div>
          <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{'Cakupan: ' + me.scopeText}</span>
        </div>
        <Button variant="text" icon="logout" onClick={onSignOut}>Keluar</Button>
      </div>
    </aside>
  );
}

export function PageHeader({ section, extra }: { section: Section; extra?: ReactNode }) {
  const s = ADMIN_SECTIONS[section];
  return (
    <header style={{ display: 'flex', alignItems: 'flex-end', gap: 16, flexWrap: 'wrap', padding: '24px 28px 16px' }}>
      <div style={{ flex: 1, minWidth: 260, display: 'flex', flexDirection: 'column', gap: 4 }}>
        <h1 style={{ margin: 0, font: 'var(--type-headline-l)', color: 'var(--ink-1)' }}>{s.label}</h1>
        <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{s.desc}</p>
      </div>
      {extra}
    </header>
  );
}

export type PillTone = 'strong' | 'neutral' | 'outline' | 'dashed' | 'good' | 'bad';
const PILL_TONES: Record<PillTone, { bg: string; fg: string; bd: string; style: string }> = {
  strong: { bg: 'var(--brand-800)', fg: 'var(--on-action)', bd: 'var(--brand-800)', style: 'solid' },
  neutral: { bg: 'var(--paper-2)', fg: 'var(--ink-2)', bd: 'var(--paper-2)', style: 'solid' },
  outline: { bg: 'var(--white)', fg: 'var(--ink-2)', bd: 'var(--line-strong)', style: 'solid' },
  dashed: { bg: 'var(--white)', fg: 'var(--ink-1)', bd: 'var(--line-strong)', style: 'dashed' },
  good: { bg: 'var(--success-soft)', fg: 'var(--success)', bd: 'var(--success-soft)', style: 'solid' },
  bad: { bg: 'var(--error-soft)', fg: 'var(--error)', bd: 'var(--error-soft)', style: 'solid' },
};

export function Pill({ tone = 'neutral', icon, children }: { tone?: PillTone; icon?: string | null; children: ReactNode }) {
  const t = PILL_TONES[tone];
  return (
    <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4, height: 24, padding: icon ? '0 9px 0 6px' : '0 9px', boxSizing: 'border-box', borderRadius: 999, background: t.bg, color: t.fg, border: '1px ' + t.style + ' ' + t.bd, font: '600 12px/16px var(--font-sans)', whiteSpace: 'nowrap', flexShrink: 0 }}>
      {icon ? <Icon name={icon} size={14} /> : null}{children}
    </span>
  );
}

export function QueueRow({ selected, onClick, glyph, title, sub, meta, badges }: {
  selected: boolean;
  onClick: () => void;
  glyph: ReactNode;
  title: ReactNode;
  sub?: ReactNode;
  meta?: ReactNode;
  badges?: ReactNode;
}) {
  return (
    <button type="button" aria-pressed={selected} onClick={onClick}
      style={{ width: '100%', display: 'flex', gap: 12, alignItems: 'flex-start', padding: '14px 16px', border: 0, borderBottom: '1px solid var(--line)', background: selected ? 'var(--brand-50)' : 'var(--white)', boxShadow: selected ? 'inset 0 0 0 1.5px var(--brand-800)' : 'none', textAlign: 'left', cursor: 'pointer', fontFamily: 'var(--font-sans)' }}>
      {glyph}
      <span style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 4 }}>
        <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)', textWrap: 'pretty' }}>{title}</span>
        {sub ? <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)', display: '-webkit-box', WebkitLineClamp: 2, WebkitBoxOrient: 'vertical', overflow: 'hidden' }}>{sub}</span> : null}
        {badges ? <span style={{ display: 'flex', gap: 6, flexWrap: 'wrap', marginTop: 2 }}>{badges}</span> : null}
      </span>
      {meta ? <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textAlign: 'right', whiteSpace: 'nowrap', flexShrink: 0 }}>{meta}</span> : null}
    </button>
  );
}

export function Panel({ title, children, footer }: { title?: string; children: ReactNode; footer?: ReactNode }) {
  return (
    <section className="adm-panel" aria-label={title} style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, display: 'flex', flexDirection: 'column', overflow: 'hidden', minWidth: 0 }}>
      {title ? <div style={{ padding: '14px 18px', borderBottom: '1px solid var(--line)', font: 'var(--type-title-m)', color: 'var(--ink-1)' }}>{title}</div> : null}
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', padding: 18, display: 'flex', flexDirection: 'column', gap: 18 }}>{children}</div>
      {footer ? <div style={{ borderTop: '1px solid var(--line)', padding: 16, background: 'var(--paper)' }}>{footer}</div> : null}
    </section>
  );
}

export function Field({ label, children }: { label: string; children: ReactNode }) {
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
      <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>{label}</span>
      <div style={{ font: 'var(--type-body-m)', color: 'var(--ink-1)', textWrap: 'pretty' }}>{children}</div>
    </div>
  );
}

export interface DecisionOption<K extends string> {
  key: K;
  label: string;
  description?: string;
  disabled?: boolean;
}

/** Keputusan + alasan wajib (≥ 5 karakter); tercatat di Log audit. */
export function DecisionForm<K extends string>({ options, initial, confirmLabel = 'Simpan keputusan', reasonHint = 'Wajib diisi. Tercatat di Log audit.', disabledReason, busy = false, onConfirm }: {
  options: DecisionOption<K>[];
  initial?: K | null;
  confirmLabel?: string;
  reasonHint?: string;
  disabledReason?: string | null;
  busy?: boolean;
  onConfirm: (key: K, reason: string) => void;
}) {
  const [sel, setSel] = useState<K | null>(initial ?? null);
  const [reason, setReason] = useState('');
  const ok = sel != null && reasonOk(reason) && !disabledReason && !busy;
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
      <div role="radiogroup" aria-label="Keputusan" style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
        {options.map(o => <RadioOption key={o.key} label={o.label} description={o.description} selected={sel === o.key} disabled={o.disabled} onSelect={() => setSel(o.key)} />)}
      </div>
      <TextArea label="Alasan" value={reason} onChange={setReason} rows={2} maxLength={280} placeholder="Tulis alasan singkat" helper={reasonHint} />
      {disabledReason ? <div style={{ display: 'flex', gap: 6, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}><Icon name="lock" size={16} /><span>{disabledReason}</span></div> : null}
      <div><Button disabled={!ok} onClick={() => { if (sel != null) { onConfirm(sel, reason.trim()); setSel(initial ?? null); setReason(''); } }}>{confirmLabel}</Button></div>
    </div>
  );
}

export function SplitView({ list, detail }: { list: ReactNode; detail: ReactNode }) {
  return (
    <div className="adm-split" style={{ padding: '0 28px 28px', display: 'grid', gap: 20, alignItems: 'start' }}>
      <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, overflow: 'hidden', minWidth: 0 }}>{list}</div>
      <div className="adm-detail" style={{ minWidth: 0 }}>{detail}</div>
    </div>
  );
}

export function EmptyQueue({ title, body }: { title: string; body: string }) {
  return <div style={{ padding: '40px 16px' }}><EmptyState icon="task_alt" title={title} body={body} /></div>;
}

/** Catatan kecil dengan ikon gembok (shell.jsx pola `disabledReason` / di luar kewenangan). */
export function LockNote({ children }: { children: ReactNode }) {
  return (
    <div style={{ display: 'flex', gap: 8, alignItems: 'flex-start', padding: '12px 16px', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>
      <Icon name="lock" size={16} />
      <span>{children}</span>
    </div>
  );
}
