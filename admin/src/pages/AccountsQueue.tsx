import { useEffect, useState, type ReactNode } from 'react';
import { useApi } from '../App';
import { ApiError } from '../api/AdminApi';
import { reasonOk } from '../api/rules';
import type { Application, Me } from '../api/types';
import { Button, CategoryGlyph, Icon, OfficialBadge, Switch, TextArea, TextField } from '../ds';
import { ADMIN_CAT } from '../shell/sections';
import { EmptyQueue, Field, PageHeader, Panel, Pill, QueueRow, SplitView } from '../shell/Shell';
import type { PageProps } from './ContentQueue';

/**
 * design/ui_kits/admin/accounts.jsx `AccountsQueue`. Konfirmasi telepon & pemeriksaan dokumen dicatat di server; server
 * menolak nomor milik pemohon dan persetujuan kedua dari admin yang sama. Penyimpangan tercatat (docs/visual-diff.md,
 * panel): jalur "Lanjutkan dengan email pribadi" dihapus — email dinas wajib .go.id (Keputusan tambahan #9).
 */
function CheckStep({ n, done, title, children }: { n: number; done: boolean; title: string; children: ReactNode }) {
  return (
    <div style={{ display: 'flex', gap: 12 }}>
      <span aria-hidden="true" style={{ width: 28, height: 28, flexShrink: 0, borderRadius: '50%', display: 'flex', alignItems: 'center', justifyContent: 'center', background: done ? 'var(--navy-800)' : 'var(--white)', border: done ? 'none' : '1.5px solid var(--line-strong)', color: done ? 'var(--on-action)' : 'var(--ink-2)', font: '700 12px var(--font-sans)' }}>
        {done ? <Icon name="check" size={16} weight={600} /> : n}
      </span>
      <div style={{ flex: 1, minWidth: 0, display: 'flex', flexDirection: 'column', gap: 6, paddingTop: 4 }}>
        <span style={{ font: 'var(--type-title-s)', color: 'var(--ink-1)' }}>{title}{done ? <span className="adm-sr"> · selesai</span> : null}</span>
        {children}
      </div>
    </div>
  );
}

export function AccountsQueue({ items, me, onDecided, onToast, onChanged }: { items: Application[]; me: Me; onChanged: () => Promise<void> } & PageProps) {
  const api = useApi();
  const [selId, setSelId] = useState(items[0]?.id);
  const [docChecked, setDocChecked] = useState<Record<string, boolean>>({});
  const [phone, setPhone] = useState({ number: '', source: '', result: '' });
  const [phoneErr, setPhoneErr] = useState<string | null>(null);
  const [rejecting, setRejecting] = useState(false);
  const [rejectReason, setRejectReason] = useState('');
  const [busy, setBusy] = useState(false);
  const sel = items.find(i => i.id === selId) || items[0];

  useEffect(() => { setPhone({ number: '', source: '', result: '' }); setPhoneErr(null); setRejecting(false); setRejectReason(''); }, [selId]);

  const phoneDone = !!sel?.phoneCheck;
  const docDone = !!sel && (!!sel.phoneCheck || !!sel.documentCheckedBy || !!docChecked[sel.id]);
  const docUrl = sel ? api.applicationDocumentUrl(sel.id) : undefined;
  const iApproved = !!sel && sel.approvals.some(a => a.by === me.name);
  const needs: string[] = [];
  if (sel && !docDone) needs.push('periksa dokumen');
  if (sel && !phoneDone) needs.push('konfirmasi lewat nomor resmi');
  if (sel && !sel.emailOk) needs.push('email dinas .go.id');
  const blocked = iApproved ? 'Kamu sudah menyetujui. Persetujuan kedua harus dari admin lain.' : needs.length ? 'Belum bisa disetujui: ' + needs.join(', ') + '.' : null;

  const run = async (fn: () => Promise<void>) => {
    setBusy(true);
    try {
      await fn();
    } catch (e) {
      onToast(e instanceof ApiError ? e.message : 'Keputusan belum tersimpan. Coba lagi.');
    } finally {
      setBusy(false);
    }
  };

  const recordPhone = async () => {
    if (!sel) return;
    setBusy(true);
    setPhoneErr(null);
    try {
      await api.recordPhoneCheck(sel.id, phone);
      await onChanged();
    } catch (e) {
      setPhoneErr(e instanceof ApiError ? e.message : 'Konfirmasi belum tersimpan. Coba lagi.');
    } finally {
      setBusy(false);
    }
  };

  const approve = (app: Application) => run(async () => {
    const second = app.approvals.length >= 1;
    if (!app.phoneCheck && !app.documentCheckedBy && docChecked[app.id]) await api.recordDocumentCheck(app.id);
    const status = await api.approveApplication(app.id, second ? 'Disetujui dua admin berbeda' : 'Dokumen dan nomor resmi dikonfirmasi');
    await onDecided(status === 'approved' ? 'Akun ' + app.agency + ' aktif. Pemohon diberi tahu.' : 'Persetujuan pertama tercatat. Menunggu admin lain.');
  });

  const reject = (app: Application) => run(async () => {
    await api.rejectApplication(app.id, rejectReason.trim());
    await onDecided('Pengajuan ditolak. Pemohon diberi tahu alasannya.');
  });

  const list = items.length ? items.map(i => (
    <QueueRow key={i.id} selected={sel?.id === i.id} onClick={() => setSelId(i.id)}
      glyph={<span style={{ width: 36, height: 36, borderRadius: '50%', background: 'var(--navy-100)', color: 'var(--navy-800)', display: 'flex', alignItems: 'center', justifyContent: 'center', flexShrink: 0 }}><Icon name="account_balance" size={20} /></span>}
      title={i.agency + ' · ' + i.applicant}
      sub={i.email}
      meta={'Diajukan ' + i.submitted}
      badges={<Pill tone={i.approvals.length ? 'strong' : 'neutral'} icon="how_to_reg">{'Persetujuan ' + i.approvals.length + ' dari 2'}</Pill>} />
  )) : <EmptyQueue title="Tidak ada pengajuan" body="Pengajuan akun instansi dari aplikasi akan muncul di sini." />;

  const detail = sel ? (
    <Panel title="Verifikasi pengajuan"
      footer={rejecting ? (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          <TextArea label="Alasan penolakan" value={rejectReason} onChange={setRejectReason} rows={2} maxLength={280} helper="Dikirim ke pemohon. Pemohon bisa mengajukan ulang." />
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Button variant="secondary" onClick={() => setRejecting(false)}>Batal</Button>
            <Button disabled={!reasonOk(rejectReason) || busy} onClick={() => reject(sel)}>Tolak pengajuan</Button>
          </div>
        </div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
          {blocked ? <div style={{ display: 'flex', gap: 6, alignItems: 'flex-start', font: 'var(--type-body-s)', color: 'var(--ink-2)' }}><Icon name="lock" size={16} /><span>{blocked}</span></div> : null}
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <Button disabled={!!blocked || busy} icon="how_to_reg" onClick={() => approve(sel)}>{sel.approvals.length ? 'Setujui · aktifkan akun' : 'Setujui (1 dari 2)'}</Button>
            <Button variant="secondary" onClick={() => setRejecting(true)}>Tolak</Button>
          </div>
        </div>
      )}>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
        <OfficialBadge agency={sel.agency} />
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 1fr))', gap: 12 }}>
          <Field label="Pemohon">{sel.applicant}</Field>
          <Field label="NIP">{sel.nip}</Field>
          <Field label="Wilayah">{sel.areas}</Field>
          <Field label="Kategori kewenangan">
            <span style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>{sel.scope.map(k => <span key={k} style={{ display: 'inline-flex', gap: 4, alignItems: 'center' }}><CategoryGlyph category={k} size={18} />{ADMIN_CAT[k]}</span>)}</span>
          </Field>
        </div>
      </div>
      <div style={{ display: 'flex', flexDirection: 'column', gap: 16 }}>
        <CheckStep n={1} done={sel.emailOk} title="Email dinas">
          <span style={{ display: 'flex', gap: 6, alignItems: 'center', font: 'var(--type-body-m)', color: 'var(--ink-1)' }}>
            <Icon name={sel.emailOk ? 'check_circle' : 'help'} size={18} fill={sel.emailOk} color={sel.emailOk ? 'var(--success)' : 'var(--ink-2)'} />{sel.email}
          </span>
          {sel.emailOk ? <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Domain .go.id cocok dengan instansi.</span> : null}
        </CheckStep>
        <CheckStep n={2} done={docDone} title="Dokumen kepegawaian">
          <span style={{ display: 'flex', gap: 8, alignItems: 'center', font: 'var(--type-body-m)', color: 'var(--ink-1)' }}>
            <Icon name="description" size={18} color="var(--navy-800)" />
            {/* Buka dokumen (P22) — setiap pembukaan tercatat di log audit. Tidak ada di mode mock (fixture tanpa file). */}
            {docUrl ? <a href={docUrl} target="_blank" rel="noopener noreferrer" style={{ color: 'var(--navy-800)', fontWeight: 600 }}>{sel.doc}</a> : sel.doc}
          </span>
          {sel.phoneCheck || sel.documentCheckedBy ? <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Diperiksa oleh {sel.documentCheckedBy || sel.phoneCheck?.by}.</span> : (
            <div style={{ border: '1px solid var(--line)', borderRadius: 12, padding: '0 12px' }}>
              <Switch label="Nama, NIP, dan jabatan cocok" description="Cocokkan dengan data pengajuan. Jangan hanya mengandalkan dokumen." checked={!!docChecked[sel.id]} onChange={v => setDocChecked(s => ({ ...s, [sel.id]: v }))} />
            </div>
          )}
        </CheckStep>
        <CheckStep n={3} done={phoneDone} title="Konfirmasi lewat nomor resmi instansi">
          {sel.phoneCheck ? (
            <span style={{ font: 'var(--type-body-m)', color: 'var(--ink-1)', textWrap: 'pretty' }}>{sel.phoneCheck.number + ' · ' + sel.phoneCheck.source + ' · ' + sel.phoneCheck.result + ' (' + sel.phoneCheck.by + ', ' + sel.phoneCheck.at + ')'}</span>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-2)', textWrap: 'pretty' }}>Ambil nomor dari sumber publik (situs resmi pemda atau instansi). <b style={{ fontWeight: 700 }}>Jangan pakai nomor dari pemohon.</b></span>
              <TextField label="Nomor resmi yang dihubungi" leadingIcon="call" value={phone.number} onChange={v => { setPhone(p => ({ ...p, number: v })); setPhoneErr(null); }} placeholder="(021) …" error={phoneErr ?? undefined} />
              <TextField label="Sumber nomor" leadingIcon="link" value={phone.source} onChange={v => setPhone(p => ({ ...p, source: v }))} placeholder="Contoh: Situs resmi BPBD DKI" />
              <TextField label="Hasil konfirmasi" value={phone.result} onChange={v => setPhone(p => ({ ...p, result: v }))} placeholder="Siapa yang mengonfirmasi, jabatannya" />
              <div><Button variant="secondary" disabled={busy || !(phone.number.trim().length >= 6 && phone.source.trim().length >= 4 && phone.result.trim().length >= 4)} onClick={recordPhone}>Catat konfirmasi</Button></div>
            </div>
          )}
        </CheckStep>
        <CheckStep n={4} done={sel.approvals.length >= 2} title="Persetujuan dua admin berbeda">
          {sel.approvals.length ? sel.approvals.map(a => <span key={a.by} style={{ font: 'var(--type-body-m)', color: 'var(--ink-1)' }}>{'Disetujui ' + a.by + ' · ' + a.at}</span>) : <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Belum ada persetujuan.</span>}
          <span style={{ font: 'var(--type-body-s)', color: 'var(--ink-3)' }}>Akun baru aktif setelah persetujuan kedua.</span>
        </CheckStep>
      </div>
    </Panel>
  ) : <Panel><EmptyQueue title="Tidak ada pengajuan" body="Semua pengajuan sudah diputuskan." /></Panel>;

  return (
    <>
      <PageHeader section="accounts" />
      <SplitView list={list} detail={detail} />
    </>
  );
}
