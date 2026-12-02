import { screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { render } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { App } from './App';
import { ApiError } from './api/AdminApi';
import { createHttpApi } from './api/httpApi';
import { MOCK_PASSWORD } from './mocks/accounts';
import { ACCOUNTS, apiAs, cookieJarFetch, renderSignedIn, visibleText } from './test/helpers';

const sections = () => within(screen.getByRole('navigation', { name: 'Bagian' })).getAllByRole('button').map(b => visibleText(b).replace(/\d+$/, ''));

describe('Peran dari sesi: tiap akun hanya melihat bagiannya', () => {
  it('moderator: antrean konten, banding, kontrol komentar, log audit', async () => {
    await renderSignedIn(ACCOUNTS.sari);
    expect(sections()).toEqual(['Antrean konten', 'Banding', 'Kontrol komentar', 'Log audit']);
    expect(screen.getByText('Sari Wulandari')).toBeInTheDocument();
    expect(screen.queryByText(/Lihat sebagai/)).not.toBeInTheDocument();
  });

  it('petugas instansi: mungkin terkait, sengketa kategori, log audit', async () => {
    await renderSignedIn(ACCOUNTS.andi);
    expect(sections()).toEqual(['Mungkin terkait', 'Sengketa kategori', 'Log audit']);
    expect(screen.getByText('Cakupan: Banjir, Longsor, Lainnya · Jakarta Timur & Jakarta Pusat')).toBeInTheDocument();
  });

  it('admin akun: akun instansi, log audit', async () => {
    await renderSignedIn(ACCOUNTS.dewi);
    expect(sections()).toEqual(['Akun instansi', 'Log audit']);
  });

  it('server menolak bagian di luar peran (403), bukan hanya disembunyikan di menu', async () => {
    const moderator = await apiAs(ACCOUNTS.sari);
    const agency = await apiAs(ACCOUNTS.andi);
    const admin = await apiAs(ACCOUNTS.dewi);
    const denied = async (p: Promise<unknown>) => {
      const e = await p.then(() => null, (x: unknown) => x);
      expect(e).toBeInstanceOf(ApiError);
      expect((e as ApiError).status).toBe(403);
    };
    await denied(moderator.applications());
    await denied(moderator.related());
    await denied(agency.content());
    await denied(agency.appeals());
    await denied(agency.applications());
    await denied(admin.content());
    await denied(admin.disputes());
  });

  it('keluar mengembalikan ke layar Masuk', async () => {
    const { user } = await renderSignedIn(ACCOUNTS.dewi);
    await user.click(screen.getByRole('button', { name: /Keluar/ }));
    expect(await screen.findByRole('heading', { name: 'Masuk' })).toBeInTheDocument();
  });
});

describe('Masuk + 2FA', () => {
  it('kata sandi salah ditolak; kode 000000 = kode salah dengan sisa percobaan', async () => {
    const user = userEvent.setup();
    render(<App api={createHttpApi('http://localhost', { fetch: cookieJarFetch().fetch })} />);
    await user.type(await screen.findByRole('textbox', { name: 'Email' }), ACCOUNTS.sari);
    await user.type(screen.getByLabelText(/^Kata sandi/), 'salah-sekali');
    await user.click(screen.getByRole('button', { name: 'Lanjut' }));
    expect(await screen.findByText('Email atau kata sandi salah.')).toBeInTheDocument();

    await user.clear(screen.getByLabelText(/^Kata sandi/));
    await user.type(screen.getByLabelText(/^Kata sandi/), MOCK_PASSWORD);
    await user.click(screen.getByRole('button', { name: 'Lanjut' }));
    await user.type(await screen.findByRole('textbox', { name: 'Kode autentikator' }), '000000');
    await user.click(screen.getByRole('button', { name: 'Masuk' }));
    expect(await screen.findByText('Kode salah. Sisa 4 percobaan sebelum akun dikunci 15 menit.')).toBeInTheDocument();
    expect(screen.queryByRole('navigation', { name: 'Bagian' })).not.toBeInTheDocument();
  });

  it('tanpa sesi semua data ditolak (401)', async () => {
    const e = await createHttpApi('http://localhost', { fetch: cookieJarFetch().fetch }).content().then(() => null, (x: unknown) => x);
    expect((e as ApiError).status).toBe(401);
  });
});
