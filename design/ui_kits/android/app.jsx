function Phone({ initial }) {
  const [route, setRoute] = React.useState(initial);
  const back = () => setRoute(initial);
  if (route.screen === 'detail') return <DetailScreen outside={route.outside} fullLength={route.full} onBack={initial.screen === 'detail' ? undefined : back} />;
  if (route.screen === 'prompt') return <StillHappeningScreen />;
  return <HomeScreen offline={route.offline} onOpenIncident={() => setRoute({ screen: 'detail' })} />;
}

function Board() {
  const { Logo } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <div style={{ padding: 40, display: 'flex', flexDirection: 'column', gap: 28, width: 'max-content' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
        <Logo height={36} />
        <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)' }}>Android · 360×800 dp · Tahap 1 — ketuk pin, daftar, chip, dan tombol untuk mencoba · <a href="index.html">Prototipe lengkap</a> · <a href="tahap-2.html">Papan 2</a> · <a href="tahap-3.html">3</a> · <a href="tahap-4.html">4</a> · <a href="tahap-5.html">5</a> · <a href="tahap-6.html">6</a> · <a href="tahap-7.html">7</a></span>
      </div>
      <div style={{ display: 'flex', gap: 40, alignItems: 'flex-start' }}>
        <Artboard n="01" title="Beranda Map" note="Satu pin per Incident · filter kategori · FAB Lapor"><Phone initial={{ screen: 'home' }} /></Artboard>
        <Artboard n="02" title="Beranda Map — Offline" note="Data cache, diurutkan menurut jarak"><Phone initial={{ screen: 'home', offline: true }} /></Artboard>
        <Artboard n="03" title="Detail Incident" note="Dalam radius · scroll di dalam frame"><Phone initial={{ screen: 'detail' }} /></Artboard>
        <Artboard n="04" title="Detail Incident — di luar radius" note="Tombol berganti menjadi Ikuti"><Phone initial={{ screen: 'detail', outside: true }} /></Artboard>
        <Artboard n="05" title="Prompt “Masih terjadi?”" note="Bottom sheet untuk Incident MONITORING"><Phone initial={{ screen: 'prompt' }} /></Artboard>
        <Artboard n="03b" title="Detail Incident — halaman penuh" note="Referensi seluruh isi layar 03" auto><Phone initial={{ screen: 'detail', full: true }} /></Artboard>
      </div>
    </div>
  );
}
const __sigapt1Root = document.body && document.body.getAttribute('data-sigap-board') === 't1' ? document.getElementById('root') : null;
if (__sigapt1Root) ReactDOM.createRoot(__sigapt1Root).render(<Board />);
