import React from 'react';

export function Slider({ label, min = 0, max = 100, step = 1, value, defaultValue, marks = [], format, onChange }) {
  const [inner, setInner] = React.useState(defaultValue != null ? defaultValue : min);
  const val = value !== undefined ? value : inner;
  const track = React.useRef(null);
  const dragging = React.useRef(false);
  const set = v => { const s = Math.round((Math.min(max, Math.max(min, v)) - min) / step) * step + min; setInner(s); if (onChange) onChange(s); };
  const fromEvent = e => { const r = track.current.getBoundingClientRect(); set(min + (e.clientX - r.left) / r.width * (max - min)); };
  const pct = (val - min) / (max - min) * 100;
  const shown = format ? format(val) : String(val);
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 4, fontFamily: 'var(--font-sans)' }}>
      {label ? (
        <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}>
          <span style={{ fontSize: 14, lineHeight: '20px', fontWeight: 700, color: 'var(--ink-1)' }}>{label}</span>
          <span style={{ fontSize: 14, lineHeight: '20px', fontWeight: 800, color: 'var(--brand-800)' }}>{shown}</span>
        </div>
      ) : null}
      <div ref={track} role="slider" tabIndex={0} aria-label={label} aria-valuemin={min} aria-valuemax={max} aria-valuenow={val} aria-valuetext={shown}
        onPointerDown={e => { dragging.current = true; e.currentTarget.setPointerCapture && e.currentTarget.setPointerCapture(e.pointerId); fromEvent(e); }}
        onPointerMove={e => { if (dragging.current) fromEvent(e); }}
        onPointerUp={() => { dragging.current = false; }}
        onKeyDown={e => { if (e.key === 'ArrowRight' || e.key === 'ArrowUp') set(val + step); if (e.key === 'ArrowLeft' || e.key === 'ArrowDown') set(val - step); }}
        style={{ position: 'relative', height: 48, margin: '0 10px', cursor: 'pointer', touchAction: 'none', outline: 'none' }}>
        <span style={{ position: 'absolute', left: 0, right: 0, top: 22, height: 4, borderRadius: 2, background: 'var(--brand-100)' }}></span>
        <span style={{ position: 'absolute', left: 0, width: pct + '%', top: 22, height: 4, borderRadius: 2, background: 'var(--brand-800)' }}></span>
        {marks.map(function (m) { const p = (m.value - min) / (max - min) * 100; return <span key={m.value} style={{ position: 'absolute', left: p + '%', top: 22, width: 4, height: 4, marginLeft: -2, borderRadius: 2, background: m.value <= val ? 'rgba(255,255,255,.7)' : 'var(--brand-600)' }}></span>; })}
        <span style={{ position: 'absolute', left: pct + '%', top: 14, width: 20, height: 20, marginLeft: -10, borderRadius: '50%', background: 'var(--brand-800)', boxShadow: '0 0 0 4px var(--white), var(--elev-1)' }}></span>
      </div>
      {marks.length ? (
        <div style={{ position: 'relative', height: 16, margin: '0 10px' }}>
          {marks.map(function (m) { const p = (m.value - min) / (max - min) * 100; return <span key={m.value} style={{ position: 'absolute', left: p + '%', transform: 'translateX(' + (p === 0 ? '-10%' : p === 100 ? '-90%' : '-50%') + ')', fontSize: 12, lineHeight: '16px', color: m.value === val ? 'var(--ink-1)' : 'var(--ink-3)', fontWeight: m.value === val ? 700 : 400, whiteSpace: 'nowrap' }}>{m.label}</span>; })}
        </div>
      ) : null}
    </div>
  );
}
