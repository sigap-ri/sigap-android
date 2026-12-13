import { useState } from 'react';
import { useApi } from '../App';
import { ApiError } from '../api/AdminApi';
import type { DisputeDecision, DisputeItem, Me, RelatedDecision, RelatedItem, Scoped } from '../api/types';
import { CategoryGlyph, Icon, IncidentCard, SystemNote } from '../ds';
import { ADMIN_CAT } from '../shell/sections';
import { DecisionForm, EmptyQueue, Field, LockNote, PageHeader, Panel, Pill, QueueRow, SplitView } from '../shell/Shell';
import type { PageProps } from './ContentQueue';

/** design/ui_kits/admin/agency-queues.jsx — antrean petugas instansi, disaring kategori + wilayah oleh server. */
export function Criterion({ ok, label, value }: { ok: boolean; label: string; value: string }) {
  return (
    <div style={{ display: 'flex', gap: 8, alignItems: 'flex-start' }}>
      <Icon name={ok ? 'check_circle' : 'cancel'} size={18} fill={ok} color={ok ? 'var(--success)' : 'var(--ink-3)'} />
      <span style={{ display: 'flex', flexDirection: 'column', gap: 1 }}>
        <span style={{ font: 'var(--type-label-l)', color: 'var(--ink-1)' }}>{label}</span>
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>{value}</span>
      </span>
    </div>
  );
}

export function DistanceBar({ meters, limit = 300, max = 500 }: { meters: number; limit?: number; max?: number }) {
  const pct = (v: number) => Math.min(100, v / max * 100) + '%';
  return (
    <div aria-label={'Jarak ' + meters + ' m dari titik pusat, batas ' + limit + ' m'} role="img" style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
      <div style={{ position: 'relative', height: 10, borderRadius: 5, background: 'var(--paper-2)' }}>
        <span style={{ position: 'absolute', left: 0, top: 0, bottom: 0, width: pct(limit), borderRadius: 5, background: 'var(--brand-100)' }}></span>
        <span style={{ position: 'absolute', top: -4, width: 2, height: 18, left: pct(limit), background: 'var(--brand-800)' }}></span>
        <span style={{ position: 'absolute', top: -3, width: 16, height: 16, marginLeft: -8, left: pct(meters), borderRadius: '50%', background: meters <= limit ? 'var(--brand-800)' : 'var(--white)', border: '2.5px solid var(--brand-800)', boxSizing: 'border-box' }}></span>
      </div>
      <div style={{ display: 'flex', justifyContent: 'space-between', font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>
        <span>Titik pusat kejadian</span><span>{'Batas ' + limit + ' m'}</span><span>{max + ' m'}</span>
      </div>
    </div>
  );
}

/** Lencana hanya bila pelapor menyatakan "kejadian lain" (sheet "Ada laporan serupa" dihapus, Keputusan tambahan #22). */
function AnswerBadge({ answer }: { answer: RelatedItem['answer'] }) {
  return answer === 'different' ? <Pill tone="strong" icon="do_not_disturb_on">Pelapor: kejadian lain</Pill> : null;
}

/** Catatan item di luar kewenangan. Kalimat kategori = agency-queues.jsx; kalimat wilayah bukan dari design, kalimat baku (CLAUDE.md, 2026-10-11). */
function OutOfScopeNotes({ out, noun, regions }: { out: Scoped<unknown>['outOfScope']; noun: string; regions?: string[] }) {
  return (
    <>
      {out.category.map(c => (
        <LockNote key={c.category}>{c.count + ' ' + noun + ' kategori ' + ADMIN_CAT[c.category] + (c.handledBy ? ' ditangani ' + c.handledBy : '') + ', di luar kewenanganmu.'}</LockNote>
      ))}
      {out.region ? <LockNote>{out.region + ' ' + noun + ' berada di luar wilayah tugasmu' + (regions?.length ? ' (' + regions.join(' & ') + ')' : '') + '.'}</LockNote> : null}
    </>
  );
}

function useDecide<K extends string>(call: (id: string, k: K, reason: string) => Promise<void>, toast: (k: K) => string, { onDecided, onToast }: PageProps) {
  const [busy, setBusy] = useState(false);
  const decide = async (id: string, k: K, reason: string) => {
    setBusy(true);
    try {
      await call(id, k, reason);
      await onDecided(toast(k));
    } catch (e) {
      onToast(e instanceof ApiError ? e.message : 'Keputusan belum tersimpan. Coba lagi.');
    } finally {
      setBusy(false);
    }
  };
  return { busy, decide };
}

export function RelatedQueue({ data, me, ...page }: { data: Scoped<RelatedItem>; me: Me } & PageProps) {
  const api = useApi();
  const items = data.items;
  const [selId, setSelId] = useState(items[0]?.id);
  const sel = items.find(i => i.id === selId) || items[0];
  const { busy, decide } = useDecide<RelatedDecision>(
    (id, k, r) => api.decideRelated(id, k, r),
    k => (k === 'merge' ? 'Laporan digabung ke ' + (sel?.incident ?? 'kejadian') + '.' : 'Laporan tetap kejadian sendiri.'),
    page,
  );
  const list = (
    <>
      {items.length ? items.map(i => (
        <QueueRow key={i.id} selected={sel?.id === i.id} onClick={() => setSelId(i.id)}
          glyph={<CategoryGlyph category={i.category} size={36} />}
          title={(i.subtype || ADMIN_CAT[i.category]) + ' · ' + i.place}
          sub={'Mirip: ' + i.incident}
          meta={<>{i.distance + ' m'}<br />{i.gap + ' menit'}</>}
          badges={<AnswerBadge answer={i.answer} />} />
      )) : <EmptyQueue title="Tidak ada yang perlu dicocokkan" body="Laporan mirip yang tidak digabung otomatis akan muncul di sini." />}
      <OutOfScopeNotes out={data.outOfScope} noun="laporan mirip" regions={me.regions} />
    </>
  );
  const detail = sel ? (
    <Panel title="Gabungkan atau biarkan terpisah?"
      footer={<DecisionForm<RelatedDecision> key={sel.id} busy={busy} onConfirm={(k, r) => decide(sel.id, k, r)} confirmLabel="Simpan keputusan"
        options={[
          { key: 'merge', label: 'Gabungkan ke kejadian ini', description: 'Laporan ikut menambah jumlah laporan dan konfirmasi kejadian.' },
          { key: 'keep', label: 'Biarkan terpisah', description: 'Laporan tetap kejadian sendiri. Tidak disarankan lagi untuk pasangan ini.' },
        ]} />}>
      {sel.answer === 'different' ? <SystemNote kind="inconsistency" title="Pelapor menyatakan ini kejadian lain" body="Ini sinyal kuat, bukan larangan. Kalau tetap digabung, pelapor diberi tahu beserta alasannya." /> : null}
      <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 14 }}>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>Laporan baru</span>
          <div style={{ padding: 14, borderRadius: 12, background: 'var(--paper)', display: 'flex', flexDirection: 'column', gap: 6 }}>
            <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{(sel.subtype || ADMIN_CAT[sel.category]) + ' · ' + sel.place}</span>
            <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-1)', textWrap: 'pretty' }}>{'“' + sel.text + '”'}</span>
            <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>{sel.reporter + ' · dilaporkan ' + sel.reportedAt}</span>
          </div>
        </div>
        <div style={{ display: 'flex', flexDirection: 'column', gap: 8 }}>
          <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>Kejadian yang mirip</span>
          <div style={{ border: '1px solid var(--line)', borderRadius: 12, overflow: 'hidden' }}>
            <IncidentCard category={sel.category} status={sel.incidentStatus} title={sel.incident} subtitle={sel.incidentPlace} reports={sel.incidentReports} />
          </div>
        </div>
      </div>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
        <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>Aturan pencocokan</span>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(170px, 1fr))', gap: 12 }}>
          <Criterion ok={sel.sameCategory && sel.category !== 'other'} label="Kategori sama" value={sel.category === 'other' ? 'Lainnya · tidak pernah digabung otomatis' : ADMIN_CAT[sel.category]} />
          <Criterion ok={sel.distance <= 300} label="≤ 300 m dari titik pusat" value={sel.distance + ' m'} />
          <Criterion ok={sel.gap <= 90} label="≤ 90 menit dari aktivitas terakhir" value={sel.gap + ' menit'} />
        </div>
        <DistanceBar meters={sel.distance} />
        <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)', textWrap: 'pretty' }}>{sel.note}</span>
      </div>
    </Panel>
  ) : <Panel><EmptyQueue title="Semua sudah diputuskan" body="Kerja bagus. Antrean akan terisi lagi saat ada laporan mirip baru." /></Panel>;
  return (
    <>
      <PageHeader section="related" />
      <SplitView list={list} detail={detail} />
    </>
  );
}

export function DisputesQueue({ data, me, ...page }: { data: Scoped<DisputeItem>; me: Me } & PageProps) {
  const api = useApi();
  const items = data.items;
  const [selId, setSelId] = useState(items[0]?.id);
  const sel = items.find(i => i.id === selId) || items[0];
  const { busy, decide } = useDecide<DisputeDecision>(
    (id, k, r) => api.decideDispute(id, k, r),
    k => (k === 'keep' ? 'Kategori dipertahankan. Pembantah diberi tahu.' : 'Kategori diubah. Pencocokan dijalankan ulang.'),
    page,
  );
  const list = (
    <>
      {items.length ? items.map(i => (
        <QueueRow key={i.id} selected={sel?.id === i.id} onClick={() => setSelId(i.id)}
          glyph={<CategoryGlyph category={i.canonical} size={36} />}
          title={i.subject}
          sub={ADMIN_CAT[i.canonical] + ' → usulan ' + ADMIN_CAT[i.suggested]}
          meta={i.at.replace('Hari ini, ', '')} />
      )) : <EmptyQueue title="Tidak ada sengketa" body="Bantahan kategori dari warga akan muncul di sini." />}
      <OutOfScopeNotes out={data.outOfScope} noun="sengketa" regions={me.regions} />
    </>
  );
  const detail = sel ? (
    <Panel title="Kategori mana yang benar?"
      footer={<DecisionForm<DisputeDecision> key={sel.id} busy={busy} onConfirm={(k, r) => decide(sel.id, k, r)}
        options={[
          { key: 'keep', label: 'Pertahankan ' + ADMIN_CAT[sel.canonical], description: 'Kategori kanonik tidak berubah. Pembantah diberi tahu alasannya.' },
          { key: 'change', label: 'Ubah ke ' + ADMIN_CAT[sel.suggested], description: 'Mengubah kategori kanonik. Aturan pencocokan dijalankan ulang untuk kejadian ini.' },
        ]} />}>
      <div className="adm-cats" style={{ display: 'grid', gridTemplateColumns: 'repeat(3, minmax(0, 1fr))', gap: 10 }}>
        {([['Pilihan pelapor', sel.citizenCategory, sel.citizenSubtype], ['Kanonik (sistem)', sel.canonical], ['Usulan pembantah', sel.suggested]] as const).map(c => (
          <div key={c[0]} style={{ padding: 12, borderRadius: 12, background: 'var(--paper)', display: 'flex', flexDirection: 'column', gap: 8, alignItems: 'flex-start' }}>
            <span style={{ font: 'var(--type-label-m)', color: 'var(--ink-3)' }}>{c[0]}</span>
            <span style={{ display: 'flex', gap: 8, alignItems: 'center' }}><CategoryGlyph category={c[1]} size={24} /><span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{ADMIN_CAT[c[1]]}</span></span>
            {c[2] ? <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)' }}>{c[2]}</span> : null}
          </div>
        ))}
      </div>
      <Field label={'Alasan pembantah · ' + sel.by + ' · ' + sel.at}>{'“' + sel.reason + '”'}</Field>
      <SystemNote kind="adjustment" title="Kenapa sistem memilih kategori ini" body={sel.systemReason} />
      <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)', textWrap: 'pretty' }}>Pilihan asli pelapor selalu tersimpan dan tidak pernah ditimpa. Yang berubah hanya kategori kanonik yang dipakai aturan sistem.</span>
    </Panel>
  ) : <Panel><EmptyQueue title="Semua sengketa selesai" body="Bantahan baru akan muncul di sini." /></Panel>;
  return (
    <>
      <PageHeader section="disputes" />
      <SplitView list={list} detail={detail} />
    </>
  );
}
