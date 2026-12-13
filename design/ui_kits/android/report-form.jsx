function FormSection({ title, hint, children }) {
  return (
    <section style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
      <div style={{ display: 'flex', alignItems: 'baseline', justifyContent: 'space-between', gap: 8 }}>
        <h3 style={{ margin: 0, font: 'var(--type-title-s)', color: 'var(--ink-1)', whiteSpace: 'nowrap' }}>{title}</h3>
        {hint ? <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{hint}</span> : null}
      </div>
      {children}
    </section>
  );
}

function SimilarSheet({ category, onSame, onDifferent, onSkip }) {
  const { BottomSheet, IncidentCard, Button, Icon } = window.SIGAPRIDesignSystem_796cd8;
  const label = window.SIGAP_CATEGORY_LABELS ? window.SIGAP_CATEGORY_LABELS[category] : 'Banjir';
  return (
    <BottomSheet modal onDismiss={onSkip}>
      <div style={{ padding: '4px 20px 16px', display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
          <h2 style={{ margin: 0, font: 'var(--type-title-l)', color: 'var(--ink-1)' }}>Ada laporan serupa di dekat sini</h2>
          <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Apakah yang kamu lihat adalah kejadian yang sama?</p>
        </div>
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, overflow: 'hidden' }}>
          <IncidentCard category={category} status="active" title={label + ' · Jl. Kemanggisan Raya'} subtitle="120 m darimu · laporan terakhir 18 menit lalu" reports={14} official="BPBD DKI Jakarta" />
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          <Button size="lg" fullWidth onClick={onSame}>Ya, kejadian yang sama</Button>
          <Button size="lg" variant="secondary" fullWidth onClick={onDifferent}>Bukan, kejadian lain</Button>
          <Button variant="text" onClick={onSkip} style={{ alignSelf: 'center' }}>Lewati, kirim saja</Button>
        </div>
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>
          <Icon name="info" size={16} />
          <span style={{ textWrap: 'pretty' }}>Laporanmu sudah tersimpan di HP. Kalau dilewati, sistem mencocokkan otomatis dan petugas bisa memperbaikinya nanti.</span>
        </div>
      </div>
    </BottomSheet>
  );
}

function ReportForm({ offline = false, fullLength = false, startCategory = 'flood', startSimilar = false, onSubmit, onClose, onCamera }) {
  const { TopAppBar, CategoryChip, TextArea, Switch, MediaTile, MediaAddTile, Button, EmergencyCallout, OfflineBanner, Icon, CATEGORIES } = window.SIGAPRIDesignSystem_796cd8;
  const P = window.SIGAP_REPORTS.place;
  const [cat, setCat] = React.useState(startCategory);
  const [moved, setMoved] = React.useState(0);
  const [media, setMedia] = React.useState([{ kind: 'photo', caption: '17.10' }]);
  const [anon, setAnon] = React.useState(true);
  const [wifi, setWifi] = React.useState(false);
  const [similar, setSimilar] = React.useState(startSimilar);
  const finish = match => { setSimilar(false); if (onSubmit) onSubmit({ offline, match }); };
  const [subtype, setSubtype] = React.useState(startCategory === 'other' ? 'Pohon tumbang' : null);
  const addMedia = () => setMedia(m => m.length >= 3 ? m : [...m, { kind: 'photo', caption: '17.1' + m.length }]);
  return (
    <div style={{ position: 'relative', width: 360, height: fullLength ? 'auto' : 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <TopAppBar title="Buat laporan" navIcon="close" navLabel="Tutup" onBack={onClose || (() => {})} />
      {offline ? <OfflineBanner lastSync="10.32" detail="Laporan disimpan di HP dan dikirim otomatis" /> : null}
      <div style={{ flex: 1, minHeight: 0, overflowY: fullLength ? 'visible' : 'auto', overflowX: 'hidden', scrollbarWidth: 'none', padding: '8px 16px 24px', display: 'flex', flexDirection: 'column', gap: 24 }}>
        <FormSection title="Jenis kejadian">
          <div style={{ display: 'flex', flexWrap: 'wrap', columnGap: 8, rowGap: 0 }}>
            {['flood', 'fire', 'road', 'landslide', 'other'].map(k => <CategoryChip key={k} category={k} selected={cat === k} onClick={() => { setCat(k); setSubtype(null); }} />)}
          </div>
          {cat === 'other' ? (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
              <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-2)' }}>Pilih yang paling dekat</span>
              <div style={{ display: 'flex', flexWrap: 'wrap', columnGap: 8, rowGap: 0 }}>
                {CATEGORIES.other.subtypes.map(s => <CategoryChip key={s} label={s} icon="label" selected={subtype === s} onClick={() => setSubtype(s)} />)}
              </div>
            </div>
          ) : null}
        </FormSection>
        <FormSection title="Lokasi kejadian">
          <LocationPicker category={cat} offline={offline} onMoved={setMoved} />
          <div style={{ display: 'flex', gap: 8, alignItems: 'flex-start' }}>
            <Icon name="location_on" size={20} color="var(--brand-800)" />
            <div style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
              {offline ? (
                <React.Fragment>
                  <span style={{ font: 'var(--type-label-l)', color: 'var(--ink-1)' }}>{'Lokasi GPS · ' + P.coords}</span>
                  <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Saat offline pin tidak bisa digeser; lokasi diambil dari GPS HP. Alamat dilengkapi otomatis saat laporan terkirim.</span>
                </React.Fragment>
              ) : (
                <React.Fragment>
                  <span style={{ font: 'var(--type-label-l)', color: 'var(--ink-1)' }}>{P.street}</span>
                  <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{P.area}</span>
                  <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{moved > 0 ? 'Pin digeser ± ' + Math.round(moved * 1.5) + ' m dari lokasimu.' : 'Geser pin ke titik kejadian, maksimal 150 m dari lokasimu.'}</span>
                </React.Fragment>
              )}
            </div>
          </div>
        </FormSection>
        <FormSection title="Ceritakan yang terjadi">
          <TextArea defaultValue={window.SIGAP_REPORTS.draftText} placeholder="Contoh: Air setinggi lutut di depan pasar, motor tidak bisa lewat." helper="Tulis yang kamu lihat langsung." rows={4} />
        </FormSection>
        <FormSection title="Foto" hint={'Opsional · ' + media.length + ' dari 3'}>
          <div style={{ display: 'flex', gap: 8, overflowX: 'auto', margin: '0 -16px', padding: '0 16px', scrollbarWidth: 'none' }}>
            {media.length < 3 ? <MediaAddTile label="Tambah foto" hint="Maks 3 foto" onClick={() => { if (onCamera) onCamera(); else addMedia(); }} /> : null}
            {media.map((m, i) => <MediaTile key={i} kind={m.kind} caption={m.caption} duration={m.duration} width={104} height={104} />)}
          </div>
          <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '10px 12px', borderRadius: 12, background: 'var(--paper-2)', font: 'var(--type-body-s)', color: 'var(--ink-1)' }}>
            <Icon name="privacy_tip" size={18} color="var(--brand-800)" />
            <span>Hindari menampilkan wajah korban atau anak.</span>
          </div>
          {media.length ? (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
              <div style={{ display: 'flex', gap: 8, alignItems: 'center', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>
                <Icon name="sd_card" size={16} />
                <span>{'Perkiraan ' + (media.length * 1.1).toFixed(1).replace('.', ',') + ' MB · dikompres otomatis sebelum dikirim'}</span>
              </div>
              <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 12, padding: '0 14px' }}>
                <Switch label="Unggah hanya via Wi-Fi" description={wifi ? 'Teks laporan tetap dikirim sekarang; media menunggu Wi-Fi.' : 'Media dikirim lewat data seluler.'} checked={wifi} onChange={setWifi} />
              </div>
            </div>
          ) : null}
        </FormSection>
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: '0 16px' }}>
          <Switch label="Tampilkan sebagai Anonim" description="Namamu tidak ditampilkan ke warga lain." checked={anon} onChange={setAnon} />
        </div>
      </div>
      <div style={{ background: 'var(--white)', borderTop: '1px solid var(--line)', padding: '12px 16px 4px', display: 'flex', flexDirection: 'column', gap: 2, flexShrink: 0 }}>
        <Button fullWidth size="lg" icon="send" disabled={cat === 'other' && !subtype} onClick={() => { if (offline) finish('offline'); else setSimilar(true); }}>Kirim Laporan</Button>
        <EmergencyCallout />
      </div>
      {similar ? <SimilarSheet category={cat} onSame={() => finish('same')} onDifferent={() => finish('different')} onSkip={() => finish('skipped')} /> : null}
    </div>
  );
}
Object.assign(window, { SimilarSheet, ReportForm, FormSection });
