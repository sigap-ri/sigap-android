import { useState } from 'react';
import { useApi } from '../App';
import { ApiError } from '../api/AdminApi';
import type { AppealDecision, AppealItem, Me } from '../api/types';
import { CategoryGlyph, Icon, SystemNote } from '../ds';
import { DecisionForm, EmptyQueue, Field, PageHeader, Panel, Pill, QueueRow, SplitView } from '../shell/Shell';
import type { PageProps } from './ContentQueue';

/** design/ui_kits/admin/controls.jsx `AppealsQueue` — peninjau harus berbeda dari moderator yang menghapus. */
export function AppealsQueue({ items, me, onDecided, onToast }: { items: AppealItem[]; me: Me } & PageProps) {
  const api = useApi();
  const [selId, setSelId] = useState(items[0]?.id);
  const [busy, setBusy] = useState(false);
  const sel = items.find(i => i.id === selId) || items[0];
  const sameReviewer = sel != null && sel.removedBy === me.name;

  const decide = async (item: AppealItem, k: AppealDecision, reason: string) => {
    setBusy(true);
    try {
      await api.decideAppeal(item.id, k, reason);
      await onDecided(k === 'accept' ? 'Banding diterima. Konten tampil lagi.' : 'Banding ditolak. Pembuat konten diberi tahu.');
    } catch (e) {
      onToast(e instanceof ApiError ? e.message : 'Keputusan belum tersimpan. Coba lagi.');
    } finally {
      setBusy(false);
    }
  };

  const list = items.length ? items.map(i => (
    <QueueRow key={i.id} selected={sel?.id === i.id} onClick={() => setSelId(i.id)}
      glyph={<CategoryGlyph category={i.category} status="resolved" size={36} />}
      title={(i.type === 'comment' ? 'Komentar' : 'Laporan') + ' · ' + i.author}
      sub={'“' + i.appeal + '”'}
      meta={'Tenggat ' + i.due}
      badges={<>{i.newEvidence ? <Pill tone="strong" icon="attach_file">Bukti baru</Pill> : null}{i.removedBy === me.name ? <Pill tone="dashed" icon="lock">Kamu yang menghapus</Pill> : null}</>} />
  )) : <EmptyQueue title="Tidak ada banding" body="Banding dari pembuat konten akan muncul di sini." />;

  const detail = sel ? (
    <Panel title="Tinjau ulang keputusan"
      footer={<DecisionForm<AppealDecision> key={sel.id} busy={busy} disabledReason={sameReviewer ? 'Banding harus ditinjau moderator yang berbeda dari yang menghapus. Teruskan ke rekan.' : null}
        onConfirm={(k, r) => decide(sel, k, r)} confirmLabel="Simpan keputusan banding"
        options={[
          { key: 'accept', label: 'Terima banding · tampilkan lagi', description: 'Peringatan akun terkait penghapusan ini ikut dicabut.' },
          { key: 'reject', label: 'Tolak banding · tetap dihapus', description: 'Keputusan final. Pembuat konten diberi tahu alasannya.' },
        ]} />}>
      <div style={{ padding: 14, borderRadius: 12, background: 'var(--paper)', display: 'flex', flexDirection: 'column', gap: 6 }}>
        <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>{'Konten yang dihapus · ' + sel.incident}</span>
        <p style={{ margin: 0, font: 'var(--type-body-l)', color: 'var(--ink-1)', textWrap: 'pretty' }}>{sel.text}</p>
      </div>
      <SystemNote kind="moderation" title={'Dihapus ' + sel.removedBy + ' · ' + sel.removedAt} body={sel.removedReason} />
      <Field label={'Alasan banding · ' + sel.author + ' · ' + sel.appealAt}>{'“' + sel.appeal + '”'}</Field>
      {sel.newEvidence ? (
        <span style={{ display: 'flex', gap: 6, alignItems: 'center', font: 'var(--type-body-m)', color: 'var(--ink-1)' }}><Icon name="image" size={18} color="var(--brand-800)" />1 foto baru dilampirkan</span>
      ) : null}
      <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty' }}>Satu banding per konten. Tenggat 3×24 jam kerja.</span>
    </Panel>
  ) : <Panel><EmptyQueue title="Semua banding selesai" body="Banding baru akan muncul di sini." /></Panel>;

  return (
    <>
      <PageHeader section="appeals" />
      <SplitView list={list} detail={detail} />
    </>
  );
}
