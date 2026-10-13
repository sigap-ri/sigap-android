function Phone2({ initial }) {
  const [route, setRoute] = React.useState(initial);
  const reset = () => setRoute(initial);
  if (route.screen === 'form') return <ReportForm offline={route.offline} fullLength={route.full} onSubmit={() => setRoute({ screen: 'saved' })} onClose={reset} />;
  if (route.screen === 'saved') return <ReportSaved onMyReports={() => setRoute({ screen: 'reports' })} onClose={reset} />;
  if (route.screen === 'reports') return <MyReports onTab={() => {}} />;
  return <PermissionFlow start={route.kind} />;
}

function Board2() {
  const { Logo } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <div style={{ padding: 40, display: 'flex', flexDirection: 'column', gap: 28, width: 'max-content' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
        <Logo height={32} />
        <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)' }}>Android · 360×800 dp · Tahap 2 — flow Lapor & Laporan Saya · <a href="index.html">Prototipe lengkap</a> · <a href="tahap-1.html">Papan 1</a> · <a href="tahap-3.html">3</a> · <a href="tahap-4.html">4</a> · <a href="tahap-5.html">5</a> · <a href="tahap-6.html">6</a> · <a href="tahap-7.html">7</a></span>
      </div>
      <div style={{ display: 'flex', gap: 40, alignItems: 'flex-start' }}>
        <Artboard n="06" title="Form Lapor" note="Pin bisa digeser dalam lingkaran 150 m"><Phone2 initial={{ screen: 'form' }} /></Artboard>
        <Artboard n="07" title="Form Lapor — Offline" note="Pin terkunci ke GPS · tombol tetap Kirim Laporan"><Phone2 initial={{ screen: 'form', offline: true }} /></Artboard>
        <Artboard n="08" title="Laporan tersimpan" note="Submit selalu berhasil: simpan lokal dulu"><Phone2 initial={{ screen: 'saved' }} /></Artboard>
        <Artboard n="09" title="Laporan Saya" note="Status teks berurutan · upload media terpisah"><Phone2 initial={{ screen: 'reports' }} /></Artboard>
        <Artboard n="10" title="Izin lokasi" note="Penjelasan sebelum dialog sistem"><Phone2 initial={{ screen: 'perm', kind: 'location' }} /></Artboard>
        <Artboard n="11" title="Izin kamera" note="Penjelasan sebelum dialog sistem"><Phone2 initial={{ screen: 'perm', kind: 'camera' }} /></Artboard>
        <Artboard n="06b" title="Form Lapor — halaman penuh" note="Referensi seluruh isi layar 06" auto><Phone2 initial={{ screen: 'form', full: true }} /></Artboard>
      </div>
    </div>
  );
}
const __sigapt2Root = document.body && document.body.getAttribute('data-sigap-board') === 't2' ? document.getElementById('root') : null;
if (__sigapt2Root) ReactDOM.createRoot(__sigapt2Root).render(<Board2 />);
