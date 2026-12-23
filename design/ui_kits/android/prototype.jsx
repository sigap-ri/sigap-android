const FLOWS = [
  { flow: 'Onboarding & masuk', items: [
    { id: 'onboard-1', label: 'Onboarding 1', note: 'Lapor walau sinyal lemah' },
    { id: 'onboard-2', label: 'Onboarding 2', note: 'Banyak laporan jadi satu kejadian' },
    { id: 'onboard-3', label: 'Onboarding 3', note: 'Jelas sumbernya' },
    { id: 'login', label: 'Masuk — nomor HP', note: 'Prefiks +62 tetap' },
    { id: 'otp', label: 'Kode OTP', note: 'Isi 000000 untuk melihat kode salah' },
    { id: 'perm-location', label: 'Izin lokasi', note: 'Penjelasan sebelum dialog sistem' },
    { id: 'perm-camera', label: 'Izin kamera', note: 'Penjelasan sebelum dialog sistem' },
    { id: 'denied-location', label: 'Izin lokasi ditolak', note: 'Apa yang tetap bisa dipakai' },
    { id: 'denied-camera', label: 'Izin kamera ditolak', note: 'Alternatif galeri atau teks' } ] },
  { flow: 'Beranda, peta & feed', items: [
    { id: 'home', label: 'Beranda Map', note: 'Satu pin per kejadian · pengalih Peta/Feed di atas' },
    { id: 'feed', label: 'Beranda Feed', note: 'Satu kartu per kejadian · ringkasan AI + aksi' },
    { id: 'home-offline', label: 'Beranda — offline', note: 'Data cache diurutkan menurut jarak' },
    { id: 'home-dense', label: 'Peta padat + cluster', note: 'Ketuk cluster untuk memisah pin' },
    { id: 'home-full', label: 'Daftar penuh', note: 'Sheet tiga tinggi · ketuk panah di atas sheet' },
    { id: 'search', label: 'Pencarian', note: 'Pencarian terakhir' },
    { id: 'search-results', label: 'Hasil pencarian', note: 'Menandai kejadian berlangsung' },
    { id: 'search-empty', label: 'Pencarian tanpa hasil', note: 'Arahkan memilih titik di peta' },
    { id: 'home-loading', label: 'Beranda — loading', note: 'Skeleton · FAB tetap aktif' },
    { id: 'home-empty', label: 'Beranda — kosong', note: 'Tidak menyebut “aman”' },
    { id: 'home-error', label: 'Beranda — error', note: 'Lapor tetap bisa' } ] },
  { flow: 'Membuat laporan', items: [
    { id: 'form', label: 'Form Lapor', note: 'Geser pin dalam lingkaran 150 m' },
    { id: 'form-similar', label: 'Ada laporan serupa', note: 'Opsional, hanya saat online · boleh dilewati' },
    { id: 'form-offline', label: 'Form Lapor — offline', note: 'Pin terkunci ke GPS · tanpa pertanyaan kemiripan' },
    { id: 'form-other', label: 'Form — kategori Lainnya', note: 'Subtipe wajib dipilih' },
    { id: 'camera', label: 'Kamera', note: 'Foto saja, maks 3 per laporan' },
    { id: 'saved', label: 'Laporan tersimpan', note: 'Kirim tidak pernah gagal karena jaringan' },
    { id: 'reports', label: 'Laporan Saya', note: 'Status teks & foto terpisah · satu laporan dihapus, bisa banding' },
    { id: 'reports-empty', label: 'Laporan Saya — kosong', note: 'Menyebut laporan tetap bisa offline' } ] },
  { flow: 'Detail kejadian', items: [
    { id: 'detail', label: 'Detail kejadian', note: 'Informasi | Komentar · pengalih menempel saat digulir' },
    { id: 'detail-tip', label: 'Detail + menu ⋮', note: 'Bagikan · laporan tidak cocok · cara SIGAP RI bekerja' },
    { id: 'detail-outside', label: 'Detail — di luar radius', note: 'Tombol berganti menjadi Ikuti' },
    { id: 'detail-merged', label: 'Kejadian tujuan gabungan', note: 'Dibuka dari notifikasi gabungan' },
    { id: 'detail-merge-sheet', label: 'Koreksi penggabungan', note: 'Bukan kejadian yang sama?' },
    { id: 'detail-abuse', label: 'Lapor penyalahgunaan', note: 'Per laporan atau komentar' },
    { id: 'detail-comments', label: 'Komentar kejadian', note: 'Tanya-jawab · tidak menambah jumlah laporan' },
    { id: 'detail-comments-closed', label: 'Komentar ditutup sementara', note: 'Ditutup moderator saat lonjakan · laporan tetap jalan' },
    { id: 'detail-inconsistent', label: 'Laporan belum sejalan', note: 'Penanda AI di level kejadian' },
    { id: 'detail-adjusted', label: 'Kategori disesuaikan sistem', note: 'Tag bukan sumber kebenaran' },
    { id: 'viewer', label: 'Penampil foto', note: 'Konten sensitif tetap tertutup' },
    { id: 'still-happening', label: 'Prompt “Masih terjadi?”', note: 'Untuk kejadian berstatus mereda' },
    { id: 'safety', label: 'Kabari orang terdekat', note: '“Saya aman” lewat aplikasi pesan sendiri' },
    { id: 'detail-loading', label: 'Detail — loading', note: 'Skeleton mengikuti tata letak asli' },
    { id: 'detail-sparse', label: 'Detail — data minim', note: 'Belum ada info resmi, AI, atau media' },
    { id: 'detail-error', label: 'Detail — error', note: 'Ringkasan tersimpan tetap tampil' } ] },
  { flow: 'Area Pantau & notifikasi', items: [
    { id: 'areas', label: 'Area Pantau', note: 'Lingkaran di peta · tanpa pelacakan latar belakang' },
    { id: 'areas-edit', label: 'Ubah area', note: 'Radius langsung terlihat di peta' },
    { id: 'areas-empty', label: 'Area Pantau — kosong', note: 'Lingkaran contoh' },
    { id: 'push', label: 'Push notification', note: 'Ilustrasi notifikasi sistem · bisa diketuk' },
    { id: 'notifs', label: 'Daftar notifikasi', note: 'Ketuk “telah digabung” → kejadian tujuan' },
    { id: 'notifs-empty', label: 'Notifikasi — kosong', note: 'Menjelaskan sumber notifikasi' },
    { id: 'notif-settings', label: 'Pengaturan notifikasi', note: 'Per jenis · jam senyap · jarak' } ] },
  { flow: 'Mode petugas resmi', items: [
    { id: 'officer', label: 'Detail — mode petugas', note: 'Hanya akun instansi terverifikasi' },
    { id: 'officer-form', label: 'Tulis Update Resmi', note: 'Pratinjau sebelum terbit' },
    { id: 'officer-status', label: 'Ubah status', note: 'Berlangsung / Mereda / Selesai + alasan' },
    { id: 'officer-split', label: 'Pisahkan laporan', note: 'Masuk ke Riwayat perubahan' },
    { id: 'officer-scope', label: 'Di luar kewenangan', note: 'BPBD tidak bisa ubah status kebakaran' } ] },
  { flow: 'Profil & dokumen', items: [
    { id: 'profile', label: 'Profil', note: 'Semua baris punya layar' },
    { id: 'history', label: 'Riwayat kejadian', note: 'Filter kategori & laporan saya' },
    { id: 'privacy-settings', label: 'Privasi & konten', note: 'Konten sensitif · anonim · Wi-Fi' },
    { id: 'help', label: 'Cara SIGAP RI bekerja', note: 'Alur, status, tiga sumber, FAQ' },
    { id: 'rules', label: 'Aturan komunitas', note: 'Yang berguna dan yang dilarang' },
    { id: 'privacy-policy', label: 'Kebijakan privasi', note: 'Data, masa simpan, hak kamu' },
    { id: 'agency-1', label: 'Akun instansi — langkah 1', note: 'Instansi & kewenangan' },
    { id: 'agency-2', label: 'Akun instansi — langkah 2', note: 'Email dinas, NIP, surat tugas' },
    { id: 'agency-3', label: 'Akun instansi — langkah 3', note: 'Periksa & kirim' },
    { id: 'agency-pending', label: 'Pengajuan diperiksa', note: 'Tetap bisa dipakai sebagai warga' } ] }
];
const FLAT = FLOWS.flatMap(g => g.items.map(it => ({ ...it, flow: g.flow })));

function renderRoute(r, nav) {
  const T3 = window.SIGAP_T3, T4 = window.SIGAP_T4;
  const go = id => nav.push(id);
  const back = nav.back;
  switch (r) {
    case 'onboard-1': return <OnboardingScreen index={0} onNext={() => go('onboard-2')} onSkip={() => go('login')} />;
    case 'onboard-2': return <OnboardingScreen index={1} onNext={() => go('onboard-3')} onSkip={() => go('login')} />;
    case 'onboard-3': return <OnboardingScreen index={2} onNext={() => go('login')} onSkip={() => go('login')} />;
    case 'login': return <LoginPhone onSent={() => go('otp')} />;
    case 'otp': return <LoginOtp onBack={back} onCodeAccepted={() => go('perm-location')} />;
    case 'perm-location': return <PermissionScreen key="pl" kind="location" step={1} onDone={v => go(v === 'deny' ? 'denied-location' : 'perm-camera')} />;
    case 'perm-camera': return <PermissionScreen key="pc" kind="camera" step={2} onDone={v => go(v === 'deny' ? 'denied-camera' : 'home')} />;
    case 'denied-location': return <PermissionDeniedScreen kind="location" onBack={back} onContinue={() => go('home')} />;
    case 'denied-camera': return <PermissionDeniedScreen kind="camera" onBack={back} onContinue={() => go('home')} />;

    case 'home': case 'home-offline': case 'home-dense': case 'home-full':
      return <HomeScreen offline={r === 'home-offline'} dense={r === 'home-dense'} initialSheet={r === 'home-full' ? 'full' : undefined}
        onTab={nav.tab} onSearch={() => go('search')} onBell={() => go('notifs')} onSafety={() => go('safety')} onOpenIncident={() => go('detail')}
        onMode={r === 'home' ? () => go('feed') : undefined} />;
    case 'feed': return <FeedScreen onTab={nav.tab} onSearch={() => go('search')} onBell={() => go('notifs')} onMode={() => go('home')}
      onOpenIncident={() => go('detail')} onComment={() => go('detail-comments')} />;
    case 'search': return <SearchScreen onBack={back} onPick={() => go('detail')} />;
    case 'search-results': return <SearchScreen query="Jatinegara" onBack={back} onPick={() => go('detail')} />;
    case 'search-empty': return <SearchScreen query="Bandung" onBack={back} onPick={() => go('detail')} />;
    case 'home-loading': return <HomeStateScreen state="loading" />;
    case 'home-empty': return <HomeStateScreen state="empty" />;
    case 'home-error': return <HomeStateScreen state="error" />;

    case 'form': case 'form-offline': case 'form-other': case 'form-similar':
      return <ReportForm key={r} startSimilar={r === 'form-similar'} offline={r === 'form-offline'} startCategory={r === 'form-other' ? 'other' : 'flood'} onClose={back} onCamera={() => go('camera')} onSubmit={() => go('saved')} />;
    case 'camera': return <CameraScreen onCancel={back} onCaptured={back} />;
    case 'saved': return <ReportSaved onMyReports={() => go('reports')} onClose={() => go('home')} />;
    case 'reports': return <MyReports onTab={nav.tab} />;
    case 'reports-empty': return <MyReportsEmpty onTab={nav.tab} onReport={() => go('form')} />;

    case 'detail': return <DetailScreen onBack={back} onOpenMedia={() => go('viewer')} />;
    case 'detail-tip': return <DetailScreen tip onBack={back} onOpenMedia={() => go('viewer')} />;
    case 'detail-outside': return <DetailScreen outside onBack={back} onOpenMedia={() => go('viewer')} />;
    case 'detail-merged': return <DetailScreen data={T3.detailMerged} onBack={back} />;
    case 'detail-merge-sheet': return <DetailScreen data={T3.detailMerged} initialSheet="merge" onBack={back} />;
    case 'detail-abuse': return <DetailScreen initialSheet="abuse" onBack={back} />;
    case 'detail-comments': return <DetailScreen focusComments onBack={back} onOpenMedia={() => go('viewer')} />;
    case 'detail-comments-closed': return <DetailScreen focusComments commentsClosed onBack={back} />;
    case 'detail-inconsistent': return <DetailScreen data={T4.detailFire} inconsistency={window.SIGAP_T7.inconsistency} onBack={back} />;
    case 'detail-adjusted': return <DetailScreen adjustment={window.SIGAP_T7.adjustment} onBack={back} onOpenMedia={() => go('viewer')} />;
    case 'viewer': return <PhotoViewer onClose={back} />;
    case 'still-happening': return <StillHappeningScreen />;
    case 'safety': return <SafetyFlow />;
    case 'detail-loading': return <DetailStateScreen state="loading" onBack={back} />;
    case 'detail-sparse': return <DetailStateScreen state="empty" onBack={back} />;
    case 'detail-error': return <DetailStateScreen state="error" onBack={back} />;

    case 'areas': return <WatchAreasScreen onTab={nav.tab} />;
    case 'areas-edit': return <WatchAreasScreen startEditing="home" onTab={nav.tab} />;
    case 'areas-empty': return <WatchAreasEmpty onTab={nav.tab} onAdd={() => go('areas-edit')} />;
    case 'push': return <PushShade onOpen={k => go(k === 'merged' ? 'detail-merged' : k === 'areas' ? 'areas' : k === 'official' ? 'detail' : 'home')} />;
    case 'notifs': return <NotificationsScreen onBack={back} onAreas={() => go('notif-settings')} onOpen={k => go(k === 'merged' ? 'detail-merged' : k === 'areas' ? 'home' : k === 'official' ? 'detail' : 'home')} />;
    case 'notifs-empty': return <NotificationsEmpty onBack={back} onAreas={() => go('notif-settings')} />;
    case 'notif-settings': return <NotifSettingsScreen onBack={back} onAreas={() => go('areas')} />;

    case 'officer': return <OfficerFlow start="detail" />;
    case 'officer-form': return <OfficerFlow start="form" />;
    case 'officer-status': return <OfficerFlow start="status" />;
    case 'officer-split': return <OfficerFlow start="split" />;
    case 'officer-scope': return <OfficerFlow start="detail" officer={window.OFFICER} data={T4.detailFire} />;

    case 'profile': return <ProfileScreen onTab={nav.tab} onOpen={k => go(k === 'privacy' ? 'privacy-settings' : k === 'agency-apply' ? 'agency-1' : k)} />;
    case 'history': return <HistoryScreen onBack={back} onOpen={() => go('detail')} />;
    case 'privacy-settings': return <PrivacySettingsScreen onBack={back} />;
    case 'help': return <HelpScreen onBack={back} onRules={() => go('rules')} />;
    case 'rules': return <RulesScreen onBack={back} onPrivacy={() => go('privacy-policy')} />;
    case 'privacy-policy': return <PrivacyScreen onBack={back} onHelp={() => go('help')} />;
    case 'agency-1': return <AgencyApplyScreen key="a1" startStep={0} onClose={back} onSubmitted={() => go('agency-pending')} />;
    case 'agency-2': return <AgencyApplyScreen key="a2" startStep={1} onClose={back} onSubmitted={() => go('agency-pending')} />;
    case 'agency-3': return <AgencyApplyScreen key="a3" startStep={2} onClose={back} onSubmitted={() => go('agency-pending')} />;
    case 'agency-pending': return <AgencyPendingScreen onClose={back} onHelp={() => go('help')} />;
    default: return null;
  }
}
Object.assign(window, { FLOWS, FLAT, renderRoute });
