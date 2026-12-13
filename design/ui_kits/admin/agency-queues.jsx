function Criterion({ ok, label, value }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <div style={{ display: 'flex', gap: 8, alignItems: 'flex-start' }}>
      <Icon name={ok ? 'check_circle' : 'cancel'} size={18} fill={ok} color={ok ? 'var(--success)' : 'var(--ink-3)'} />
      <span style={{ display: 'flex', flexDirection: 'column', gap: 1 }}>
        <span style={{ font: 'var(--type-label-l)', color: 'var(--ink-1)' }}>{label}</span>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>{value}</span>
      </span>
    </div>
  );
}

function DistanceBar({ meters, limit = 300, max = 500 }) {
  const pct = v => Math.min(100, v / max * 100) + '%';
  return (
    <div aria-label={'Jarak ' + meters + ' m dari titik pusat, batas ' + limit + ' m'} style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
      <div style={{ position: 'relative', height: 10, borderRadius: 5, background: 'var(--paper-2)' }}>
        <span style={{ position: 'absolute', left: 0, top: 0, bottom: 0, width: pct(limit), borderRadius: 5, background: 'var(--brand-100)' }}></span>
        <span style={{ position: 'absolute', top: -4, width: 2, height: 18, left: pct(limit), background: 'var(--brand-800)' }}></span>
        <span style={{ position: 'absolute', top: -3, width: 16, height: 16, marginLeft: -8, left: pct(meters), borderRadius: '50%', background: meters <= limit ? 'var(--brand-800)' : 'var(--white)', border: '2.5px solid var(--brand-800)', boxSizing: 'border-box' }}></span>
      </div>
      <div style={{ display: 'flex', justifyContent: 'space-between', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>
        <span>Titik pusat kejadian</span><span>{'Batas ' + limit + ' m'}</span><span>{max + ' m'}</span>
      </div>
    </div>
  );
}

const ANSWER_TEXT = { skipped: ['dashed', 'skip_next', 'Pelapor melewati pertanyaan'], different: ['strong', 'do_not_disturb_on', 'Pelapor: kejadian lain'], none: ['outline', 'help', 'Tidak ditanyakan'] };

function RelatedQueue({ items, onDecide }) {
  const { CategoryGlyph, IncidentCard, SystemNote } = window.SIGAPRIDesignSystem_796cd8;
  const [selId, setSelId] = React.useState(items[0] && items[0].id);
  const sel = items.find(i => i.id === selId) || items[0];
  const list = items.length ? items.map(i => (
    <QueueRow key={i.id} selected={sel && sel.id === i.id} onClick={() => setSelId(i.id)}
      glyph={<CategoryGlyph category={i.category} size={36} />}
      title={(i.subtype || ADMIN_CAT[i.category]) + ' · ' + i.place}
      sub={'Mirip: ' + i.incident}
      meta={<React.Fragment>{i.distance + ' m'}<br />{i.gap + ' menit'}</React.Fragment>}
      badges={<Pill tone={ANSWER_TEXT[i.answer][0]} icon={ANSWER_TEXT[i.answer][1]}>{ANSWER_TEXT[i.answer][2]}</Pill>} />
  )) : <EmptyQueue title="Tidak ada yang perlu dicocokkan" body="Laporan mirip yang tidak digabung otomatis akan muncul di sini." />;
  const detail = sel ? (
    <Panel title="Gabungkan atau biarkan terpisah?"
      footer={<DecisionForm key={sel.id} onConfirm={(k, r) => onDecide(sel, k, r)} confirmLabel="Simpan keputusan"
        options={[
          { key: 'merge', label: 'Gabungkan ke kejadian ini', description: 'Laporan ikut menambah jumlah laporan dan konfirmasi kejadian.' },
          { key: 'keep', label: 'Biarkan terpisah', description: 'Laporan tetap kejadian sendiri. Tidak disarankan lagi untuk pasangan ini.' }
        ]} />}>
      {sel.answer === 'different' ? <SystemNote kind="inconsistency" title="Pelapor menyatakan ini kejadian lain" body="Ini sinyal kuat, bukan larangan. Kalau tetap digabung, pelapor diberi tahu beserta alasannya." /> : null}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 14 }}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>Laporan baru</span>
          <div style={{ padding: 14, borderRadius: 12, background: 'var(--paper)', display: 'flex', flexDirection: 'column', gap: 6 }}>
            <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{(sel.subtype || ADMIN_CAT[sel.category]) + ' · ' + sel.place}</span>
            <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-1)', textWrap: 'pretty' }}>{'“' + sel.text + '”'}</span>
            <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{sel.reporter + ' · dilaporkan ' + sel.reportedAt}</span>
          </div>
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>Kejadian yang mirip</span>
          <div style={{ border: '1px solid var(--line)', borderRadius: 12, overflow: 'hidden' }}>
            <IncidentCard category={sel.category} status={sel.incidentStatus} title={sel.incident} subtitle={sel.incidentPlace} reports={sel.incidentReports} />
          </div>
        </div>
      </div>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
        <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>Aturan pencocokan</span>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 12 }}>
          <Criterion ok={sel.sameCategory && sel.category !== 'other'} label="Kategori sama" value={sel.category === 'other' ? 'Lainnya · tidak pernah digabung otomatis' : ADMIN_CAT[sel.category]} />
          <Criterion ok={sel.distance <= 300} label="≤ 300 m dari titik pusat" value={sel.distance + ' m'} />
          <Criterion ok={sel.gap <= 90} label="≤ 90 menit dari aktivitas terakhir" value={sel.gap + ' menit'} />
        </div>
        <DistanceBar meters={sel.distance} />
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{sel.note}</span>
      </div>
    </Panel>
  ) : <Panel><EmptyQueue title="Semua sudah diputuskan" body="Kerja bagus. Antrean akan terisi lagi saat ada laporan mirip baru." /></Panel>;
  return (
    <React.Fragment>
      <PageHeader section="related" />
      <SplitView list={list} detail={detail} />
    </React.Fragment>
  );
}

function DisputesQueue({ items, outOfScope, onDecide }) {
  const { CategoryGlyph, Icon, SystemNote } = window.SIGAPRIDesignSystem_796cd8;
  const [selId, setSelId] = React.useState(items[0] && items[0].id);
  const sel = items.find(i => i.id === selId) || items[0];
  const list = (
    <React.Fragment>
      {items.length ? items.map(i => (
        <QueueRow key={i.id} selected={sel && sel.id === i.id} onClick={() => setSelId(i.id)}
          glyph={<CategoryGlyph category={i.canonical} size={36} />}
          title={i.subject}
          sub={ADMIN_CAT[i.canonical] + ' → usulan ' + ADMIN_CAT[i.suggested]}
          meta={i.at.replace('Hari ini, ', '')} />
      )) : <EmptyQueue title="Tidak ada sengketa" body="Bantahan kategori dari warga akan muncul di sini." />}
      {outOfScope ? (
        <div style={{ display: 'flex', gap: 8, alignItems: 'flex-start', padding: '12px 16px', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>
          <Icon name="lock" size={16} />
          <span>{outOfScope + ' sengketa kategori Kebakaran ditangani Damkar Jakarta Timur, di luar kewenanganmu.'}</span>
        </div>
      ) : null}
    </React.Fragment>
  );
  const detail = sel ? (
    <Panel title="Kategori mana yang benar?"
      footer={<DecisionForm key={sel.id} onConfirm={(k, r) => onDecide(sel, k, r)}
        options={[
          { key: 'keep', label: 'Pertahankan ' + ADMIN_CAT[sel.canonical], description: 'Kategori kanonik tidak berubah. Pembantah diberi tahu alasannya.' },
          { key: 'change', label: 'Ubah ke ' + ADMIN_CAT[sel.suggested], description: 'Mengubah kategori kanonik. Aturan pencocokan dijalankan ulang untuk kejadian ini.' }
        ]} />}>
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, minmax(0, 1fr))', gap: 10 }}>
        {[['Pilihan pelapor', sel.citizenCategory, sel.citizenSubtype], ['Kanonik (sistem)', sel.canonical], ['Usulan pembantah', sel.suggested]].map(c => (
          <div key={c[0]} style={{ padding: 12, borderRadius: 12, background: 'var(--paper)', display: 'flex', flexDirection: 'column', gap: 8, alignItems: 'flex-start' }}>
            <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>{c[0]}</span>
            <span style={{ display: 'flex', gap: 8, alignItems: 'center' }}><CategoryGlyph category={c[1]} size={24} /><span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{ADMIN_CAT[c[1]]}</span></span>
            {c[2] ? <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>{c[2]}</span> : null}
          </div>
        ))}
      </div>
      <Field label={'Alasan pembantah · ' + sel.by + ' · ' + sel.at}>{'“' + sel.reason + '”'}</Field>
      <SystemNote kind="adjustment" title="Kenapa sistem memilih kategori ini" body={sel.systemReason} />
      <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty' }}>Pilihan asli pelapor selalu tersimpan dan tidak pernah ditimpa. Yang berubah hanya kategori kanonik yang dipakai aturan sistem.</span>
    </Panel>
  ) : <Panel><EmptyQueue title="Semua sengketa selesai" body="Bantahan baru akan muncul di sini." /></Panel>;
  return (
    <React.Fragment>
      <PageHeader section="disputes" />
      <SplitView list={list} detail={detail} />
    </React.Fragment>
  );
}
Object.assign(window, { RelatedQueue, DisputesQueue, Criterion, DistanceBar });
