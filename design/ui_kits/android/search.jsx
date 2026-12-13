const SEARCH_ICONS = { street: 'road', area: 'location_city', place: 'place' };

function SearchScreen({ query = '', onBack, onPick }) {
  const { Icon, IconButton, CategoryChip, EmptyState, Button } = window.SIGAPRIDesignSystem_796cd8;
  const S = window.SIGAP_T5.search;
  const [q, setQ] = React.useState(query);
  const typing = q.trim().length > 0;
  const results = S.results.filter(r => r.name.toLowerCase().indexOf(q.trim().toLowerCase()) !== -1 || r.detail.toLowerCase().indexOf(q.trim().toLowerCase()) !== -1);
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <div style={{ display: 'flex', alignItems: 'center', gap: 4, padding: '8px 4px', flexShrink: 0 }}>
        <IconButton icon="arrow_back" label="Kembali" onClick={onBack} color="var(--ink-1)" />
        <label style={{ flex: 1, minWidth: 0, height: 48, borderRadius: 24, background: 'var(--white)', border: '1px solid var(--line-strong)', display: 'flex', alignItems: 'center', gap: 8, padding: '0 4px 0 14px' }}>
          <input value={q} onChange={e => setQ(e.target.value)} placeholder="Cari jalan atau kelurahan" aria-label="Cari jalan atau kelurahan"
            style={{ flex: 1, minWidth: 0, border: 0, outline: 'none', background: 'none', fontFamily: 'var(--font-sans)', fontSize: 16, color: 'var(--ink-1)' }} />
          {typing ? <IconButton icon="close" label="Hapus pencarian" onClick={() => setQ('')} color="var(--ink-2)" /> : <span style={{ width: 8 }}></span>}
        </label>
      </div>
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', paddingBottom: 24 }}>
        {!typing ? (
          <React.Fragment>
            <div style={{ padding: '4px 16px 10px', display: 'flex', gap: 8, flexWrap: 'wrap', columnGap: 8, rowGap: 0 }}>
              <CategoryChip label="Sekitarku" icon="my_location" onClick={() => onPick && onPick(S.results[1])} />
              <CategoryChip label="Area Pantau" icon="radar" onClick={() => onPick && onPick(S.results[1])} />
            </div>
            <h3 style={{ margin: 0, padding: '8px 16px', font: 'var(--type-title-s)', color: 'var(--ink-2)', whiteSpace: 'nowrap' }}>Pencarian terakhir</h3>
            <div style={{ borderTop: '1px solid var(--line)' }}>
              {S.recent.map((r, i) => (
                <div key={r} style={{ display: 'flex', alignItems: 'center', borderBottom: '1px solid var(--line)' }}>
                  <button type="button" onClick={() => setQ(r)} style={{ flex: 1, minHeight: 56, display: 'flex', alignItems: 'center', gap: 14, padding: '0 8px 0 16px', border: 0, background: 'none', textAlign: 'left', cursor: 'pointer' }}>
                    <Icon name="history" size={20} color="var(--ink-3)" />
                    <span style={{ flex: 1, font: 'var(--type-body-l)', color: 'var(--ink-1)' }}>{r}</span>
                  </button>
                  <IconButton icon="close" label={'Hapus ' + r + ' dari riwayat'} color="var(--ink-3)" />
                </div>
              ))}
            </div>
          </React.Fragment>
        ) : results.length ? (
          <div style={{ borderTop: '1px solid var(--line)' }}>
            {results.map(r => (
              <button key={r.name} type="button" onClick={() => onPick && onPick(r)}
                style={{ width: '100%', minHeight: 72, display: 'flex', alignItems: 'center', gap: 14, padding: '10px 8px 10px 16px', border: 0, borderBottom: '1px solid var(--line)', background: 'none', textAlign: 'left', cursor: 'pointer' }}>
                <span style={{ width: 40, height: 40, flexShrink: 0, borderRadius: '50%', background: 'var(--paper-2)', color: 'var(--ink-2)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
                  <Icon name={SEARCH_ICONS[r.kind]} size={20} />
                </span>
                <span style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 2 }}>
                  <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{r.name}</span>
                  <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{r.detail}</span>
                  {r.active ? <span style={{ display: 'inline-flex', alignItems: 'center', gap: 4, font: 'var(--type-label-m)', color: 'var(--brand-800)', marginTop: 2 }}><Icon name="warning" size={14} />{r.active}</span> : null}
                </span>
                <Icon name="chevron_right" size={22} color="var(--ink-3)" />
              </button>
            ))}
          </div>
        ) : (
          <div style={{ paddingTop: 32 }}>
            <EmptyState icon="search_off" title={'Tidak ada hasil untuk “' + q.trim() + '”'} body="Coba nama jalan atau kelurahan yang lebih umum, atau pilih titik langsung di peta."
              primaryLabel="Pilih di peta" onPrimary={onBack} />
          </div>
        )}
      </div>
    </div>
  );
}
Object.assign(window, { SearchScreen });
