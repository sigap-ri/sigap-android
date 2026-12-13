import React from 'react';
import { Icon } from '../core/Icon.jsx';
import { Switch } from '../forms/Switch.jsx';

const AREA_ICONS = { current: 'my_location', home: 'home', work: 'work', other: 'location_on' };

export function WatchAreaItem({ kind = 'home', name, address, radiusText, activeCount, note, enabled = true, onToggle, onEdit }) {
  return (
    <div style={{ display: 'flex', alignItems: 'center', gap: 4, padding: '0 8px 0 0', fontFamily: 'var(--font-sans)' }}>
      <button type="button" onClick={onEdit} style={{ flex: 1, minWidth: 0, minHeight: 72, display: 'flex', gap: 12, alignItems: 'center', padding: '12px 8px 12px 16px', border: 0, background: 'none', textAlign: 'left', cursor: 'pointer', WebkitTapHighlightColor: 'transparent' }}>
        <span style={{ width: 40, height: 40, flexShrink: 0, borderRadius: '50%', background: enabled ? 'var(--brand-100)' : 'var(--paper-2)', color: enabled ? 'var(--brand-800)' : 'var(--ink-3)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}><Icon name={AREA_ICONS[kind] || 'location_on'} size={22} fill={kind !== 'current'} /></span>
        <span style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 2 }}>
          <span style={{ fontSize: 14, lineHeight: '20px', fontWeight: 700, color: 'var(--ink-1)' }}>{name}<span style={{ fontWeight: 400, color: 'var(--ink-3)' }}>{radiusText ? ' · ' + radiusText : ''}</span></span>
          {address ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)', whiteSpace: 'nowrap', overflow: 'hidden', textOverflow: 'ellipsis' }}>{address}</span> : null}
          {activeCount != null ? <span style={{ fontSize: 12, lineHeight: '16px', color: activeCount ? 'var(--ink-1)' : 'var(--ink-3)', fontWeight: activeCount ? 600 : 400 }}>{activeCount ? activeCount + ' kejadian aktif' : 'Tidak ada kejadian aktif'}</span> : null}
          {note ? <span style={{ fontSize: 12, lineHeight: '16px', color: 'var(--ink-3)' }}>{note}</span> : null}
        </span>
      </button>
      <Switch checked={enabled} onChange={onToggle} />
    </div>
  );
}
