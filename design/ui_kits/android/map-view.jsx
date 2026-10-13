function MapCanvas({ muted = false, children }) {
  const lbl = { fontFamily: 'Plus Jakarta Sans, sans-serif', fontSize: 9.5, fontWeight: 600, fill: 'var(--map-label)' };
  const area = { fontFamily: 'Plus Jakarta Sans, sans-serif', fontSize: 9, fontWeight: 700, letterSpacing: 1.4, fill: 'var(--map-label)' };
  const major = [
    ['mj-jb', 'M168 0 C160 110 180 190 150 280 C128 350 112 460 96 800', 'Jl. Jatinegara Barat', '14%'],
    ['mj-ot', 'M262 0 C266 160 286 330 300 480 C308 600 312 700 316 800', 'Jl. Otista Raya', '22%'],
    ['mj-km', 'M0 236 C100 226 200 250 360 240', 'Jl. Kampung Melayu Besar', '52%'],
    ['mj-cs', 'M0 108 C120 118 240 94 360 102', 'Jl. Abdullah Syafei', '8%'],
  ];
  const minor = ['M40 0 C44 200 36 400 30 800', 'M0 380 C120 372 240 368 360 356', 'M0 520 C120 510 240 500 360 470', 'M100 108 L112 236', 'M224 240 L232 368', 'M0 300 L150 290', 'M300 236 L360 232', 'M60 380 L50 520', 'M330 0 L346 800', 'M210 108 L206 0'];
  return (
    <div style={{ position: 'absolute', inset: 0, overflow: 'hidden', background: 'var(--map-land)' }}>
      <svg viewBox="0 0 360 800" width="360" height="800" style={{ position: 'absolute', inset: 0, filter: muted ? 'grayscale(.8) opacity(.7)' : 'none' }}>
        <defs><pattern id="sg-blk" width="34" height="30" patternUnits="userSpaceOnUse"><rect x="3" y="3" width="28" height="24" rx="3" fill="var(--map-block)"></rect></pattern></defs>
        <rect width="360" height="800" fill="url(#sg-blk)"></rect>
        <path d="M296 118 L352 116 L354 176 L300 180Z" fill="var(--map-park)"></path>
        <path d="M60 560 L140 550 L150 630 L70 640Z" fill="var(--map-park)"></path>
        <path id="sg-river" d="M222 0 C212 90 248 140 214 200 C182 256 128 262 142 334 C156 404 214 420 188 506 C164 586 104 628 122 800" stroke="var(--map-water)" strokeWidth="16" fill="none"></path>
        {minor.map((d, i) => <path key={i} d={d} stroke="var(--map-road)" strokeWidth="4.5" fill="none"></path>)}
        {major.map(m => <path key={m[0] + 'c'} d={m[1]} stroke="var(--map-road-casing)" strokeWidth="13" fill="none"></path>)}
        {major.map(m => <path key={m[0]} id={m[0]} d={m[1]} stroke="var(--map-road)" strokeWidth="10.5" fill="none"></path>)}
        {major.map(m => <text key={m[0] + 't'} style={lbl} dy="3.2"><textPath href={'#' + m[0]} startOffset={m[3]}>{m[2]}</textPath></text>)}
        <text style={{ ...lbl, fill: 'var(--map-label)', fontStyle: 'italic' }} dy="3"><textPath href="#sg-river" startOffset="44%">Kali Ciliwung</textPath></text>
        <text x="40" y="350" style={area}>KAMPUNG MELAYU</text>
        <text x="228" y="290" style={area}>BIDARA CINA</text>
        <text x="16" y="140" style={area}>PALMERIAM</text>
        <text x="218" y="410" style={area}>BALI MESTER</text>
        <text x="240" y="560" style={area}>CIPINANG</text>
      </svg>
      {children}
    </div>
  );
}

function UserDot({ x, y }) {
  return (
    <div aria-label="Lokasimu" style={{ position: 'absolute', left: x - 22, top: y - 22, width: 44, height: 44, borderRadius: '50%', background: 'color-mix(in srgb, var(--user-location) 18%, transparent)', display: 'flex', alignItems: 'center', justifyContent: 'center', pointerEvents: 'none' }}>
      <div style={{ width: 16, height: 16, borderRadius: '50%', background: 'var(--user-location)', border: '3px solid var(--pin-ring)', boxShadow: 'var(--elev-2)' }}></div>
    </div>
  );
}
function OsmAttribution({ style }) {
  return (
    <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener"
      style={{ position: 'absolute', zIndex: 3, minHeight: 24, display: 'inline-flex', alignItems: 'center', padding: '0 6px', borderRadius: 4, background: 'color-mix(in srgb, var(--white) 86%, transparent)', color: 'var(--ink-2)', font: '400 12px/16px var(--font-sans)', textDecoration: 'none', whiteSpace: 'nowrap', ...style }}>
      © OpenStreetMap
    </a>
  );
}
Object.assign(window, { MapCanvas, UserDot, OsmAttribution });
