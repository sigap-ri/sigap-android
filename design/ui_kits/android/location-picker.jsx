function LocationPicker({ category = 'flood', offline = false, onMoved }) {
  const { MapPin, AccuracyChip, IconButton, Icon } = window.SIGAPRIDesignSystem_796cd8;
  const W = 328, H = 208, C = { x: W / 2, y: H / 2 }, R = 78;
  const [pos, setPos] = React.useState(C);
  const drag = React.useRef(null);
  const box = React.useRef(null);
  const clamp = (x, y) => { const dx = x - C.x, dy = y - C.y, d = Math.hypot(dx, dy); return d <= R ? { x, y } : { x: C.x + dx / d * R, y: C.y + dy / d * R }; };
  const move = e => { if (!drag.current) return; const r = box.current.getBoundingClientRect(); const s = r.width / W; const p = clamp((e.clientX - r.left) / s, (e.clientY - r.top) / s + 28); setPos(p); if (onMoved) onMoved(Math.round(Math.hypot(p.x - C.x, p.y - C.y) / R * 100)); };
  const lbl = { fontFamily: 'Plus Jakarta Sans, sans-serif', fontSize: 9.5, fontWeight: 600, fill: 'var(--map-label)' };
  const p = offline ? C : pos;
  return (
    <div ref={box} onPointerMove={move} onPointerUp={() => { drag.current = null; }} onPointerLeave={() => { drag.current = null; }}
      style={{ position: 'relative', width: W, height: H, borderRadius: 16, overflow: 'hidden', background: 'var(--map-land)', touchAction: 'none', border: '1px solid var(--line)', boxSizing: 'border-box' }}>
      <svg viewBox={'0 0 ' + W + ' ' + H} width={W} height={H} style={{ position: 'absolute', inset: 0, filter: offline ? 'grayscale(.8) opacity(.75)' : 'none' }}>
        <defs><pattern id="lp-blk" width="30" height="26" patternUnits="userSpaceOnUse"><rect x="3" y="3" width="24" height="20" rx="3" fill="var(--map-block)"></rect></pattern></defs>
        <rect width={W} height={H} fill="url(#lp-blk)"></rect>
        {['M40 0 L46 208', 'M250 0 L262 208', 'M0 50 L328 42', 'M0 176 L328 168', 'M100 118 L96 208', 'M214 0 L210 118'].map((d, i) => <path key={i} d={d} stroke="var(--map-road)" strokeWidth="5" fill="none"></path>)}
        <path d="M150 0 C156 70 170 140 174 208" stroke="var(--map-road-casing)" strokeWidth="14" fill="none"></path>
        <path d="M150 0 C156 70 170 140 174 208" stroke="var(--map-road)" strokeWidth="11" fill="none"></path>
        <path d="M0 122 C120 116 220 120 328 112" stroke="var(--map-road-casing)" strokeWidth="12" fill="none"></path>
        <path d="M0 122 C120 116 220 120 328 112" stroke="var(--map-road)" strokeWidth="9" fill="none"></path>
        <text style={lbl} transform="translate(149 36) rotate(84)">Jl. Kemanggisan Raya</text>
        <text style={lbl} x="210" y="110">Jl. Kemanggisan Ilir</text>
        {!offline ? <circle cx={C.x} cy={C.y} r={R} fill="color-mix(in srgb, var(--brand-800) 8%, transparent)" stroke="var(--brand-600)" strokeWidth="1.5" strokeDasharray="5 4"></circle> : null}
        <circle cx={C.x} cy={C.y} r={offline ? 30 : 12} fill="color-mix(in srgb, var(--user-location) 18%, transparent)"></circle>
        <circle cx={C.x} cy={C.y} r="6" fill="var(--user-location)" stroke="var(--pin-ring)" strokeWidth="2.5"></circle>
      </svg>
      <div style={{ position: 'absolute', left: p.x, top: p.y, width: 0, height: 0 }}>
        <div onPointerDown={e => { if (offline) return; drag.current = true; e.currentTarget.setPointerCapture && e.currentTarget.setPointerCapture(e.pointerId); }}
          style={{ position: 'absolute', left: -24, top: -51, width: 48, height: 52, cursor: offline ? 'default' : 'grab', zIndex: 2 }}>
          <div style={{ pointerEvents: 'none' }}><MapPin category={category} status="active" label={null} /></div>
        </div>
      </div>
      <div style={{ position: 'absolute', left: 8, top: 8, display: 'flex', gap: 6 }}>
        <AccuracyChip meters={offline ? 40 : 15} />
      </div>
      {offline ? (
        <span style={{ position: 'absolute', left: 8, bottom: 8, display: 'inline-flex', alignItems: 'center', gap: 4, height: 26, padding: '0 10px 0 7px', borderRadius: 999, background: 'var(--white)', boxShadow: 'var(--elev-1)', font: 'var(--type-label-m)', color: 'var(--ink-2)' }}><Icon name="lock" size={14} />Pin terkunci saat offline</span>
      ) : (
        <span style={{ position: 'absolute', left: 8, bottom: 8, display: 'inline-flex', alignItems: 'center', gap: 4, height: 26, padding: '0 10px 0 7px', borderRadius: 999, background: 'var(--white)', boxShadow: 'var(--elev-1)', font: 'var(--type-label-m)', color: 'var(--ink-2)' }}><Icon name="open_with" size={14} />Geser pin · batas 150 m</span>
      )}
      <OsmAttribution style={{ right: 8, top: 9 }} />
      {!offline ? <div style={{ position: 'absolute', right: 6, bottom: 6 }}><IconButton icon="my_location" label="Kembali ke lokasiku" variant="surface" onClick={() => { setPos(C); if (onMoved) onMoved(0); }} /></div> : null}
    </div>
  );
}
Object.assign(window, { LocationPicker });
