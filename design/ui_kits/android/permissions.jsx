const PERMISSION_COPY = {
  location: {
    icon: 'location_on', title: 'Izinkan akses lokasi',
    body: 'SIGAP RI memakai lokasi untuk menandai tempat kejadian yang kamu laporkan dan menampilkan kejadian di sekitarmu.',
    points: [
      ['schedule', 'Hanya saat aplikasi dipakai', 'Lokasimu tidak diambil saat aplikasi ditutup.'],
      ['visibility_off', 'Lokasimu tidak ditampilkan', 'Warga lain hanya melihat lokasi kejadian, bukan posisimu.'],
      ['settings', 'Bisa diubah kapan saja', 'Atur lagi lewat Pengaturan HP.']
    ],
    later: 'Tanpa izin lokasi, kamu tetap bisa melapor dengan memilih titik di peta.',
    dialog: 'Izinkan SIGAP RI mengakses lokasi perangkat ini?'
  },
  camera: {
    icon: 'photo_camera', title: 'Izinkan akses kamera',
    body: 'Kamera dipakai untuk memotret kejadian sebagai bukti, maksimal 3 foto per laporan.',
    points: [
      ['touch_app', 'Aktif hanya saat kamu memotret', 'Kamera menyala setelah kamu menekan tombol foto.'],
      ['send', 'Dikirim setelah kamu setuju', 'Foto baru dikirim saat kamu menekan Kirim Laporan.'],
      ['image', 'Bisa pilih dari galeri', 'Tanpa izin kamera, kamu tetap bisa melapor dengan teks atau foto dari galeri.']
    ],
    later: 'Kamu bisa mengizinkan kamera nanti saat pertama kali menambah foto.',
    dialog: 'Izinkan SIGAP RI mengambil gambar dan merekam video?'
  }
};

function SystemPermissionDialog({ text, icon, onChoose }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  const opt = (label, v) => <button key={v} type="button" onClick={() => onChoose(v)} style={{ minHeight: 48, border: 0, borderRadius: 999, background: 'var(--brand-50)', color: 'var(--brand-800)', font: 'var(--type-label-l)', cursor: 'pointer' }}>{label}</button>;
  return (
    <React.Fragment>
      <div style={{ position: 'absolute', inset: 0, background: 'var(--scrim)', zIndex: 20 }}></div>
      <div role="dialog" style={{ position: 'absolute', left: 24, right: 24, top: '50%', transform: 'translateY(-50%)', background: 'var(--white)', borderRadius: 28, padding: 24, zIndex: 21, display: 'flex', flexDirection: 'column', gap: 16, alignItems: 'center' }}>
        <Icon name={icon} size={24} color="var(--brand-800)" />
        <p style={{ margin: 0, font: 'var(--type-title-m)', color: 'var(--ink-1)', textAlign: 'center' }}>{text}</p>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8, alignSelf: 'stretch' }}>
          {[opt('Saat aplikasi digunakan', 'while'), opt('Hanya kali ini', 'once'), opt('Jangan izinkan', 'deny')]}
        </div>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Dialog sistem Android (ilustrasi)</span>
      </div>
    </React.Fragment>
  );
}

function PermissionScreen({ kind = 'location', step = 1, total = 2, onDone }) {
  const { Icon, Button } = window.SIGAPRIDesignSystem_796cd8;
  const c = PERMISSION_COPY[kind];
  const [dialog, setDialog] = React.useState(false);
  return (
    <div style={{ position: 'relative', width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', padding: '32px 24px 16px', display: 'flex', flexDirection: 'column', gap: 20 }}>
        <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>{'Langkah ' + step + ' dari ' + total}</span>
        <span style={{ width: 72, height: 72, borderRadius: '50%', background: 'var(--brand-100)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
          <Icon name={c.icon} size={36} color="var(--brand-800)" fill />
        </span>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          <h2 style={{ margin: 0, font: 'var(--type-headline-l)', color: 'var(--ink-1)' }}>{c.title}</h2>
          <p style={{ margin: 0, font: 'var(--type-body-l)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{c.body}</p>
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          {c.points.map(p => (
            <div key={p[1]} style={{ display: 'flex', gap: 14, alignItems: 'flex-start' }}>
              <Icon name={p[0]} size={22} color="var(--brand-800)" />
              <div style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
                <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{p[1]}</span>
                <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)' }}>{p[2]}</span>
              </div>
            </div>
          ))}
        </div>
      </div>
      <div style={{ padding: '12px 24px 20px', display: 'flex', flexDirection: 'column', gap: 4, flexShrink: 0 }}>
        <Button fullWidth size="lg" onClick={() => setDialog(true)}>Lanjutkan</Button>
        <Button fullWidth variant="text" onClick={() => onDone && onDone('later')}>Nanti saja</Button>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textAlign: 'center', textWrap: 'pretty' }}>{c.later}</span>
      </div>
      {dialog ? <SystemPermissionDialog text={c.dialog} icon={c.icon} onChoose={v => { setDialog(false); if (onDone) onDone(v); }} /> : null}
    </div>
  );
}

function PermissionFlow({ start = 'location' }) {
  const [kind, setKind] = React.useState(start);
  const next = () => setKind(k => k === 'location' ? 'camera' : 'location');
  return <PermissionScreen key={kind} kind={kind} step={kind === 'location' ? 1 : 2} onDone={next} />;
}
const PERMISSION_DENIED = {
  location: {
    icon: 'location_off', title: 'Izin lokasi dimatikan',
    body: 'Kamu tetap bisa memakai SIGAP RI. Tanpa izin lokasi, titik kejadian harus kamu pilih sendiri di peta dan indikator akurasi tidak tersedia.',
    works: ['Melihat peta dan detail kejadian', 'Membuat laporan dengan memilih titik di peta', 'Area Pantau yang dipilih manual'],
    blocked: ['Daftar "Kejadian di sekitarmu" menurut jarak', 'Area "Lokasi saat ini"', 'Tombol "Saya melihat ini" yang butuh radius 500 m'],
    steps: 'Pengaturan HP → Aplikasi → SIGAP RI → Izin → Lokasi → pilih “Saat aplikasi digunakan”.'
  },
  camera: {
    icon: 'no_photography', title: 'Izin kamera dimatikan',
    body: 'Kamu tetap bisa melapor dengan teks, atau melampirkan foto yang sudah ada di galeri HP.',
    works: ['Laporan berisi teks', 'Melampirkan foto dari galeri', 'Melihat foto dan video warga lain'],
    blocked: ['Memotret langsung dari aplikasi', 'Merekam video 30 detik dari aplikasi'],
    steps: 'Pengaturan HP → Aplikasi → SIGAP RI → Izin → Kamera → pilih “Izinkan”.'
  }
};

function PermissionDeniedScreen({ kind = 'location', onContinue, onBack }) {
  const { Icon, Button, TopAppBar } = window.SIGAPRIDesignSystem_796cd8;
  const c = PERMISSION_DENIED[kind];
  const list = (title, items, icon, color) => (
    <section style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
      <h3 style={{ margin: 0, font: 'var(--type-title-s)', color: 'var(--ink-2)', whiteSpace: 'nowrap' }}>{title}</h3>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
        {items.map(t => (
          <div key={t} style={{ display: 'flex', gap: 10, alignItems: 'flex-start', font: 'var(--type-body-m)', color: 'var(--ink-1)' }}>
            <Icon name={icon} size={18} color={color} />
            <span style={{ textWrap: 'pretty' }}>{t}</span>
          </div>
        ))}
      </div>
    </section>
  );
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="" onBack={onBack || (() => {})} />
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', padding: '0 24px 16px', display: 'flex', flexDirection: 'column', gap: 20 }}>
        <span style={{ width: 64, height: 64, borderRadius: '50%', background: 'var(--paper-2)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
          <Icon name={c.icon} size={32} color="var(--ink-2)" />
        </span>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          <h2 style={{ margin: 0, font: 'var(--type-headline-l)', color: 'var(--ink-1)' }}>{c.title}</h2>
          <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{c.body}</p>
        </div>
        {list('Tetap bisa dipakai', c.works, 'check_circle', 'var(--success)')}
        {list('Tidak tersedia', c.blocked, 'remove_circle_outline', 'var(--ink-3)')}
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '12px 14px', borderRadius: 12, background: 'var(--paper-2)' }}>
          <Icon name="settings" size={18} color="var(--brand-800)" />
          <div style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
            <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>Cara menyalakan lagi</span>
            <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{c.steps}</span>
          </div>
        </div>
      </div>
      <div style={{ padding: '12px 24px 20px', display: 'flex', flexDirection: 'column', gap: 4, flexShrink: 0 }}>
        <Button fullWidth size="lg" variant="secondary" icon="settings">Buka Pengaturan HP</Button>
        <Button fullWidth variant="text" onClick={onContinue}>Lanjut tanpa izin ini</Button>
      </div>
    </div>
  );
}
Object.assign(window, { PermissionScreen, PermissionFlow, SystemPermissionDialog, PermissionDeniedScreen });
