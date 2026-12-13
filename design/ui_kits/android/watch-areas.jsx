const AREA_M_PER_PX = 15;
const AREA_KIT_ICONS = { current: 'my_location', home: 'home', work: 'work', other: 'location_on' };
function fmtRadius(v) { return v >= 1000 ? String(v / 1000).replace('.', ',') + ' km' : v + ' m'; }
function initialAreas() { return window.SIGAP_T3.areas.map(a => a.x == null ? { ...a, x: 96, y: 690 } : { ...a }); }

function AreaCircle({ area, selected }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  const r = area.radius / AREA_M_PER_PX;
  const off = !area.enabled;
  const isCur = area.kind === 'current';
  const ease = ' var(--dur-medium) var(--ease-standard)';
  return (
    <React.Fragment>
      <div style={{ position: 'absolute', left: area.x - r, top: area.y - r, width: r * 2, height: r * 2, borderRadius: '50%', boxSizing: 'border-box', background: off ? 'color-mix(in srgb, var(--ink-3) 8%, transparent)' : 'color-mix(in srgb, var(--brand-800) ' + (selected ? 15 : 8) + '%, transparent)', border: (selected ? 2 : 1.5) + 'px ' + (isCur || off ? 'dashed' : 'solid') + ' ' + (off ? 'var(--ink-3)' : 'var(--brand-600)'), transition: 'left' + ease + ', top' + ease + ', width' + ease + ', height' + ease, pointerEvents: 'none' }}></div>
      {isCur ? <UserDot x={area.x} y={area.y} /> : null}
      <div style={{ position: 'absolute', left: area.x, top: area.y + (isCur ? 28 : 0), transform: 'translate(-50%,-50%)', display: 'inline-flex', alignItems: 'center', gap: 4, height: 28, padding: '0 10px 0 6px', boxSizing: 'border-box', borderRadius: 999, background: selected ? 'var(--brand-800)' : 'var(--white)', color: selected ? 'var(--white)' : (off ? 'var(--ink-3)' : 'var(--brand-800)'), boxShadow: 'var(--elev-2)', font: 'var(--type-label-m)', whiteSpace: 'nowrap', pointerEvents: 'none', transition: 'left' + ease + ', top' + ease }}>
        <Icon name={AREA_KIT_ICONS[area.kind] || 'location_on'} size={16} fill={!isCur} />{area.name || 'Area baru'}
      </div>
    </React.Fragment>
  );
}

function AreaMap({ areas, height, focusY, selectedId, onPick, children }) {
  const top = Math.max(height - 800, Math.min(0, Math.round(height / 2 - focusY)));
  const ref = React.useRef(null);
  const pick = e => {
    if (!onPick) return;
    const r = ref.current.getBoundingClientRect();
    const s = r.width / 360;
    onPick({ x: Math.round((e.clientX - r.left) / s), y: Math.round((e.clientY - r.top) / s - top) });
  };
  return (
    <div ref={ref} onClick={pick} style={{ position: 'relative', height: height, overflow: 'hidden', flexShrink: 0, cursor: onPick ? 'crosshair' : 'default' }}>
      <div style={{ position: 'absolute', left: 0, width: 360, top: top, height: 800, transition: 'top var(--dur-long) var(--ease-standard)' }}>
        <MapCanvas>{areas.map(a => <AreaCircle key={a.id} area={a} selected={a.id === selectedId} />)}</MapCanvas>
      </div>
      <OsmAttribution style={{ right: 6, bottom: onPick ? 30 : 6 }} />
      {children}
    </div>
  );
}

function MapHint({ icon, children, style }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  return <span style={{ position: 'absolute', display: 'inline-flex', alignItems: 'center', gap: 4, height: 26, padding: '0 10px 0 7px', borderRadius: 999, background: 'var(--white)', boxShadow: 'var(--elev-1)', font: 'var(--type-label-m)', color: 'var(--ink-2)', pointerEvents: 'none', whiteSpace: 'nowrap', ...style }}><Icon name={icon} size={14} />{children}</span>;
}

function WatchAreasScreen({ startEditing, onTab }) {
  const { TopAppBar, WatchAreaItem, Button, Icon, BottomNav, BottomSheet, TextField, Slider, Snackbar } = window.SIGAPRIDesignSystem_796cd8;
  const [areas, setAreas] = React.useState(initialAreas);
  const [draft, setDraft] = React.useState(() => { const a = startEditing && initialAreas().find(x => x.id === startEditing); return a ? { ...a } : null; });
  const [toast, setToast] = React.useState(null);
  React.useEffect(() => { if (!toast) return; const t = setTimeout(() => setToast(null), 3200); return () => clearTimeout(t); }, [toast]);
  const upd = patch => setDraft(d => ({ ...d, ...patch }));
  const save = () => {
    setAreas(list => draft.isNew ? [...list, { ...draft, isNew: false, active: 0 }] : list.map(a => a.id === draft.id ? { ...draft } : a));
    setToast('Area ' + draft.name + ' disimpan · radius ' + fmtRadius(draft.radius));
    setDraft(null);
  };
  const remove = () => { setAreas(list => list.filter(a => a.id !== draft.id)); setToast('Area ' + draft.name + ' dihapus'); setDraft(null); };
  const toggle = (id, on) => { const a = areas.find(x => x.id === id); setAreas(list => list.map(x => x.id === id ? { ...x, enabled: on } : x)); setToast('Notifikasi area ' + a.name + (on ? ' dinyalakan' : ' dimatikan')); };
  const snack = toast ? <div style={{ position: 'absolute', left: 12, right: 12, bottom: draft ? 84 : 92, zIndex: 12 }}><Snackbar message={toast} /></div> : null;

  if (draft) {
    const shown = draft.isNew ? [...areas, draft] : areas.map(a => a.id === draft.id ? draft : a);
    const isCur = draft.kind === 'current';
    return (
      <div style={{ position: 'relative', width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
        <TopAppBar title={draft.isNew ? 'Tambah area' : 'Ubah area'} navIcon="close" navLabel="Batal" onBack={() => setDraft(null)} />
        <AreaMap areas={shown} height={272} focusY={draft.y} selectedId={draft.id} onPick={isCur ? null : p => upd(p)}>
          <MapHint icon={isCur ? 'my_location' : 'touch_app'} style={{ left: 8, top: 8 }}>{isCur ? 'Titik pusat mengikuti lokasimu' : 'Ketuk peta untuk memindahkan titik pusat'}</MapHint>
        </AreaMap>
        <BottomSheet style={{ flex: 1, minHeight: 0, marginTop: -24, position: 'relative', zIndex: 2 }}>
          <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', padding: '4px 20px 16px', display: 'flex', flexDirection: 'column', gap: 16 }}>
            {isCur ? (
              <div style={{ display: 'flex', gap: 12, alignItems: 'flex-start' }}>
                <Icon name="my_location" size={22} color="var(--brand-800)" />
                <div style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
                  <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>Lokasi saat ini</span>
                  <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>Titik pusat hanya diperbarui saat kamu membuka aplikasi. SIGAP RI tidak melacak lokasimu di latar belakang.</span>
                </div>
              </div>
            ) : (
              <React.Fragment>
                <TextField label="Nama area" value={draft.name} placeholder="Contoh: Sekolah anak" onChange={v => upd({ name: v })} />
                <TextField label="Alamat atau patokan" leadingIcon="search" value={draft.address} placeholder="Cari jalan atau kelurahan" onChange={v => upd({ address: v })} />
              </React.Fragment>
            )}
            <Slider label="Radius" min={500} max={3000} step={500} value={draft.radius} format={fmtRadius} onChange={v => upd({ radius: v })}
              marks={[{ value: 500, label: '500 m' }, { value: 1000, label: '1 km' }, { value: 2000, label: '2 km' }, { value: 3000, label: '3 km' }]} />
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>
              <Icon name="notifications" size={16} color="var(--brand-800)" />
              <span>Kamu diberi tahu jika ada kejadian baru, update resmi, atau perubahan status di dalam lingkaran ini. Radius 500 m–3 km; batas 5 area masih asumsi desain.</span>
            </div>
          </div>
          <div style={{ padding: '10px 16px 16px', borderTop: '1px solid var(--line)', display: 'flex', gap: 8, flexShrink: 0 }}>
            {!draft.isNew && !isCur ? <Button variant="text" icon="delete" onClick={remove} style={{ color: 'var(--error)' }}>Hapus</Button> : null}
            <Button fullWidth disabled={!draft.name.trim()} onClick={save} style={{ flex: 1 }}>Simpan area</Button>
          </div>
        </BottomSheet>
        {snack}
      </div>
    );
  }

  return (
    <div style={{ position: 'relative', width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="Area Pantau" />
      <AreaMap areas={areas} height={260} focusY={310}>
        {areas.filter(a => a.far).map(a => <MapHint key={a.id} icon="south_west" style={{ left: 8, bottom: 8 }}>{a.name + ' · ' + a.far + ' dari sini'}</MapHint>)}
      </AreaMap>
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', padding: '16px 16px 24px', display: 'flex', flexDirection: 'column', gap: 16 }}>
        <div style={{ display: 'flex', gap: 12, alignItems: 'flex-start', padding: '12px 14px', borderRadius: 12, background: 'var(--paper-2)' }}>
          <Icon name="radar" size={20} color="var(--brand-800)" />
          <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
            <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>Notifikasi dikirim berdasarkan area ini</span>
            <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Kamu diberi tahu jika ada kejadian di dalam lingkaran yang kamu pilih. SIGAP RI tidak melacak lokasimu di latar belakang; “Lokasi saat ini” hanya diperbarui saat kamu membuka aplikasi.</span>
          </div>
        </div>
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'baseline' }}>
          <h3 style={{ margin: 0, font: 'var(--type-title-m)', color: 'var(--ink-1)', whiteSpace: 'nowrap' }}>Area kamu</h3>
          <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{areas.length + ' dari 5 area'}</span>
        </div>
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, overflow: 'hidden' }}>
          {areas.map((a, i) => (
            <React.Fragment key={a.id}>
              {i > 0 ? <div style={{ height: 1, background: 'var(--line)', marginLeft: 68 }}></div> : null}
              <WatchAreaItem kind={a.kind} name={a.name} address={a.address} radiusText={fmtRadius(a.radius)} activeCount={a.enabled ? a.active : undefined} note={a.enabled ? a.note : 'Notifikasi mati'} enabled={a.enabled} onToggle={on => toggle(a.id, on)} onEdit={() => setDraft({ ...a })} />
            </React.Fragment>
          ))}
        </div>
        <div><Button variant="secondary" icon="add" disabled={areas.length >= 5} onClick={() => setDraft({ id: 'new-' + Date.now(), kind: 'other', name: '', address: '', radius: 1000, enabled: true, x: 110, y: 250, isNew: true })}>Tambah area</Button></div>
      </div>
      <BottomNav active="watch" onChange={onTab} />
      {snack}
    </div>
  );
}
Object.assign(window, { WatchAreasScreen, AreaMap, AreaCircle, MapHint, fmtRadius });
