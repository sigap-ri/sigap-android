function Phone4({ initial }) {
  const [stack, setStack] = React.useState([initial]);
  const route = stack[stack.length - 1];
  const push = r => setStack(s => s.concat([r]));
  const back = stack.length > 1 ? () => setStack(s => s.slice(0, -1)) : undefined;
  const T3 = window.SIGAP_T3, T4 = window.SIGAP_T4;
  switch (route.screen) {
    case 'detail': return <DetailScreen data={route.data} tip={route.tip} initialSheet={route.sheet} onBack={back} />;
    case 'officer': return <OfficerFlow start={route.start} officer={route.officer} data={route.data} />;
    case 'home': return <HomeScreen dense={route.dense} initialSheet={route.sheet} onSafety={() => push({ screen: 'safety' })} onBell={() => push({ screen: 'notif-settings' })} onOpenIncident={() => push({ screen: 'detail' })} />;
    case 'safety': return <SafetyFlow />;
    case 'notif-settings': return <NotifSettingsScreen onBack={back} onAreas={() => push({ screen: 'areas' })} />;
    case 'privacy': return <PrivacySettingsScreen onBack={back} />;
    case 'areas': return <WatchAreasScreen />;
    case 'form': return <ReportForm startCategory={route.category} onSubmit={() => push({ screen: 'home' })} onClose={back || (() => {})} />;
    default: return null;
  }
}

function Board4() {
  const { Logo, Icon } = window.SIGAPRIDesignSystem_796cd8;
  const T4 = window.SIGAP_T4;
  const dark = el => <div data-theme="dark" style={{ background: 'var(--paper)' }}>{el}</div>;
  return (
    <div style={{ padding: 40, display: 'flex', flexDirection: 'column', gap: 48, width: 'max-content' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
        <Logo height={32} />
        <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)' }}>Android · 360×800 dp · Tahap 4 — perbaikan hasil evaluasi UX · <a href="index.html">Prototipe lengkap</a> · <a href="tahap-1.html">Papan 1</a> · <a href="tahap-2.html">2</a> · <a href="tahap-3.html">3</a> · <a href="tahap-5.html">5</a> · <a href="tahap-6.html">6</a> · <a href="tahap-7.html">7</a></span>
      </div>
      <BoardRow title="Prioritas tinggi — kejelasan tindakan, koreksi, jejak perubahan">
        <Artboard n="31" title="Detail — baris tindakan" note="Imbauan instansi di atas · petunjuk cara membaca"><Phone4 initial={{ screen: 'detail', tip: true }} /></Artboard>
        <Artboard n="32" title="Koreksi penggabungan" note="Warga: “Bukan kejadian yang sama?”"><Phone4 initial={{ screen: 'detail', data: window.SIGAP_T3.detailMerged, sheet: 'merge' }} /></Artboard>
        <Artboard n="33" title="Lapor penyalahgunaan" note="Per laporan warga · moderasi 1×24 jam"><Phone4 initial={{ screen: 'detail', sheet: 'abuse' }} /></Artboard>
        <Artboard n="34" title="Petugas — pisahkan laporan" note="Masuk ke Riwayat perubahan"><Phone4 initial={{ screen: 'officer', start: 'split' }} /></Artboard>
        <Artboard n="35" title="Petugas — di luar kewenangan" note="BPBD tidak bisa ubah status kebakaran"><Phone4 initial={{ screen: 'officer', start: 'detail', data: T4.detailFire }} /></Artboard>
      </BoardRow>
      <BoardRow title="Peta, daftar, dan keselamatan">
        <Artboard n="36" title="Peta padat + cluster" note="Ketuk cluster untuk memisah pin"><Phone4 initial={{ screen: 'home', dense: true }} /></Artboard>
        <Artboard n="37" title="Daftar penuh" note="Sheet 3 tinggi: peek / setengah / penuh"><Phone4 initial={{ screen: 'home', sheet: 'full' }} /></Artboard>
        <Artboard n="38" title="Kabari orang terdekat" note="“Saya aman” lewat aplikasi pesan sendiri"><Phone4 initial={{ screen: 'safety' }} /></Artboard>
        <Artboard n="39" title="Pengaturan notifikasi" note="Per jenis · jam senyap · jarak"><Phone4 initial={{ screen: 'notif-settings' }} /></Artboard>
        <Artboard n="40" title="Privasi & konten" note="Konten sensitif · anonim · Wi-Fi"><Phone4 initial={{ screen: 'privacy' }} /></Artboard>
      </BoardRow>
      <BoardRow title="Kategori Lainnya, mode gelap, ukuran tampilan">
        <Artboard n="41" title="Lapor — kategori Lainnya" note="Subtipe wajib · perkiraan ukuran media"><Phone4 initial={{ screen: 'form', category: 'other' }} /></Artboard>
        <Artboard n="42" title="Mode gelap — Beranda" note="Token dipetakan ulang, komponen sama">{dark(<Phone4 initial={{ screen: 'home' }} />)}</Artboard>
        <Artboard n="43" title="Mode gelap — Detail" note="Belum diuji ke pengguna">{dark(<Phone4 initial={{ screen: 'detail' }} />)}</Artboard>
        <Artboard n="44" title="Ukuran tampilan 130%" note="Display size Android · bukan simulasi font scale">
          <div style={{ width: 360, height: 800, overflow: 'hidden' }}>
            <div style={{ width: 277, height: 615, zoom: 1.3 }}><Phone4 initial={{ screen: 'detail' }} /></div>
          </div>
        </Artboard>
      </BoardRow>
    </div>
  );
}
Object.assign(window, { Phone4, Board4 });
const __sigapT4Root = document.body && document.body.getAttribute('data-sigap-board') === 't4' ? document.getElementById('root') : null;
if (__sigapT4Root) ReactDOM.createRoot(__sigapT4Root).render(<Board4 />);
