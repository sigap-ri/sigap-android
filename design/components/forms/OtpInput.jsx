import React from 'react';

export function OtpInput({ length = 6, value, defaultValue = '', error = false, disabled = false, onChange, onComplete }) {
  const [inner, setInner] = React.useState(defaultValue);
  const [focus, setFocus] = React.useState(false);
  const val = value !== undefined ? value : inner;
  const cur = Math.min(val.length, length - 1);
  const boxes = [];
  for (let i = 0; i < length; i++) {
    const active = focus && i === cur;
    const bd = error ? 'var(--error)' : (active ? 'var(--brand-800)' : (val[i] ? 'var(--brand-200)' : 'var(--line-strong)'));
    boxes.push(
      <span key={i} style={{ width: 44, height: 56, borderRadius: 'var(--radius-md)', border: (active || error ? 2 : 1) + 'px solid ' + bd, background: disabled ? 'var(--paper-2)' : 'var(--white)', display: 'flex', alignItems: 'center', justifyContent: 'center', boxSizing: 'border-box', fontFamily: 'var(--font-sans)', fontSize: 22, fontWeight: 800, color: 'var(--ink-1)' }}>
        {val[i] || (active ? <span style={{ width: 2, height: 24, background: 'var(--brand-800)' }}></span> : '')}
      </span>
    );
  }
  return (
    <div style={{ position: 'relative', display: 'flex', gap: 8 }}>
      {boxes}
      <input aria-label={'Kode ' + length + ' digit'} type="text" inputMode="numeric" autoComplete="one-time-code" maxLength={length} value={val} disabled={disabled}
        onFocus={() => setFocus(true)} onBlur={() => setFocus(false)}
        onChange={e => { const d = e.target.value.replace(/\D/g, '').slice(0, length); setInner(d); if (onChange) onChange(d); if (d.length === length && onComplete) onComplete(d); }}
        style={{ position: 'absolute', inset: 0, width: '100%', height: '100%', opacity: 0, border: 0, fontSize: 16, cursor: 'text' }} />
    </div>
  );
}
