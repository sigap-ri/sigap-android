const SHEET_TOPS = { peek: 560, half: 404, full: 128 };
const SHEET_ORDER = ['peek', 'half', 'full'];

function SearchBar({ onBell, onSearch }) {
  const { Icon, IconButton } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <div style={{ margin: '8px 12px 0', height: 56, borderRadius: 28, background: 'var(--white)', boxShadow: 'var(--elev-2)', display: 'flex', alignItems: 'center', gap: 4, padding: '0 4px 0 4px' }}>
      <button type="button" onClick={onSearch} style={{ flex: 1, minWidth: 0, minHeight: 48, display: 'flex', alignItems: 'center', gap: 12, padding: '0 12px', border: 0, background: 'none', textAlign: 'left', cursor: 'pointer' }}>
        <Icon name="search" color="var(--ink-2)" />
        <span style={{ flex: 1, font: 'var(--type-body-l)', color: 'var(--ink-3)' }}>Cari jalan atau kelurahan</span>
      </button>
      <IconButton icon="notifications" label="Notifikasi, 3 belum dibaca" badge={3} color="var(--ink-1)" onClick={onBell} />
    </div>
  );
}

function SheetGrip({ state, onCycle }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  const label = state === 'full' ? 'Perkecil daftar' : 'Perbesar daftar';
  return (
    <button type="button" aria-label={label} onClick={onCycle}
      style={{ position: 'absolute', top: 0, left: 0, right: 0, height: 48, border: 0, background: 'none', display: 'flex', alignItems: 'center', justifyContent: 'center', gap: 6, cursor: 'pointer', zIndex: 3 }}>
      <Icon name={state === 'full' ? 'keyboard_arrow_down' : 'keyboard_arrow_up'} size={18} color="var(--ink-3)" />
    </button>
  );
}

function DenseMapLayer({ onToast }) {
  const { MapPin, ClusterPin } = window.SIGAPRIDesignSystem_796cd8;
  const D = window.SIGAP_T4.dense;
  const [open, setOpen] = React.useState([]);
  const expand = c => { setOpen(o => o.concat([c.id])); if (onToast) onToast('Peta diperbesar · ' + c.count + ' kejadian dipisah'); };
  return (
    <React.Fragment>
      {D.pins.map(p => <MapPin key={p.id} category={p.category} status={p.status} count={p.reports} label={p.pinLabel} x={p.x} y={p.y} />)}
      {D.clusters.map(c => open.indexOf(c.id) === -1
        ? <ClusterPin key={c.id} count={c.count} categories={c.categories} x={c.x} y={c.y} onClick={() => expand(c)} />
        : Array.from({ length: Math.min(c.count, 4) }).map((_, i) => (
            <MapPin key={c.id + i} category={c.categories[i % c.categories.length]} status={i % 3 === 2 ? 'single_report' : 'active'} count={i % 3 === 2 ? 1 : 2 + i * 3}
              label={null} x={c.x + (i % 2 ? 30 : -30)} y={c.y + (i < 2 ? -18 : 40)} />
          )))}
    </React.Fragment>
  );
}

function HomeScreen({ offline = false, dense = false, initialSheet, onOpenIncident, selectedId, inert = false, onBell, onSafety, onSearch, onTab, onMode }) {
  const { MapPin, CategoryChip, IncidentCard, BottomSheet, BottomNav, Fab, IconButton, OfflineBanner, Icon, Button, Snackbar } = window.SIGAPRIDesignSystem_796cd8;
  const D = window.SIGAP_DATA;
  const cats = window.SIGAP_CATEGORY_LABELS;
  const [sel, setSel] = React.useState([]);
  const [history, setHistory] = React.useState(false);
  const [tab, setTab] = React.useState('home');
  const [sheet, setSheet] = React.useState(initialSheet || (offline ? 'half' : 'peek'));
  const [toast, setToast] = React.useState(null);
  React.useEffect(() => { if (!toast) return; const t = setTimeout(() => setToast(null), 2800); return () => clearTimeout(t); }, [toast]);
  const toggle = k => setSel(s => s.includes(k) ? s.filter(x => x !== k) : [...s, k]);
  const matches = i => sel.length === 0 || sel.includes(i.category);
  const pins = D.incidents.filter(i => matches(i) && (i.status !== 'resolved' || history));
  const list = D.incidents.filter(i => matches(i) && i.status !== 'resolved');
  const sheetTop = SHEET_TOPS[sheet] + (!offline && onMode && sheet !== 'full' ? 48 : 0);
  const cycle = () => setSheet(s => SHEET_ORDER[(SHEET_ORDER.indexOf(s) + 1) % 3]);
  const open = id => onOpenIncident && onOpenIncident(id);
  const alertInArea = list.find(i => i.status === 'active');
  return (
    <div style={{ position: 'relative', width: 360, height: 800, overflow: 'hidden', background: 'var(--paper)', pointerEvents: inert ? 'none' : 'auto' }}>
      <MapCanvas muted={offline}>
        {dense ? <DenseMapLayer onToast={setToast} /> : pins.map(i => <MapPin key={i.id} category={i.category} status={i.status} count={i.reports} label={i.pinLabel} x={i.x} y={i.y} selected={selectedId === i.id} onClick={() => open(i.id)} />)}
        <UserDot x={D.user.x} y={D.user.y} />
      </MapCanvas>
      <div style={{ position: 'absolute', top: 0, left: 0, right: 0, zIndex: 4 }}>
        {offline ? <OfflineBanner lastSync="10.32" detail="1 laporan menunggu dikirim" onRetry={() => {}} /> : <SearchBar onBell={onBell} onSearch={onSearch} />}
        {!offline && onMode ? <HomeToggle mode="map" onChange={k => k === 'feed' && onMode('feed')} /> : null}
        <div style={{ display: 'flex', gap: 8, overflowX: 'auto', padding: '8px 12px 0', scrollbarWidth: 'none' }}>
          {['fire', 'flood', 'road', 'landslide', 'other'].map(k => <CategoryChip key={k} category={k} onMap selected={sel.includes(k)} onClick={() => toggle(k)} />)}
          <CategoryChip label="Riwayat" icon="history" onMap selected={history} onClick={() => setHistory(h => !h)} />
        </div>
      </div>
      {sheet !== 'full' ? <OsmAttribution style={{ left: 8, top: sheetTop - 30, zIndex: 5, transition: 'top var(--dur-long) var(--ease-standard)' }} /> : null}
      <div style={{ position: 'absolute', right: 16, zIndex: (offline || sheet === 'full') ? 8 : 5, ...((offline || sheet === 'full') ? { bottom: 96 } : { top: sheetTop - 76 }), transition: 'top var(--dur-long) var(--ease-standard)' }}><Fab label="Lapor" /></div>
      {!offline && sheet !== 'full' ? <div style={{ position: 'absolute', right: 20, top: sheetTop - 140, zIndex: 5, transition: 'top var(--dur-long) var(--ease-standard)' }}><IconButton icon="my_location" label="Lokasi saya" variant="surface" /></div> : null}
      <div style={{ position: 'absolute', left: 0, right: 0, top: sheetTop, bottom: 80, zIndex: 6, transition: 'top var(--dur-long) var(--ease-standard)' }}>
        <BottomSheet style={{ height: '100%', position: 'relative' }}>
          <SheetGrip state={sheet} onCycle={cycle} />
          <div style={{ padding: '2px 16px 8px', display: 'flex', alignItems: 'flex-start', gap: 8 }}>
            <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 2 }}>
              <span style={{ font: 'var(--type-title-m)', color: 'var(--ink-1)' }}>{offline ? 'Kejadian terdekat · tersimpan' : 'Kejadian di sekitarmu'}</span>
              <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{offline ? 'Diurutkan menurut jarak dari lokasi terakhirmu' : list.length + ' kejadian dalam 2 km · ' + D.user.area}</span>
            </div>
          </div>
          {offline ? (
            <div style={{ margin: '0 16px 4px', padding: '10px 12px', borderRadius: 12, background: 'var(--paper)', display: 'flex', gap: 10, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>
              <Icon name="schedule_send" size={18} color="var(--brand-800)" />
              <span>Kamu tetap bisa melapor. Laporan disimpan di HP dan dikirim otomatis saat sinyal kembali.</span>
            </div>
          ) : null}
          {!offline && alertInArea && onSafety ? (
            <div style={{ margin: '0 16px 6px', padding: '8px 4px 8px 12px', borderRadius: 12, background: 'var(--paper-2)', display: 'flex', alignItems: 'center', gap: 8 }}>
              <Icon name="volunteer_activism" size={18} color="var(--brand-800)" />
              <span style={{ flex: 1, font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>Ada kejadian di areamu.</span>
              <Button variant="text" onClick={onSafety}>Kabari keluarga</Button>
            </div>
          ) : null}
          <div style={{ flex: 1, overflowY: 'auto', overflowX: 'hidden', scrollbarWidth: 'none', minHeight: 0 }}>
            {list.map((i, n) => (
              <React.Fragment key={i.id}>
                {n > 0 ? <div style={{ height: 1, background: 'var(--line)', marginLeft: 68 }}></div> : null}
                <IncidentCard category={i.category} status={i.status} statusMeta={i.statusMeta}
                  title={offline ? cats[i.category] + ' · ' + i.dist + ' ' + i.dir + ' · ' + i.age : cats[i.category] + ' · ' + i.street}
                  subtitle={offline ? i.street + ', ' + i.area : i.area + ' · ' + i.dist}
                  reports={offline ? undefined : i.reports} official={offline ? undefined : i.official} onClick={() => open(i.id)} />
              </React.Fragment>
            ))}
          </div>
        </BottomSheet>
      </div>
      <div style={{ position: 'absolute', left: 0, right: 0, bottom: 0, zIndex: 7 }}><BottomNav active={tab} onChange={k => { if (onTab) onTab(k); else setTab(k); }} /></div>
      {toast ? <div style={{ position: 'absolute', left: 12, right: 12, bottom: 92, zIndex: 12 }}><Snackbar message={toast} /></div> : null}
    </div>
  );
}
window.SIGAP_CATEGORY_LABELS = { fire: 'Kebakaran', flood: 'Banjir', road: 'Jalan tertutup', landslide: 'Longsor', other: 'Lainnya' };
Object.assign(window, { HomeScreen, SearchBar, DenseMapLayer, SheetGrip, SHEET_TOPS });
