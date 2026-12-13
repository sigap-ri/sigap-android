const ACTOR_TYPES = { semua: 'Semua', sistem: 'Sistem', instansi: 'Petugas instansi', moderator: 'Moderator', admin: 'Admin akun', warga: 'Warga' };
const ACTOR_ICON = { sistem: 'settings_suggest', instansi: 'account_balance', moderator: 'gavel', admin: 'admin_panel_settings', warga: 'person' };

function AuditLog({ entries, role }) {
  const { CategoryChip, Icon, Button, Snackbar } = window.SIGAPRIDesignSystem_796cd8;
  const [type, setType] = React.useState('semua');
  const [q, setQ] = React.useState('');
  const [toast, setToast] = React.useState(null);
  React.useEffect(() => { if (!toast) return; const t = setTimeout(() => setToast(null), 2800); return () => clearTimeout(t); }, [toast]);
  const scoped = role.key === 'agency' ? entries.filter(e => e.actorType !== 'admin') : entries;
  const shown = scoped.filter(e => (type === 'semua' || e.actorType === type) && (!q.trim() || (e.actor + e.action + e.target + e.reason).toLowerCase().indexOf(q.trim().toLowerCase()) !== -1));
  return (
    <React.Fragment>
      <PageHeader section="audit" extra={<Button variant="secondary" icon="download" onClick={() => setToast('Ekspor CSV tersedia di versi produksi.')}>Ekspor CSV</Button>} />
      <div style={{ padding: '0 28px 28px', display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
          {Object.keys(ACTOR_TYPES).map(k => <CategoryChip key={k} label={ACTOR_TYPES[k]} icon={ACTOR_ICON[k] || 'select_all'} selected={type === k} onClick={() => setType(k)} />)}
          <label style={{ marginLeft: 'auto', height: 40, minWidth: 240, display: 'flex', alignItems: 'center', gap: 8, padding: '0 12px', borderRadius: 999, background: 'var(--white)', border: '1px solid var(--line-strong)' }}>
            <Icon name="search" size={18} color="var(--ink-3)" />
            <input value={q} onChange={e => setQ(e.target.value)} placeholder="Cari aktor, kejadian, atau alasan" aria-label="Cari log"
              style={{ flex: 1, minWidth: 0, border: 0, outline: 'none', background: 'none', font: 'var(--type-body-m)', color: 'var(--ink-1)' }} />
          </label>
        </div>
        {role.key === 'agency' ? <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Menampilkan log untuk kategori dan wilayah kewenanganmu. Aksi admin akun tidak terlihat dari peran ini.</span> : null}
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, overflowX: 'auto' }}>
          <table style={{ width: '100%', minWidth: 760, borderCollapse: 'collapse', fontFamily: 'var(--font-sans)' }}>
            <thead>
              <tr>{['Waktu', 'Aktor', 'Aksi', 'Objek', 'Alasan'].map(h => <th key={h} scope="col" style={{ textAlign: 'left', padding: '12px 16px', font: 'var(--type-label-m)', color: 'var(--ink-3)', borderBottom: '1px solid var(--line)', background: 'var(--paper)', whiteSpace: 'nowrap' }}>{h}</th>)}</tr>
            </thead>
            <tbody>
              {shown.map(e => (
                <tr key={e.id} style={{ background: e.fresh ? 'var(--brand-50)' : 'transparent' }}>
                  <td style={{ padding: '12px 16px', borderBottom: '1px solid var(--line)', font: 'var(--type-body-s)', color: 'var(--ink-2)', whiteSpace: 'nowrap', verticalAlign: 'top' }}>{e.time}</td>
                  <td style={{ padding: '12px 16px', borderBottom: '1px solid var(--line)', verticalAlign: 'top' }}>
                    <span style={{ display: 'flex', gap: 8, alignItems: 'flex-start' }}>
                      <Icon name={ACTOR_ICON[e.actorType]} size={18} color={e.actorType === 'sistem' ? 'var(--ink-3)' : 'var(--brand-800)'} />
                      <span style={{ display: 'flex', flexDirection: 'column' }}>
                        <span style={{ font: 'var(--type-label-l)', color: 'var(--ink-1)' }}>{e.actor}</span>
                        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{ACTOR_TYPES[e.actorType]}</span>
                      </span>
                    </span>
                  </td>
                  <td style={{ padding: '12px 16px', borderBottom: '1px solid var(--line)', font: 'var(--type-body-m)', color: 'var(--ink-1)', verticalAlign: 'top' }}>{e.action}</td>
                  <td style={{ padding: '12px 16px', borderBottom: '1px solid var(--line)', font: 'var(--type-body-m)', color: 'var(--ink-2)', verticalAlign: 'top' }}>{e.target}</td>
                  <td style={{ padding: '12px 16px', borderBottom: '1px solid var(--line)', font: 'var(--type-body-m)', color: e.reason ? 'var(--ink-2)' : 'var(--ink-3)', verticalAlign: 'top' }}>{e.reason || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
          {!shown.length ? <EmptyQueue title="Tidak ada catatan yang cocok" body="Ubah filter atau kata kunci pencarian." /> : null}
        </div>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty' }}>Log tidak bisa diubah atau dihapus dari panel ini, termasuk oleh admin. Transisi otomatis dicatat dengan aktor Sistem dan aturan yang terpenuhi sebagai alasan.</span>
      </div>
      {toast ? <div style={{ position: 'fixed', left: '50%', bottom: 24, transform: 'translateX(-50%)', width: 'min(420px, calc(100vw - 32px))', zIndex: 20 }}><Snackbar message={toast} /></div> : null}
    </React.Fragment>
  );
}
Object.assign(window, { AuditLog, ACTOR_TYPES });
