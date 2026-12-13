import type { ReactNode } from 'react';

/** Port dari design/components/forms/RadioOption.jsx — opsi radio penuh lebar, min 56 px. */
export interface RadioOptionProps {
  label: string;
  description?: string;
  selected?: boolean;
  disabled?: boolean;
  trailing?: ReactNode;
  onSelect?: () => void;
}

export function RadioOption({ label, description, selected = false, disabled = false, trailing, onSelect }: RadioOptionProps) {
  return (
    <button type="button" role="radio" aria-checked={selected} disabled={disabled} onClick={onSelect}
      style={{ width: '100%', minHeight: 56, display: 'flex', alignItems: 'center', gap: 14, padding: '12px 14px', boxSizing: 'border-box', textAlign: 'left', borderRadius: 'var(--radius-md)', border: (selected ? 1.5 : 1) + 'px solid ' + (selected ? 'var(--brand-800)' : 'var(--line)'), background: selected ? 'var(--brand-50)' : 'var(--white)', cursor: disabled ? 'default' : 'pointer', opacity: disabled ? 0.55 : 1, fontFamily: 'var(--font-sans)' }}>
      <span aria-hidden="true" style={{ width: 20, height: 20, flexShrink: 0, borderRadius: '50%', boxSizing: 'border-box', border: '2px solid ' + (selected ? 'var(--brand-800)' : 'var(--ink-3)'), display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
        {selected ? <span style={{ width: 10, height: 10, borderRadius: '50%', background: 'var(--brand-800)' }}></span> : null}
      </span>
      <span style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 2 }}>
        <span style={{ fontSize: 14, lineHeight: '20px', fontWeight: 700, color: 'var(--ink-1)' }}>{label}</span>
        {description ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-2)' }}>{description}</span> : null}
      </span>
      {trailing}
    </button>
  );
}
