function SettingsGroup({ title, note, children }) {
  return (
    <section style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
      <h3 style={{ margin: 0, font: 'var(--type-title-s)', color: 'var(--ink-2)', whiteSpace: 'nowrap' }}>{title}</h3>
      <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: '0 16px' }}>{children}</div>
      {note ? <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty' }}>{note}</span> : null}
    </section>
  );
}

function Divider() { return <div style={{ height: 1, background: 'var(--line)' }}></div>; }

function NotifSettingsScreen({ onBack, onAreas }) {
  const { TopAppBar, Switch, Slider, Icon, Button, TextField } = window.SIGAPRIDesignSystem_796cd8;
  const S = window.SIGAP_T4.notifSettings;
  const [types, setTypes] = React.useState(S.types);
  const [quiet, setQuiet] = React.useState(S.quiet.on);
  const [radius, setRadius] = React.useState(2000);
  const set = (k, on) => setTypes(list => list.map(t => t.key === k ? { ...t, on: on } : t));
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="Pengaturan notifikasi" onBack={onBack || (() => {})} />
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', padding: '4px 16px 24px', display: 'flex', flexDirection: 'column', gap: 20 }}>
        <SettingsGroup title="Jenis notifikasi" note="Notifikasi dikirim berdasarkan Area Pantau, bukan dengan melacak lokasimu di latar belakang.">
          {types.map((t, i) => (
            <React.Fragment key={t.key}>
              {i > 0 ? <Divider /> : null}
              <Switch label={t.label} description={t.desc} checked={t.on} onChange={on => set(t.key, on)} />
            </React.Fragment>
          ))}
        </SettingsGroup>
        <SettingsGroup title="Jam senyap" note="Update resmi berstatus darurat tetap masuk agar kamu tidak melewatkan imbauan evakuasi.">
          <Switch label="Nyalakan jam senyap" description="Notifikasi ditahan dan ditampilkan pagi berikutnya." checked={quiet} onChange={setQuiet} />
          {quiet ? (
            <React.Fragment>
              <Divider />
              <div style={{ display: 'flex', gap: 12, padding: '14px 0' }}>
                <div style={{ flex: 1 }}><TextField label="Mulai" defaultValue={S.quiet.from} leadingIcon="bedtime" /></div>
                <div style={{ flex: 1 }}><TextField label="Selesai" defaultValue={S.quiet.to} leadingIcon="wb_twilight" /></div>
              </div>
            </React.Fragment>
          ) : null}
        </SettingsGroup>
        <SettingsGroup title="Jarak" note="Berlaku untuk kejadian baru. Kejadian yang kamu ikuti tetap memberi notifikasi.">
          <div style={{ padding: '14px 0' }}>
            <Slider label="Beri tahu jika dalam" min={500} max={3000} step={500} value={radius} format={fmtRadius} onChange={setRadius}
              marks={[{ value: 500, label: '500 m' }, { value: 1000, label: '1 km' }, { value: 2000, label: '2 km' }, { value: 3000, label: '3 km' }]} />
          </div>
        </SettingsGroup>
        <div style={{ display: 'flex', gap: 10, alignItems: 'center', padding: '10px 4px 10px 12px', borderRadius: 12, background: 'var(--paper-2)' }}>
          <Icon name="radar" size={18} color="var(--brand-800)" />
          <span style={{ flex: 1, font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>Area Pantau menentukan lokasi notifikasi.</span>
          <Button variant="text" onClick={onAreas}>Atur area</Button>
        </div>
      </div>
    </div>
  );
}

function PrivacySettingsScreen({ onBack }) {
  const { TopAppBar, Switch, RadioOption, Icon, Button } = window.SIGAPRIDesignSystem_796cd8;
  const [sensitive, setSensitive] = React.useState('hide');
  const [anon, setAnon] = React.useState(true);
  const [wifi, setWifi] = React.useState(true);
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="Privasi & konten" onBack={onBack || (() => {})} />
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', padding: '4px 16px 24px', display: 'flex', flexDirection: 'column', gap: 20 }}>
        <section style={{ display: 'flex', flexDirection: 'column', gap: 8 }} role="radiogroup" aria-label="Foto dan video sensitif">
          <h3 style={{ margin: 0, font: 'var(--type-title-s)', color: 'var(--ink-2)', whiteSpace: 'nowrap' }}>Foto &amp; video sensitif</h3>
          <RadioOption label="Selalu sembunyikan" description="Ditutup dengan peringatan; bisa dibuka satu per satu." selected={sensitive === 'hide'} onSelect={() => setSensitive('hide')} />
          <RadioOption label="Tanya setiap kali" description="Sama seperti di atas, tapi pilihanmu diingat per kejadian." selected={sensitive === 'ask'} onSelect={() => setSensitive('ask')} />
          <RadioOption label="Selalu tampilkan" description="Tidak disarankan. Foto kejadian bisa mengganggu." selected={sensitive === 'show'} onSelect={() => setSensitive('show')} />
        </section>
        <SettingsGroup title="Identitas" note="Berlaku untuk laporan baru. Laporan yang sudah terkirim tidak berubah.">
          <Switch label="Lapor sebagai Anonim secara default" description="Namamu tidak ditampilkan ke warga lain." checked={anon} onChange={setAnon} />
        </SettingsGroup>
        <SettingsGroup title="Data & kuota" note="Teks laporan selalu dikirim lebih dulu, walau media masih menunggu Wi-Fi.">
          <Switch label="Unggah foto & video hanya via Wi-Fi" description="Hemat kuota. Foto kecil (di bawah 1 MB) tetap dikirim lewat data." checked={wifi} onChange={setWifi} />
        </SettingsGroup>
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '12px 14px', borderRadius: 12, background: 'var(--paper-2)' }}>
          <Icon name="gavel" size={18} color="var(--brand-800)" />
          <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
            <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>Moderasi</span>
            <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Laporan yang dilaporkan warga diperiksa moderator dalam 1×24 jam dan disembunyikan sementara selama pemeriksaan.</span>
            <div style={{ marginLeft: -12 }}><Button variant="text" trailingIcon="chevron_right">Aturan komunitas</Button></div>
          </div>
        </div>
      </div>
    </div>
  );
}
Object.assign(window, { NotifSettingsScreen, PrivacySettingsScreen, SettingsGroup, Divider });
