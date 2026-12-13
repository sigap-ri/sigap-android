import React from 'react';
import { Icon } from '../core/Icon.jsx';

export function MediaAddTile({ label = 'Foto/video', hint = 'Video maks 30 detik', size = 104, onClick, disabled = false }) {
  return (
    <button type="button" onClick={onClick} disabled={disabled}
      style={{ width: size, height: size, flexShrink: 0, borderRadius: 'var(--radius-md)', border: '1.5px dashed var(--line-strong)', background: 'var(--white)', display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', gap: 4, padding: 8, boxSizing: 'border-box', cursor: disabled ? 'default' : 'pointer', color: disabled ? 'var(--ink-disabled)' : 'var(--brand-800)', fontFamily: 'var(--font-sans)' }}>
      <Icon name="add_a_photo" size={26} />
      <span style={{ fontSize: 12, lineHeight: '16px', fontWeight: 700 }}>{label}</span>
      {hint ? <span style={{ fontSize: 12, lineHeight: '15px', color: 'var(--ink-3)', textAlign: 'center' }}>{hint}</span> : null}
    </button>
  );
}
