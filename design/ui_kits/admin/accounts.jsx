function CheckStep({ n, done, title, children }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <div style={{ display: 'flex', gap: 12 }}>
      <span aria-hidden="true" style={{ width: 28, height: 28, flexShrink: 0, borderRadius: '50%', display: 'flex', alignItems: 'center', justifyContent: 'center', background: done ? 'var(--brand-800)' : 'var(--white)', border: done ? 'none' : '1.5px solid var(--line-strong)', color: done ? 'var(--on-action)' : 'var(--ink-2)', font: '700 12px var(--font-sans)' }}>
        {done ? <Icon name="check" size={16} weight={600} /> : n}
      </span>
      <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 6, paddingTop: 4 }}>
        <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{title}</span>
        {children}
      </div>
    </div>
  );
}

function AccountsQueue({ items, me, onApprove, onReject }) {
  const { Icon, Button, TextField, TextArea, OfficialBadge, CategoryGlyph, Switch } = window.SIGAPRIDesignSystem_796cd8;
  const [selId, setSelId] = React.useState(items[0] && items[0].id);
  const [checks, setChecks] = React.useState({});
  const [phone, setPhone] = React.useState({ number: '', source: '', result: '' });
  const [rejecting, setRejecting] = React.useState(false);
  const [rejectReason, setRejectReason] = React.useState('');
  const sel = items.find(i => i.id === selId) || items[0];
  const c = sel ? (checks[sel.id] || {}) : {};
  const setC = patch => setChecks(s => ({ ...s, [sel.id]: { ...(s[sel.id] || {}), ...patch } }));
  React.useEffect(() => { setPhone({ number: '', source: '', result: '' }); setRejecting(false); setRejectReason(''); }, [selId]);
  const phoneDone = sel && (sel.phoneCheck || c.phone);
  const docDone = sel && (sel.phoneCheck ? true : !!c.doc);
  const iApproved = sel && sel.approvals.some(a => a.by === me.name);
  const needs = [];
  if (sel && !docDone) needs.push('periksa dokumen');
  if (sel && !phoneDone) needs.push('konfirmasi lewat nomor resmi');
  if (sel && !sel.emailOk && !c.emailOverride) needs.push('jelaskan email non-instansi');
  const blocked = iApproved ? 'Kamu sudah menyetujui. Persetujuan kedua harus dari admin lain.' : needs.length ? 'Belum bisa disetujui: ' + needs.join(', ') + '.' : null;
  const list = items.length ? items.map(i => (
    <QueueRow key={i.id} selected={sel && sel.id === i.id} onClick={() => setSelId(i.id)}
      glyph={<span style={{ width: 36, height: 36, borderRadius: '50%', background: 'var(--brand-100)', color: 'var(--brand-800)', display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}><Icon name="account_balance" size={20} /></span>}
      title={i.agency + ' · ' + i.applicant}
      sub={i.email}
      meta={'Diajukan ' + i.submitted}
      badges={<React.Fragment>
        <Pill tone={i.approvals.length ? 'strong' : 'neutral'} icon="how_to_reg">{'Persetujuan ' + i.approvals.length + ' dari 2'}</Pill>
        {!i.emailOk ? <Pill tone="dashed" icon="alternate_email">Email bukan domain instansi</Pill> : null}
      </React.Fragment>} />
  )) : <EmptyQueue title="Tidak ada pengajuan" body="Pengajuan akun instansi dari aplikasi akan muncul di sini." />;
  const detail = sel ? (
    <Panel title="Verifikasi pengajuan"
      footer={rejecting ? (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <TextArea label="Alasan penolakan" value={rejectReason} onChange={setRejectReason} rows={2} maxLength={280} helper="Dikirim ke pemohon. Pemohon bisa mengajukan ulang." />
          <div style={{ display: 'flex', gap: 8 }}>
            <Button variant="secondary" onClick={() => setRejecting(false)}>Batal</Button>
            <Button disabled={rejectReason.trim().length < 5} onClick={() => onReject(sel, rejectReason.trim())}>Tolak pengajuan</Button>
          </div>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {blocked ? <div style={{ display: 'flex', gap: 6, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}><Icon name="lock" size={16} /><span>{blocked}</span></div> : null}
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Button disabled={!!blocked} icon="how_to_reg" onClick={() => onApprove(sel, { phone: sel.phoneCheck || { ...phone, by: me.name } })}>{sel.approvals.length ? 'Setujui · aktifkan akun' : 'Setujui (1 dari 2)'}</Button>
            <Button variant="secondary" onClick={() => setRejecting(true)}>Tolak</Button>
          </div>
        </div>
      )}>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        <OfficialBadge agency={sel.agency} />
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
          <Field label="Pemohon">{sel.applicant}</Field>
          <Field label="NIP">{sel.nip}</Field>
          <Field label="Wilayah">{sel.areas}</Field>
          <Field label="Kategori kewenangan">
            <span style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>{sel.scope.map(k => <span key={k} style={{ display: 'inline-flex', gap: 4, alignItems: 'center' }}><CategoryGlyph category={k} size={18} />{ADMIN_CAT[k]}</span>)}</span>
          </Field>
        </div>
      </div>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
        <CheckStep n={1} done={sel.emailOk || !!c.emailOverride} title="Email dinas">
          <span style={{ display: 'flex', gap: 6, alignItems: 'center', font: 'var(--type-body-m)', color: 'var(--ink-1)' }}>
            <Icon name={sel.emailOk ? 'check_circle' : 'help'} size={18} fill={sel.emailOk} color={sel.emailOk ? 'var(--success)' : 'var(--ink-2)'} />{sel.email}
          </span>
          {sel.emailOk ? <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Domain .go.id cocok dengan instansi. Kode verifikasi sudah dikonfirmasi.</span> : (
            <div style={{ border: '1px solid var(--line)', borderRadius: 12, padding: '0 12px' }}>
              <Switch label="Lanjutkan dengan email pribadi" description="Hanya kalau instansi memang tidak menyediakan email dinas. Konfirmasi telepon wajib menyebut ini." checked={!!c.emailOverride} onChange={v => setC({ emailOverride: v })} />
            </div>
          )}
        </CheckStep>
        <CheckStep n={2} done={docDone} title="Dokumen kepegawaian">
          <span style={{ display: 'flex', gap: 8, alignItems: 'center', font: 'var(--type-body-m)', color: 'var(--ink-1)' }}><Icon name="description" size={18} color="var(--brand-800)" />{sel.doc}</span>
          {sel.phoneCheck ? <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Diperiksa oleh {sel.phoneCheck.by}.</span> : (
            <div style={{ border: '1px solid var(--line)', borderRadius: 12, padding: '0 12px' }}>
              <Switch label="Nama, NIP, dan jabatan cocok" description="Cocokkan dengan data pengajuan. Jangan hanya mengandalkan dokumen." checked={!!c.doc} onChange={v => setC({ doc: v })} />
            </div>
          )}
        </CheckStep>
        <CheckStep n={3} done={!!phoneDone} title="Konfirmasi lewat nomor resmi instansi">
          {sel.phoneCheck ? (
            <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-1)', textWrap: 'pretty' }}>{sel.phoneCheck.number + ' · ' + sel.phoneCheck.source + ' · ' + sel.phoneCheck.result + ' (' + sel.phoneCheck.by + ', ' + sel.phoneCheck.at + ')'}</span>
          ) : c.phone ? (
            <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-1)' }}>{c.phone.number + ' · ' + c.phone.source + ' · ' + c.phone.result}</span>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Ambil nomor dari sumber publik (situs resmi pemda atau instansi). <b style={{ fontWeight: 700 }}>Jangan pakai nomor dari pemohon.</b></span>
              <TextField label="Nomor resmi yang dihubungi" leadingIcon="call" value={phone.number} onChange={v => setPhone(p => ({ ...p, number: v }))} placeholder="(021) …" />
              <TextField label="Sumber nomor" leadingIcon="link" value={phone.source} onChange={v => setPhone(p => ({ ...p, source: v }))} placeholder="Contoh: Situs resmi BPBD DKI" />
              <TextField label="Hasil konfirmasi" value={phone.result} onChange={v => setPhone(p => ({ ...p, result: v }))} placeholder="Siapa yang mengonfirmasi, jabatannya" />
              <div><Button variant="secondary" disabled={!(phone.number.trim().length >= 6 && phone.source.trim().length >= 4 && phone.result.trim().length >= 4)} onClick={() => setC({ phone: { ...phone } })}>Catat konfirmasi</Button></div>
            </div>
          )}
        </CheckStep>
        <CheckStep n={4} done={sel.approvals.length >= 2} title="Persetujuan dua admin berbeda">
          {sel.approvals.length ? sel.approvals.map(a => <span key={a.by} style={{ font: 'var(--type-body-m)', color: 'var(--ink-1)' }}>{'Disetujui ' + a.by + ' · ' + a.at}</span>) : <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Belum ada persetujuan.</span>}
          <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Akun baru aktif setelah persetujuan kedua.</span>
        </CheckStep>
      </div>
    </Panel>
  ) : <Panel><EmptyQueue title="Tidak ada pengajuan" body="Semua pengajuan sudah diputuskan." /></Panel>;
  return (
    <React.Fragment>
      <PageHeader section="accounts" />
      <SplitView list={list} detail={detail} />
    </React.Fragment>
  );
}
Object.assign(window, { AccountsQueue, CheckStep });
