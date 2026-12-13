function HomeToggle({ mode, onChange }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  const opt = (k, icon, label) => {
    const on = mode === k;
    return (
      <button key={k} type="button" aria-pressed={on} onClick={() => onChange(k)}
        style={{ flex: 1, minHeight: 40, display: 'inline-flex', alignItems: 'center', justifyContent: 'center', gap: 6, border: 0, borderRadius: 999, background: on ? 'var(--brand-800)' : 'transparent', color: on ? 'var(--on-action)' : 'var(--ink-2)', font: on ? 'var(--type-label-l)' : 'var(--type-body-m)', cursor: 'pointer', transition: 'background var(--dur-short) var(--ease-standard)' }}>
        <Icon name={icon} size={18} fill={on} />{label}
      </button>
    );
  };
  return (
    <div role="group" aria-label="Tampilan beranda" style={{ display: 'flex', gap: 4, padding: 4, margin: '8px 12px 0', borderRadius: 999, background: 'var(--white)', boxShadow: 'var(--elev-1)' }}>
      {[opt('map', 'map', 'Peta'), opt('feed', 'view_agenda', 'Feed')]}
    </div>
  );
}

function FeedScreen({ onOpenIncident, onTab, onSearch, onBell, onComment, onMode }) {
  const { IncidentFeedCard, CategoryChip, BottomNav, Fab, Snackbar, Icon, Button, SystemNote } = window.SIGAPRIDesignSystem_796cd8;
  const F = window.SIGAP_T7.feed;
  const [sel, setSel] = React.useState([]);
  const [sort, setSort] = React.useState('distance');
  const [confirmed, setConfirmed] = React.useState({});
  const [toast, setToast] = React.useState(null);
  React.useEffect(() => { if (!toast) return; const t = setTimeout(() => setToast(null), 2800); return () => clearTimeout(t); }, [toast]);
  const toggle = k => setSel(s => s.includes(k) ? s.filter(x => x !== k) : s.concat([k]));
  const list = F.filter(i => sel.length === 0 || sel.includes(i.category));
  const sorted = sort === 'distance' ? list : list.slice().sort((a, b) => (b.reports || 0) - (a.reports || 0));
  return (
    <div style={{ position: 'relative', width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <div style={{ flexShrink: 0, background: 'var(--paper)' }}>
        <SearchBar onBell={onBell} onSearch={onSearch} />
        <HomeToggle mode="feed" onChange={k => k === 'map' && onMode && onMode('map')} />
        <div style={{ display: 'flex', gap: 8, overflowX: 'auto', padding: '8px 12px 0', scrollbarWidth: 'none' }}>
          {['fire', 'flood', 'road', 'landslide', 'other'].map(k => <CategoryChip key={k} category={k} selected={sel.includes(k)} onClick={() => toggle(k)} />)}
        </div>
      </div>
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', overflowX: 'hidden', scrollbarWidth: 'none', padding: '4px 12px 24px', display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 4, paddingLeft: 4 }}>
          <span style={{ flex: 1, font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{sorted.length + ' kejadian dalam 2 km'}</span>
          <Button variant="text" icon="swap_vert" onClick={() => { const n = sort === 'distance' ? 'reports' : 'distance'; setSort(n); setToast(n === 'distance' ? 'Diurutkan menurut jarak' : 'Diurutkan menurut jumlah laporan'); }}>{sort === 'distance' ? 'Terdekat' : 'Terbanyak'}</Button>
        </div>
        {sorted.map(i => (
          <IncidentFeedCard key={i.id} {...i} confirmed={!!confirmed[i.id]}
            onOpen={() => onOpenIncident && onOpenIncident(i.id)}
            onConfirm={() => { const on = !confirmed[i.id]; setConfirmed(c => ({ ...c, [i.id]: on })); setToast(on ? 'Konfirmasi dicatat. Ini sinyal, bukan verifikasi resmi.' : 'Konfirmasi dibatalkan.'); }}
            onComment={() => onComment && onComment(i.id)} />
        ))}
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '12px 14px', borderRadius: 12, background: 'var(--paper-2)', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>
          <Icon name="view_agenda" size={18} color="var(--brand-800)" />
          <span>Satu kartu berarti satu kejadian, bukan satu laporan. Laporan tentang kejadian yang sama digabung sistem.</span>
        </div>
      </div>
      <div style={{ position: 'absolute', right: 16, bottom: 96, zIndex: 8 }}><Fab label="Lapor" /></div>
      <BottomNav active="home" onChange={onTab} />
      {toast ? <div style={{ position: 'absolute', left: 12, right: 12, bottom: 92, zIndex: 12 }}><Snackbar message={toast} /></div> : null}
    </div>
  );
}
Object.assign(window, { FeedScreen, HomeToggle });
