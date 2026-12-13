import { useState } from 'react';
import type { ActorType, AuditEntry, Me } from '../api/types';
import { Button, CategoryChip, Icon } from '../ds';
import { EmptyQueue, PageHeader } from '../shell/Shell';

/**
 * design/ui_kits/admin/audit-log.jsx — semua aktor termasuk Sistem; tidak ada aksi ubah/hapus (server menolak 405).
 * Penyimpangan tercatat: "Ekspor CSV" benar-benar mengunduh baris yang tampil (prototipe hanya toast).
 */
export const ACTOR_TYPES: Record<'semua' | ActorType, string> = { semua: 'Semua', sistem: 'Sistem', instansi: 'Petugas instansi', moderator: 'Moderator', admin: 'Admin akun', warga: 'Warga' };
const ACTOR_ICON: Record<ActorType, string> = { sistem: 'settings_suggest', instansi: 'account_balance', moderator: 'gavel', admin: 'admin_panel_settings', warga: 'person' };

function toCsv(rows: AuditEntry[]): string {
  const esc = (v: string) => '"' + v.replace(/"/g, '""') + '"';
  return ['Waktu,Aktor,Jenis aktor,Aksi,Objek,Alasan']
    .concat(rows.map(e => [e.time, e.actor, ACTOR_TYPES[e.actorType], e.action, e.target, e.reason || ''].map(esc).join(',')))
    .join('\r\n');
}

export function AuditLog({ entries, me, onToast }: { entries: AuditEntry[]; me: Me; onToast: (m: string) => void }) {
  const [type, setType] = useState<'semua' | ActorType>('semua');
  const [q, setQ] = useState('');
  const shown = entries.filter(e => (type === 'semua' || e.actorType === type) && (!q.trim() || (e.actor + e.action + e.target + e.reason).toLowerCase().indexOf(q.trim().toLowerCase()) !== -1));

  const exportCsv = () => {
    try {
      const blob = new Blob(['﻿' + toCsv(shown)], { type: 'text/csv;charset=utf-8' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = 'log-audit-sigap.csv';
      a.click();
      URL.revokeObjectURL(url);
    } catch {
      onToast('Ekspor belum berhasil. Coba lagi.');
    }
  };

  const cell = { padding: '12px 16px', borderBottom: '1px solid var(--line)', verticalAlign: 'top' } as const;
  return (
    <>
      <PageHeader section="audit" extra={<Button variant="secondary" icon="download" onClick={exportCsv}>Ekspor CSV</Button>} />
      <div style={{ padding: '0 28px 28px', display: 'flex', flexDirection: 'column', gap: 12 }}>
        <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
          {(Object.keys(ACTOR_TYPES) as ('semua' | ActorType)[]).map(k => <CategoryChip key={k} label={ACTOR_TYPES[k]} icon={k === 'semua' ? 'select_all' : ACTOR_ICON[k]} selected={type === k} onClick={() => setType(k)} />)}
          <label style={{ marginLeft: 'auto', height: 48, minWidth: 240, display: 'flex', alignItems: 'center', gap: 8, padding: '0 12px', borderRadius: 999, background: 'var(--white)', border: '1px solid var(--line-strong)' }}>
            <Icon name="search" size={18} color="var(--ink-3)" />
            <input value={q} onChange={e => setQ(e.target.value)} placeholder="Cari aktor, kejadian, atau alasan" aria-label="Cari log"
              style={{ flex: 1, minWidth: 0, border: 0, outline: 'none', background: 'none', font: 'var(--type-body-m)', color: 'var(--ink-1)' }} />
          </label>
        </div>
        {me.role === 'agency' ? <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Menampilkan log untuk kategori dan wilayah kewenanganmu. Aksi admin akun tidak terlihat dari peran ini.</span> : null}
        <div style={{ background: 'var(--white)', border: '1px solid var(--line)', borderRadius: 16, overflowX: 'auto' }}>
          <table aria-label="Log audit" style={{ width: '100%', minWidth: 760, borderCollapse: 'collapse', fontFamily: 'var(--font-sans)' }}>
            <thead>
              <tr>{['Waktu', 'Aktor', 'Aksi', 'Objek', 'Alasan'].map(h => <th key={h} scope="col" style={{ textAlign: 'left', padding: '12px 16px', font: 'var(--type-label-m)', color: 'var(--ink-3)', borderBottom: '1px solid var(--line)', background: 'var(--paper)', whiteSpace: 'nowrap' }}>{h}</th>)}</tr>
            </thead>
            <tbody>
              {shown.map(e => (
                <tr key={e.id} style={{ background: e.fresh ? 'var(--brand-50)' : 'transparent' }}>
                  <td style={{ ...cell, font: 'var(--type-body-s)', color: 'var(--ink-2)', whiteSpace: 'nowrap' }}>{e.time}</td>
                  <td style={cell}>
                    <span style={{ display: 'flex', gap: 8, alignItems: 'flex-start' }}>
                      <Icon name={ACTOR_ICON[e.actorType]} size={18} color={e.actorType === 'sistem' ? 'var(--ink-3)' : 'var(--brand-800)'} />
                      <span style={{ display: 'flex', flexDirection: 'column' }}>
                        <span style={{ font: 'var(--type-label-l)', color: 'var(--ink-1)' }}>{e.actor}</span>
                        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{ACTOR_TYPES[e.actorType]}</span>
                      </span>
                    </span>
                  </td>
                  <td style={{ ...cell, font: 'var(--type-body-m)', color: 'var(--ink-1)' }}>{e.action}</td>
                  <td style={{ ...cell, font: 'var(--type-body-m)', color: 'var(--ink-2)' }}>{e.target}</td>
                  <td style={{ ...cell, font: 'var(--type-body-m)', color: e.reason ? 'var(--ink-2)' : 'var(--ink-3)' }}>{e.reason || '—'}</td>
                </tr>
              ))}
            </tbody>
          </table>
          {!shown.length ? <EmptyQueue title="Tidak ada catatan yang cocok" body="Ubah filter atau kata kunci pencarian." /> : null}
        </div>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty' }}>Log tidak bisa diubah atau dihapus dari panel ini, termasuk oleh admin. Transisi otomatis dicatat dengan aktor Sistem dan aturan yang terpenuhi sebagai alasan.</span>
      </div>
    </>
  );
}
