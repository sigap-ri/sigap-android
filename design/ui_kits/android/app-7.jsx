function Phone7({ initial }) {
  const [stack, setStack] = React.useState([initial]);
  const route = stack[stack.length - 1];
  const push = r => setStack(s => s.concat([r]));
  const back = stack.length > 1 ? () => setStack(s => s.slice(0, -1)) : undefined;
  const T7 = window.SIGAP_T7;
  switch (route.screen) {
    case 'feed': return <FeedScreen onMode={() => push({ screen: 'home' })} onOpenIncident={() => push({ screen: 'detail' })} onComment={() => push({ screen: 'detail', focus: true })} onTab={() => {}} />;
    case 'home': return <HomeScreen onMode={() => push({ screen: 'feed' })} onOpenIncident={() => push({ screen: 'detail' })} />;
    case 'reports': return <MyReports onTab={() => {}} />;
    default: return <DetailScreen data={route.data} focusComments={route.focus} inconsistency={route.inconsistency} adjustment={route.adjustment} initialSheet={route.sheet} onBack={back} />;
  }
}

function Board7() {
  const { Logo } = window.SIGAPRIDesignSystem_796cd8;
  const T4 = window.SIGAP_T4, T7 = window.SIGAP_T7;
  return (
    <div style={{ padding: 40, display: 'flex', flexDirection: 'column', gap: 48, width: 'max-content' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
        <Logo height={32} />
        <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)' }}>Android · 360×800 dp · Tahap 7 — penyesuaian dengan dokumen System Flow · <a href="index.html">Prototipe lengkap</a> · <a href="tahap-1.html">Papan 1</a> · <a href="tahap-2.html">2</a> · <a href="tahap-3.html">3</a> · <a href="tahap-4.html">4</a> · <a href="tahap-5.html">5</a> · <a href="tahap-6.html">6</a></span>
      </div>
      <BoardRow title="Feed (forum) — fitur Core yang belum ada">
        <Artboard n="65" title="Beranda Feed" note="Satu kartu per kejadian · ringkasan AI + bukti + aksi"><Phone7 initial={{ screen: 'feed' }} /></Artboard>
        <Artboard n="66" title="Beranda Peta + pengalih" note="Peta dan Feed dalam satu tab"><Phone7 initial={{ screen: 'home' }} /></Artboard>
      </BoardRow>
      <BoardRow title="Komentar, inkonsistensi, koreksi kategori">
        <Artboard n="67" title="Komentar kejadian" note="Terpisah dari laporan · urut “paling membantu”"><Phone7 initial={{ screen: 'detail', focus: true }} /></Artboard>
        <Artboard n="68" title="Laporan belum sejalan" note="Penanda netral di level kejadian, bukan per orang"><Phone7 initial={{ screen: 'detail', data: T4.detailFire, inconsistency: T7.inconsistency }} /></Artboard>
        <Artboard n="69" title="Kategori disesuaikan sistem" note="Tag hanya input · warga bisa mengoreksi"><Phone7 initial={{ screen: 'detail', adjustment: T7.adjustment }} /></Artboard>
        <Artboard n="70" title="Koreksi kategori" note="Sheet masukan kategori yang benar"><Phone7 initial={{ screen: 'detail', adjustment: T7.adjustment, sheet: 'category' }} /></Artboard>
        <Artboard n="71" title="Laporan Saya + penyesuaian" note="Catatan sistem menempel di laporan terkait"><Phone7 initial={{ screen: 'reports' }} /></Artboard>
      </BoardRow>
    </div>
  );
}
Object.assign(window, { Phone7, Board7 });
const __sigapT7Root = document.body && document.body.getAttribute('data-sigap-board') === 't7' ? document.getElementById('root') : null;
if (__sigapT7Root) ReactDOM.createRoot(__sigapT7Root).render(<Board7 />);
