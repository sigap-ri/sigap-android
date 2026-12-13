function MyReports({ onTab }) {
  const { TopAppBar, MyReportCard, BottomNav, Icon, BottomSheet, TextArea, Button, Snackbar } = window.SIGAPRIDesignSystem_796cd8;
  const D = window.SIGAP_REPORTS;
  const [done, setDone] = React.useState(D.done);
  const [appealFor, setAppealFor] = React.useState(null);
  const [appealText, setAppealText] = React.useState('');
  const [toast, setToast] = React.useState(null);
  React.useEffect(() => { if (!toast) return; const t = setTimeout(() => setToast(null), 3200); return () => clearTimeout(t); }, [toast]);
  const [processing, setProcessing] = React.useState(D.processing);
  React.useEffect(() => {
    const t = setInterval(() => {
      setProcessing(list => list.map(r => ({ ...r, media: r.media.map(m => {
        if (m.state !== 'uploading') return m;
        const p = Math.min(1, (m.progress || 0) + 0.04);
        return p >= 1 ? { ...m, state: 'done', progress: 1, sizeText: '640 KB' } : { ...m, progress: p, sizeText: Math.round(p * 640) + ' dari 640 KB' };
      }) })));
    }, 400);
    return () => clearInterval(t);
  }, []);
  const head = (t, n) => (
    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline', padding: '4px 0 0' }}>
      <h3 style={{ margin: 0, font: 'var(--type-title-s)', color: 'var(--ink-1)', whiteSpace: 'nowrap' }}>{t}</h3>
      <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{n + ' laporan'}</span>
    </div>
  );
  return (
    <div style={{ position: 'relative', width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="Laporan Saya" />
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', padding: '0 16px 24px', display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '10px 12px', borderRadius: 12, background: 'var(--paper-2)', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>
          <Icon name="info" size={18} color="var(--brand-800)" />
          <span>Teks laporan dan foto dikirim terpisah. Laporan tetap diproses walau foto belum selesai terunggah.</span>
        </div>
        {head('Sedang diproses', processing.length)}
        {processing.map(r => <MyReportCard key={r.id} {...r} />)}
        {head('Selesai diproses', done.length)}
        {done.map((r, i) => <MyReportCard key={r.id} {...r} adjustment={i === 0 && window.SIGAP_T7 ? window.SIGAP_T7.adjustment : undefined} onDisputeCategory={() => {}} onAppeal={() => { setAppealFor(r.id); setAppealText(''); }} />)}
      </div>
      <BottomNav active="reports" onChange={onTab} />
      {appealFor ? (
        <BottomSheet modal onDismiss={() => setAppealFor(null)}>
          <div style={{ padding: '4px 20px 16px', display: 'flex', flexDirection: 'column', gap: 12 }}>
            <h2 style={{ margin: 0, font: 'var(--type-title-l)', color: 'var(--ink-1)' }}>Ajukan banding</h2>
            <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Ditinjau moderator yang berbeda dari yang menghapus, paling lambat 3×24 jam kerja. Banding hanya bisa diajukan satu kali.</p>
            <TextArea label="Kenapa menurutmu ini keliru?" value={appealText} onChange={setAppealText} rows={3} maxLength={400} helper="Tambahkan detail yang bisa dicek, misalnya patokan lokasi atau waktu." />
            <div style={{ display: 'flex', gap: 8 }}>
              <Button variant="secondary" onClick={() => setAppealFor(null)}>Batal</Button>
              <Button fullWidth disabled={appealText.trim().length < 10} style={{ flex: 1 }} onClick={() => { setDone(list => list.map(r => r.id === appealFor ? { ...r, moderation: { ...r.moderation, appealed: true } } : r)); setAppealFor(null); setToast('Banding terkirim. Kami beri tahu hasilnya.'); }}>Kirim banding</Button>
            </div>
          </div>
        </BottomSheet>
      ) : null}
      {toast ? <div style={{ position: 'absolute', left: 12, right: 12, bottom: 92, zIndex: 14 }}><Snackbar message={toast} /></div> : null}
    </div>
  );
}
Object.assign(window, { MyReports });
