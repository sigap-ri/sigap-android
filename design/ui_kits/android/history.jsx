function HistoryScreen({ onBack, onOpen }) {
  const { TopAppBar, CategoryChip, CategoryGlyph, StatusChip, Icon, EmptyState, Button } = window.SIGAPRIDesignSystem_796cd8;
  const H = window.SIGAP_T5.history;
  const [cats, setCats] = React.useState([]);
  const [mine, setMine] = React.useState(false);
  const toggle = k => setCats(s => s.includes(k) ? s.filter(x => x !== k) : s.concat([k]));
  const list = H.filter(h => (cats.length === 0 || cats.includes(h.category)) && (!mine || h.mine));
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="Riwayat kejadian" onBack={onBack || (() => {})} actions={[{ icon: 'calendar_month', label: 'Pilih rentang tanggal' }]} />
      <div style={{ display: 'flex', gap: 8, overflowX: 'auto', padding: '0 16px 12px', scrollbarWidth: 'none', flexShrink: 0 }}>
        <CategoryChip label="Laporan saya" icon="person" selected={mine} onClick={() => setMine(m => !m)} />
        {['fire', 'flood', 'road', 'landslide', 'other'].map(k => <CategoryChip key={k} category={k} selected={cats.includes(k)} onClick={() => toggle(k)} />)}
      </div>
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', padding: '0 16px 24px', display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '10px 12px', borderRadius: 12, background: 'var(--paper-2)', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>
          <Icon name="history" size={18} color="var(--brand-800)" />
          <span>Kejadian yang sudah selesai tidak tampil di peta. Disimpan 90 hari.</span>
        </div>
        {list.length ? list.map(h => (
          <button key={h.id} type="button" onClick={() => onOpen && onOpen(h)}
            style={{ width: '100%', textAlign: 'left', background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: 14, display: 'flex', gap: 12, alignItems: 'flex-start', cursor: 'pointer', fontFamily: 'var(--font-sans)' }}>
            <CategoryGlyph category={h.category} status="resolved" size={36} />
            <span style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 4 }}>
              <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{window.SIGAP_CATEGORY_LABELS[h.category] + ' · ' + h.place}</span>
              <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{h.area + ' · ' + h.period}</span>
              <span style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap', marginTop: 2 }}>
                <StatusChip status="resolved" />
                <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{h.reports + ' laporan'}</span>
                {h.mine ? <span style={{ display: 'inline-flex', alignItems: 'center', gap: 3, font: 'var(--type-label-m)', color: 'var(--brand-800)' }}><Icon name="person" size={14} />Kamu melapor</span> : null}
              </span>
              <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)', marginTop: 2 }}>{h.duration}</span>
              <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4, font: 'var(--type-body-s)', color: 'var(--ink-3)' }}><Icon name="account_balance" size={14} fill color="var(--brand-800)" />{'Ditutup oleh ' + h.closedBy}</span>
            </span>
            <Icon name="chevron_right" size={22} color="var(--ink-3)" />
          </button>
        )) : (
          <div style={{ paddingTop: 24 }}>
            <EmptyState icon="filter_alt_off" title="Tidak ada yang cocok" body="Coba lepas beberapa filter kategori." primaryLabel="Lepas semua filter" onPrimary={() => { setCats([]); setMine(false); }} />
          </div>
        )}
      </div>
    </div>
  );
}
Object.assign(window, { HistoryScreen });
