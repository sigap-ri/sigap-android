function StillHappeningScreen() {
  const { BottomSheet, CategoryGlyph, StatusChip, Button, Snackbar } = window.SIGAPRIDesignSystem_796cd8;
  const [open, setOpen] = React.useState(true);
  const [answer, setAnswer] = React.useState(null);
  const choose = a => { setAnswer(a); setOpen(false); };
  const msg = answer === 'yes' ? 'Terima kasih. Jawaban "Masih terjadi" dicatat.' : answer === 'no' ? 'Terima kasih. Jawaban "Sudah selesai" dicatat.' : 'Pertanyaan ditutup.';
  return (
    <div style={{ position: 'relative', width: 360, height: 800, overflow: 'hidden' }}>
      <HomeScreen selectedId="slide-ciliwung" inert={open} />
      {open ? (
        <BottomSheet modal onDismiss={() => choose(null)}>
          <div style={{ padding: '6px 24px 20px', display: 'flex', flexDirection: 'column', gap: 16 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
              <CategoryGlyph category="landslide" status="monitoring" size={44} />
              <div style={{ display: 'flex', flexDirection: 'column', gap: 2, minWidth: 0 }}>
                <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>Longsor · Tebing Kali Ciliwung</span>
                <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Bali Mester, Jatinegara · 120 m darimu</span>
              </div>
            </div>
            <div><StatusChip status="monitoring" meta="diperbarui 3 jam lalu" /></div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
              <h2 style={{ margin: 0, font: 'var(--type-headline-l)', color: 'var(--ink-1)' }}>Masih terjadi?</h2>
              <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Kamu berada di dekat lokasi ini. Jawabanmu membantu warga lain mengetahui kondisi terkini.</p>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <Button size="lg" fullWidth onClick={() => choose('yes')}>Masih terjadi</Button>
              <Button size="lg" variant="secondary" fullWidth onClick={() => choose('no')}>Sudah selesai</Button>
              <Button variant="text" onClick={() => choose(null)} style={{ alignSelf: 'center' }}>Tidak tahu</Button>
            </div>
            <p style={{ margin: 0, font: 'var(--type-body-s)', color: 'var(--ink-3)', textAlign: 'center', textWrap: 'pretty' }}>Jawaban dikirim tanpa nama. Status berubah setelah beberapa warga memberi jawaban yang sama.</p>
          </div>
        </BottomSheet>
      ) : (
        <div style={{ position: 'absolute', left: 12, right: 12, bottom: 92, zIndex: 12 }}>
          <Snackbar message={msg} actionLabel="Ulangi" onAction={() => { setAnswer(null); setOpen(true); }} />
        </div>
      )}
    </div>
  );
}
Object.assign(window, { StillHappeningScreen });
