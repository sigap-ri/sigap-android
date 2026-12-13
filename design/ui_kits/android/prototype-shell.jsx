const TAB_ROUTE = { home: 'home', reports: 'reports', watch: 'areas', profile: 'profile' };

function RailItem({ item, index, active, onClick }) {
  return (
    <button type="button" onClick={onClick} aria-current={active ? 'true' : undefined}
      style={{ width: '100%', minHeight: 44, display: 'flex', gap: 10, alignItems: 'flex-start', padding: '8px 10px', border: 0, borderRadius: 10, background: active ? 'var(--brand-800)' : 'transparent', color: active ? 'var(--on-action)' : 'var(--ink-1)', textAlign: 'left', cursor: 'pointer', fontFamily: 'var(--font-sans)' }}>
      <span style={{ width: 22, flexShrink: 0, font: 'var(--type-label-m)', color: active ? 'var(--brand-200)' : 'var(--ink-3)', paddingTop: 2 }}>{String(index + 1).padStart(2, '0')}</span>
      <span style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 1 }}>
        <span style={{ font: 'var(--type-label-l)' }}>{item.label}</span>
        <span style={{ font: 'var(--type-body-s)', color: active ? 'var(--brand-200)' : 'var(--ink-3)', textWrap: 'pretty' }}>{item.note}</span>
      </span>
    </button>
  );
}

function Prototype() {
  const { Logo, Icon, Button, IconButton } = window.SIGAPRIDesignSystem_796cd8;
  const [stack, setStack] = React.useState(['onboard-1']);
  const [dark, setDark] = React.useState(false);
  const [zoom, setZoom] = React.useState(1);
  const route = stack[stack.length - 1];
  const idx = FLAT.findIndex(i => i.id === route);
  const current = FLAT[idx] || { label: 'Layar', note: '', flow: '' };
  const nav = {
    push: id => setStack(s => s.concat([id])),
    back: stack.length > 1 ? () => setStack(s => s.slice(0, -1)) : undefined,
    tab: k => setStack(s => s.concat([TAB_ROUTE[k] || 'home']))
  };
  const open = id => setStack([id]);
  const step = d => { const n = Math.min(FLAT.length - 1, Math.max(0, (idx < 0 ? 0 : idx) + d)); open(FLAT[n].id); };
  const railRef = React.useRef(null);
  React.useEffect(() => {
    const r = railRef.current;
    const el = r && r.querySelector('[aria-current="true"]');
    if (el) r.scrollTop += el.getBoundingClientRect().top - r.getBoundingClientRect().top - 12;
  }, [route]);
  return (
    <div style={{ display: 'flex', gap: 24, alignItems: 'stretch', padding: 24, minHeight: '100vh', boxSizing: 'border-box', flexWrap: 'wrap' }}>
      <aside style={{ width: 288, flexShrink: 0, display: 'flex', flexDirection: 'column', gap: 12, maxHeight: 'calc(100vh - 48px)', position: 'sticky', top: 24 }}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          <Logo height={28} />
          <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Prototipe lengkap · Android 360×800 dp · {FLAT.length} layar. Ketuk daftar untuk membuka, atau pakai Sebelumnya/Berikutnya untuk menelusuri berurutan.</span>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', font: 'var(--type-body-s)' }}>
            <a href="tahap-1.html">Papan 1</a><a href="tahap-2.html">2</a><a href="tahap-3.html">3</a><a href="tahap-4.html">4</a><a href="tahap-5.html">5</a><a href="tahap-6.html">6</a><a href="tahap-7.html">7</a>
          </div>
        </div>
        <div ref={railRef} style={{ flex: 1, minHeight: 0, overflowY: 'auto', background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: 8 }}>
          {FLOWS.map(g => (
            <section key={g.flow} style={{ marginBottom: 6 }}>
              <h3 style={{ margin: 0, padding: '10px 10px 6px', font: 'var(--type-label-m)', color: 'var(--ink-3)', textTransform: 'uppercase', letterSpacing: '.06em' }}>{g.flow}</h3>
              {g.items.map(it => <RailItem key={it.id} item={it} index={FLAT.findIndex(x => x.id === it.id)} active={it.id === route} onClick={() => open(it.id)} />)}
            </section>
          ))}
        </div>
      </aside>
      <main style={{ flex: 1, minWidth: 360, display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 14 }}>
        <div style={{ width: '100%', maxWidth: 560, display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          <div style={{ flex: 1, minWidth: 180, display: 'flex', flexDirection: 'column', gap: 2 }}>
            <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>{current.flow + ' · ' + String(idx + 1).padStart(2, '0') + ' dari ' + FLAT.length}</span>
            <span style={{ font: 'var(--type-title-m)', color: 'var(--ink-1)' }}>{current.label}</span>
          </div>
          <div style={{ display: 'flex', gap: 4, alignItems: 'center' }}>
            <IconButton icon="undo" label="Kembali satu langkah di dalam aplikasi" variant="outlined" disabled={!nav.back} onClick={nav.back || (() => {})} />
            <IconButton icon={dark ? 'light_mode' : 'dark_mode'} label={dark ? 'Mode terang' : 'Mode gelap'} variant={dark ? 'tonal' : 'outlined'} onClick={() => setDark(d => !d)} />
            <IconButton icon="format_size" label={zoom === 1 ? 'Ukuran tampilan 130%' : 'Ukuran tampilan normal'} variant={zoom === 1 ? 'outlined' : 'tonal'} onClick={() => setZoom(z => z === 1 ? 1.3 : 1)} />
          </div>
        </div>
        <div style={{ position: 'relative', width: 360, height: 800, flexShrink: 0, overflow: 'hidden', background: 'var(--white)', boxShadow: '0 1px 3px rgba(19,41,75,.14), 0 12px 32px rgba(19,41,75,.10)' }}
          {...(dark ? { 'data-theme': 'dark' } : {})}>
          {zoom === 1 ? renderRoute(route, nav) : <div style={{ width: 277, height: 615, zoom: 1.3 }}>{renderRoute(route, nav)}</div>}
        </div>
        <div style={{ width: '100%', maxWidth: 560, display: 'flex', gap: 8, alignItems: 'center' }}>
          <Button variant="secondary" icon="chevron_left" disabled={idx <= 0} onClick={() => step(-1)}>Sebelumnya</Button>
          <span style={{ flex: 1 }}></span>
          <Button trailingIcon="chevron_right" disabled={idx >= FLAT.length - 1} onClick={() => step(1)}>Berikutnya</Button>
        </div>
        <span style={{ maxWidth: 520, font: 'var(--type-body-s)', color: 'var(--ink-3)', textAlign: 'center', textWrap: 'pretty' }}>
          {current.note + ' · Setiap layar bisa diklik langsung. Tombol kembali di dalam aplikasi berfungsi; “Kembali satu langkah” di atas untuk keluar dari layar yang dibuka dari layar lain.'}
        </span>
      </main>
    </div>
  );
}
const __protoRoot = document.body && document.body.getAttribute('data-sigap-board') === 'proto' ? document.getElementById('root') : null;
if (__protoRoot) ReactDOM.createRoot(__protoRoot).render(<Prototype />);
Object.assign(window, { Prototype });
