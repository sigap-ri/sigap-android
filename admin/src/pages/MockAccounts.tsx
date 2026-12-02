import { Icon } from '../ds';

export interface MockLogin {
  accounts: { email: string; name: string; title: string; org: string }[];
  password: string;
}

/**
 * Hanya mode mock (MSW): daftar akun uji untuk mencoba tiga peran — setara menu debug aplikasi Android. Tidak ada di
 * design; tidak pernah dirender di mode backend (docs/visual-diff.md, panel).
 */
export function MockAccounts({ mock, onPick }: { mock: MockLogin; onPick: (email: string) => void }) {
  return (
    <section aria-label="Akun uji (mode mock)" style={{ width: '100%', maxWidth: 400, border: '1px dashed var(--line-strong)', borderRadius: 16, padding: 16, boxSizing: 'border-box', display: 'flex', flexDirection: 'column', gap: 8, background: 'var(--white)' }}>
      <span style={{ display: 'flex', gap: 6, alignItems: 'center', font: 'var(--type-label-m)', color: 'var(--ink-2)' }}><Icon name="bug_report" size={16} />Mode mock · akun uji</span>
      <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{'Kata sandi semua akun: ' + mock.password + ' · kode autentikator: 6 digit apa pun kecuali 000000 (dipakai untuk menguji kode salah).'}</span>
      {mock.accounts.map(a => (
        <button key={a.email} type="button" onClick={() => onPick(a.email)}
          style={{ minHeight: 48, display: 'flex', flexDirection: 'column', alignItems: 'flex-start', justifyContent: 'center', gap: 2, padding: '6px 10px', border: '1px solid var(--line)', borderRadius: 10, background: 'var(--paper)', cursor: 'pointer', textAlign: 'left', fontFamily: 'var(--font-sans)' }}>
          <span style={{ font: 'var(--type-label-l)', color: 'var(--ink-1)' }}>{a.name + ' · ' + a.title}</span>
          <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{a.email + ' · ' + a.org}</span>
        </button>
      ))}
    </section>
  );
}
