import { useState } from 'react';
import { Icon } from './Icon';

/** Port dari design/components/forms/Switch.jsx — sakelar 52×32 dengan label opsional. */
export interface SwitchProps {
  checked?: boolean;
  defaultChecked?: boolean;
  onChange?: (checked: boolean) => void;
  label?: string;
  description?: string;
  disabled?: boolean;
}

export function Switch({ checked, defaultChecked = false, onChange, label, description, disabled = false }: SwitchProps) {
  const [inner, setInner] = useState(defaultChecked);
  const on = checked !== undefined ? checked : inner;
  const toggle = () => { if (disabled) return; setInner(!on); if (onChange) onChange(!on); };
  const track = (
    <span aria-hidden="true" style={{ position: 'relative', width: 52, height: 32, flexShrink: 0, borderRadius: 16, boxSizing: 'border-box', background: on ? 'var(--brand-800)' : 'var(--paper-2)', border: on ? '2px solid var(--brand-800)' : '2px solid var(--line-strong)', transition: 'background var(--dur-medium) var(--ease-standard)', opacity: disabled ? 0.5 : 1 }}>
      <span style={{ position: 'absolute', top: '50%', left: on ? 22 : 6, width: on ? 24 : 16, height: on ? 24 : 16, marginTop: on ? -12 : -8, borderRadius: '50%', background: on ? 'var(--on-action)' : 'var(--ink-3)', color: 'var(--brand-800)', display: 'flex', alignItems: 'center', justifyContent: 'center', transition: 'all var(--dur-medium) var(--ease-standard)' }}>
        {on ? <Icon name="check" size={16} weight={600} /> : null}
      </span>
    </span>
  );
  if (!label) return <button type="button" role="switch" aria-checked={on} disabled={disabled} onClick={toggle} style={{ minWidth: 48, minHeight: 48, padding: 0, border: 0, background: 'none', display: 'inline-flex', alignItems: 'center', cursor: 'pointer' }}>{track}</button>;
  return (
    <button type="button" role="switch" aria-checked={on} disabled={disabled} onClick={toggle}
      style={{ width: '100%', minHeight: 56, padding: '8px 0', border: 0, background: 'none', display: 'flex', alignItems: 'center', gap: 16, textAlign: 'left', cursor: disabled ? 'default' : 'pointer', fontFamily: 'var(--font-sans)' }}>
      <span style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 2 }}>
        <span style={{ fontSize: 14, lineHeight: '20px', fontWeight: 700, color: 'var(--ink-1)' }}>{label}</span>
        {description ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)' }}>{description}</span> : null}
      </span>
      {track}
    </button>
  );
}
