import React from 'react';
import { IconButton } from '../core/IconButton.jsx';

export function TopAppBar({ title, onBack, navIcon = 'arrow_back', navLabel = 'Kembali', actions = [], background = 'var(--surface-app)', divider = false }) {
  return (
    <header style={{ display: 'flex', alignItems: 'center', gap: 4, height: 64, padding: '0 4px', boxSizing: 'border-box', background: background, borderBottom: divider ? '1px solid var(--line)' : '1px solid transparent', fontFamily: 'var(--font-sans)', flexShrink: 0 }}>
      {onBack ? <IconButton icon={navIcon} label={navLabel} onClick={onBack} color="var(--ink-1)" /> : <span style={{ width: 12 }}></span>}
      <h1 style={{ flex: 1, margin: 0, fontSize: 18, lineHeight: '24px', fontWeight: 800, color: 'var(--ink-1)', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{title}</h1>
      {actions.map(function (a, i) { return <IconButton key={i} icon={a.icon} label={a.label} onClick={a.onClick} color="var(--ink-1)" />; })}
    </header>
  );
}
