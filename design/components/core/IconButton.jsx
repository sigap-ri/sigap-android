import React from 'react';
import { Icon } from './Icon.jsx';

const ICONBTN_VARIANTS = {
  standard: { bg: 'transparent', fg: 'var(--ink-2)', bd: 'transparent', sh: 'none' },
  filled: { bg: 'var(--brand-800)', fg: 'var(--on-action)', bd: 'var(--brand-800)', sh: 'none' },
  tonal: { bg: 'var(--brand-100)', fg: 'var(--brand-800)', bd: 'var(--brand-100)', sh: 'none' },
  outlined: { bg: 'var(--white)', fg: 'var(--brand-800)', bd: 'var(--line-strong)', sh: 'none' },
  surface: { bg: 'var(--white)', fg: 'var(--ink-1)', bd: 'var(--white)', sh: 'var(--elev-2)' },
};

export function IconButton({ icon, label, variant = 'standard', selected = false, disabled = false, badge, onClick, color, style }) {
  const [pressed, setPressed] = React.useState(false);
  const v = ICONBTN_VARIANTS[variant] || ICONBTN_VARIANTS.standard;
  return (
    <button type="button" aria-label={label} title={label} disabled={disabled} onClick={onClick}
      onPointerDown={() => setPressed(true)} onPointerUp={() => setPressed(false)} onPointerLeave={() => setPressed(false)}
      style={{ position: 'relative', overflow: 'hidden', width: 48, height: 48, flexShrink: 0, padding: 0, display: 'inline-flex', alignItems: 'center', justifyContent: 'center', borderRadius: 'var(--radius-full)', border: '1px solid ' + v.bd, background: v.bg, boxShadow: v.sh, color: disabled ? 'var(--ink-disabled)' : (color || v.fg), cursor: disabled ? 'default' : 'pointer', WebkitTapHighlightColor: 'transparent', boxSizing: 'border-box', ...style }}>
      <span aria-hidden="true" style={{ position: 'absolute', inset: 0, background: 'currentColor', opacity: pressed ? 0.12 : 0, transition: 'opacity var(--dur-short)' }}></span>
      <Icon name={icon} size={24} fill={selected} />
      {badge ? <span style={{ position: 'absolute', top: 6, right: 6, minWidth: 16, height: 16, padding: '0 4px', boxSizing: 'border-box', borderRadius: 8, background: 'var(--brand-800)', color: 'var(--on-action)', border: '1.5px solid var(--white)', fontFamily: 'var(--font-sans)', fontSize: 10, lineHeight: '13px', fontWeight: 700, textAlign: 'center' }}>{badge === true ? '' : badge}</span> : null}
    </button>
  );
}
