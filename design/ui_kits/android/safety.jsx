function SafetySheet({ onClose, onSent }) {
  const { BottomSheet, Button, Switch, TextArea, Icon, EmergencyCallout, CategoryGlyph } = window.SIGAPRIDesignSystem_796cd8;
  const S = window.SIGAP_T4.safety;
  const [contacts, setContacts] = React.useState(S.contacts);
  const [msg, setMsg] = React.useState('Saya aman. Sedang di rumah, air belum masuk. Nanti saya kabari lagi.');
  const picked = contacts.filter(c => c.on).length;
  const set = (name, on) => setContacts(list => list.map(c => c.name === name ? { ...c, on: on } : c));
  return (
    <BottomSheet modal onDismiss={onClose}>
      <div style={{ padding: '4px 20px 12px', display: 'flex', flexDirection: 'column', gap: 14, maxHeight: 640, overflowY: 'auto', scrollbarWidth: 'none' }}>
        <div style={{ display: 'flex', gap: 12, alignItems: 'center' }}>
          <CategoryGlyph category="flood" status="active" size={40} />
          <div style={{ display: 'flex', flexDirection: 'column', gap: 2, minWidth: 0 }}>
            <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{S.incident}</span>
            <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Kejadian di Area Pantau kamu</span>
          </div>
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
          <h2 style={{ margin: 0, font: 'var(--type-headline-l)', color: 'var(--ink-1)' }}>Kabari orang terdekat</h2>
          <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Kirim kabar singkat lewat aplikasi pesan di HP-mu. SIGAP RI tidak mengirim petugas dan tidak membagikan kabar ini ke warga lain.</p>
        </div>
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: '0 16px' }}>
          {contacts.map((c, i) => (
            <React.Fragment key={c.name}>
              {i > 0 ? <div style={{ height: 1, background: 'var(--line)' }}></div> : null}
              <Switch label={c.name} description={c.detail} checked={c.on} onChange={on => set(c.name, on)} />
            </React.Fragment>
          ))}
        </div>
        <TextArea label="Pesan" value={msg} onChange={setMsg} rows={3} maxLength={200} helper="Lokasimu tidak dilampirkan otomatis." />
        <Button size="lg" fullWidth icon="check_circle" disabled={!picked} onClick={() => onSent && onSent(picked)}>{picked ? 'Kirim “Saya aman” ke ' + picked + ' kontak' : 'Pilih kontak dulu'}</Button>
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '10px 12px', borderRadius: 12, background: 'var(--paper-2)', font: 'var(--type-body-s)', color: 'var(--ink-1)' }}>
          <Icon name="info" size={18} color="var(--brand-800)" />
          <span>Butuh pertolongan? Kabar ini tidak sampai ke petugas.</span>
        </div>
        <EmergencyCallout />
      </div>
    </BottomSheet>
  );
}

function SafetyFlow() {
  const { Snackbar } = window.SIGAPRIDesignSystem_796cd8;
  const [open, setOpen] = React.useState(true);
  const [toast, setToast] = React.useState(null);
  React.useEffect(() => { if (!toast) return; const t = setTimeout(() => setToast(null), 4000); return () => clearTimeout(t); }, [toast]);
  return (
    <div style={{ position: 'relative', width: 360, height: 800, overflow: 'hidden' }}>
      <HomeScreen inert={open} onSafety={() => setOpen(true)} />
      {open ? <SafetySheet onClose={() => setOpen(false)} onSent={n => { setOpen(false); setToast('Kabar “Saya aman” dikirim ke ' + n + ' kontak.'); }} /> : null}
      {toast ? <div style={{ position: 'absolute', left: 12, right: 12, bottom: 92, zIndex: 14 }}><Snackbar message={toast} /></div> : null}
    </div>
  );
}
Object.assign(window, { SafetySheet, SafetyFlow });
