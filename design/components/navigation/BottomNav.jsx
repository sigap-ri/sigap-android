import React from 'react';
import { Icon } from '../core/Icon.jsx';

const DEFAULT_NAV = [
  { key: 'home', label: 'Beranda', icon: 'map' },
  { key: 'reports', label: 'Laporan Saya', icon: 'assignment' },
  { key: 'watch', label: 'Area Pantau', icon: 'radar' },
  { key: 'profile', label: 'Profil', icon: 'person' },
];

export function BottomNav({ items = DEFAULT_NAV, active = 'home', onChange }) {
  return (
    <nav style={{ display: 'flex', height: 80, background: 'var(--white)', borderTop: '1px solid var(--line)', boxSizing: 'border-box', flexShrink: 0, fontFamily: 'var(--font-sans)' }}>
      {items.map(function (it) {
        const on = it.key === active;
        return (
          <button key={it.key} type="button" aria-current={on ? 'page' : undefined} onClick={() => onChange && onChange(it.key)}
            style={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 4, paddingTop: 12, border: 0, background: 'none', cursor: 'pointer', WebkitTapHighlightColor: 'transparent' }}>
            <span style={{ width: 64, height: 32, borderRadius: 16, display: 'flex', alignItems: 'center', justifyContent: 'center', background: on ? 'var(--brand-100)' : 'transparent', color: on ? 'var(--brand-800)' : 'var(--ink-2)', transition: 'background var(--dur-medium) var(--ease-standard)' }}>
              <Icon name={it.icon} size={24} fill={on} />
            </span>
            <span style={{ fontSize: 12, lineHeight: '16px', fontWeight: on ? 700 : 600, color: on ? 'var(--ink-1)' : 'var(--ink-2)', whiteSpace: 'nowrap' }}>{it.label}</span>
          </button>
        );
      })}
    </nav>
  );
}
