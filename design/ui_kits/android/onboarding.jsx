function MiniReport({ initials, text, style }) {
  return (
    <div style={{ display: 'flex', gap: 8, alignItems: 'center', padding: '8px 12px 8px 8px', borderRadius: 14, background: 'var(--white)', boxShadow: 'var(--elev-1)', font: 'var(--type-body-s)', color: 'var(--ink-1)', whiteSpace: 'nowrap', ...style }}>
      <span style={{ width: 26, height: 26, borderRadius: '50%', background: 'var(--paper-2)', color: 'var(--ink-2)', display: 'flex', alignItems: 'center', justifyContent: 'center', font: '700 11px var(--font-sans)' }}>{initials}</span>
      {text}
    </div>
  );
}

function OnboardVisual({ index }) {
  const { MapPin, IncidentCard, OfficialBadge, AILabel, Icon } = window.SIGAPRIDesignSystem_796cd8;
  const panel = { position: 'relative', height: 280, borderRadius: 24, background: 'var(--paper-2)', overflow: 'hidden', display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', gap: 12 };
  if (index === 0) return (
    <div style={panel}>
      <MiniReport initials="RS" text="Air masuk rumah RT 04" style={{ alignSelf: 'flex-start', marginLeft: 20 }} />
      <MiniReport initials="DA" text="Motor tidak bisa lewat" style={{ alignSelf: 'flex-end', marginRight: 20 }} />
      <MiniReport initials="W" text="Arus deras dari kali" style={{ alignSelf: 'flex-start', marginLeft: 44 }} />
      <div style={{ display: 'flex', gap: 6, alignItems: 'center', font: 'var(--type-label-m)', color: 'var(--ink-2)', marginTop: 4 }}><Icon name="schedule_send" size={16} color="var(--brand-800)" />Tersimpan dulu, terkirim saat ada sinyal</div>
    </div>
  );
  if (index === 1) return (
    <div style={{ ...panel, gap: 8 }}>
      <div style={{ display: 'flex', gap: 6 }}>
        <MiniReport initials="RS" text="Air sepinggang" />
        <MiniReport initials="DA" text="Motor mogok" />
      </div>
      <MiniReport initials="W" text="Arus deras dari kali" />
      <Icon name="south" size={24} color="var(--brand-800)" />
      <div style={{ width: 296, background: 'var(--white)', borderRadius: 16, boxShadow: 'var(--elev-2)', overflow: 'hidden' }}>
        <IncidentCard category="flood" status="active" title="Banjir · Jl. Jatinegara Barat" subtitle="Kampung Melayu" reports={23} />
      </div>
    </div>
  );
  return (
    <div style={{ ...panel, alignItems: 'stretch', padding: '0 24px', gap: 10 }}>
      {[
        [<OfficialBadge agency="BPBD DKI Jakarta" />, 'Dari instansi. Paling bisa dipegang.'],
        [<span style={{ display: 'inline-flex', gap: 6, alignItems: 'center', font: 'var(--type-label-m)', color: 'var(--ink-1)' }}><Icon name="groups" size={18} color="var(--brand-800)" />8 orang mengonfirmasi</span>, 'Sinyal dari warga, bukan bukti.']
      ].map((r, i) => (
        <div key={i} style={{ background: 'var(--white)', borderRadius: 14, padding: '12px 14px', display: 'flex', flexDirection: 'column', gap: 6, alignItems: 'flex-start', boxShadow: 'var(--elev-1)' }}>
          {r[0]}
          <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>{r[1]}</span>
        </div>
      ))}
    </div>
  );
}

function OnboardingScreen({ index = 0, onNext, onSkip }) {
  const { Button, PageDots, Logo } = window.SIGAPRIDesignSystem_796cd8;
  const c = window.SIGAP_T3.onboarding[index];
  const last = index === 2;
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)' }}>
      <div style={{ height: 64, display: 'flex', alignItems: 'center', justifyContent: 'space-between', padding: '0 4px 0 16px', flexShrink: 0 }}>
        <Logo height={24} />
        {!last ? <Button variant="text" onClick={onSkip}>Lewati</Button> : null}
      </div>
      <div style={{ flex: 1, padding: '8px 16px 0', display: 'flex', flexDirection: 'column', gap: 28 }}>
        <OnboardVisual index={index} />
        <div style={{ padding: '0 8px', display: 'flex', flexDirection: 'column', gap: 10 }}>
          <h2 style={{ margin: 0, font: 'var(--type-headline-l)', color: 'var(--ink-1)', textWrap: 'balance' }}>{c.title}</h2>
          <p style={{ margin: 0, font: 'var(--type-body-l)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{c.body}</p>
        </div>
      </div>
      <div style={{ padding: '16px 24px 24px', display: 'flex', alignItems: 'center', justifyContent: 'space-between', flexShrink: 0 }}>
        <PageDots count={3} index={index} />
        <Button size="lg" trailingIcon={last ? undefined : 'arrow_forward'} onClick={onNext}>{last ? 'Mulai' : 'Lanjut'}</Button>
      </div>
    </div>
  );
}

function LoginPhone({ onSent }) {
  const { Button, PhoneField, Logo, Icon } = window.SIGAPRIDesignSystem_796cd8;
  const [digits, setDigits] = React.useState('81234567890');
  const ok = digits.replace(/^0+/, '').length >= 9;
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)' }}>
      <div style={{ flex: 1, padding: '40px 24px 0', display: 'flex', flexDirection: 'column', gap: 24 }}>
        <Logo height={32} tagline />
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          <h2 style={{ margin: 0, font: 'var(--type-headline-l)', color: 'var(--ink-1)' }}>Masuk dengan nomor HP</h2>
          <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Nomor HP membantu menjaga laporan tetap bisa dipercaya. Nomormu tidak ditampilkan ke warga lain.</p>
        </div>
        <PhoneField value={digits} onChange={setDigits} helper="Kami kirim kode 6 digit lewat SMS." />
        <Button size="lg" fullWidth disabled={!ok} onClick={onSent}>Kirim kode</Button>
        <div style={{ display: 'flex', gap: 10, alignItems: 'flex-start', padding: '12px 14px', borderRadius: 12, background: 'var(--paper-2)', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>
          <Icon name="map" size={18} color="var(--brand-800)" />
          <span>Peta dan info kejadian bisa dilihat tanpa masuk. Masuk hanya diperlukan untuk melapor dan mengonfirmasi.</span>
        </div>
      </div>
      <div style={{ padding: '8px 24px 24px', display: 'flex', flexDirection: 'column', alignItems: 'center', gap: 4 }}>
        <Button variant="text">Lihat peta tanpa masuk</Button>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textAlign: 'center' }}>Dengan melanjutkan, kamu menyetujui <a href="#">Ketentuan</a> dan <a href="#">Kebijakan Privasi</a>.</span>
      </div>
    </div>
  );
}

function LoginOtp({ onBack, onCodeAccepted }) {
  const { Button, OtpInput, TopAppBar, Icon } = window.SIGAPRIDesignSystem_796cd8;
  const [code, setCode] = React.useState('4821');
  const [left, setLeft] = React.useState(42);
  const [err, setErr] = React.useState(false);
  React.useEffect(() => { if (left <= 0) return; const t = setTimeout(() => setLeft(l => l - 1), 1000); return () => clearTimeout(t); }, [left]);
  const check = c => { if (c === '000000') { setErr(true); } else { setErr(false); if (onCodeAccepted) onCodeAccepted(); } };
  return (
    <div style={{ width: 360, height: 800, display: 'flex', flexDirection: 'column', background: 'var(--paper)' }}>
      <TopAppBar title="" onBack={onBack || (() => {})} />
      <div style={{ flex: 1, padding: '0 24px', display: 'flex', flexDirection: 'column', gap: 20 }}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          <h2 style={{ margin: 0, font: 'var(--type-headline-l)', color: 'var(--ink-1)' }}>Masukkan kode</h2>
          <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)' }}>Kode 6 digit dikirim lewat SMS ke <b style={{ color: 'var(--ink-1)' }}>+62 812-3456-7890</b>.</p>
          <div style={{ marginLeft: -12 }}><Button variant="text" onClick={onBack}>Ubah nomor</Button></div>
        </div>
        <OtpInput value={code} error={err} onChange={c => { setCode(c); setErr(false); }} onComplete={check} />
        {err ? (
          <span style={{ display: 'flex', gap: 6, alignItems: 'center', font: 'var(--type-label-m)', color: 'var(--error)' }}><Icon name="error" size={16} fill />Kode salah. Sisa 2 percobaan.</span>
        ) : (
          <span style={{ display: 'flex', gap: 6, alignItems: 'center', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}><Icon name="sms" size={16} />Kode terisi otomatis jika SMS masuk ke HP ini.</span>
        )}
        {left > 0 ? (
          <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-2)' }}>{'Kirim ulang kode dalam 0:' + String(left).padStart(2, '0')}</span>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-start', marginLeft: -12 }}>
            <Button variant="text" icon="sms" onClick={() => setLeft(60)}>Kirim ulang lewat SMS</Button>
            <Button variant="text" icon="chat" onClick={() => setLeft(60)}>Kirim lewat WhatsApp</Button>
          </div>
        )}
      </div>
      <div style={{ padding: '12px 24px 24px', display: 'flex', flexDirection: 'column', gap: 8 }}>
        <Button size="lg" fullWidth disabled={code.length < 6} onClick={() => check(code)}>Masuk</Button>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textAlign: 'center' }}>Ketik 000000 untuk melihat kondisi kode salah.</span>
      </div>
    </div>
  );
}
Object.assign(window, { OnboardingScreen, OnboardVisual, MiniReport, LoginPhone, LoginOtp });
