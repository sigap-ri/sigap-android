function PermThenHome() {
  const [k, setK] = React.useState('location');
  if (k === 'done') return <HomeScreen />;
  return <PermissionScreen key={k} kind={k} step={k === 'location' ? 1 : 2} onDone={() => setK(k === 'location' ? 'camera' : 'done')} />;
}

function Phone3({ initial }) {
  const [stack, setStack] = React.useState([initial]);
  const route = stack[stack.length - 1];
  const push = r => setStack(s => s.concat([r]));
  const replace = r => setStack(s => s.slice(0, -1).concat([r]));
  const back = stack.length > 1 ? () => setStack(s => s.slice(0, -1)) : undefined;
  const T = window.SIGAP_T3;
  const fromNotif = k => {
    if (k === 'merged') push({ screen: 'detail', data: T.detailMerged });
    else if (k === 'official') push({ screen: 'detail' });
    else if (k === 'area') push({ screen: 'home', selectedId: 'flood-bidara' });
    else if (k === 'slide') push({ screen: 'home', selectedId: 'slide-ciliwung' });
    else if (k === 'areas') push({ screen: 'areas' });
  };
  switch (route.screen) {
    case 'onboard': return <OnboardingScreen index={route.index} onNext={() => replace(route.index < 2 ? { screen: 'onboard', index: route.index + 1 } : { screen: 'login' })} onSkip={() => replace({ screen: 'login' })} />;
    case 'login': return <LoginPhone onSent={() => push({ screen: 'otp' })} />;
    case 'otp': return <LoginOtp onBack={back || (() => replace({ screen: 'login' }))} onCodeAccepted={() => push({ screen: 'perm' })} />;
    case 'perm': return <PermThenHome />;
    case 'areas': return <WatchAreasScreen startEditing={route.edit} />;
    case 'push': return <PushShade onOpen={fromNotif} />;
    case 'notifs': return <NotificationsScreen onBack={back} onOpen={fromNotif} onAreas={() => push({ screen: 'areas' })} />;
    case 'detail': return <DetailScreen data={route.data} onBack={back} />;
    case 'home': return <HomeScreen selectedId={route.selectedId} onBell={() => push({ screen: 'notifs' })} onOpenIncident={() => push({ screen: 'detail' })} />;
    case 'officer': return <OfficerFlow start={route.start} />;
    case 'home-state': return <HomeStateScreen state={route.state} />;
    case 'detail-state': return <DetailStateScreen state={route.state} onBack={back} />;
    default: return null;
  }
}

function BoardRow({ title, children }) {
  return (
    <section style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
      <h2 style={{ margin: 0, font: 'var(--type-headline-m)', color: 'var(--ink-1)' }}>{title}</h2>
      <div style={{ display: 'flex', gap: 40, alignItems: 'flex-start' }}>{children}</div>
    </section>
  );
}

function Board3() {
  const { Logo } = window.SIGAPRIDesignSystem_796cd8;
  const T = window.SIGAP_T3;
  return (
    <div style={{ padding: 40, display: 'flex', flexDirection: 'column', gap: 48, width: 'max-content' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 16 }}>
        <Logo height={32} />
        <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)' }}>Android · 360×800 dp · Tahap 3 · <a href="index.html">Prototipe lengkap</a> · <a href="tahap-1.html">Papan 1</a> · <a href="tahap-2.html">2</a> · <a href="tahap-4.html">4</a> · <a href="tahap-5.html">5</a> · <a href="tahap-6.html">6</a> · <a href="tahap-7.html">7</a></span>
      </div>
      <BoardRow title="Onboarding & masuk">
        <Artboard n="12" title="Onboarding 1" note="Lapor walau sinyal lemah"><Phone3 initial={{ screen: 'onboard', index: 0 }} /></Artboard>
        <Artboard n="13" title="Onboarding 2" note="Banyak laporan → satu kejadian"><Phone3 initial={{ screen: 'onboard', index: 1 }} /></Artboard>
        <Artboard n="14" title="Onboarding 3" note="Resmi, AI, dan konfirmasi warga"><Phone3 initial={{ screen: 'onboard', index: 2 }} /></Artboard>
        <Artboard n="15" title="Masuk — nomor HP" note="Prefiks +62 tetap, format otomatis"><Phone3 initial={{ screen: 'login' }} /></Artboard>
        <Artboard n="16" title="Kode OTP" note="Isi otomatis dari SMS · 000000 = kode salah"><Phone3 initial={{ screen: 'otp' }} /></Artboard>
      </BoardRow>
      <BoardRow title="Area Pantau & notifikasi">
        <Artboard n="17" title="Area Pantau" note="Lingkaran di peta · tanpa pelacakan latar belakang"><Phone3 initial={{ screen: 'areas' }} /></Artboard>
        <Artboard n="18" title="Ubah area" note="Radius langsung terlihat di peta"><Phone3 initial={{ screen: 'areas', edit: 'home' }} /></Artboard>
        <Artboard n="19" title="Push notification" note="Ilustrasi notifikasi sistem"><Phone3 initial={{ screen: 'push' }} /></Artboard>
        <Artboard n="20" title="Notifikasi" note="Ketuk “telah digabung” → Incident tujuan"><Phone3 initial={{ screen: 'notifs' }} /></Artboard>
        <Artboard n="21" title="Incident tujuan" note="Dibuka dari notifikasi gabungan"><Phone3 initial={{ screen: 'detail', data: T.detailMerged }} /></Artboard>
      </BoardRow>
      <BoardRow title="Mode petugas resmi">
        <Artboard n="22" title="Detail — mode petugas" note="Hanya akun instansi terverifikasi"><Phone3 initial={{ screen: 'officer', start: 'detail' }} /></Artboard>
        <Artboard n="23" title="Tulis Update Resmi" note="Pratinjau sebelum terbit"><Phone3 initial={{ screen: 'officer', start: 'form' }} /></Artboard>
        <Artboard n="24" title="Ubah status" note="Aktif / Mereda / Selesai + alasan"><Phone3 initial={{ screen: 'officer', start: 'status' }} /></Artboard>
      </BoardRow>
      <BoardRow title="State kosong, loading, error">
        <Artboard n="25" title="Beranda — loading" note="Skeleton di daftar; FAB tetap aktif"><Phone3 initial={{ screen: 'home-state', state: 'loading' }} /></Artboard>
        <Artboard n="26" title="Beranda — kosong" note="Tidak menyebut “aman”"><Phone3 initial={{ screen: 'home-state', state: 'empty' }} /></Artboard>
        <Artboard n="27" title="Beranda — error" note="Lapor tetap bisa"><Phone3 initial={{ screen: 'home-state', state: 'error' }} /></Artboard>
        <Artboard n="28" title="Detail — loading" note="Skeleton mengikuti tata letak asli"><Phone3 initial={{ screen: 'detail-state', state: 'loading' }} /></Artboard>
        <Artboard n="29" title="Detail — data minim" note="1 laporan, belum ada info resmi/AI/media"><Phone3 initial={{ screen: 'detail-state', state: 'empty' }} /></Artboard>
        <Artboard n="30" title="Detail — error" note="Ringkasan tersimpan tetap tampil"><Phone3 initial={{ screen: 'detail-state', state: 'error' }} /></Artboard>
      </BoardRow>
    </div>
  );
}
Object.assign(window, { Phone3, Board3, BoardRow });
const __sigapT3Root = document.body && document.body.getAttribute('data-sigap-board') === 't3' ? document.getElementById('root') : null;
if (__sigapT3Root) ReactDOM.createRoot(__sigapT3Root).render(<Board3 />);
