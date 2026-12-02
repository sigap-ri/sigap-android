import { render, screen, waitFor } from '@testing-library/react';
import { expect } from 'vitest';
import userEvent from '@testing-library/user-event';
import { App } from '../App';
import { createHttpApi } from '../api/httpApi';
import { MOCK_PASSWORD } from '../mocks/accounts';

export const ACCOUNTS = {
  sari: 'sari.wulandari@sigap.id', // moderator (menghapus banding p1)
  yoga: 'yoga.pratama@sigap.id', // moderator (menghapus banding p2)
  andi: 'andi.pratama@bpbd.jakarta.go.id', // petugas BPBD (banjir/longsor/lainnya · Jakarta Timur & Pusat)
  dewi: 'dewi.lestari@sigap.id', // admin akun
  budi: 'budi.santika@sigap.id', // admin akun (persetujuan 1 pengajuan Dishub)
} as const;

/**
 * `fetch` dengan cookie jar sendiri — meniru satu browser. Beberapa akun bisa masuk bersamaan dalam satu uji (di
 * browser sungguhan cookie httpOnly diatur browser dan tidak terbaca skrip).
 */
export function cookieJarFetch(): { fetch: typeof fetch; cookie: () => string } {
  let cookie = '';
  return {
    cookie: () => cookie,
    fetch: async (input, init = {}) => {
      const headers = new Headers(init.headers);
      // Selalu dikirim (kosong bila belum masuk) supaya cookie penyimpanan MSW tidak dipakai klien ini.
      headers.set('Cookie', cookie || 'sigap_panel=');
      // credentials 'omit': cookie store bawaan MSW tidak ikut menempel — hanya cookie milik jar ini yang dikirim.
      const res = await fetch(input, { ...init, headers, credentials: 'omit' });
      const set = res.headers.get('set-cookie');
      if (set) {
        const pair = set.split(';')[0] ?? '';
        cookie = pair.endsWith('=') ? '' : pair;
      }
      return res;
    },
  };
}

/** Render panel dengan klien HTTP ke MSW Node, lalu masuk lewat layar Masuk + 2FA. */
export async function renderSignedIn(email: string) {
  const user = userEvent.setup();
  const api = createHttpApi('http://localhost', { fetch: cookieJarFetch().fetch });
  render(<App api={api} />);
  await user.type(await screen.findByRole('textbox', { name: 'Email' }), email);
  await user.type(screen.getByLabelText(/^Kata sandi/), MOCK_PASSWORD);
  await user.click(screen.getByRole('button', { name: 'Lanjut' }));
  await user.type(await screen.findByRole('textbox', { name: 'Kode autentikator' }), '123456');
  await user.click(screen.getByRole('button', { name: 'Masuk' }));
  await waitFor(() => expect(screen.getByRole('navigation', { name: 'Bagian' })).toBeInTheDocument());
  return { user, api };
}

/** Akses langsung API tiruan sebagai akun tertentu (uji aturan server tanpa UI). `cookie()` = cookie sesinya. */
export async function apiAs(email: string) {
  const jar = cookieJarFetch();
  const api = createHttpApi('http://localhost', { fetch: jar.fetch });
  const { challengeId } = await api.signIn(email, MOCK_PASSWORD);
  await api.confirmCode(challengeId, '123456');
  return Object.assign(api, { cookie: jar.cookie });
}

/** Request mentah ke API tiruan dengan cookie sesi tertentu (uji 405 log audit). */
export async function rawFetch(method: string, path: string, cookie: string, body?: unknown) {
  return fetch('http://localhost/api' + path, {
    method,
    headers: { 'Content-Type': 'application/json', 'X-Sigap-Panel': '1', Cookie: cookie },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
}

/** Teks yang terlihat/terbaca (tanpa ligatur ikon aria-hidden). */
export function visibleText(el: Element): string {
  const clone = el.cloneNode(true) as Element;
  clone.querySelectorAll('[aria-hidden="true"]').forEach(n => n.remove());
  return (clone.textContent ?? '').trim();
}
