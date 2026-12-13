import React from 'react';
import { Icon } from '../core/Icon.jsx';

function formatPhone(d) {
  const s = d.replace(/\D/g, '').replace(/^0+/, '').slice(0, 12);
  return [s.slice(0, 3), s.slice(3, 7), s.slice(7)].filter(Boolean).join(' ');
}

export function PhoneField({ label = 'Nomor HP', value, defaultValue = '', prefix = '+62', placeholder = '812 3456 7890', helper, error, onChange }) {
  const [inner, setInner] = React.useState(defaultValue);
  const [focus, setFocus] = React.useState(false);
  const val = value !== undefined ? value : inner;
  const bd = error ? 'var(--error)' : (focus ? 'var(--brand-800)' : 'var(--line-strong)');
  return (
    <label style={{ display: 'flex', flexDirection: 'column', gap: 6, fontFamily: 'var(--font-sans)' }}>
      <span style={{ fontSize: 14, lineHeight: '20px', fontWeight: 700, color: 'var(--ink-1)' }}>{label}</span>
      <span style={{ display: 'flex', alignItems: 'stretch', height: 56, borderRadius: 'var(--radius-md)', border: '1px solid ' + bd, boxShadow: (focus || error) ? 'inset 0 0 0 1px ' + bd : 'none', background: 'var(--white)', overflow: 'hidden', boxSizing: 'border-box' }}>
        <span style={{ display: 'flex', alignItems: 'center', padding: '0 12px 0 16px', borderRight: '1px solid var(--line)', fontSize: 16, fontWeight: 700, color: 'var(--ink-1)' }}>{prefix}</span>
        <input type="tel" inputMode="numeric" autoComplete="tel-national" value={formatPhone(val)} placeholder={placeholder}
          onFocus={() => setFocus(true)} onBlur={() => setFocus(false)}
          onChange={e => { const d = e.target.value.replace(/\D/g, ''); setInner(d); if (onChange) onChange(d); }}
          style={{ flex: 1, minWidth: 0, border: 0, outline: 'none', padding: '0 14px', fontFamily: 'var(--font-sans)', fontSize: 16, letterSpacing: '0.02em', color: 'var(--ink-1)', background: 'transparent' }} />
      </span>
      {error ? (
        <span style={{ display: 'flex', gap: 4, alignItems: 'center', fontSize: 12, lineHeight: '16px', color: 'var(--error)', fontWeight: 600 }}><Icon name="error" size={16} fill />{error}</span>
      ) : (helper ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)' }}>{helper}</span> : null)}
    </label>
  );
}
