import { useState, type CSSProperties, type ReactNode } from 'react';
import { Icon } from './Icon';

/** Port dari design/components/core/Button.jsx — tombol pil 48 (md) / 56 (lg), navy saja. */
export interface ButtonProps {
  /** primary = satu per layar; secondary = garis navy; tonal = isi lembut; text = aksi sebaris */
  variant?: 'primary' | 'secondary' | 'tonal' | 'text';
  size?: 'md' | 'lg';
  icon?: string;
  trailingIcon?: string;
  fullWidth?: boolean;
  disabled?: boolean;
  children?: ReactNode;
  onClick?: () => void;
  style?: CSSProperties;
  /** Tambahan panel: tombol formulir (default "button") */
  type?: 'button' | 'submit';
}

const BTN_VARIANTS = {
  primary: { bg: 'var(--action-primary)', fg: 'var(--on-action)', bd: 'var(--action-primary)' },
  secondary: { bg: 'var(--white)', fg: 'var(--brand-800)', bd: 'var(--brand-800)' },
  tonal: { bg: 'var(--brand-100)', fg: 'var(--brand-800)', bd: 'var(--brand-100)' },
  text: { bg: 'transparent', fg: 'var(--brand-800)', bd: 'transparent' },
};

export function Button({ variant = 'primary', size = 'md', icon, trailingIcon, fullWidth = false, disabled = false, children, onClick, style, type = 'button' }: ButtonProps) {
  const [pressed, setPressed] = useState(false);
  const v = BTN_VARIANTS[variant] || BTN_VARIANTS.primary;
  const lg = size === 'lg';
  const pad = variant === 'text' ? '0 12px' : (lg ? (icon || trailingIcon ? '0 22px' : '0 28px') : (icon || trailingIcon ? '0 18px' : '0 24px'));
  const dis = disabled ? { bg: variant === 'text' ? 'transparent' : 'var(--paper-2)', fg: 'var(--ink-disabled)', bd: variant === 'text' ? 'transparent' : 'var(--paper-2)' } : v;
  return (
    <button type={type} disabled={disabled} onClick={onClick}
      onPointerDown={() => setPressed(true)} onPointerUp={() => setPressed(false)} onPointerLeave={() => setPressed(false)}
      style={{ position: 'relative', overflow: 'hidden', display: fullWidth ? 'flex' : 'inline-flex', width: fullWidth ? '100%' : undefined, alignItems: 'center', justifyContent: 'center', gap: icon || trailingIcon ? 7 : 8, minHeight: lg ? 56 : 48, padding: pad, boxSizing: 'border-box', borderRadius: 'var(--radius-full)', border: '1.5px solid ' + dis.bd, background: dis.bg, color: dis.fg, fontFamily: 'var(--font-sans)', fontWeight: 700, fontSize: lg ? 16 : 14, lineHeight: '20px', cursor: disabled ? 'default' : 'pointer', WebkitTapHighlightColor: 'transparent', ...style }}>
      <span aria-hidden="true" style={{ position: 'absolute', inset: 0, background: 'currentColor', opacity: pressed && !disabled ? 0.12 : 0, transition: 'opacity var(--dur-short) var(--ease-standard)' }}></span>
      {icon ? <Icon name={icon} size={lg ? 20 : 18} /> : null}
      <span style={{ position: 'relative', whiteSpace: 'nowrap' }}>{children}</span>
      {trailingIcon ? <Icon name={trailingIcon} size={lg ? 20 : 18} /> : null}
    </button>
  );
}
