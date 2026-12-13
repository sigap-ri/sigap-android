function DocScreen({ title, onBack, children, footer }) {
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)', overflow: 'hidden' }}>
      <DocAppBar title={title} onBack={onBack} />
      <div style={{ flex: 1, minHeight: 0, overflowY: 'auto', overflowX: 'hidden', scrollbarWidth: 'none', padding: '4px 16px 28px', display: 'flex', flexDirection: 'column', gap: 24 }}>{children}</div>
      {footer}
    </div>
  );
}

function DocAppBar({ title, onBack }) {
  const { TopAppBar } = window.SIGAPRIDesignSystem_796cd8;
  const [scrolled] = React.useState(false);
  return <TopAppBar title={title} onBack={onBack || (() => {})} divider={scrolled} />;
}

function DocSection({ title, sub, children }) {
  return (
    <section style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
        <h3 style={{ margin: 0, font: 'var(--type-title-m)', color: 'var(--ink-1)' }}>{title}</h3>
        {sub ? <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty' }}>{sub}</span> : null}
      </div>
      {children}
    </section>
  );
}

function DocPoint({ icon, title, body, color }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <div style={{ display: 'flex', gap: 12, alignItems: 'flex-start' }}>
      <Icon name={icon} size={22} color={color || 'var(--brand-800)'} />
      <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 2 }}>
        <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{title}</span>
        {body ? <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{body}</span> : null}
      </div>
    </div>
  );
}

function DocNote({ icon = 'info', children }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  return (
    <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '12px 14px', borderRadius: 12, background: 'var(--paper-2)', font: 'var(--type-body-s)', color: 'var(--ink-1)' }}>
      <Icon name={icon} size={18} color="var(--brand-800)" />
      <span style={{ textWrap: 'pretty' }}>{children}</span>
    </div>
  );
}

function Accordion({ items }) {
  const { Icon } = window.SIGAPRIDesignSystem_796cd8;
  const [open, setOpen] = React.useState(0);
  return (
    <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, overflow: 'hidden' }}>
      {items.map((it, i) => (
        <React.Fragment key={i}>
          {i > 0 ? <div style={{ height: 1, background: 'var(--line)' }}></div> : null}
          <button type="button" aria-expanded={open === i} onClick={() => setOpen(o => o === i ? -1 : i)}
            style={{ width: '100%', minHeight: 56, display: 'flex', gap: 12, alignItems: 'flex-start', padding: '14px 14px', border: 0, background: 'none', textAlign: 'left', cursor: 'pointer', fontFamily: 'var(--font-sans)' }}>
            <span style={{ flex: 1, font: 'var(--type-title-s)', color: 'var(--ink-1)', textWrap: 'pretty' }}>{it.q}</span>
            <Icon name={open === i ? 'expand_less' : 'expand_more'} size={22} color="var(--ink-3)" />
          </button>
          {open === i ? <p style={{ margin: 0, padding: '0 14px 16px', font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{it.a}</p> : null}
        </React.Fragment>
      ))}
    </div>
  );
}

function HelpScreen({ onBack, onRules }) {
  const { Icon, MapPin, StatusChip, OfficialBadge, AILabel, Button, GuidanceBar } = window.SIGAPRIDesignSystem_796cd8;
  const H = window.SIGAP_T6.help;
  return (
    <DocScreen title="Cara SIGAP RI bekerja" onBack={onBack}>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
        <h2 style={{ margin: 0, font: 'var(--type-headline-m)', color: 'var(--ink-1)', textWrap: 'pretty' }}>Banyak laporan, satu gambaran</h2>
        <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{H.intro}</p>
      </div>
      <DocSection title="Alur satu laporan">
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          {H.flow.map(s => <DocPoint key={s.title} icon={s.icon} title={s.title} body={s.body} />)}
        </div>
      </DocSection>
      <DocSection title="Arti setiap status" sub="Status dibedakan lewat gaya pin, bukan warna. Warna menandai kategori.">
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: '4px 14px' }}>
          {H.statuses.map((s, i) => (
            <React.Fragment key={s.key}>
              {i > 0 ? <div style={{ height: 1, background: 'var(--line)' }}></div> : null}
              <div style={{ display: 'flex', gap: 14, alignItems: 'flex-start', padding: '14px 0' }}>
                <span style={{ width: 48, flexShrink: 0, display: 'flex', justifyContent: 'center' }}>
                  <MapPin category="flood" status={s.key} label={null} count={s.key === 'active' ? 23 : undefined} />
                </span>
                <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 4 }}>
                  <StatusChip status={s.key} />
                  <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{s.body}</span>
                </div>
              </div>
            </React.Fragment>
          ))}
        </div>
      </DocSection>
      <DocSection title="Tiga sumber informasi" sub="Tingkat kepastiannya berbeda, jadi tampilannya juga dibedakan.">
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {H.sources.map(s => (
            <div key={s.kind} style={{ background: s.kind === 'official' ? 'var(--surface-official)' : 'var(--white)', border: s.kind === 'ai' ? '1px dashed var(--border-ai)' : '1px solid ' + (s.kind === 'official' ? 'var(--border-official)' : 'var(--line)'), borderRadius: 16, padding: 14, display: 'flex', flexDirection: 'column', gap: 8 }}>
              {s.kind === 'official' ? <OfficialBadge agency="BPBD DKI Jakarta" /> : s.kind === 'ai' ? <AILabel /> : <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6, font: 'var(--type-label-m)', color: 'var(--ink-1)' }}><Icon name="groups" size={18} color="var(--brand-800)" />8 orang mengonfirmasi</span>}
              <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{s.title}</span>
              <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{s.body}</span>
            </div>
          ))}
        </div>
      </DocSection>
      <DocSection title="Kalau ada imbauan instansi" sub="Imbauan resmi tampil paling atas di halaman kejadian.">
        <GuidanceBar text="Hindari Jl. Jatinegara Barat · genangan 50–70 cm" source="Imbauan BPBD DKI Jakarta · 15.20" />
      </DocSection>
      <DocSection title="Pertanyaan yang sering muncul">
        <Accordion items={H.faq} />
      </DocSection>
      <DocNote icon="call">SIGAP RI tidak mengirim petugas. Untuk keadaan yang mengancam nyawa, hubungi 112.</DocNote>
      <Button variant="secondary" icon="gavel" onClick={onRules}>Baca aturan komunitas</Button>
    </DocScreen>
  );
}
Object.assign(window, { DocScreen, DocSection, DocPoint, DocNote, Accordion, HelpScreen });
