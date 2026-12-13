function StepHeader({ step, total, title, body }) {
  return (
    <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
      <div style={{ display: 'flex', gap: 6, alignItems: 'center' }}>
        {Array.from({ length: total }).map((_, i) => (
          <span key={i} style={{ flex: 1, height: 4, borderRadius: 2, background: i <= step ? 'var(--brand-800)' : 'var(--line)' }}></span>
        ))}
      </div>
      <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>{'Langkah ' + (step + 1) + ' dari ' + total}</span>
      <h2 style={{ margin: 0, font: 'var(--type-headline-m)', color: 'var(--ink-1)', textWrap: 'pretty' }}>{title}</h2>
      {body ? <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{body}</p> : null}
    </div>
  );
}

function UploadRow({ label, hint, done, onPick }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <button type="button" onClick={onPick}
      style={{ width: '100%', minHeight: 72, display: 'flex', gap: 12, alignItems: 'center', padding: 14, border: '1.5px dashed ' + (done ? 'var(--brand-200)' : 'var(--line-strong)'), borderRadius: 12, background: done ? 'var(--brand-50)' : 'var(--white)', textAlign: 'left', cursor: 'pointer', fontFamily: 'var(--font-sans)', boxSizing: 'border-box' }}>
      <Icon name={done ? 'check_circle' : 'upload_file'} size={22} fill={done} color={done ? 'var(--success)' : 'var(--brand-800)'} />
      <span style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 2 }}>
        <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{label}</span>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{done ? 'surat-tugas.pdf · 480 KB' : hint}</span>
      </span>
      {done ? <Icon name="close" size={18} color="var(--ink-3)" /> : null}
    </button>
  );
}

function AgencyApplyScreen({ startStep = 0, onClose, onSubmitted }) {
  const { TopAppBar, TextField, RadioOption, CategoryChip, Switch, Button, Icon, OfficialBadge, Snackbar } = window.SIGAPRIDesignSystem_796cd8;
  const A = window.SIGAP_T6.agency;
  const [step, setStep] = React.useState(startStep);
  const [agency, setAgency] = React.useState(A.agencies[0]);
  const [scopes, setScopes] = React.useState(['flood', 'landslide']);
  const [email, setEmail] = React.useState('andi.pratama@bpbd.jakarta.go.id');
  const [nip, setNip] = React.useState('198703142010011007');
  const [doc, setDoc] = React.useState(startStep >= 1);
  const [agree, setAgree] = React.useState(startStep >= 2);
  const [toast, setToast] = React.useState(null);
  React.useEffect(() => { if (!toast) return; const t = setTimeout(() => setToast(null), 3200); return () => clearTimeout(t); }, [toast]);
  const toggleScope = k => setScopes(s => s.includes(k) ? s.filter(x => x !== k) : s.concat([k]));
  const emailOk = /@/.test(email) && /\.go\.id$|\.id$/.test(email.trim());
  const canNext = step === 0 ? scopes.length > 0 : step === 1 ? (emailOk && nip.trim().length >= 8 && doc) : agree;
  const next = () => { if (step < 2) setStep(step + 1); else onSubmitted && onSubmitted(); };
  const back = () => { if (step > 0) setStep(step - 1); else onClose && onClose(); };
  const scopeLabels = scopes.map(k => (A.scopes.find(s => s.key === k) || {}).label).join(', ');
  return (
    <div style={{ position: 'relative', width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="Pengajuan akun instansi" navIcon={step === 0 ? 'close' : 'arrow_back'} navLabel={step === 0 ? 'Tutup' : 'Kembali'} onBack={back} />
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', overflowX: 'hidden', scrollbarWidth: 'none', padding: '4px 16px 24px', display: 'flex', flexDirection: 'column', gap: 20 }}>
        {step === 0 ? (
          <React.Fragment>
            <StepHeader step={0} total={3} title="Instansi dan kewenangan" body="Kewenangan menentukan kategori kejadian yang bisa kamu ubah statusnya. Update resmi tetap bisa ditulis untuk semua kategori." />
            <section style={{ display: 'flex', flexDirection: 'column', gap: 8 }} role="radiogroup" aria-label="Pilih instansi">
              <h3 style={{ margin: 0, font: 'var(--type-title-s)', color: 'var(--ink-2)', whiteSpace: 'nowrap' }}>Instansi</h3>
              {A.agencies.map(a => <RadioOption key={a} label={a} selected={agency === a} onSelect={() => setAgency(a)} />)}
            </section>
            <section style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
              <h3 style={{ margin: 0, font: 'var(--type-title-s)', color: 'var(--ink-2)', whiteSpace: 'nowrap' }}>Kategori kewenangan</h3>
              <div style={{ display: 'flex', flexWrap: 'wrap', columnGap: 8, rowGap: 0 }}>
                {A.scopes.map(s => <CategoryChip key={s.key} category={s.key} selected={scopes.includes(s.key)} onClick={() => toggleScope(s.key)} />)}
              </div>
              <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty' }}>{scopes.length ? 'Dipilih: ' + scopeLabels : 'Pilih minimal satu kategori.'}</span>
            </section>
          </React.Fragment>
        ) : step === 1 ? (
          <React.Fragment>
            <StepHeader step={1} total={3} title="Bukti kepegawaian" body="Dipakai admin SIGAP RI untuk memastikan kamu memang petugas instansi tersebut." />
            <TextField label="Email dinas" leadingIcon="mail" type="email" value={email} onChange={setEmail}
              error={email.trim() && !emailOk ? 'Gunakan email dinas resmi, misalnya nama@bpbd.jakarta.go.id' : undefined}
              helper={emailOk ? 'Kode verifikasi dikirim ke email ini.' : undefined} />
            <TextField label="NIP atau nomor ID pegawai" leadingIcon="badge" value={nip} onChange={setNip} helper="Hanya dilihat admin, tidak ditampilkan ke warga." />
            <UploadRow label="Surat tugas atau kartu pegawai" hint="PDF atau foto, maks 5 MB" done={doc} onPick={() => { setDoc(d => !d); setToast(doc ? 'Lampiran dihapus.' : 'Lampiran ditambahkan.'); }} />
            <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '12px 14px', borderRadius: 12, background: 'var(--paper-2)', font: 'var(--type-body-s)', color: 'var(--ink-1)' }}>
              <Icon name="lock" size={18} color="var(--brand-800)" />
              <span style={{ textWrap: 'pretty' }}>Dokumen disimpan terenkripsi dan dihapus 30 hari setelah verifikasi selesai.</span>
            </div>
          </React.Fragment>
        ) : (
          <React.Fragment>
            <StepHeader step={2} total={3} title="Periksa dan kirim" />
            <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: '4px 14px' }}>
              {[['Instansi', agency], ['Kewenangan', scopeLabels], ['Email dinas', email], ['NIP', nip], ['Lampiran', doc ? 'surat-tugas.pdf' : 'Belum ada']].map((r, i) => (
                <React.Fragment key={r[0]}>
                  {i > 0 ? <div style={{ height: 1, background: 'var(--line)' }}></div> : null}
                  <div style={{ display: 'flex', gap: 12, alignItems: 'baseline', justifyContent: 'space-between', padding: '14px 0' }}>
                    <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-3)', flexShrink: 0 }}>{r[0]}</span>
                    <span style={{ font: 'var(--type-label-l)', color: 'var(--ink-1)', textAlign: 'right', textWrap: 'pretty' }}>{r[1]}</span>
                  </div>
                </React.Fragment>
              ))}
            </div>
            <section style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <h3 style={{ margin: 0, font: 'var(--type-title-s)', color: 'var(--ink-2)', whiteSpace: 'nowrap' }}>Yang bisa kamu lakukan nanti</h3>
              {[['edit_note', 'Menulis Update Resmi', 'Tampil dengan badge “Resmi · ' + agency + '”.'], ['swap_vert', 'Mengubah status kejadian', 'Terbatas pada kategori kewenanganmu, selalu dengan alasan.'], ['call_split', 'Memisahkan laporan yang salah gabung', 'Semua perubahan tercatat di Riwayat perubahan.']].map(p => <DocPoint key={p[1]} icon={p[0]} title={p[1]} body={p[2]} />)}
            </section>
            <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: '0 14px' }}>
              <Switch label="Saya menyatakan data di atas benar" description="Pemberian data palsu membatalkan pengajuan dan bisa menutup akun." checked={agree} onChange={setAgree} />
            </div>
            <div style={{ display: 'flex', gap: 10, alignItems: 'center' }}>
              <OfficialBadge agency={agency} size="sm" />
              <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Contoh tampilan badge kamu</span>
            </div>
          </React.Fragment>
        )}
      </div>
      <div style={{ background: 'var(--white)', borderTop: '1px solid var(--line)', padding: '12px 16px 16px', display: 'flex', flexDirection: 'column', gap: 6, flexShrink: 0 }}>
        <Button fullWidth size="lg" disabled={!canNext} icon={step === 2 ? 'send' : undefined} onClick={next}>{step === 2 ? 'Kirim pengajuan' : 'Lanjut'}</Button>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textAlign: 'center' }}>Verifikasi manual · perkiraan 2–3 hari kerja</span>
      </div>
      {toast ? <div style={{ position: 'absolute', left: 12, right: 12, bottom: 96, zIndex: 14 }}><Snackbar message={toast} /></div> : null}
    </div>
  );
}

function AgencyPendingScreen({ onClose, onHelp }) {
  const { TopAppBar, Icon, Button, OfficialBadge, AuditItem } = window.SIGAPRIDesignSystem_796cd8;
  const P = window.SIGAP_T6.agency.pending;
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="" navIcon="close" navLabel="Tutup" onBack={onClose || (() => {})} />
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', scrollbarWidth: 'none', padding: '0 16px 24px', display: 'flex', flexDirection: 'column', gap: 20 }}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12, alignItems: 'flex-start' }}>
          <span style={{ width: 64, height: 64, borderRadius: '50%', background: 'var(--brand-100)', display: 'flex', alignItems: 'center', justifyContent: 'center' }}>
            <Icon name="hourglass_top" size={32} color="var(--brand-800)" />
          </span>
          <h2 style={{ margin: 0, font: 'var(--type-headline-l)', color: 'var(--ink-1)', textWrap: 'pretty' }}>Pengajuan sedang diperiksa</h2>
          <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Kamu tetap bisa memakai SIGAP RI seperti biasa sebagai warga. Kami beri tahu lewat notifikasi dan email dinas setelah selesai.</p>
        </div>
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: 16, display: 'flex', flexDirection: 'column', gap: 12 }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', gap: 8, alignItems: 'center' }}>
            <OfficialBadge agency={P.agency} size="sm" />
            <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Menunggu</span>
          </div>
          <div style={{ height: 1, background: 'var(--line)' }}></div>
          <AuditItem kind="update" actor={'Kamu · ' + P.submitted} action="Pengajuan dikirim" />
          <AuditItem kind="status" actor={'Admin SIGAP RI · ' + P.eta} action="Menunggu pemeriksaan dokumen" last />
        </div>
        <DocNote icon="info">Kalau pengajuan ditolak, kami sebutkan alasannya dan kamu bisa mengajukan ulang dengan dokumen yang diperbaiki.</DocNote>
        <Button variant="secondary" icon="menu_book" onClick={onHelp}>Cara SIGAP RI bekerja</Button>
      </div>
    </div>
  );
}
Object.assign(window, { AgencyApplyScreen, AgencyPendingScreen, StepHeader, UploadRow });
