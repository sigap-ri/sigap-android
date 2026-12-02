import { useState } from 'react';
import { useApi } from '../App';
import { ApiError } from '../api/AdminApi';
import type { ContentDecision, ContentItem, Priority } from '../api/types';
import { CategoryChip, CategoryGlyph, Icon, MediaTile, SystemNote } from '../ds';
import { DecisionForm, EmptyQueue, Field, PageHeader, Panel, Pill, QueueRow, SplitView, type PillTone } from '../shell/Shell';

/** design/ui_kits/admin/content-queue.jsx — diurutkan menurut risiko lalu tenggat 2×24 jam kerja. */
const PRIORITY_PILL: Record<Priority, [PillTone, string | null, string]> = {
  high: ['strong', 'priority_high', 'Prioritas tinggi'],
  review: ['dashed', 'policy', 'Pola laporan mencurigakan'],
  normal: ['neutral', null, 'Prioritas biasa'],
  low: ['outline', null, 'Prioritas rendah'],
};
const PRIORITY_ORDER: Record<Priority, number> = { high: 0, review: 1, normal: 2, low: 3 };

const DECISION_TOAST: Record<ContentDecision, string> = {
  restore: 'Konten ditampilkan lagi',
  remove: 'Konten dihapus',
  remove_warn: 'Konten dihapus + peringatan akun',
};

export interface PageProps {
  onDecided: (toast: string) => Promise<void>;
  onToast: (message: string) => void;
}

export function ContentQueue({ items, onDecided, onToast }: { items: ContentItem[] } & PageProps) {
  const api = useApi();
  const [type, setType] = useState<'all' | 'report' | 'comment'>('all');
  const [busy, setBusy] = useState(false);
  const sorted = items.filter(i => type === 'all' || i.type === type).slice().sort((a, b) => PRIORITY_ORDER[a.priority] - PRIORITY_ORDER[b.priority]);
  const [selId, setSelId] = useState(sorted[0]?.id);
  const sel = items.find(i => i.id === selId && (type === 'all' || i.type === type)) || sorted[0];

  const decide = async (item: ContentItem, k: ContentDecision, reason: string) => {
    setBusy(true);
    try {
      await api.decideContent(item.id, k, reason);
      await onDecided(DECISION_TOAST[k] + '. Pelapor dan pembuat konten diberi tahu.');
    } catch (e) {
      onToast(e instanceof ApiError ? e.message : 'Keputusan belum tersimpan. Coba lagi.');
    } finally {
      setBusy(false);
    }
  };

  const list = (
    <>
      <div style={{ display: 'flex', gap: 8, alignItems: 'center', padding: '6px 12px', borderBottom: '1px solid var(--line)', flexWrap: 'wrap' }}>
        {([['all', 'Semua', 'inbox'], ['report', 'Laporan', 'description'], ['comment', 'Komentar', 'chat_bubble']] as const).map(t => (
          <CategoryChip key={t[0]} label={t[1]} icon={t[2]} selected={type === t[0]} onClick={() => setType(t[0])} />
        ))}
        <span style={{ marginLeft: 'auto', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Diurutkan menurut risiko, lalu tenggat</span>
      </div>
      {sorted.length ? sorted.map(i => {
        const p = PRIORITY_PILL[i.priority];
        return (
          <QueueRow key={i.id} selected={sel?.id === i.id} onClick={() => setSelId(i.id)}
            glyph={<CategoryGlyph category={i.category} size={36} />}
            title={(i.type === 'comment' ? 'Komentar' : 'Laporan') + ' · ' + i.incident}
            sub={'“' + i.text + '”'}
            meta={<>{i.flags + ' laporan warga'}<br />{'Tenggat ' + i.due}</>}
            badges={<><Pill tone={p[0]} icon={p[1]}>{p[2]}</Pill><Pill tone="outline" icon="visibility_off">{'Disembunyikan ' + i.hiddenAt.replace('Hari ini, ', '')}</Pill></>} />
        );
      }) : <EmptyQueue title="Antrean kosong" body="Tidak ada konten yang menunggu tinjauan untuk filter ini." />}
    </>
  );

  const detail = sel ? (
    <Panel title={(sel.type === 'comment' ? 'Komentar' : 'Laporan') + ' yang dilaporkan'}
      footer={<DecisionForm<ContentDecision> key={sel.id} busy={busy} confirmLabel="Simpan keputusan" onConfirm={(k, r) => decide(sel, k, r)}
        options={[
          { key: 'restore', label: 'Tampilkan lagi', description: 'Tidak melanggar aturan. Kembali terlihat publik.' },
          { key: 'remove', label: 'Hapus', description: 'Pelapor diberi tahu alasannya. Bisa diajukan banding.' },
          { key: 'remove_warn', label: 'Hapus dan beri peringatan akun', description: 'Peringatan ketiga membatasi akun melapor selama 7 hari.' },
        ]} />}>
      <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
        <Pill tone={PRIORITY_PILL[sel.priority][0]} icon={PRIORITY_PILL[sel.priority][1]}>{PRIORITY_PILL[sel.priority][2]}</Pill>
        <Pill tone="outline" icon="schedule">{'Tenggat ' + sel.due + ' · ' + sel.dueLeft}</Pill>
      </div>
      <div style={{ padding: 14, borderRadius: 12, background: 'var(--paper)', display: 'flex', flexDirection: 'column', gap: 6 }}>
        <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{sel.author}</span>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{sel.authorMeta}</span>
        <p style={{ margin: '4px 0 0', font: 'var(--type-body-l)', color: 'var(--ink-1)', textWrap: 'pretty' }}>{sel.text}</p>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{sel.postedAt + ' · ' + sel.incident + ' · ' + sel.area}</span>
      </div>
      {sel.media ? (
        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          {sel.media.map((m, n) => <MediaTile key={sel.id + n} kind={m.kind} sensitive={m.sensitive} caption={m.caption} src={api.contentMediaUrl(sel.id, n)} width={132} height={104} />)}
        </div>
      ) : null}
      {sel.context ? <SystemNote kind="inconsistency" title="Konteks untuk moderator" body={sel.context} /> : null}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 14 }}>
        <Field label="Alasan pelaporan">
          <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
            {sel.reasons.map(r => <span key={r[0]} style={{ display: 'flex', justifyContent: 'space-between', gap: 8 }}><span>{r[0]}</span><b style={{ fontWeight: 700 }}>{r[1]}</b></span>)}
          </div>
        </Field>
        <Field label="Keragaman pelapor">
          <span style={{ display: 'flex', gap: 6, alignItems: 'flex-start' }}>
            <Icon name={sel.diversity === 'ok' ? 'check_circle' : 'policy'} size={18} color={sel.diversity === 'ok' ? 'var(--success)' : 'var(--ink-1)'} />
            <span>{sel.diversityText}</span>
          </span>
        </Field>
      </div>
      {sel.diversity === 'suspect' ? (
        <SystemNote kind="moderation" title="Mungkin pelaporan terkoordinasi" body="Penyembunyian otomatis bisa dibatalkan. Kalau isi laporan didukung konfirmasi warga sekitar, pertimbangkan Tampilkan lagi." />
      ) : null}
    </Panel>
  ) : <Panel><EmptyQueue title="Semua sudah ditinjau" body="Konten baru akan muncul di sini setelah dilaporkan tiga akun berbeda." /></Panel>;

  return (
    <>
      <PageHeader section="content" extra={<div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}><Pill tone="outline" icon="schedule">Tenggat 2×24 jam kerja · kalender libur nasional</Pill></div>} />
      <SplitView list={list} detail={detail} />
    </>
  );
}
