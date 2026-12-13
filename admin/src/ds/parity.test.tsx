import type { ComponentType } from 'react';
import { renderToStaticMarkup } from 'react-dom/server';
import { describe, expect, it } from 'vitest';
import * as Tsx from './index';
// Komponen asli design system (read-only). Diimpor hanya di uji ini untuk memastikan port TSX tidak membuat ulang tampilan.
import { Icon as IconJ } from '@design/components/core/Icon.jsx';
import { Button as ButtonJ } from '@design/components/core/Button.jsx';
import { TextField as TextFieldJ } from '@design/components/forms/TextField.jsx';
import { TextArea as TextAreaJ } from '@design/components/forms/TextArea.jsx';
import { RadioOption as RadioOptionJ } from '@design/components/forms/RadioOption.jsx';
import { Switch as SwitchJ } from '@design/components/forms/Switch.jsx';
import { CategoryChip as CategoryChipJ } from '@design/components/incident/CategoryChip.jsx';
import { CategoryGlyph as CategoryGlyphJ } from '@design/components/incident/CategoryGlyph.jsx';
import { StatusChip as StatusChipJ } from '@design/components/incident/StatusChip.jsx';
import { OfficialBadge as OfficialBadgeJ } from '@design/components/incident/OfficialBadge.jsx';
import { IncidentCard as IncidentCardJ } from '@design/components/incident/IncidentCard.jsx';
import { SystemNote as SystemNoteJ } from '@design/components/feedback/SystemNote.jsx';
import { MediaTile as MediaTileJ } from '@design/components/incident/MediaTile.jsx';
import { EmptyState as EmptyStateJ } from '@design/components/feedback/EmptyState.jsx';
import { Snackbar as SnackbarJ } from '@design/components/feedback/Snackbar.jsx';
import { Logo as LogoJ } from '@design/components/brand/Logo.jsx';

/**
 * Normalisasi penyimpangan yang disengaja & tercatat (docs/visual-diff.md, panel): atribut aksesibilitas tambahan
 * (id / aria-labelledby / aria-describedby / aria-invalid) dan sumber gambar ikon "live" (berkas yang sama, bukan data URI).
 */
function normalize(html: string): string {
  return html
    .replace(/ (id|aria-labelledby|aria-describedby|aria-invalid)="[^"]*"/g, '')
    .replace(/mask-image:url\([^)]*\)/gi, 'mask-image:url(LIVE)');
}

type AnyProps = Record<string, unknown>;
/** Bandingkan komponen dengan props bebas (props tiap kasus ditulis sesuai .d.ts). */
const C = (c: unknown) => c as ComponentType<AnyProps>;
const render = (C: ComponentType<AnyProps>, props: AnyProps) => normalize(renderToStaticMarkup(<C {...props} />));

const CASES: [string, ComponentType<AnyProps>, ComponentType<AnyProps>, AnyProps[]][] = [
  ['Icon', C(Tsx.Icon), C(IconJ), [{ name: 'flood' }, { name: 'check', size: 16, fill: true, weight: 600, color: 'var(--brand-800)', label: 'Selesai' }]],
  ['Button', C(Tsx.Button), C(ButtonJ), [
    { children: 'Simpan keputusan' }, { variant: 'secondary', icon: 'download', children: 'Ekspor CSV' },
    { variant: 'text', size: 'lg', trailingIcon: 'chevron_right', children: 'Kembali' }, { disabled: true, fullWidth: true, children: 'Masuk' },
  ]],
  ['TextField', C(Tsx.TextField), C(TextFieldJ), [
    { label: 'Email', leadingIcon: 'mail', type: 'email', value: 'a@b.go.id' }, { label: 'Kode', helper: 'Isi 000000', value: '' },
    { label: 'Nomor', error: 'Jangan pakai nomor dari pemohon.', value: '0813' },
  ]],
  ['TextArea', C(Tsx.TextArea), C(TextAreaJ), [{ label: 'Alasan', value: 'Tidak benar', maxLength: 280, rows: 2, helper: 'Wajib diisi.' }]],
  ['RadioOption', C(Tsx.RadioOption), C(RadioOptionJ), [{ label: 'Hapus', description: 'Bisa banding.' }, { label: 'Terima', selected: true, disabled: true }]],
  ['Switch', C(Tsx.Switch), C(SwitchJ), [{ checked: true }, { label: 'Nama, NIP, dan jabatan cocok', description: 'Cocokkan.', checked: false }]],
  ['CategoryChip', C(Tsx.CategoryChip), C(CategoryChipJ), [{ category: 'flood' }, { label: 'Semua', icon: 'inbox' }, { category: 'fire', onMap: true, count: 3 }]],
  ['CategoryGlyph', C(Tsx.CategoryGlyph), C(CategoryGlyphJ), [{ category: 'flood' }, { category: 'fire', status: 'single_report', size: 36 }, { category: 'road', status: 'monitoring' }, { category: 'landslide', status: 'resolved' }]],
  ['StatusChip', C(Tsx.StatusChip), C(StatusChipJ), [{ status: 'active' }, { status: 'single_report', meta: '3 jam lalu' }, { status: 'monitoring' }, { status: 'resolved', label: 'Selesai' }]],
  ['OfficialBadge', C(Tsx.OfficialBadge), C(OfficialBadgeJ), [{ agency: 'BPBD DKI Jakarta' }, { agency: 'Dishub DKI Jakarta', size: 'sm' }]],
  ['IncidentCard', C(Tsx.IncidentCard), C(IncidentCardJ), [
    { category: 'flood', title: 'Banjir di Jl. Jatinegara Barat', subtitle: 'Kampung Melayu', reports: 23 },
    { category: 'fire', variant: 'card', status: 'monitoring', title: 'Kebakaran', confirmations: 6, reports: 9, official: 'Damkar Jakarta Timur' },
  ]],
  ['SystemNote', C(Tsx.SystemNote), C(SystemNoteJ), [{ kind: 'moderation', title: 'Dihapus', body: 'Spam.' }, { kind: 'inconsistency', title: 'Konteks', time: '16.40', actionLabel: 'Lihat' }]],
  ['MediaTile', C(Tsx.MediaTile), C(MediaTileJ), [{ sensitive: true }, { caption: 'Foto 2', width: 132, height: 104 }, { kind: 'video', duration: '0:24' }]],
  ['EmptyState', C(Tsx.EmptyState), C(EmptyStateJ), [{ icon: 'task_alt', title: 'Antrean kosong', body: 'Tidak ada.' }, { variant: 'error', title: 'Gagal', primaryLabel: 'Coba lagi' }, { layout: 'inline', title: 'Info' }]],
  ['Snackbar', C(Tsx.Snackbar), C(SnackbarJ), [{ message: 'Komentar dibuka lagi.' }, { message: 'Terhapus', actionLabel: 'Urungkan' }]],
  ['Logo', C(Tsx.Logo), C(LogoJ), [{ height: 26 }, { variant: 'mark', height: 32 }, { variant: 'appIcon', height: 48 }, { height: 40, tagline: true }]],
];

describe('Port TSX = komponen JSX design (tampilan tidak dibuat ulang)', () => {
  for (const [name, tsx, jsx, propsList] of CASES) {
    it(name, () => {
      for (const props of propsList) expect(render(tsx, props)).toBe(render(jsx, props));
    });
  }

  it('CategoryChip terpilih: satu-satunya beda = on-action menggantikan #FFFFFF (Keputusan tambahan #7)', () => {
    const props = { category: 'flood', selected: true };
    const original = render(C(CategoryChipJ), props);
    expect(original).toContain('#FFFFFF');
    expect(render(C(Tsx.CategoryChip), props)).toBe(original.replace(/#FFFFFF/g, 'var(--on-action)'));
  });

  it('Logo: tagline minimal 12 px (Keputusan tambahan #6)', () => {
    const props = { height: 28, tagline: true };
    expect(render(C(LogoJ), props)).toContain('font-size:11px');
    expect(render(C(Tsx.Logo), props)).toBe(render(C(LogoJ), props).replace('font-size:11px', 'font-size:12px'));
  });
});
