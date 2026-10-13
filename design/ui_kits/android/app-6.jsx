function Phone6({ initial }) {
  const [stack, setStack] = React.useState([initial]);
  const route = stack[stack.length - 1];
  const push = r => setStack(s => s.concat([r]));
  const replace = r => setStack(s => s.slice(0, -1).concat([r]));
  const back = stack.length > 1 ? () => setStack(s => s.slice(0, -1)) : undefined;
  switch (route.screen) {
    case 'help': return <HelpScreen onBack={back} onRules={() => push({ screen: 'rules' })} />;
    case 'rules': return <RulesScreen onBack={back} onPrivacy={() => push({ screen: 'privacy-policy' })} />;
    case 'privacy-policy': return <PrivacyScreen onBack={back} onHelp={() => push({ screen: 'help' })} />;
    case 'agency-apply': return <AgencyApplyScreen startStep={route.step || 0} onClose={back || (() => {})} onSubmitted={() => replace({ screen: 'agency-pending' })} />;
    case 'agency-pending': return <AgencyPendingScreen onClose={back || (() => {})} onHelp={() => push({ screen: 'help' })} />;
    case 'privacy': return <PrivacySettingsScreen onBack={back} />;
    case 'areas': return <WatchAreasScreen />;
    case 'notif-settings': return <NotifSettingsScreen onBack={back} onAreas={() => push({ screen: 'areas' })} />;
    case 'history': return <HistoryScreen onBack={back} onOpen={() => push({ screen: 'detail' })} />;
    case 'detail': return <DetailScreen onBack={back} />;
    default: return <ProfileScreen onTab={() => {}} onOpen={k => push({ screen: k })} />;
  }
}

function Board6() {
  const { Logo } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <div style={{ padding: 40, display: 'flex', flexDirection: 'column', gap: 48, width: 'max-content' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
        <Logo height={32} />
        <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)' }}>Android · 360×800 dp · Tahap 6 — bantuan, aturan, privasi, akun instansi · <a href="index.html">Prototipe lengkap</a> · <a href="tahap-1.html">Papan 1</a> · <a href="tahap-2.html">2</a> · <a href="tahap-3.html">3</a> · <a href="tahap-4.html">4</a> · <a href="tahap-5.html">5</a> · <a href="tahap-7.html">7</a></span>
      </div>
      <BoardRow title="Bantuan, aturan, privasi">
        <Artboard n="57" title="Profil — baris Tentang aktif" note="Semua baris kini punya layar"><Phone6 initial={{ screen: 'profile' }} /></Artboard>
        <Artboard n="58" title="Cara SIGAP RI bekerja" note="Alur laporan, arti status, tiga sumber, FAQ"><Phone6 initial={{ screen: 'help' }} /></Artboard>
        <Artboard n="59" title="Aturan komunitas" note="Yang berguna, yang dilarang, akibatnya"><Phone6 initial={{ screen: 'rules' }} /></Artboard>
        <Artboard n="60" title="Kebijakan privasi" note="Data, masa simpan, hak pengguna"><Phone6 initial={{ screen: 'privacy-policy' }} /></Artboard>
      </BoardRow>
      <BoardRow title="Pengajuan akun instansi">
        <Artboard n="61" title="Langkah 1 — instansi & kewenangan" note="Kewenangan membatasi kategori"><Phone6 initial={{ screen: 'agency-apply', step: 0 }} /></Artboard>
        <Artboard n="62" title="Langkah 2 — bukti kepegawaian" note="Email dinas, NIP, surat tugas"><Phone6 initial={{ screen: 'agency-apply', step: 1 }} /></Artboard>
        <Artboard n="63" title="Langkah 3 — periksa & kirim" note="Ringkasan + pernyataan kebenaran data"><Phone6 initial={{ screen: 'agency-apply', step: 2 }} /></Artboard>
        <Artboard n="64" title="Pengajuan diperiksa" note="Tetap bisa dipakai sebagai warga"><Phone6 initial={{ screen: 'agency-pending' }} /></Artboard>
      </BoardRow>
    </div>
  );
}
Object.assign(window, { Phone6, Board6 });
const __sigapT6Root = document.body && document.body.getAttribute('data-sigap-board') === 't6' ? document.getElementById('root') : null;
if (__sigapT6Root) ReactDOM.createRoot(__sigapT6Root).render(<Board6 />);
