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

/** Render panel dengan klien HTTP ke MSW Node, lalu masuk lewat layar Masuk + 2FA. */
export async function renderSignedIn(email: string) {
  const user = userEvent.setup();
  window.sessionStorage.removeItem('sigap-panel-token');
  const api = createHttpApi('http://localhost');
  render(<App api={api} />);
  await user.type(await screen.findByRole('textbox', { name: 'Email' }), email);
  await user.type(screen.getByLabelText(/^Kata sandi/), MOCK_PASSWORD);
  await user.click(screen.getByRole('button', { name: 'Lanjut' }));
  await user.type(await screen.findByRole('textbox', { name: 'Kode autentikator' }), '123456');
  await user.click(screen.getByRole('button', { name: 'Masuk' }));
  await waitFor(() => expect(screen.getByRole('navigation', { name: 'Bagian' })).toBeInTheDocument());
  return { user, api };
}

/** Akses langsung API tiruan sebagai akun tertentu (uji aturan server tanpa UI). */
export async function apiAs(email: string) {
  const api = createHttpApi('http://localhost');
  const { challengeId } = await api.signIn(email, MOCK_PASSWORD);
  await api.confirmCode(challengeId, '123456');
  return api;
}

export async function rawFetch(method: string, path: string, token?: string, body?: unknown) {
  return fetch('http://localhost/api' + path, {
    method,
    headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
    body: body === undefined ? undefined : JSON.stringify(body),
  });
}

/** Token sesi terakhir yang disimpan klien (sessionStorage). */
export const lastToken = () => window.sessionStorage.getItem('sigap-panel-token') ?? undefined;

/** Teks yang terlihat/terbaca (tanpa ligatur ikon aria-hidden). */
export function visibleText(el: Element): string {
  const clone = el.cloneNode(true) as Element;
  clone.querySelectorAll('[aria-hidden="true"]').forEach(n => n.remove());
  return (clone.textContent ?? '').trim();
}
