function RulesScreen({ onBack, onPrivacy }) {
  const { Icon, Button } = window.SIGAPRIDesignSystem_796cd8;
  const R = window.SIGAP_T6.rules;
  return (
    <DocScreen title="Aturan komunitas" onBack={onBack}>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
        <h2 style={{ margin: 0, font: 'var(--type-headline-m)', color: 'var(--ink-1)', textWrap: 'pretty' }}>Empat aturan dasar</h2>
        <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{R.intro}</p>
      </div>
      <DocSection title="Yang membuat laporan berguna">
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          {R.dos.map(d => <DocPoint key={d.title} icon={d.icon} title={d.title} body={d.body} />)}
        </div>
      </DocSection>
      <DocSection title="Yang tidak boleh" sub="Laporan seperti ini disembunyikan dan bisa membuat akunmu dibatasi.">
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: '4px 14px' }}>
          {R.donts.map((d, i) => (
            <React.Fragment key={d.title}>
              {i > 0 ? <div style={{ height: 1, background: 'var(--line)' }}></div> : null}
              <div style={{ display: 'flex', gap: 12, alignItems: 'flex-start', padding: '14px 0' }}>
                <Icon name="do_not_disturb_on" size={20} color="var(--error)" />
                <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 2 }}>
                  <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{d.title}</span>
                  <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{d.body}</span>
                </div>
              </div>
            </React.Fragment>
          ))}
        </div>
      </DocSection>
      <DocSection title="Kalau ada yang melanggar">
        <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
          {R.enforcement.map(e => <DocPoint key={e.title} icon={e.icon} title={e.title} body={e.body} />)}
        </div>
      </DocSection>
      <DocNote icon="balance">Kesalahan jujur bukan pelanggaran. Kalau kamu salah menilai keadaan lalu memperbaikinya lewat jawaban “Masih terjadi?”, itu justru membantu.</DocNote>
      <Button variant="secondary" icon="policy" onClick={onPrivacy}>Baca kebijakan privasi</Button>
    </DocScreen>
  );
}

function PrivacyScreen({ onBack, onHelp }) {
  const { Icon, Button } = window.SIGAPRIDesignSystem_796cd8;
  const P = window.SIGAP_T6.privacy;
  return (
    <DocScreen title="Kebijakan privasi" onBack={onBack}>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>{P.updated}</span>
        <h2 style={{ margin: 0, font: 'var(--type-headline-m)', color: 'var(--ink-1)', textWrap: 'pretty' }}>Ringkasnya</h2>
      </div>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
        {P.summary.map(s => <DocPoint key={s.title} icon={s.icon} title={s.title} body={s.body} />)}
      </div>
      <DocSection title="Data yang dikumpulkan" sub="Untuk apa dipakai, dan apa yang terlihat warga lain.">
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: '4px 14px' }}>
          {P.collected.map((c, i) => (
            <React.Fragment key={c.title}>
              {i > 0 ? <div style={{ height: 1, background: 'var(--line)' }}></div> : null}
              <div style={{ display: 'flex', flexDirection: 'column', gap: 4, padding: '14px 0' }}>
                <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{c.title}</span>
                <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{c.why}</span>
                <span style={{ display: 'flex', gap: 6, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>
                  <Icon name="visibility" size={16} />
                  <span style={{ textWrap: 'pretty' }}>{c.shown}</span>
                </span>
              </div>
            </React.Fragment>
          ))}
        </div>
      </DocSection>
      <DocSection title="Lama penyimpanan">
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: '4px 14px' }}>
          {P.retention.map((r, i) => (
            <React.Fragment key={r.label}>
              {i > 0 ? <div style={{ height: 1, background: 'var(--line)' }}></div> : null}
              <div style={{ display: 'flex', gap: 12, alignItems: 'baseline', justifyContent: 'space-between', padding: '14px 0' }}>
                <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-1)', textWrap: 'pretty' }}>{r.label}</span>
                <span style={{ font: 'var(--type-label-l)', color: 'var(--ink-2)', textAlign: 'right', flexShrink: 0, maxWidth: 150 }}>{r.value}</span>
              </div>
            </React.Fragment>
          ))}
        </div>
      </DocSection>
      <DocSection title="Hak kamu">
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, padding: '4px 14px' }}>
          {P.rights.map((r, i) => (
            <React.Fragment key={r.label}>
              {i > 0 ? <div style={{ height: 1, background: 'var(--line)' }}></div> : null}
              <button type="button" style={{ width: '100%', minHeight: 56, display: 'flex', gap: 14, alignItems: 'center', padding: '10px 0', border: 0, background: 'none', textAlign: 'left', cursor: 'pointer', fontFamily: 'var(--font-sans)' }}>
                <Icon name={r.icon} size={20} color="var(--brand-800)" />
                <span style={{ flex: 1, font: 'var(--type-body-l)', color: 'var(--ink-1)' }}>{r.label}</span>
                <Icon name="chevron_right" size={20} color="var(--ink-3)" />
              </button>
            </React.Fragment>
          ))}
        </div>
      </DocSection>
      <DocNote icon="gavel">{P.note}</DocNote>
      <Button variant="secondary" icon="menu_book" onClick={onHelp}>Cara SIGAP RI bekerja</Button>
    </DocScreen>
  );
}
Object.assign(window, { RulesScreen, PrivacyScreen });
