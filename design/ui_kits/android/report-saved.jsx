function ReportSaved({ onMyReports, onClose }) {
  const { TopAppBar, Icon, MyReportCard, Button } = window.SIGAPRIDesignSystem_796cd8;
  const r = window.SIGAP_REPORTS.processing[0];
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="" navIcon="close" navLabel="Tutup" onBack={onClose || (() => {})} />
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', padding: '8px 16px 24px', display: 'flex', flexDirection: 'column', gap: 24 }}>
        <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'center', textAlign: 'center', gap: 12, padding: '8px 8px 0' }}>
          <span style={{ width: 72, height: 72, borderRadius: '50%', background: 'var(--brand-100)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <Icon name="download_done" size={36} color="var(--brand-800)" weight={500} />
          </span>
          <h2 style={{ margin: 0, font: 'var(--type-headline-l)', color: 'var(--ink-1)' }}>Laporan tersimpan</h2>
          <p style={{ margin: 0, font: 'var(--type-body-l)', color: 'var(--ink-1)', textWrap: 'pretty' }}>Akan dikirim otomatis saat ada sinyal.</p>
          <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Kamu boleh menutup aplikasi. Laporan tetap tersimpan di HP ini dan tidak akan hilang.</p>
        </div>
        <MyReportCard {...r} highlight={false} />
      </div>
      <div style={{ padding: '12px 16px 16px', display: 'flex', flexDirection: 'column', gap: 4, background: 'var(--white)', borderTop: '1px solid var(--line)', flexShrink: 0 }}>
        <Button fullWidth size="lg" onClick={onMyReports}>Lihat Laporan Saya</Button>
        <Button fullWidth variant="text" onClick={onClose}>Kembali ke peta</Button>
      </div>
    </div>
  );
}
Object.assign(window, { ReportSaved });
