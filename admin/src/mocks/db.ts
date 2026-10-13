import fixture from './fixtures/admin.json';
import type { AppealItem, Application, AuditEntry, CommentControl, ContentItem, DisputeItem, Me, RelatedItem } from '../api/types';

/** Pengajuan di server: nomor HP akun pemohon hanya untuk aturan "nomor dari sumber publik", tidak dikirim ke klien. */
export interface StoredApplication extends Application {
  applicantPhone: string;
}
export interface StoredDispute extends DisputeItem {
  handledBy?: string;
}

export interface Db {
  accounts: Me[];
  content: ContentItem[];
  related: RelatedItem[];
  disputes: StoredDispute[];
  appeals: AppealItem[];
  incidents: CommentControl[];
  applications: StoredApplication[];
  audit: AuditEntry[];
  /** token → id akun */
  sessions: Map<string, string>;
  /** id tantangan 2FA → akun + sisa percobaan */
  challenges: Map<string, { accountId: string; attemptsLeft: number }>;
}

function seed(): Db {
  const f = structuredClone(fixture) as unknown as Omit<Db, 'sessions' | 'challenges'>;
  return { ...f, sessions: new Map(), challenges: new Map() };
}

/** Basis data in-memory MSW, dari fixture design yang dinormalisasi (tools/fixtures/admin.mjs). */
export let db: Db = seed();

/** Uji: kembali ke data awal. */
export function resetDb() {
  db = seed();
}
