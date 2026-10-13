import { useState } from 'react';
import { ApiError, type AdminApi } from '../api/AdminApi';
import type { Me } from '../api/types';
import { Button, Icon, Logo, TextField } from '../ds';
import { MockAccounts, type MockLogin } from './MockAccounts';

/**
 * Masuk + 2FA (design/ui_kits/admin/controls.jsx `AdminLogin`): email + kata sandi → kode autentikator 6 digit, tanpa
 * SMS. Isian tidak diisi otomatis (prototipe mengisi contoh); petunjuk "Isi 000000 …" dan daftar akun uji hanya di mode
 * mock.
 */
export function AdminLogin({ api, mock, onDone }: { api: AdminApi; mock?: MockLogin; onDone: (me: Me) => void }) {
  const mockHint = mock != null;
  const [step, setStep] = useState(0);
  const [email, setEmail] = useState('');
  const [pw, setPw] = useState('');
  const [code, setCode] = useState('');
  const [challenge, setChallenge] = useState<string | null>(null);
  const [err, setErr] = useState<string | null>(null);
  const [busy, setBusy] = useState(false);

  const submitPassword = async () => {
    setBusy(true);
    setErr(null);
    try {
      const r = await api.signIn(email.trim(), pw);
      setChallenge(r.challengeId);
      setStep(1);
    } catch (e) {
      setErr(e instanceof ApiError ? e.message : 'Belum bisa masuk. Periksa koneksi lalu coba lagi.');
    } finally {
      setBusy(false);
    }
  };

  const submitCode = async () => {
    if (!challenge) return;
    setBusy(true);
    try {
      onDone(await api.confirmCode(challenge, code.trim()));
    } catch (e) {
      if (e instanceof ApiError && e.code === 'code_invalid') {
        setErr('Kode salah. Sisa ' + String(e.detail?.attemptsLeft ?? 0) + ' percobaan sebelum akun dikunci 15 menit.');
      } else if (e instanceof ApiError) {
        setErr(e.message);
      } else {
        setErr('Belum bisa masuk. Periksa koneksi lalu coba lagi.');
      }
    } finally {
      setBusy(false);
    }
  };

  return (
    <div style={{ minHeight: '100vh', display: 'flex', flexDirection: 'column', alignItems: 'center', justifyContent: 'center', gap: 16, padding: 24, boxSizing: 'border-box', background: 'var(--paper)' }}>
      <div style={{ width: '100%', maxWidth: 400, background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 20, padding: 28, display: 'flex', flexDirection: 'column', gap: 20, boxSizing: 'border-box' }}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
          <Logo height={28} />
          <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>Panel moderasi · khusus tim dan petugas instansi</span>
        </div>
        {step === 0 ? (
          <form style={{ display: 'flex', flexDirection: 'column', gap: 20 }} onSubmit={e => { e.preventDefault(); if (email.includes('@') && pw.length >= 8 && !busy) submitPassword(); }}>
            <h1 style={{ margin: 0, font: 'var(--type-headline-m)', color: 'var(--ink-1)' }}>Masuk</h1>
            <TextField label="Email" leadingIcon="mail" type="email" value={email} onChange={v => { setEmail(v); setErr(null); }} autoComplete="username" />
            <TextField label="Kata sandi" leadingIcon="lock" type="password" value={pw} onChange={v => { setPw(v); setErr(null); }} autoComplete="current-password" error={err ?? undefined} />
            <Button type="submit" fullWidth size="lg" disabled={!email.includes('@') || pw.length < 8 || busy}>Lanjut</Button>
            <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty' }}>Akun panel tidak bisa didaftarkan sendiri. Dibuat admin setelah verifikasi.</span>
          </form>
        ) : (
          <form style={{ display: 'flex', flexDirection: 'column', gap: 20 }} onSubmit={e => { e.preventDefault(); if (code.length === 6 && !busy) submitCode(); }}>
            <h1 style={{ margin: 0, font: 'var(--type-headline-m)', color: 'var(--ink-1)' }}>Verifikasi dua langkah</h1>
            <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Masukkan 6 digit kode dari aplikasi autentikator di HP-mu.</p>
            <TextField label="Kode autentikator" leadingIcon="pin" value={code} autoComplete="one-time-code"
              onChange={v => { setCode(v.replace(/\D/g, '').slice(0, 6)); setErr(null); }}
              error={err || undefined} helper={err || !mockHint ? undefined : 'Isi 000000 untuk melihat keadaan kode salah.'} />
            <Button type="submit" fullWidth size="lg" disabled={code.length !== 6 || busy}>Masuk</Button>
            <div style={{ display: 'flex', gap: 8, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>
              <Icon name="info" size={16} />
              <span style={{ textWrap: 'pretty' }}>Kehilangan HP? Hubungi admin lain untuk reset. Kode cadangan tidak dikirim lewat SMS.</span>
            </div>
            <Button variant="text" onClick={() => { setStep(0); setCode(''); setErr(null); setChallenge(null); }}>Kembali</Button>
          </form>
        )}
      </div>
      {mock && step === 0 ? <MockAccounts mock={mock} onPick={e => { setEmail(e); setErr(null); }} /> : null}
    </div>
  );
}
