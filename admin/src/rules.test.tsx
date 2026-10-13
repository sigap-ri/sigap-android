import { screen, waitFor, within } from '@testing-library/react';
import { describe, expect, it } from 'vitest';
import { ApiError } from './api/AdminApi';
import { db } from './mocks/db';
import { ACCOUNTS, apiAs, lastToken, rawFetch, renderSignedIn, visibleText } from './test/helpers';

async function rejected(p: Promise<unknown>): Promise<ApiError> {
  const e = await p.then(() => null, (x: unknown) => x);
  expect(e).toBeInstanceOf(ApiError);
  return e as ApiError;
}

const panel = (name: string) => screen.getByRole('region', { name });

describe('Setiap keputusan wajib alasan dan menulis log audit', () => {
  it('UI: tombol simpan nonaktif sampai keputusan dipilih dan alasan ≥ 5 karakter', async () => {
    const { user } = await renderSignedIn(ACCOUNTS.sari);
    const detail = await screen.findByRole('region', { name: 'Komentar yang dilaporkan' });
    const save = within(detail).getByRole('button', { name: 'Simpan keputusan' });
    expect(save).toBeDisabled();
    await user.click(within(detail).getByRole('radio', { name: /Hapus\b/ }));
    expect(save).toBeDisabled();
    await user.type(within(detail).getByRole('textbox', { name: 'Alasan' }), 'ok');
    expect(save).toBeDisabled();
    await user.type(within(detail).getByRole('textbox', { name: 'Alasan' }), ' juga');
    expect(save).toBeEnabled();
  });

  it('server: keputusan tanpa alasan ditolak 422 di semua antrean', async () => {
    const mod = await apiAs(ACCOUNTS.sari);
    const yoga = await apiAs(ACCOUNTS.yoga);
    const agency = await apiAs(ACCOUNTS.andi);
    const admin = await apiAs(ACCOUNTS.dewi);
    for (const p of [
      mod.decideContent('q1', 'remove', ''),
      yoga.decideAppeal('p1', 'reject', '    '),
      mod.setComments('i1', false, 'abc'),
      mod.setComments('i4', true, ''),
      agency.decideRelated('r3', 'merge', ''),
      agency.decideDispute('d2', 'keep', ''),
      admin.approveApplication('a3', ''),
      admin.rejectApplication('a2', 'no'),
    ]) {
      const e = await rejected(p);
      expect(e.status).toBe(422);
      expect(e.code).toBe('reason_required');
    }
  });

  it('keputusan di UI langsung tercatat di Log audit dengan aktor & alasan', async () => {
    const { user } = await renderSignedIn(ACCOUNTS.sari);
    const detail = await screen.findByRole('region', { name: 'Komentar yang dilaporkan' });
    await user.click(within(detail).getByRole('radio', { name: /Hapus dan beri peringatan/ }));
    await user.type(within(detail).getByRole('textbox', { name: 'Alasan' }), 'Menyebar kabar pintu air jebol, bertentangan dengan update resmi.');
    await user.click(within(detail).getByRole('button', { name: 'Simpan keputusan' }));
    expect(await screen.findByText('Konten dihapus + peringatan akun. Pelapor dan pembuat konten diberi tahu.')).toBeInTheDocument();
    await user.click(within(screen.getByRole('navigation', { name: 'Bagian' })).getByRole('button', { name: /Log audit/ }));
    const table = await screen.findByRole('table', { name: 'Log audit' });
    const first = within(table).getAllByRole('row')[1];
    expect(visibleText(first)).toContain('Sari Wulandari · Moderator konten');
    expect(visibleText(first)).toContain('Konten dihapus + peringatan akun');
    expect(visibleText(first)).toContain('Komentar · Banjir di Jl. Jatinegara Barat');
    expect(visibleText(first)).toContain('Menyebar kabar pintu air jebol');
  });
});

describe('Log audit tidak bisa diubah dari panel', () => {
  it('server menolak ubah/hapus/tambah langsung (405); panel tidak punya kontrol ubah', async () => {
    await apiAs(ACCOUNTS.dewi);
    const token = lastToken();
    const before = db.audit.length;
    for (const [m, p] of [['PUT', '/audit/l1'], ['PATCH', '/audit/l1'], ['DELETE', '/audit/l1'], ['DELETE', '/audit'], ['POST', '/audit']] as const) {
      const res = await rawFetch(m, p, token, { action: 'diubah' });
      expect(res.status).toBe(405);
    }
    expect(db.audit.length).toBe(before);
    expect(db.audit.find(e => e.id === 'l1')?.action).toBe('Melaporkan komentar');

    const { user } = await renderSignedIn(ACCOUNTS.dewi);
    await user.click(within(screen.getByRole('navigation', { name: 'Bagian' })).getByRole('button', { name: /Log audit/ }));
    const table = await screen.findByRole('table', { name: 'Log audit' });
    expect(within(table).queryAllByRole('button')).toHaveLength(0);
    expect(screen.getByText(/Log tidak bisa diubah atau dihapus dari panel ini/)).toBeInTheDocument();
  });

  it('petugas instansi tidak melihat aksi admin akun', async () => {
    const agency = await apiAs(ACCOUNTS.andi);
    const entries = await agency.audit();
    expect(entries.some(e => e.actorType === 'admin')).toBe(false);
    expect(entries.length).toBeGreaterThan(0);
  });
});

describe('Banding ditinjau moderator yang berbeda dari yang menghapus', () => {
  it('UI: penghapus melihat penanda & tombol terkunci', async () => {
    const { user } = await renderSignedIn(ACCOUNTS.sari);
    await user.click(within(screen.getByRole('navigation', { name: 'Bagian' })).getByRole('button', { name: /Banding/ }));
    const detail = await screen.findByRole('region', { name: 'Tinjau ulang keputusan' });
    expect(screen.getByText('Kamu yang menghapus')).toBeInTheDocument();
    expect(within(detail).getByText(/Banding harus ditinjau moderator yang berbeda dari yang menghapus/)).toBeInTheDocument();
    await user.click(within(detail).getByRole('radio', { name: /Terima banding/ }));
    await user.type(within(detail).getByRole('textbox', { name: 'Alasan' }), 'Pemohon warga sekitar.');
    expect(within(detail).getByRole('button', { name: 'Simpan keputusan banding' })).toBeDisabled();
  });

  it('server: penghapus ditolak 403; moderator lain bisa memutuskan', async () => {
    const sari = await apiAs(ACCOUNTS.sari);
    const e = await rejected(sari.decideAppeal('p1', 'accept', 'Saya berubah pikiran.'));
    expect(e.status).toBe(403);
    expect(e.code).toBe('same_moderator');
    const yoga = await apiAs(ACCOUNTS.yoga);
    await yoga.decideAppeal('p1', 'accept', 'Warga sekitar menawarkan pompa tanpa biaya.');
    expect(db.appeals.find(a => a.id === 'p1')).toBeUndefined();
    expect(db.audit[0]).toMatchObject({ action: 'Banding diterima · konten ditampilkan lagi', actor: 'Yoga Pratama · Moderator konten' });
  });
});

describe('Akun instansi aktif setelah dua admin berbeda menyetujui', () => {
  it('admin yang sama tidak bisa menyetujui dua kali (409); admin kedua mengaktifkan', async () => {
    const budi = await apiAs(ACCOUNTS.budi);
    const e = await rejected(budi.approveApplication('a3', 'Disetujui dua admin berbeda'));
    expect(e.status).toBe(409);
    expect(e.code).toBe('same_admin');
    const dewi = await apiAs(ACCOUNTS.dewi);
    expect(await dewi.approveApplication('a3', 'Disetujui dua admin berbeda')).toBe('approved');
    expect(db.applications.find(a => a.id === 'a3')).toBeUndefined();
    expect(db.audit[0]).toMatchObject({ action: 'Persetujuan 2 dari 2 · akun aktif', target: 'Pengajuan Dishub DKI Jakarta · Wahyu Santoso' });
  });

  it('alur penuh: dokumen + nomor resmi → persetujuan 1 → admin yang sama ditolak → admin lain mengaktifkan', async () => {
    const dewi = await apiAs(ACCOUNTS.dewi);
    expect((await rejected(dewi.approveApplication('a1', 'Dokumen dan nomor resmi dikonfirmasi'))).code).toBe('document_check_required');
    await dewi.recordDocumentCheck('a1');
    expect((await rejected(dewi.approveApplication('a1', 'Dokumen dan nomor resmi dikonfirmasi'))).code).toBe('phone_check_required');
    await dewi.recordPhoneCheck('a1', { number: '(021) 3867 9876', source: 'Situs resmi BPBD DKI', result: 'Dikonfirmasi Kepala Seksi Kepegawaian' });
    expect(await dewi.approveApplication('a1', 'Dokumen dan nomor resmi dikonfirmasi')).toBe('pending_second_approval');
    expect((await rejected(dewi.approveApplication('a1', 'Dokumen dan nomor resmi dikonfirmasi'))).status).toBe(409);
    const budi = await apiAs(ACCOUNTS.budi);
    expect(await budi.approveApplication('a1', 'Disetujui dua admin berbeda')).toBe('approved');
  });

  it('UI: setelah menyetujui, admin yang sama melihat tombol terkunci', async () => {
    const { user } = await renderSignedIn(ACCOUNTS.budi);
    await user.click(await screen.findByRole('button', { name: /Dishub DKI Jakarta · Wahyu Santoso/ }));
    const detail = panel('Verifikasi pengajuan');
    expect(within(detail).getByText('Kamu sudah menyetujui. Persetujuan kedua harus dari admin lain.')).toBeInTheDocument();
    expect(within(detail).getByRole('button', { name: 'Setujui · aktifkan akun' })).toBeDisabled();
  });
});

describe('Nomor konfirmasi harus dari sumber publik, bukan dari pemohon', () => {
  it('server menolak nomor milik pemohon (format apa pun) dan isian tidak lengkap', async () => {
    const dewi = await apiAs(ACCOUNTS.dewi);
    for (const number of ['+62 813 2244 5566', '081322445566', '0813-2244-5566']) {
      const e = await rejected(dewi.recordPhoneCheck('a1', { number, source: 'Diberikan pemohon', result: 'Pemohon mengangkat' }));
      expect(e.code).toBe('phone_from_applicant');
    }
    expect((await rejected(dewi.recordPhoneCheck('a1', { number: '(021) 3867 9876', source: '', result: 'ok' }))).code).toBe('phone_check_incomplete');
    expect(db.applications.find(a => a.id === 'a1')?.phoneCheck).toBeNull();
  });

  it('UI: nomor pemohon ditolak dengan pesan, konfirmasi tidak tercatat', async () => {
    const { user } = await renderSignedIn(ACCOUNTS.dewi);
    const detail = await screen.findByRole('region', { name: 'Verifikasi pengajuan' });
    await user.type(within(detail).getByRole('textbox', { name: 'Nomor resmi yang dihubungi' }), '0813 2244 5566');
    await user.type(within(detail).getByRole('textbox', { name: 'Sumber nomor' }), 'Dari formulir pemohon');
    await user.type(within(detail).getByRole('textbox', { name: 'Hasil konfirmasi' }), 'Andi sendiri');
    await user.click(within(detail).getByRole('button', { name: 'Catat konfirmasi' }));
    const field = within(detail).getByRole('textbox', { name: 'Nomor resmi yang dihubungi' });
    await waitFor(() => expect(field).toHaveAttribute('aria-invalid', 'true'));
    // Petunjuk tebal + pesan galat server di bawah isian.
    expect(within(detail).getAllByText('Jangan pakai nomor dari pemohon.', { exact: false })).toHaveLength(2);
    expect(within(detail).getByText(/Belum bisa disetujui: periksa dokumen, konfirmasi lewat nomor resmi/)).toBeInTheDocument();
  });
});

describe('Petugas instansi dibatasi kategori + wilayah', () => {
  it('antrean disaring server; item di luar kewenangan hanya dihitung', async () => {
    const agency = await apiAs(ACCOUNTS.andi);
    const related = await agency.related();
    expect(related.items.map(r => r.id)).toEqual(['r3', 'r4']);
    expect(related.outOfScope).toEqual({ category: [], region: 1 });
    const disputes = await agency.disputes();
    expect(disputes.items.map(d => d.id)).toEqual(['d2']);
    expect(disputes.outOfScope.region).toBe(1);
    expect(disputes.outOfScope.category).toEqual([{ category: 'fire', handledBy: 'Damkar Jakarta Timur', count: 1 }]);
  });

  it('server menolak keputusan atas item di luar kewenangan (403)', async () => {
    const agency = await apiAs(ACCOUNTS.andi);
    expect((await rejected(agency.decideRelated('r2', 'keep', 'Lokasi berbeda.'))).code).toBe('out_of_scope');
    expect((await rejected(agency.decideDispute('d1', 'change', 'Saluran mampet.'))).code).toBe('out_of_scope');
    expect((await rejected(agency.decideDispute('d-fire-1', 'keep', 'Tetap kebakaran.'))).code).toBe('out_of_scope');
  });

  it('UI: catatan di luar kewenangan (kalimat design untuk kategori)', async () => {
    const { user } = await renderSignedIn(ACCOUNTS.andi);
    expect(await screen.findByText('1 laporan mirip berada di luar wilayah tugasmu (Jakarta Timur & Jakarta Pusat).')).toBeInTheDocument();
    await user.click(within(screen.getByRole('navigation', { name: 'Bagian' })).getByRole('button', { name: /Sengketa kategori/ }));
    expect(await screen.findByText('1 sengketa kategori Kebakaran ditangani Damkar Jakarta Timur, di luar kewenanganmu.')).toBeInTheDocument();
    expect(screen.getByText('1 sengketa berada di luar wilayah tugasmu (Jakarta Timur & Jakarta Pusat).')).toBeInTheDocument();
  });
});

describe('Kontrol komentar', () => {
  it('menutup dan membuka lagi sama-sama meminta alasan dan tercatat', async () => {
    const { user } = await renderSignedIn(ACCOUNTS.sari);
    await user.click(within(screen.getByRole('navigation', { name: 'Bagian' })).getByRole('button', { name: /Kontrol komentar/ }));
    await user.click((await screen.findAllByRole('button', { name: 'Tutup komentar' }))[0]);
    const dialog = screen.getByRole('dialog', { name: 'Tutup komentar' });
    const confirm = within(dialog).getByRole('button', { name: 'Tutup komentar' });
    expect(confirm).toBeDisabled();
    await user.type(within(dialog).getByRole('textbox', { name: 'Alasan' }), 'Lonjakan komentar berulang.');
    await user.click(confirm);
    expect(await screen.findByText('Komentar ditutup sementara. Laporan tetap berjalan.')).toBeInTheDocument();
    await waitFor(() => expect(db.incidents.find(i => i.id === 'i1')?.open).toBe(false));

    await user.click(screen.getAllByRole('button', { name: 'Buka lagi' })[0]);
    const reopen = screen.getByRole('dialog', { name: 'Buka komentar' });
    expect(within(reopen).getByRole('button', { name: 'Buka lagi' })).toBeDisabled();
    await user.type(within(reopen).getByRole('textbox', { name: 'Alasan' }), 'Lonjakan sudah reda.');
    await user.click(within(reopen).getByRole('button', { name: 'Buka lagi' }));
    expect(await screen.findByText('Komentar dibuka lagi.')).toBeInTheDocument();
    expect(db.audit.slice(0, 2).map(e => e.action)).toEqual(['Komentar dibuka lagi', 'Komentar ditutup sementara (6 jam)']);
  });
});
