import { useState } from 'react';
import { useApi } from '../App';
import { ApiError } from '../api/AdminApi';
import { reasonOk } from '../api/rules';
import type { CommentControl } from '../api/types';
import { Button, CategoryGlyph, TextArea } from '../ds';
import { PageHeader, Pill } from '../shell/Shell';
import type { PageProps } from './ContentQueue';

/**
 * design/ui_kits/admin/controls.jsx `CommentControls`. Penyimpangan tercatat (docs/visual-diff.md, panel): "Buka lagi"
 * juga meminta alasan — setiap keputusan wajib alasan dan tercatat di Log audit (prompt Tahap 7).
 */
export function CommentControls({ items, onDecided, onToast }: { items: CommentControl[] } & PageProps) {
  const api = useApi();
  const [dialog, setDialog] = useState<{ item: CommentControl; open: boolean } | null>(null);
  const [reason, setReason] = useState('');
  const [busy, setBusy] = useState(false);
  const sorted = items.slice().sort((a, b) => (b.surge ? 1 : 0) - (a.surge ? 1 : 0) || b.commentsPerHour - a.commentsPerHour);

  const confirm = async () => {
    if (!dialog) return;
    setBusy(true);
    try {
      await api.setComments(dialog.item.id, dialog.open, reason.trim());
      setDialog(null);
      await onDecided(dialog.open ? 'Komentar dibuka lagi.' : 'Komentar ditutup sementara. Laporan tetap berjalan.');
    } catch (e) {
      onToast(e instanceof ApiError ? e.message : 'Keputusan belum tersimpan. Coba lagi.');
    } finally {
      setBusy(false);
    }
  };

  const cell = { padding: '12px 16px', borderBottom: '1px solid var(--line)', verticalAlign: 'top' } as const;
  return (
    <>
      <PageHeader section="controls" />
      <div style={{ padding: '0 28px 28px', display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, overflowX: 'auto' }}>
          <table style={{ width: '100%', minWidth: 760, borderCollapse: 'collapse', fontFamily: 'var(--font-sans)' }}>
            <thead><tr>{['Kejadian', 'Komentar per jam', 'Dilaporkan', 'Status komentar', ''].map((h, n) => <th key={n} scope="col" style={{ textAlign: 'left', padding: '12px 16px', font: 'var(--type-label-m)', color: 'var(--ink-3)', borderBottom: '1px solid var(--line)', background: 'var(--paper)', whiteSpace: 'nowrap' }}>{h}</th>)}</tr></thead>
            <tbody>
              {sorted.map(i => (
                <tr key={i.id}>
                  <td style={cell}>
                    <span style={{ display: 'flex', gap: 10, alignItems: 'flex-start' }}>
                      <CategoryGlyph category={i.category} size={28} />
                      <span style={{ display: 'flex', flexDirection: 'column', gap: 2 }}>
                        <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{i.title}</span>
                        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{i.area}</span>
                      </span>
                    </span>
                  </td>
                  <td style={cell}>
                    <span style={{ display: 'flex', flexDirection: 'column', gap: 4, alignItems: 'flex-start' }}>
                      <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{i.commentsPerHour}</span>
                      <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{'biasanya ' + i.normal}</span>
                      {i.surge ? <Pill tone="strong" icon="trending_up">Lonjakan</Pill> : null}
                    </span>
                  </td>
                  <td style={{ ...cell, font: 'var(--type-body-m)', color: 'var(--ink-2)' }}>{i.flaggedRate + '% komentar'}</td>
                  <td style={cell}>
                    {i.open ? <Pill tone="good" icon="forum">Dibuka</Pill> : (
                      <span style={{ display: 'flex', flexDirection: 'column', gap: 4, alignItems: 'flex-start' }}>
                        <Pill tone="outline" icon="comments_disabled">Ditutup sementara</Pill>
                        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty', maxWidth: 220 }}>{i.closedBy + ' · ' + i.closedAt + ' · ' + i.closedReason}</span>
                      </span>
                    )}
                  </td>
                  <td style={{ ...cell, padding: '8px 16px', textAlign: 'right' }}>
                    {i.open
                      ? <Button variant="secondary" onClick={() => { setDialog({ item: i, open: false }); setReason(''); }}>Tutup komentar</Button>
                      : <Button variant="text" onClick={() => { setDialog({ item: i, open: true }); setReason(''); }}>Buka lagi</Button>}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty' }}>Menutup komentar tidak menghapus komentar lama dan tidak menghentikan laporan, konfirmasi, atau update resmi. Komentar instansi tetap bisa ditulis. Warga melihat pesan "Komentar ditutup sementara" di halaman kejadian.</span>
      </div>
      {dialog ? (
        <div role="dialog" aria-modal="true" aria-label={dialog.open ? 'Buka komentar' : 'Tutup komentar'} style={{ position: 'fixed', inset: 0, zIndex: 40, background: 'var(--scrim)', display: 'flex', alignItems: 'center', justifyContent: 'center', padding: 24 }} onClick={e => { if (e.target === e.currentTarget) setDialog(null); }}>
          <div style={{ width: '100%', maxWidth: 440, background: 'var(--white)', borderRadius: 20, padding: 24, display: 'flex', flexDirection: 'column', gap: 14 }}>
            <h2 style={{ margin: 0, font: 'var(--type-title-l)', color: 'var(--ink-1)' }}>{dialog.open ? 'Buka komentar lagi?' : 'Tutup komentar sementara?'}</h2>
            <p style={{ margin: 0, font: 'var(--type-body-m)', color: 'var(--ink-2)', textWrap: 'pretty' }}>
              {dialog.open ? dialog.item.title + '. Warga bisa berkomentar lagi di halaman kejadian.' : dialog.item.title + '. Dibuka otomatis lagi setelah 6 jam, atau lebih cepat kalau dibuka manual.'}
            </p>
            <TextArea label="Alasan" value={reason} onChange={setReason} rows={2} maxLength={200} helper="Tercatat di Log audit. Tidak ditampilkan ke warga." />
            <div style={{ display: 'flex', gap: 8, justifyContent: 'flex-end', flexWrap: 'wrap' }}>
              <Button variant="secondary" onClick={() => setDialog(null)}>Batal</Button>
              <Button disabled={!reasonOk(reason) || busy} onClick={confirm}>{dialog.open ? 'Buka lagi' : 'Tutup komentar'}</Button>
            </div>
          </div>
        </div>
      ) : null}
    </>
  );
}
