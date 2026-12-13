import React from 'react';
import { Icon } from '../core/Icon.jsx';

export function Fab({ label = 'Lapor', icon = 'add_location_alt', extended = true, onClick, style }) {
  const [pressed, setPressed] = React.useState(false);
  return (
    <button type="button" aria-label={label} onClick={onClick}
      onPointerDown={() => setPressed(true)} onPointerUp={() => setPressed(false)} onPointerLeave={() => setPressed(false)}
      style={{ position: 'relative', overflow: 'hidden', height: 56, minWidth: 56, padding: extended ? '0 22px 0 18px' : 0, display: 'inline-flex', alignItems: 'center', justifyContent: 'center', gap: 10, borderRadius: 'var(--radius-lg)', border: 0, background: 'var(--brand-800)', color: 'var(--on-action)', boxShadow: 'var(--elev-3)', fontFamily: 'var(--font-sans)', fontSize: 16, lineHeight: '20px', fontWeight: 700, cursor: 'pointer', WebkitTapHighlightColor: 'transparent', ...style }}>
      <span aria-hidden="true" style={{ position: 'absolute', inset: 0, background: 'currentColor', opacity: pressed ? 0.12 : 0, transition: 'opacity var(--dur-short)' }}></span>
      <Icon name={icon} size={24} />
      {extended ? <span style={{ position: 'relative' }}>{label}</span> : null}
    </button>
  );
}
