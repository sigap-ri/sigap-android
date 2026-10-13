import type { Section } from '../api/types';
import type { CategoryKey } from '../ds';

/** shell.jsx `ADMIN_SECTIONS` — label, ikon, dan deskripsi tiap bagian panel. */
export const ADMIN_SECTIONS: Record<Section, { label: string; icon: string; desc: string }> = {
  content: { label: 'Antrean konten', icon: 'flag', desc: 'Laporan dan komentar yang disembunyikan otomatis setelah dilaporkan warga.' },
  appeals: { label: 'Banding', icon: 'balance', desc: 'Pembuat konten meminta peninjauan ulang. Ditinjau moderator yang berbeda dari yang menghapus.' },
  controls: { label: 'Kontrol komentar', icon: 'forum', desc: 'Buka atau tutup komentar per kejadian saat terjadi lonjakan. Laporan dan konfirmasi tetap berjalan.' },
  related: { label: 'Mungkin terkait', icon: 'call_merge', desc: 'Laporan yang tidak digabung otomatis tapi mirip dengan kejadian yang ada.' },
  disputes: { label: 'Sengketa kategori', icon: 'published_with_changes', desc: 'Warga membantah kategori yang ditetapkan sistem.' },
  accounts: { label: 'Akun instansi', icon: 'badge', desc: 'Pengajuan akun instansi. Aktif setelah disetujui dua admin berbeda.' },
  audit: { label: 'Log audit', icon: 'history', desc: 'Semua perubahan, oleh siapa pun: warga, petugas, moderator, admin, dan sistem.' },
};

/** shell.jsx `ADMIN_CAT`. */
export const ADMIN_CAT: Record<CategoryKey, string> = { fire: 'Kebakaran', flood: 'Banjir', road: 'Jalan tertutup', landslide: 'Longsor', other: 'Lainnya' };
