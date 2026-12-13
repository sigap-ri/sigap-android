const NOTIF_ROUTES = { n1: 'area', n2: 'official', n3: 'merged', n4: 'merged', n5: 'slide' };

function PushCard({ header, title, body, glyph, actions, onOpen }) {
  const { Logo, Button } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <div style={{ background: 'var(--white)', borderRadius: 24, overflow: 'hidden', flexShrink: 0 }}>
      <button type="button" onClick={onOpen} style={{ width: '100%', display: 'flex', gap: 12, alignItems: 'flex-start', padding: '14px 16px ' + (actions ? '4px' : '16px'), border: 0, background: 'none', textAlign: 'left', cursor: 'pointer', fontFamily: 'var(--font-sans)' }}>
        <Logo variant="appIcon" height={32} />
        <span style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 2 }}>
          <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{header}</span>
          <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{title}</span>
          <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{body}</span>
        </span>
        {glyph}
      </button>
      {actions ? <div style={{ display: 'flex', gap: 4, padding: '0 8px 6px 48px' }}>{actions.map(a => <Button key={a.label} variant="text" onClick={a.onClick}>{a.label}</Button>)}</div> : null}
    </div>
  );
}

function PushShade({ onOpen }) {
  const { CategoryGlyph, Icon } = window.SIGAPRIDesignSystem_796cd8;
  const go = k => onOpen && onOpen(k);
  return (
    <div style={{ position: 'relative', width: 360, height: 800, overflow: 'hidden' }}>
      <HomeScreen inert />
      <div style={{ position: 'absolute', inset: 0, background: 'var(--scrim-shade, rgba(10,22,41,.84))', zIndex: 20, padding: '24px 12px 20px', boxSizing: 'border-box', display: 'flex', flexDirection: 'column', gap: 8 }}>
        <PushCard header="SIGAP RI · Area Pantau: Rumah · 17.02" title="Banjir 400 m dari Rumah" body="Jl. Bidara Raya, Bidara Cina · 11 laporan warga"
          glyph={<CategoryGlyph category="flood" size={40} />} onOpen={() => go('area')}
          actions={[{ label: 'Lihat di peta', onClick: () => go('area') }, { label: 'Atur area', onClick: () => go('areas') }]} />
        <PushCard header="SIGAP RI · Update resmi · 15.20" title="Resmi · BPBD DKI Jakarta" body="Banjir Jl. Jatinegara Barat: Pos Manggarai Siaga 2. Warga bantaran Ciliwung diimbau bersiap mengungsi." onOpen={() => go('official')} />
        <PushCard header="SIGAP RI · Kejadian yang kamu ikuti · 14.48" title="Incident ini telah digabung dengan kejadian lain" body="“Genangan Jl. Kemanggisan Ilir” kini bagian dari “Banjir Jalan Kemanggisan Raya”. Ketuk untuk membuka."
          glyph={<span style={{ width: 40, height: 40, borderRadius: '50%', background: 'var(--brand-100)', color: 'var(--brand-800)', display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}><Icon name="call_merge" size={22} /></span>} onOpen={() => go('merged')} />
        <span style={{ marginTop: 'auto', font: 'var(--type-body-s)', color: 'var(--brand-200)', textAlign: 'center' }}>Ilustrasi notifikasi sistem Android · ketuk untuk membuka</span>
      </div>
    </div>
  );
}

function NotificationsScreen({ onBack, onOpen, onAreas }) {
  const { TopAppBar, NotificationItem, Button, Icon, Snackbar } = window.SIGAPRIDesignSystem_796cd8;
  const N = window.SIGAP_T3.notifications;
  const all = N.today.concat(N.yesterday);
  const [read, setRead] = React.useState({});
  const [toast, setToast] = React.useState(null);
  React.useEffect(() => { if (!toast) return; const t = setTimeout(() => setToast(null), 3200); return () => clearTimeout(t); }, [toast]);
  const open = n => {
    setRead(r => ({ ...r, [n.id]: true }));
    const k = NOTIF_ROUTES[n.id];
    if (k && onOpen) onOpen(k); else setToast('Kejadian ini sudah selesai. Lihat lewat filter Riwayat di peta.');
  };
  const group = (title, list) => (
    <section>
      <h3 style={{ margin: 0, padding: '20px 16px 8px', font: 'var(--type-title-s)', color: 'var(--ink-2)', whiteSpace: 'nowrap' }}>{title}</h3>
      <div style={{ borderTop: '1px solid var(--line)', borderBottom: '1px solid var(--line)' }}>
        {list.map((n, i) => (
          <React.Fragment key={n.id}>
            {i > 0 ? <div style={{ height: 1, background: 'var(--line)', marginLeft: 68 }}></div> : null}
            <NotificationItem category={n.category} status={n.status} icon={n.icon} title={n.title} body={n.body} time={n.time} context={n.context} agency={n.agency} unread={!!n.unread && !read[n.id]} onClick={() => open(n)} />
          </React.Fragment>
        ))}
      </div>
    </section>
  );
  return (
    <div style={{ position: 'relative', width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="Notifikasi" onBack={onBack || (() => {})} actions={[{ icon: 'done_all', label: 'Tandai semua dibaca', onClick: () => setRead(Object.fromEntries(all.map(n => [n.id, true]))) }, { icon: 'settings', label: 'Pengaturan notifikasi', onClick: onAreas }]} />
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', paddingBottom: 24 }}>
        <div style={{ margin: '0 16px', display: 'flex', gap: 10, alignItems: 'center', padding: '2px 2px 2px 12px', borderRadius: 12, background: 'var(--paper-2)' }}>
          <Icon name="radar" size={18} color="var(--brand-800)" />
          <span style={{ flex: 1, font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>Dari Area Pantau dan kejadian yang kamu ikuti.</span>
          <Button variant="text" onClick={onAreas}>Atur</Button>
        </div>
        {group('Hari ini', N.today)}
        {group('Kemarin', N.yesterday)}
      </div>
      {toast ? <div style={{ position: 'absolute', left: 12, right: 12, bottom: 16, zIndex: 12 }}><Snackbar message={toast} /></div> : null}
    </div>
  );
}
Object.assign(window, { PushShade, PushCard, NotificationsScreen });
