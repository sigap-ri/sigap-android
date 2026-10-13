function Phone5({ initial }) {
  const [stack, setStack] = React.useState([initial]);
  const route = stack[stack.length - 1];
  const push = r => setStack(s => s.concat([r]));
  const back = stack.length > 1 ? () => setStack(s => s.slice(0, -1)) : undefined;
  const tab = k => {
    if (k === 'home') push({ screen: 'home' });
    else if (k === 'reports') push({ screen: 'reports-empty' });
    else if (k === 'watch') push({ screen: 'areas' });
    else push({ screen: 'profile' });
  };
  switch (route.screen) {
    case 'profile': return <ProfileScreen onTab={tab} onOpen={k => push({ screen: k })} />;
    case 'history': return <HistoryScreen onBack={back} onOpen={() => push({ screen: 'detail' })} />;
    case 'camera': return <CameraScreen onCancel={back} onCaptured={back} />;
    case 'viewer': return <PhotoViewer index={route.index || 0} onClose={back} />;
    case 'search': return <SearchScreen query={route.query} onBack={back} onPick={() => push({ screen: 'detail' })} />;
    case 'reports-empty': return <MyReportsEmpty onTab={tab} onReport={() => push({ screen: 'form' })} />;
    case 'areas-empty': return <WatchAreasEmpty onTab={tab} onAdd={() => push({ screen: 'areas' })} />;
    case 'notifs-empty': return <NotificationsEmpty onBack={back} onAreas={() => push({ screen: 'notif-settings' })} />;
    case 'denied': return <PermissionDeniedScreen kind={route.kind} onBack={back} onContinue={() => push({ screen: 'home' })} />;
    case 'areas': return <WatchAreasScreen onTab={tab} />;
    case 'notif-settings': return <NotifSettingsScreen onBack={back} onAreas={() => push({ screen: 'areas' })} />;
    case 'privacy': return <PrivacySettingsScreen onBack={back} />;
    case 'form': return <ReportForm onClose={back || (() => {})} onCamera={() => push({ screen: 'camera' })} onSubmit={() => push({ screen: 'reports' })} />;
    case 'reports': return <MyReports onTab={tab} />;
    case 'detail': return <DetailScreen onBack={back} onOpenMedia={i => push({ screen: 'viewer', index: i })} />;
    default: return <HomeScreen onTab={tab} onSearch={() => push({ screen: 'search' })} onBell={() => push({ screen: 'notifs-empty' })} onOpenIncident={() => push({ screen: 'detail' })} />;
  }
}

function Board5() {
  const { Logo } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <div style={{ padding: 40, display: 'flex', flexDirection: 'column', gap: 48, width: 'max-content' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
        <Logo height={32} />
        <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)' }}>Android · 360×800 dp · Tahap 5 — layar pelengkap · <a href="index.html">Prototipe lengkap</a> · <a href="tahap-1.html">Papan 1</a> · <a href="tahap-2.html">2</a> · <a href="tahap-3.html">3</a> · <a href="tahap-4.html">4</a> · <a href="tahap-6.html">6</a> · <a href="tahap-7.html">7</a></span>
      </div>
      <BoardRow title="Profil & riwayat">
        <Artboard n="45" title="Profil" note="Tab keempat · identitas, kontribusi, pengaturan"><Phone5 initial={{ screen: 'profile' }} /></Artboard>
        <Artboard n="46" title="Riwayat kejadian" note="Kejadian selesai · filter kategori & laporan saya"><Phone5 initial={{ screen: 'history' }} /></Artboard>
      </BoardRow>
      <BoardRow title="Media & pencarian">
        <Artboard n="47" title="Kamera" note="Foto / video 30 detik · pengingat privasi"><Phone5 initial={{ screen: 'camera' }} /></Artboard>
        <Artboard n="48" title="Penampil foto" note="Konten sensitif tetap ditutup sampai diketuk"><Phone5 initial={{ screen: 'viewer' }} /></Artboard>
        <Artboard n="49" title="Pencarian — awal" note="Pencarian terakhir · pintasan area"><Phone5 initial={{ screen: 'search' }} /></Artboard>
        <Artboard n="50" title="Hasil pencarian" note="Menandai kejadian yang sedang berlangsung"><Phone5 initial={{ screen: 'search', query: 'Jatinegara' }} /></Artboard>
        <Artboard n="51" title="Pencarian — tanpa hasil" note="Arahkan memilih titik di peta"><Phone5 initial={{ screen: 'search', query: 'Bandung' }} /></Artboard>
      </BoardRow>
      <BoardRow title="State kosong & izin ditolak">
        <Artboard n="52" title="Laporan Saya — kosong" note="Menyebut laporan tetap bisa saat offline"><Phone5 initial={{ screen: 'reports-empty' }} /></Artboard>
        <Artboard n="53" title="Area Pantau — kosong" note="Lingkaran contoh di peta"><Phone5 initial={{ screen: 'areas-empty' }} /></Artboard>
        <Artboard n="54" title="Notifikasi — kosong" note="Menjelaskan sumber notifikasi"><Phone5 initial={{ screen: 'notifs-empty' }} /></Artboard>
        <Artboard n="55" title="Izin lokasi ditolak" note="Apa yang tetap bisa vs tidak tersedia"><Phone5 initial={{ screen: 'denied', kind: 'location' }} /></Artboard>
        <Artboard n="56" title="Izin kamera ditolak" note="Alternatif: galeri atau teks saja"><Phone5 initial={{ screen: 'denied', kind: 'camera' }} /></Artboard>
      </BoardRow>
    </div>
  );
}
Object.assign(window, { Phone5, Board5 });
const __sigapT5Root = document.body && document.body.getAttribute('data-sigap-board') === 't5' ? document.getElementById('root') : null;
if (__sigapT5Root) ReactDOM.createRoot(__sigapT5Root).render(<Board5 />);
