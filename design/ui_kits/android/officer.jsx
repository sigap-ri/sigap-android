const OFFICER = { agency: 'BPBD DKI Jakarta', name: 'Andi Pratama', scope: ['flood', 'landslide', 'road', 'other'] };
const OFFICER_DAMKAR = { agency: 'Damkar Jakarta Timur', name: 'Rizal Hakim', scope: ['fire'] };
const OFFICER_STATUS = [
  { key: 'active', label: 'Berlangsung', desc: 'Kejadian masih berlangsung. Pin penuh di peta.' },
  { key: 'monitoring', label: 'Mereda', desc: 'Kondisi membaik, masih dipantau. Pin pudar; warga sekitar ditanya “Masih terjadi?”.' },
  { key: 'resolved', label: 'Selesai', desc: 'Kejadian berakhir. Hilang dari peta, pindah ke Riwayat.' }
];
const OFFICER_REASONS = {
  active: ['Genangan naik lagi', 'Ada laporan baru dari petugas lapangan'],
  monitoring: ['Air mulai surut', 'Pompa sudah beroperasi', 'Arus lalu lintas dialihkan'],
  resolved: ['Air sudah surut', 'Jalan sudah bisa dilalui', 'Posko pengungsian ditutup']
};

function OfficialUpdateForm({ officer = OFFICER, onCancel, onPublish }) {
  const { TopAppBar, OfficerModeBar, CategoryGlyph, StatusChip, TextArea, TextField, Switch, OfficialNotice, Button } = window.SIGAPRIDesignSystem_796cd8;
  const d = window.SIGAP_DATA.detail;
  const [body, setBody] = React.useState('Tinggi muka air Pos Manggarai turun ke Siaga 3 pukul 17.00. Posko GOR Jatinegara tetap buka untuk warga Kampung Melayu dan Bukit Duri.');
  const [notify, setNotify] = React.useState(true);
  const ok = body.trim().length >= 20;
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="Tulis Update Resmi" navIcon="close" navLabel="Batal" onBack={onCancel || (() => {})} />
      <OfficerModeBar agency={officer.agency} officer={officer.name} />
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', padding: '16px 16px 24px', display: 'flex', flexDirection: 'column', gap: 20 }}>
        <div style={{ display: 'flex', gap: 12, alignItems: 'center', padding: 12, borderRadius: 12, background: 'var(--white)', border: '1px solid var(--line)' }}>
          <CategoryGlyph category="flood" size={36} />
          <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 4 }}>
            <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{d.title}</span>
            <div style={{ display: 'flex', gap: 6, alignItems: 'center', flexWrap: 'wrap' }}><StatusChip status="active" /><span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{d.reports + ' laporan warga'}</span></div>
          </div>
        </div>
        <TextArea label="Isi update" value={body} onChange={setBody} maxLength={500} rows={5} helper="Tulis fakta dan imbauan yang bisa langsung dilakukan warga." />
        <TextField label="Tautan sumber (opsional)" leadingIcon="link" placeholder="Rilis pers atau situs instansi" />
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: '0 16px' }}>
          <Switch label="Kirim notifikasi ke warga" description="Warga dengan Area Pantau di sekitar lokasi dan pengikut kejadian ini." checked={notify} onChange={setNotify} />
        </div>
        <section style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <h3 style={{ margin: 0, font: 'var(--type-title-s)', color: 'var(--ink-1)', whiteSpace: 'nowrap' }}>Pratinjau untuk warga</h3>
          <OfficialNotice agency={officer.agency} time="17.08" body={body || '…'} />
        </section>
      </div>
      <div style={{ background: 'var(--white)', borderTop: '1px solid var(--line)', padding: '12px 16px 16px', display: 'flex', flexDirection: 'column', gap: 8, flexShrink: 0 }}>
        <Button fullWidth size="lg" icon="campaign" disabled={!ok} onClick={() => onPublish && onPublish(body, notify)}>Terbitkan update</Button>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textAlign: 'center' }}>{'Tercatat atas nama ' + officer.agency + ' · ' + officer.name + ' · masuk di Riwayat perubahan'}</span>
      </div>
    </div>
  );
}

function StatusSheet({ current = 'active', onCancel, onSave }) {
  const { BottomSheet, RadioOption, CategoryGlyph, CategoryChip, TextArea, Button, Icon } = window.SIGAPRIDesignSystem_796cd8;
  const [sel, setSel] = React.useState(current === 'active' ? 'monitoring' : current);
  const [reason, setReason] = React.useState('');
  const ok = sel !== current && reason.trim().length >= 5;
  return (
    <BottomSheet modal onDismiss={onCancel}>
      <div role="radiogroup" aria-label="Status kejadian" style={{ padding: '4px 20px 16px', display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
          <h2 style={{ margin: 0, font: 'var(--type-title-l)', color: 'var(--ink-1)' }}>Ubah status kejadian</h2>
          <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Banjir di Jl. Jatinegara Barat</span>
        </div>
        {OFFICER_STATUS.map(o => (
          <RadioOption key={o.key} label={o.label + (o.key === current ? ' · saat ini' : '')} description={o.desc} selected={sel === o.key} onSelect={() => { setSel(o.key); setReason(''); }}
            trailing={<CategoryGlyph category="flood" status={o.key} size={28} />} />
        ))}
        <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
          <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>Alasan</span>
          <div style={{ display: 'flex', flexWrap: 'wrap', columnGap: 8, rowGap: 0 }}>
            {(OFFICER_REASONS[sel] || []).map(r => <CategoryChip key={r} label={r} selected={reason === r} onClick={() => setReason(r)} />)}
          </div>
          <TextArea value={reason} onChange={setReason} rows={2} maxLength={200} placeholder="Tulis alasan singkat" helper="Ditampilkan ke warga bersama nama instansi." />
        </div>
        {sel === 'resolved' ? (
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-start', padding: '10px 12px', borderRadius: 12, background: 'var(--paper-2)', font: 'var(--type-body-s)', color: 'var(--ink-1)' }}>
            <Icon name="info" size={18} color="var(--brand-800)" />
            <span>Pengikut kejadian dan warga di Area Pantau sekitar akan diberi tahu.</span>
          </div>
        ) : null}
        <div style={{ display: 'flex', gap: 8 }}>
          <Button variant="secondary" onClick={onCancel}>Batal</Button>
          <Button fullWidth disabled={!ok} onClick={() => onSave && onSave(sel, reason.trim())} style={{ flex: 1 }}>Simpan status</Button>
        </div>
      </div>
    </BottomSheet>
  );
}

function SplitSheet({ onCancel, onConfirm }) {
  const { BottomSheet, Button, Icon, TextArea } = window.SIGAPRIDesignSystem_796cd8;
  const d = window.SIGAP_DATA.detail;
  const [picked, setPicked] = React.useState([1]);
  const [reason, setReason] = React.useState('');
  const toggle = i => setPicked(p => p.includes(i) ? p.filter(x => x !== i) : p.concat([i]));
  return (
    <BottomSheet modal onDismiss={onCancel}>
      <div style={{ padding: '4px 20px 16px', display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
          <h2 style={{ margin: 0, font: 'var(--type-title-l)', color: 'var(--ink-1)' }}>Pisahkan laporan</h2>
          <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Pilih laporan yang bukan bagian dari kejadian ini. Laporan terpilih akan membentuk kejadian baru.</p>
        </div>
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 12, overflow: 'hidden' }}>
          {d.reportsList.map((r, i) => (
            <button key={i} type="button" role="checkbox" aria-checked={picked.includes(i)} onClick={() => toggle(i)}
              style={{ width: '100%', minHeight: 56, display: 'flex', gap: 12, alignItems: 'flex-start', padding: 12, border: 0, borderTop: i ? '1px solid var(--line)' : 'none', background: picked.includes(i) ? 'var(--brand-50)' : 'transparent', textAlign: 'left', cursor: 'pointer' }}>
              <span style={{ width: 20, height: 20, marginTop: 2, flexShrink: 0, borderRadius: 4, boxSizing: 'border-box', border: '2px solid ' + (picked.includes(i) ? 'var(--brand-800)' : 'var(--ink-3)'), background: picked.includes(i) ? 'var(--brand-800)' : 'transparent', color: 'var(--on-action)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>{picked.includes(i) ? <Icon name="check" size={14} weight={600} /> : null}</span>
              <span style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 2 }}>
                <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{r.name + ' · ' + r.reportedAt}</span>
                <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>{r.text}</span>
              </span>
            </button>
          ))}
        </div>
        <TextArea value={reason} onChange={setReason} rows={2} maxLength={200} placeholder="Alasan pemisahan" helper="Dicatat di Riwayat perubahan kedua kejadian." />
        <div style={{ display: 'flex', gap: 8 }}>
          <Button variant="secondary" onClick={onCancel}>Batal</Button>
          <Button fullWidth disabled={!picked.length || reason.trim().length < 5} onClick={() => onConfirm(picked.length, reason.trim())} style={{ flex: 1 }}>Pisahkan</Button>
        </div>
      </div>
    </BottomSheet>
  );
}

function OfficerFlow({ start = 'detail', officer = OFFICER, data }) {
  const [view, setView] = React.useState(start === 'form' ? 'form' : 'detail');
  const [sheet, setSheet] = React.useState(start === 'status' ? 'status' : (start === 'split' ? 'split' : null));
  const [extra, setExtra] = React.useState([]);
  const [status, setStatus] = React.useState(null);
  const [toast, setToast] = React.useState(null);
  React.useEffect(() => { if (!toast) return; const t = setTimeout(() => setToast(null), 3500); return () => clearTimeout(t); }, [toast]);
  const [log, setLog] = React.useState([]);
  if (view === 'form') {
    return <OfficialUpdateForm officer={officer} onCancel={() => setView('detail')} onPublish={(body, notify) => {
      setExtra(e => [{ agency: officer.agency, time: '17.08', body: body }].concat(e));
      setLog(l => [{ kind: 'update', official: true, actor: officer.agency + ' · ' + officer.name, action: 'Update resmi diterbitkan' + (notify ? ' dan dikirim ke warga sekitar' : ''), time: '17.08' }].concat(l));
      setView('detail');
      setToast(notify ? 'Update resmi terbit dan dikirim ke warga sekitar.' : 'Update resmi terbit.');
    }} />;
  }
  const label = k => (OFFICER_STATUS.find(o => o.key === k) || {}).label;
  return (
    <div style={{ position: 'relative', width: 360, height: 800, overflow: 'hidden' }}>
      <DetailScreen officer={officer} data={data} extraOfficial={extra} extraChanges={log} statusOverride={status} toast={toast}
        onWriteUpdate={() => setView('form')} onChangeStatus={() => setSheet('status')} onSplit={() => setSheet('split')} />
      {sheet === 'status' ? <StatusSheet current={status || 'active'} onCancel={() => setSheet(null)} onSave={(s, reason) => {
        setStatus(s); setSheet(null);
        setExtra(e => [{ agency: officer.agency, time: '17.10', body: 'Status diubah menjadi ' + label(s) + '. Alasan: ' + reason + '.' }].concat(e));
        setLog(l => [{ kind: 'status', official: true, actor: officer.agency + ' · ' + officer.name, action: 'Status diubah ' + label(status || 'active') + ' → ' + label(s), reason: reason, time: '17.10' }].concat(l));
        setToast('Status diubah menjadi ' + label(s) + '.');
      }} /> : null}
      {sheet === 'split' ? <SplitSheet onCancel={() => setSheet(null)} onConfirm={(n, reason) => {
        setSheet(null);
        setLog(l => [{ kind: 'split', official: true, actor: officer.agency + ' · ' + officer.name, action: n + ' laporan dipisahkan menjadi kejadian baru', reason: reason, time: '17.12' }].concat(l));
        setToast(n + ' laporan dipisahkan menjadi kejadian baru.');
      }} /> : null}
    </div>
  );
}
Object.assign(window, { OfficialUpdateForm, StatusSheet, SplitSheet, OfficerFlow, OFFICER, OFFICER_DAMKAR });
