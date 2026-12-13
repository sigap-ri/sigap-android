function ProfileRow({ icon, label, value, danger = false, onClick, trailing = 'chevron_right' }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <button type="button" onClick={onClick}
      style={{ width: '100%', minHeight: 56, display: 'flex', alignItems: 'center', gap: 16, padding: '10px 0', border: 0, background: 'none', textAlign: 'left', cursor: 'pointer', fontFamily: 'var(--font-sans)' }}>
      <Icon name={icon} size={22} color={danger ? 'var(--error)' : 'var(--brand-800)'} />
      <span style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 2 }}>
        <span style={{ font: 'var(--type-title-s)', color: danger ? 'var(--error)' : 'var(--ink-1)' }}>{label}</span>
        {value ? <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{value}</span> : null}
      </span>
      {trailing ? <Icon name={trailing} size={22} color="var(--ink-3)" /> : null}
    </button>
  );
}

function ProfileScreen({ onTab, onOpen }) {
  const { TopAppBar, BottomNav, Icon, Logo, Snackbar, Button, BottomSheet, OfficialBadge } = window.SIGAPRIDesignSystem_796cd8;
  const P = window.SIGAP_T5.profile;
  const go = k => onOpen && onOpen(k);
  const [sheet, setSheet] = React.useState(null);
  const [toast, setToast] = React.useState(null);
  React.useEffect(() => { if (!toast) return; const t = setTimeout(() => setToast(null), 3200); return () => clearTimeout(t); }, [toast]);
  return (
    <div style={{ position: 'relative', width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="Profil" />
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', padding: '0 16px 24px', display: 'flex', flexDirection: 'column', gap: 20 }}>
        <div style={{ display: 'flex', gap: 14, alignItems: 'center' }}>
          <span aria-hidden="true" style={{ width: 64, height: 64, flexShrink: 0, borderRadius: '50%', background: 'var(--brand-100)', color: 'var(--brand-800)', display: 'flex', alignItems: 'center', justifyContent: 'center', font: '800 22px var(--font-sans)' }}>{P.initials}</span>
          <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 2 }}>
            <span style={{ font: 'var(--type-title-l)', color: 'var(--ink-1)' }}>{P.name}</span>
            <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)' }}>{P.phone}</span>
            <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{P.joined}</span>
          </div>
        </div>
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '12px 14px', borderRadius: 12, background: 'var(--paper-2)' }}>
          <Icon name="visibility_off" size={20} color="var(--brand-800)" />
          <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
            <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{P.anonDefault ? 'Kamu melapor sebagai Anonim' : 'Namamu tampil di laporan'}</span>
            <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Nama dan nomor HP tidak pernah ditampilkan ke warga lain. Nomor HP hanya dipakai untuk masuk.</span>
          </div>
        </div>
        <section style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          <h3 style={{ margin: 0, font: 'var(--type-title-s)', color: 'var(--ink-2)', whiteSpace: 'nowrap' }}>Kontribusi kamu</h3>
          <div style={{ display: 'flex', gap: 8 }}>
            {P.stats.map(s => (
              <div key={s.key} style={{ flex: 1, minWidth: 0, background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: '12px 10px', display: 'flex', flexDirection: 'column', gap: 4 }}>
                <Icon name={s.icon} size={20} color="var(--brand-800)" />
                <span style={{ font: 'var(--type-title-l)', color: 'var(--ink-1)' }}>{s.value}</span>
                <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{s.label}</span>
              </div>
            ))}
          </div>
          <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty' }}>Angka ini hanya untuk kamu. SIGAP RI tidak membuat peringkat atau lencana antarwarga.</span>
        </section>
        <SettingsGroup title="Akun">
          <ProfileRow icon="badge" label="Nama tampilan" value={P.name} onClick={() => setToast('Layar ubah nama belum dibuat di tahap ini.')} />
          <Divider />
          <ProfileRow icon="smartphone" label="Nomor HP" value={P.phone + ' · terverifikasi'} onClick={() => setToast('Ganti nomor memerlukan OTP baru.')} />
          <Divider />
          <ProfileRow icon="shield_person" label="Ajukan akun instansi" value="Untuk petugas BPBD, Damkar, Dishub" onClick={() => setSheet('agency')} />
        </SettingsGroup>
        <SettingsGroup title="Pengaturan">
          <ProfileRow icon="radar" label="Area Pantau" value="3 area · notifikasi aktif" onClick={() => go('areas')} />
          <Divider />
          <ProfileRow icon="notifications" label="Notifikasi" value="Jenis, jam senyap, jarak" onClick={() => go('notif-settings')} />
          <Divider />
          <ProfileRow icon="lock" label="Privasi & konten" value="Konten sensitif, anonim, Wi-Fi" onClick={() => go('privacy')} />
          <Divider />
          <ProfileRow icon="history" label="Riwayat kejadian" value="Kejadian yang sudah selesai" onClick={() => go('history')} />
        </SettingsGroup>
        <SettingsGroup title="Tentang">
          <ProfileRow icon="menu_book" label="Cara SIGAP RI bekerja" value="Laporan, penggabungan, dan status" onClick={() => go('help')} />
          <Divider />
          <ProfileRow icon="gavel" label="Aturan komunitas" value="Yang berguna dan yang tidak boleh" onClick={() => go('rules')} />
          <Divider />
          <ProfileRow icon="policy" label="Kebijakan privasi" value="Data, lokasi, dan hak kamu" onClick={() => go('privacy-policy')} />
          <Divider />
          <ProfileRow icon="logout" label="Keluar" danger trailing={null} onClick={() => setSheet('logout')} />
        </SettingsGroup>
        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 6, paddingTop: 4 }}>
          <Logo variant="mark" height={22} />
          <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>SIGAP RI versi 1.0 (prototipe desain)</span>
        </div>
      </div>
      <BottomNav active="profile" onChange={onTab} />
      {sheet === 'logout' ? (
        <BottomSheet modal onDismiss={() => setSheet(null)}>
          <div style={{ padding: '4px 20px 16px', display: 'flex', flexDirection: 'column', gap: 12 }}>
            <h2 style={{ margin: 0, font: 'var(--type-title-l)', color: 'var(--ink-1)' }}>Keluar dari SIGAP RI?</h2>
            <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Laporan yang belum terkirim tetap tersimpan di HP ini dan akan dikirim setelah kamu masuk lagi.</p>
            <div style={{ display: 'flex', gap: 8 }}>
              <Button variant="secondary" onClick={() => setSheet(null)}>Batal</Button>
              <Button fullWidth onClick={() => { setSheet(null); setToast('Di prototipe ini kamu tetap masuk.'); }} style={{ flex: 1 }}>Keluar</Button>
            </div>
          </div>
        </BottomSheet>
      ) : null}
      {sheet === 'agency' ? (
        <BottomSheet modal onDismiss={() => setSheet(null)}>
          <div style={{ padding: '4px 20px 16px', display: 'flex', flexDirection: 'column', gap: 12 }}>
            <OfficialBadge agency="Nama Instansi" />
            <h2 style={{ margin: 0, font: 'var(--type-title-l)', color: 'var(--ink-1)' }}>Ajukan akun instansi</h2>
            <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Akun instansi bisa menulis Update Resmi dan mengubah status kejadian sesuai kewenangannya. Pengajuan diverifikasi manual oleh admin SIGAP RI.</p>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10, padding: '12px 14px', borderRadius: 12, background: 'var(--paper-2)' }}>
              {[['work', 'Surat tugas atau ID pegawai'], ['mail', 'Email dinas aktif'], ['schedule', 'Verifikasi 2–3 hari kerja']].map(p => (
                <div key={p[0]} style={{ display: 'flex', gap: 10, alignItems: 'center', font: 'var(--type-body-s)', color: 'var(--ink-1)' }}>
                  <Icon name={p[0]} size={18} color="var(--brand-800)" />{p[1]}
                </div>
              ))}
            </div>
            <Button fullWidth size="lg" onClick={() => { setSheet(null); go('agency-apply'); }}>Mulai pengajuan</Button>
          </div>
        </BottomSheet>
      ) : null}
      {toast ? <div style={{ position: 'absolute', left: 12, right: 12, bottom: 92, zIndex: 14 }}><Snackbar message={toast} /></div> : null}
    </div>
  );
}
Object.assign(window, { ProfileScreen, ProfileRow });
