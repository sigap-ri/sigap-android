function SheetHead({ title, sub }) {
  return (
    <div style={{ padding: '2px 16px 8px', display: 'flex', flexDirection: 'column', gap: 2 }}>
      <span style={{ font: 'var(--type-title-m)', color: 'var(--ink-1)' }}>{title}</span>
      {sub ? <span role="status" style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{sub}</span> : null}
    </div>
  );
}

function HomeStateScreen({ state = 'loading' }) {
  const { CategoryChip, BottomSheet, BottomNav, Fab, IconButton, Skeleton, EmptyState, Button, EmergencyCallout } = window.SIGAPRIDesignSystem_796cd8;
  const D = window.SIGAP_DATA;
  const err = state === 'error';
  const sheetTop = err ? 404 : 488;
  const [retrying, setRetrying] = React.useState(false);
  let body;
  if (state === 'loading') {
    body = (
      <React.Fragment>
        <SheetHead title="Kejadian di sekitarmu" sub="Memuat kejadian dalam 2 km…" />
        {[0, 1, 2].map(i => (
          <div key={i} style={{ display: 'flex', gap: 12, alignItems: 'center', padding: '12px 16px', borderTop: i ? '1px solid var(--line)' : 'none' }}>
            <Skeleton circle height={40} />
            <div style={{ flex: 1, display: 'flex', flexDirection: 'column', gap: 6 }}>
              <Skeleton width={['72%', '58%', '66%'][i]} height={14} />
              <Skeleton width="42%" height={10} />
              <Skeleton width={84} height={20} radius={999} />
            </div>
          </div>
        ))}
      </React.Fragment>
    );
  } else if (state === 'empty') {
    body = (
      <React.Fragment>
        <SheetHead title="Kejadian di sekitarmu" sub={'0 kejadian dalam 2 km · ' + D.user.area} />
        <div style={{ padding: '0 16px', display: 'flex', flexDirection: 'column', gap: 4 }}>
          <EmptyState layout="inline" icon="radar" title="Belum ada laporan di sekitarmu" body="Kamu akan diberi tahu jika ada kejadian baru di Area Pantau. Tetap ikuti informasi resmi setempat." />
          <div style={{ display: 'flex', marginLeft: -12 }}>
            <Button variant="text" icon="zoom_out_map">Perluas ke 5 km</Button>
            <Button variant="text" icon="radar">Atur Area Pantau</Button>
          </div>
        </div>
      </React.Fragment>
    );
  } else {
    body = (
      <div style={{ flex: 1, minHeight: 0, display: 'flex', flexDirection: 'column', justifyContent: 'center' }}>
        <EmptyState variant="error" title="Kejadian belum bisa dimuat" body="Server SIGAP RI tidak merespons. Kamu tetap bisa melapor; laporan disimpan dan dikirim otomatis."
          primaryLabel={retrying ? 'Mencoba lagi…' : 'Coba lagi'} onPrimary={() => { setRetrying(true); setTimeout(() => setRetrying(false), 1600); }} />
        <EmergencyCallout />
      </div>
    );
  }
  return (
    <div style={{ position: 'relative', width: 360, height: 800, overflow: 'hidden', background: 'var(--paper)' }}>
      <MapCanvas muted={err}><UserDot x={D.user.x} y={D.user.y} /></MapCanvas>
      <OsmAttribution style={{ left: 8, top: sheetTop - 30, zIndex: 5 }} />
      <div style={{ position: 'absolute', top: 0, left: 0, right: 0, zIndex: 4 }}>
        <SearchBar />
        <div style={{ display: 'flex', gap: 8, overflowX: 'auto', padding: '4px 12px 0', scrollbarWidth: 'none' }}>
          {['fire', 'flood', 'road', 'landslide'].map(k => <CategoryChip key={k} category={k} onMap />)}
          <CategoryChip label="Riwayat" icon="history" onMap />
        </div>
      </div>
      <div style={{ position: 'absolute', right: 16, top: sheetTop - 76, zIndex: 5 }}><Fab label="Lapor" /></div>
      {!err ? <div style={{ position: 'absolute', right: 20, top: sheetTop - 140, zIndex: 5 }}><IconButton icon="my_location" label="Lokasi saya" variant="surface" /></div> : null}
      <div style={{ position: 'absolute', left: 0, right: 0, top: sheetTop, bottom: 80, zIndex: 6 }}>
        <BottomSheet style={{ height: '100%' }}>{body}</BottomSheet>
      </div>
      <div style={{ position: 'absolute', left: 0, right: 0, bottom: 0, zIndex: 7 }}><BottomNav active="home" /></div>
    </div>
  );
}

function DetailStateScreen({ state = 'loading', onBack }) {
  const { TopAppBar, Skeleton, EmptyState, IncidentCard } = window.SIGAPRIDesignSystem_796cd8;
  const [retrying, setRetrying] = React.useState(false);
  if (state === 'empty') return <DetailScreen data={window.SIGAP_T3.detailSparse} onBack={onBack} />;
  const frame = { width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' };
  if (state === 'error') {
    return (
      <div style={frame}>
        <TopAppBar title="Detail kejadian" onBack={onBack || (() => {})} />
        <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', padding: '24px 16px', display: 'flex', flexDirection: 'column', gap: 20 }}>
          <EmptyState variant="error" title="Detail kejadian belum bisa dimuat" body="Koneksi terputus saat memuat. Di bawah ini ringkasan terakhir yang tersimpan di HP."
            primaryLabel={retrying ? 'Mencoba lagi…' : 'Coba lagi'} onPrimary={() => { setRetrying(true); setTimeout(() => setRetrying(false), 1600); }}
            secondaryLabel="Kembali ke peta" onSecondary={onBack} />
          <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
            <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>Tersimpan · data terakhir 16.40</span>
            <IncidentCard variant="card" category="flood" status="active" title="Banjir · Jl. Jatinegara Barat" subtitle="Kampung Melayu · 350 m" confirmations={18} reports={23} official="BPBD DKI Jakarta" />
          </div>
        </div>
      </div>
    );
  }
  return (
    <div style={frame}>
      <TopAppBar title="Detail kejadian" onBack={onBack || (() => {})} />
      <div role="status" aria-label="Memuat detail kejadian" style={{ flex: 1, minHeight: 0, overflow: 'hidden', padding: '4px 16px 24px', display: 'flex', flexDirection: 'column', gap: 24 }}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}><Skeleton circle height={28} /><Skeleton width={56} height={14} /><Skeleton width={92} height={24} radius={999} /></div>
          <Skeleton width="92%" height={24} radius={6} />
          <Skeleton width="56%" height={24} radius={6} />
          <Skeleton width="80%" height={14} />
          <Skeleton width="48%" height={12} />
        </div>
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: 16, display: 'flex', flexDirection: 'column', gap: 18 }}>
          {[0, 1].map(i => <div key={i} style={{ display: 'flex', gap: 12, alignItems: 'center' }}><Skeleton circle height={22} /><Skeleton width={i ? '70%' : '60%'} height={14} /></div>)}
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <Skeleton width={128} height={18} />
          <Skeleton height={112} radius={16} />
        </div>
        <Skeleton height={124} radius={16} />
        <div style={{ display: 'flex', gap: 8 }}>{[0, 1, 2].map(i => <Skeleton key={i} width={120} height={120} radius={12} />)}</div>
      </div>
      <div style={{ background: 'var(--white)', borderTop: '1px solid var(--line)', padding: '12px 16px 16px', display: 'flex', flexDirection: 'column', gap: 12, flexShrink: 0 }}>
        <Skeleton width="58%" height={12} />
        <div style={{ display: 'flex', gap: 8 }}><Skeleton width={96} height={48} radius={999} /><Skeleton height={48} radius={999} style={{ flex: 1 }} /></div>
      </div>
    </div>
  );
}
Object.assign(window, { HomeStateScreen, DetailStateScreen, SheetHead });
