import { useId, useState } from 'react';

/**
 * Port dari design/components/forms/TextArea.jsx — penghitung karakter di kanan bawah. Tambahan aksesibilitas: nama =
 * label saja, helper + penghitung sebagai deskripsi (docs/visual-diff.md, panel).
 */
export interface TextAreaProps {
  label?: string;
  value?: string;
  defaultValue?: string;
  placeholder?: string;
  /** Default 500 */
  maxLength?: number;
  rows?: number;
  helper?: string;
  disabled?: boolean;
  onChange?: (value: string) => void;
}

export function TextArea({ label, value, defaultValue = '', placeholder, maxLength = 500, rows = 4, helper, disabled = false, onChange }: TextAreaProps) {
  const [inner, setInner] = useState(defaultValue);
  const [focus, setFocus] = useState(false);
  const id = useId();
  const val = value !== undefined ? value : inner;
  return (
    <label style={{ display: 'flex', flexDirection: 'column', gap: 6, fontFamily: 'var(--font-sans)' }}>
      {label ? <span id={id + 'l'} style={{ fontSize: 14, lineHeight: '20px', fontWeight: 700, color: 'var(--ink-1)' }}>{label}</span> : null}
      <textarea value={val} placeholder={placeholder} maxLength={maxLength} rows={rows} disabled={disabled} aria-labelledby={label ? id + 'l' : undefined} aria-describedby={id + 'd'}
        onFocus={() => setFocus(true)} onBlur={() => setFocus(false)}
        onChange={e => { setInner(e.target.value); if (onChange) onChange(e.target.value); }}
        style={{ width: '100%', boxSizing: 'border-box', resize: 'none', padding: '12px 14px', borderRadius: 'var(--radius-md)', border: '1px solid ' + (focus ? 'var(--brand-800)' : 'var(--line-strong)'), boxShadow: focus ? 'inset 0 0 0 1px var(--brand-800)' : 'none', background: disabled ? 'var(--paper-2)' : 'var(--white)', fontFamily: 'var(--font-sans)', fontSize: 16, lineHeight: '24px', color: 'var(--ink-1)', outline: 'none' }} />
      <span id={id + 'd'} style={{ display: 'flex', justifyContent: 'space-between', gap: 12, fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)' }}>
        <span>{helper}</span><span style={{ flexShrink: 0 }}>{val.length + '/' + maxLength}</span>
      </span>
    </label>
  );
}
