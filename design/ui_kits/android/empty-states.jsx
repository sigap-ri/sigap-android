function MyReportsEmpty({ onReport, onTab }) {
  const { TopAppBar, BottomNav, EmptyState, Icon } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="Laporan Saya" />
      <div style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', justifyContent: 'center', gap: 20, padding: '0 16px 40px' }}>
        <EmptyState icon="assignment" title="Belum ada laporan" body="Laporan yang kamu kirim akan muncul di sini, lengkap dengan status pengiriman dan kejadian tempat laporanmu digabung."
          primaryLabel="Buat laporan" onPrimary={onReport} />
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '12px 14px', borderRadius: 12, background: 'var(--paper-2)', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>
          <Icon name="schedule_send" size={18} color="var(--brand-800)" />
          <span>Laporan tetap bisa dibuat saat offline. Disimpan di HP dan dikirim otomatis saat sinyal kembali.</span>
        </div>
      </div>
      <BottomNav active="reports" onChange={onTab} />
    </div>
  );
}

function WatchAreasEmpty({ onAdd, onTab }) {
  const { TopAppBar, BottomNav, EmptyState, Icon, Button } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="Area Pantau" />
      <div style={{ position: 'relative', height: 220, flexShrink: 0, overflow: 'hidden' }}>
        <div style={{ position: 'absolute', left: 0, top: -280, width: 360, height: 800, opacity: 0.55 }}><MapCanvas /></div>
        <OsmAttribution style={{ right: 6, bottom: 6 }} />
        <div style={{ position: 'absolute', inset: 0, display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
          <span style={{ width: 132, height: 132, borderRadius: '50%', border: '2px dashed var(--brand-600)', background: 'color-mix(in srgb, var(--brand-800) 8%, transparent)', display: 'flex', alignItems: 'center', justifyContent: 'center', color: 'var(--brand-800)' }}>
            <Icon name="add_circle" size={30} />
          </span>
        </div>
      </div>
      <div style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', justifyContent: 'center', gap: 16, padding: '0 16px 32px' }}>
        <EmptyState icon="radar" title="Belum ada area yang dipantau" body="Pilih area seperti Rumah atau Kantor. Kamu diberi tahu jika ada kejadian di dalam lingkaran itu."
          primaryLabel="Tambah area" onPrimary={onAdd} />
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '12px 14px', borderRadius: 12, background: 'var(--paper-2)', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>
          <Icon name="visibility_off" size={18} color="var(--brand-800)" />
          <span>SIGAP RI tidak melacak lokasimu di latar belakang. Notifikasi dikirim berdasarkan area yang kamu pilih sendiri.</span>
        </div>
      </div>
      <BottomNav active="watch" onChange={onTab} />
    </div>
  );
}

function NotificationsEmpty({ onBack, onAreas }) {
  const { TopAppBar, EmptyState, Icon } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="Notifikasi" onBack={onBack || (() => {})} actions={[{ icon: 'settings', label: 'Pengaturan notifikasi', onClick: onAreas }]} />
      <div style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', justifyContent: 'center', gap: 16, padding: '0 16px 60px' }}>
        <EmptyState icon="notifications_off" title="Belum ada notifikasi" body="Notifikasi muncul saat ada kejadian baru di Area Pantau, update resmi dari instansi, atau perubahan pada kejadian yang kamu ikuti."
          primaryLabel="Atur Area Pantau" onPrimary={onAreas} />
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '12px 14px', borderRadius: 12, background: 'var(--paper-2)', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>
          <Icon name="bedtime" size={18} color="var(--brand-800)" />
          <span>Jam senyap aktif 22.00–05.00. Update resmi berstatus darurat tetap masuk.</span>
        </div>
      </div>
    </div>
  );
}
Object.assign(window, { MyReportsEmpty, WatchAreasEmpty, NotificationsEmpty });
