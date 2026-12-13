function AdminLogin({ onDone }) {
  const { Logo, TextField, Button, Icon } = window.SIGAPRIDesignSystem_796cd8;
  const [step, setStep] = React.useState(0);
  const [email, setEmail] = React.useState('sari.wulandari@sigap.id');
  const [pw, setPw] = React.useState('••••••••••••');
  const [code, setCode] = React.useState('');
  const [err, setErr] = React.useState(null);
  const submitCode = () => { if (code.trim() === '000000') { setErr('Kode salah. Sisa 4 percobaan sebelum akun dikunci 15 menit.'); return; } onDone(); };
  return (
    <div style={{ minHeight: '100vh', display: 'flex', alignItems: 'center', justifyContent: 'center', padding: 24, boxSizing: 'border-box', background: 'var(--paper)' }}>
      <div style={{ width: '100%', maxWidth: 400, background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 20, padding: 28, display: 'flex', flexDirection: 'column', gap: 20, boxSizing: 'border-box' }}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
          <Logo height={28} />
          <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>Panel moderasi · khusus tim dan petugas instansi</span>
        </div>
        {step === 0 ? (
          <React.Fragment>
            <h1 style={{ margin: 0, font: 'var(--type-headline-m)', color: 'var(--ink-1)' }}>Masuk</h1>
            <TextField label="Email" leadingIcon="mail" type="email" value={email} onChange={setEmail} />
            <TextField label="Kata sandi" leadingIcon="lock" type="password" value={pw} onChange={setPw} />
            <Button fullWidth size="lg" disabled={!email.includes('@') || pw.length < 8} onClick={() => setStep(1)}>Lanjut</Button>
            <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty' }}>Akun panel tidak bisa didaftarkan sendiri. Dibuat admin setelah verifikasi.</span>
          </React.Fragment>
        ) : (
          <React.Fragment>
            <h1 style={{ margin: 0, font: 'var(--type-headline-m)', color: 'var(--ink-1)' }}>Verifikasi dua langkah</h1>
            <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Masukkan 6 digit kode dari aplikasi autentikator di HP-mu.</p>
            <TextField label="Kode autentikator" leadingIcon="pin" value={code} onChange={v => { setCode(v.replace(/\D/g, '').slice(0, 6)); setErr(null); }} error={err || undefined} helper={err ? undefined : 'Isi 000000 untuk melihat keadaan kode salah.'} />
            <Button fullWidth size="lg" disabled={code.length !== 6} onClick={submitCode}>Masuk</Button>
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>
              <Icon name="info" size={16} />
              <span style={{ textWrap: 'pretty' }}>Kehilangan HP? Hubungi admin lain untuk reset. Kode cadangan tidak dikirim lewat SMS.</span>
            </div>
            <Button variant="text" onClick={() => { setStep(0); setCode(''); setErr(null); }}>Kembali</Button>
          </React.Fragment>
        )}
      </div>
    </div>
  );
}

function AppealsQueue({ items, me, onDecide }) {
  const { CategoryGlyph, SystemNote, Icon } = window.SIGAPRIDesignSystem_796cd8;
  const [selId, setSelId] = React.useState(items[0] && items[0].id);
  const sel = items.find(i => i.id === selId) || items[0];
  const sameReviewer = sel && sel.removedBy === me.name;
  const list = items.length ? items.map(i => (
    <QueueRow key={i.id} selected={sel && sel.id === i.id} onClick={() => setSelId(i.id)}
      glyph={<CategoryGlyph category={i.category} status="resolved" size={36} />}
      title={(i.type === 'comment' ? 'Komentar' : 'Laporan') + ' · ' + i.author}
      sub={'“' + i.appeal + '”'}
      meta={'Tenggat ' + i.due}
      badges={<React.Fragment>{i.newEvidence ? <Pill tone="strong" icon="attach_file">Bukti baru</Pill> : null}{i.removedBy === me.name ? <Pill tone="dashed" icon="lock">Kamu yang menghapus</Pill> : null}</React.Fragment>} />
  )) : <EmptyQueue title="Tidak ada banding" body="Banding dari pembuat konten akan muncul di sini." />;
  const detail = sel ? (
    <Panel title="Tinjau ulang keputusan"
      footer={<DecisionForm key={sel.id} disabledReason={sameReviewer ? 'Banding harus ditinjau moderator yang berbeda dari yang menghapus. Teruskan ke rekan.' : null}
        onConfirm={(k, r) => onDecide(sel, k, r)} confirmLabel="Simpan keputusan banding"
        options={[
          { key: 'accept', label: 'Terima banding · tampilkan lagi', description: 'Peringatan akun terkait penghapusan ini ikut dicabut.' },
          { key: 'reject', label: 'Tolak banding · tetap dihapus', description: 'Keputusan final. Pembuat konten diberi tahu alasannya.' }
        ]} />}>
      <div style={{ padding: 14, borderRadius: 12, background: 'var(--paper)', display: 'flex', flexDirection: 'column', gap: 6 }}>
        <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>{'Konten yang dihapus · ' + sel.incident}</span>
        <p style={{ margin: 0, font: 'var(--type-body-l)', color: 'var(--ink-1)', textWrap: 'pretty' }}>{sel.text}</p>
      </div>
      <SystemNote kind="moderation" title={'Dihapus ' + sel.removedBy + ' · ' + sel.removedAt} body={sel.removedReason} />
      <Field label={'Alasan banding · ' + sel.author + ' · ' + sel.appealAt}>{'“' + sel.appeal + '”'}</Field>
      {sel.newEvidence ? (
        <span style={{ display: 'flex', gap: 6, alignItems: 'center', font: 'var(--type-body-m)', color: 'var(--ink-1)' }}><Icon name="image" size={18} color="var(--brand-800)" />1 foto baru dilampirkan</span>
      ) : null}
      <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty' }}>Satu banding per konten. Tenggat 3×24 jam kerja.</span>
    </Panel>
  ) : <Panel><EmptyQueue title="Semua banding selesai" body="Banding baru akan muncul di sini." /></Panel>;
  return (
    <React.Fragment>
      <PageHeader section="appeals" />
      <SplitView list={list} detail={detail} />
    </React.Fragment>
  );
}

function CommentControls({ items, onToggle }) {
  const { CategoryGlyph, Icon, Button, TextArea, BottomSheet } = window.SIGAPRIDesignSystem_796cd8;
  const [closing, setClosing] = React.useState(null);
  const [reason, setReason] = React.useState('');
  const sorted = items.slice().sort((a, b) => (b.surge ? 1 : 0) - (a.surge ? 1 : 0) || b.commentsPerHour - a.commentsPerHour);
  return (
    <React.Fragment>
      <PageHeader section="controls" />
      <div style={{ padding: '0 28px 28px', display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, overflowX: 'auto' }}>
          <table style={{ width: '100%', minWidth: 760, borderCollapse: 'collapse', fontFamily: 'var(--font-sans)' }}>
            <thead><tr>{['Kejadian', 'Komentar per jam', 'Dilaporkan', 'Status komentar', ''].map(h => <th key={h} scope="col" style={{ textAlign: 'left', padding: '12px 16px', font: 'var(--type-label-m)', color: 'var(--ink-3)', borderBottom: '1px solid var(--line)', background: 'var(--paper)', whiteSpace: 'nowrap' }}>{h}</th>)}</tr></thead>
            <tbody>
              {sorted.map(i => (
                <tr key={i.id}>
                  <td style={{ padding: '12px 16px', borderBottom: '1px solid var(--line)', verticalAlign: 'top' }}>
                    <span style={{ display: 'flex', gap: 10, alignItems: 'flex-start' }}>
                      <CategoryGlyph category={i.category} size={28} />
                      <span style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
                        <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{i.title}</span>
                        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{i.area}</span>
                      </span>
                    </span>
                  </td>
                  <td style={{ padding: '12px 16px', borderBottom: '1px solid var(--line)', verticalAlign: 'top' }}>
                    <span style={{ display: 'flex', flexDirection: 'column', gap: 4, alignItems: 'flex-start' }}>
                      <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{i.commentsPerHour}</span>
                      <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{'biasanya ' + i.normal}</span>
                      {i.surge ? <Pill tone="strong" icon="trending_up">Lonjakan</Pill> : null}
                    </span>
                  </td>
                  <td style={{ padding: '12px 16px', borderBottom: '1px solid var(--line)', font: 'var(--type-body-m)', color: 'var(--ink-2)', verticalAlign: 'top' }}>{i.flaggedRate + '% komentar'}</td>
                  <td style={{ padding: '12px 16px', borderBottom: '1px solid var(--line)', verticalAlign: 'top' }}>
                    {i.open ? <Pill tone="good" icon="forum">Dibuka</Pill> : (
                      <span style={{ display: 'flex', flexDirection: 'column', gap: 4, alignItems: 'flex-start' }}>
                        <Pill tone="outline" icon="comments_disabled">Ditutup sementara</Pill>
                        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty', maxWidth: 220 }}>{i.closedBy + ' · ' + i.closedAt + ' · ' + i.closedReason}</span>
                      </span>
                    )}
                  </td>
                  <td style={{ padding: '8px 16px', borderBottom: '1px solid var(--line)', verticalAlign: 'top', textAlign: 'right' }}>
                    {i.open ? <Button variant="secondary" onClick={() => { setClosing(i); setReason(''); }}>Tutup komentar</Button> : <Button variant="text" onClick={() => onToggle(i, true, '')}>Buka lagi</Button>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty' }}>Menutup komentar tidak menghapus komentar lama dan tidak menghentikan laporan, konfirmasi, atau update resmi. Komentar instansi tetap bisa ditulis. Warga melihat pesan "Komentar ditutup sementara" di halaman kejadian.</span>
      </div>
      {closing ? (
        <div role="dialog" aria-modal="true" aria-label="Tutup komentar" style={{ position: 'fixed', inset: 0, zIndex: 40, background: 'var(--scrim)', display: 'flex', alignItems: 'center', justifyContent: 'center', padding: 24 }} onClick={e => { if (e.target === e.currentTarget) setClosing(null); }}>
          <div style={{ width: '100%', maxWidth: 440, background: 'var(--white)', borderRadius: 20, padding: 24, display: 'flex', flexDirection: 'column', gap: 14 }}>
            <h2 style={{ margin: 0, font: 'var(--type-title-l)', color: 'var(--ink-1)' }}>Tutup komentar sementara?</h2>
            <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{closing.title + '. Dibuka otomatis lagi setelah 6 jam, atau lebih cepat kalau dibuka manual.'}</p>
            <TextArea label="Alasan" value={reason} onChange={setReason} rows={2} maxLength={200} helper="Tercatat di Log audit. Tidak ditampilkan ke warga." />
            <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end' }}>
              <Button variant="secondary" onClick={() => setClosing(null)}>Batal</Button>
              <Button disabled={reason.trim().length < 5} onClick={() => { onToggle(closing, false, reason.trim()); setClosing(null); }}>Tutup komentar</Button>
            </div>
          </div>
        </div>
      ) : null}
    </React.Fragment>
  );
}
Object.assign(window, { AdminLogin, AppealsQueue, CommentControls });
