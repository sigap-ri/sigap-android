import { useId, useState } from 'react';
import { Icon } from './Icon';

/**
 * Port dari design/components/forms/TextField.jsx — isi input 16 px. Tambahan aksesibilitas (docs/visual-diff.md, panel):
 * nama isian = label saja (`aria-labelledby`), helper/galat sebagai deskripsi (`aria-describedby`).
 */
export interface TextFieldProps {
  label?: string;
  value?: string;
  defaultValue?: string;
  placeholder?: string;
  helper?: string;
  error?: string;
  leadingIcon?: string;
  type?: string;
  disabled?: boolean;
  onChange?: (value: string) => void;
  /** Tambahan panel: atribut autocomplete browser */
  autoComplete?: string;
}

export function TextField({ label, value, defaultValue = '', placeholder, helper, error, leadingIcon, type = 'text', disabled = false, onChange, autoComplete }: TextFieldProps) {
  const [inner, setInner] = useState(defaultValue);
  const [focus, setFocus] = useState(false);
  const id = useId();
  const val = value !== undefined ? value : inner;
  const bd = error ? 'var(--error)' : (focus ? 'var(--brand-800)' : 'var(--line-strong)');
  return (
    <label style={{ display: 'flex', flexDirection: 'column', gap: 6, fontFamily: 'var(--font-sans)' }}>
      {label ? <span id={id + 'l'} style={{ fontSize: 14, lineHeight: '20px', fontWeight: 700, color: 'var(--ink-1)' }}>{label}</span> : null}
      <span style={{ display: 'flex', alignItems: 'center', gap: 10, height: 56, padding: leadingIcon ? '0 14px 0 12px' : '0 14px', borderRadius: 'var(--radius-md)', border: '1px solid ' + bd, boxShadow: (focus || error) ? 'inset 0 0 0 1px ' + bd : 'none', background: disabled ? 'var(--paper-2)' : 'var(--white)', boxSizing: 'border-box' }}>
        {leadingIcon ? <Icon name={leadingIcon} size={20} color="var(--ink-2)" /> : null}
        <input type={type} value={val} placeholder={placeholder} disabled={disabled} onFocus={() => setFocus(true)} onBlur={() => setFocus(false)} autoComplete={autoComplete}
          aria-invalid={error ? true : undefined} aria-labelledby={label ? id + 'l' : undefined} aria-describedby={error || helper ? id + 'd' : undefined}
          onChange={e => { setInner(e.target.value); if (onChange) onChange(e.target.value); }}
          style={{ flex: 1, minWidth: 0, border: 0, outline: 'none', background: 'transparent', fontFamily: 'var(--font-sans)', fontSize: 16, color: 'var(--ink-1)' }} />
      </span>
      {error ? <span id={id + 'd'} style={{ display: 'flex', gap: 4, alignItems: 'center', fontSize: 12, lineHeight: '16px', color: 'var(--error)', fontWeight: 600 }}><Icon name="error" size={16} fill />{error}</span>
        : (helper ? <span id={id + 'd'} style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)' }}>{helper}</span> : null)}
    </label>
  );
}
