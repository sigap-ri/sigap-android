// Bentuk data panel moderasi = skema `/api` di openapi.yaml repo SIGAPRI_BE (camelCase). Data mock dari design/ui_kits/admin/
// data.js yang disesuaikan ke kontrak (tools/fixtures/admin.mjs); uji fe-contract di repo SIGAPRI_BE memeriksa kesesuaiannya.
import type { CategoryKey, StatusKey } from '../ds';

export type Role = 'moderator' | 'agency' | 'admin';
export type Section = 'content' | 'appeals' | 'controls' | 'related' | 'disputes' | 'accounts' | 'audit';

/** Akun panel yang sedang masuk. Peran & cakupan berasal dari sesi (server), tidak bisa dipilih di klien. */
export interface Me {
  id: string;
  email: string;
  role: Role;
  name: string;
  initials: string;
  title: string;
  org: string;
  sections: Section[];
  scopeText: string;
  /** Petugas instansi: kategori & wilayah kewenangan. */
  scope?: CategoryKey[];
  regions?: string[];
}

export type Priority = 'high' | 'review' | 'normal' | 'low';

export interface ContentItem {
  id: string;
  type: 'report' | 'comment';
  category: CategoryKey;
  priority: Priority;
  incident: string;
  area: string;
  author: string;
  authorMeta: string;
  postedAt: string;
  text: string;
  media?: { kind: 'photo' | 'video'; sensitive?: boolean; caption?: string }[];
  flags: number;
  reasons: [string, number][];
  diversity: 'ok' | 'suspect';
  diversityText: string;
  hiddenAt: string;
  due: string;
  dueLeft: string;
  context?: string;
}
export type ContentDecision = 'restore' | 'remove' | 'remove_warn';

export interface AppealItem {
  id: string;
  type: 'report' | 'comment';
  category: CategoryKey;
  incident: string;
  author: string;
  removedBy: string;
  removedAt: string;
  removedReason: string;
  text: string;
  appeal: string;
  appealAt: string;
  due: string;
  newEvidence?: boolean;
}
export type AppealDecision = 'accept' | 'reject';

export interface CommentControl {
  id: string;
  category: CategoryKey;
  title: string;
  area: string;
  commentsPerHour: number;
  normal: number;
  /** Persen komentar yang dilaporkan (api-gaps G14). */
  flaggedRate: number;
  open: boolean;
  surge?: boolean;
  closedBy?: string;
  closedAt?: string;
  closedReason?: string;
}

export interface RelatedItem {
  id: string;
  category: CategoryKey;
  subtype?: string;
  text: string;
  place: string;
  reporter: string;
  reportedAt: string;
  incident: string;
  incidentReports: number;
  incidentStatus: StatusKey;
  incidentPlace: string;
  distance: number;
  gap: number;
  sameCategory: boolean;
  answer: 'different' | 'none';
  note: string;
  region: string;
}
export type RelatedDecision = 'merge' | 'keep';

export interface DisputeItem {
  id: string;
  subject: string;
  citizenCategory: CategoryKey;
  citizenSubtype?: string;
  canonical: CategoryKey;
  suggested: CategoryKey;
  by: string;
  reason: string;
  at: string;
  systemReason: string;
  region: string;
}
export type DisputeDecision = 'keep' | 'change';

/** Antrean petugas: item dalam kewenangan + jumlah di luar kewenangan (tidak pernah dikirim ke klien). */
export interface Scoped<T> {
  items: T[];
  outOfScope: { category: { category: CategoryKey; handledBy?: string; count: number }[]; region: number };
}

interface PhoneCheck {
  number: string;
  source: string;
  result: string;
  by: string;
  at: string;
}

export interface Application {
  id: string;
  agency: string;
  applicant: string;
  email: string;
  emailOk: boolean;
  nip: string;
  scope: CategoryKey[];
  areas: string;
  submitted: string;
  doc: string;
  phoneCheck: PhoneCheck | null;
  documentCheckedBy?: string | null;
  approvals: { by: string; at: string }[];
}

export type ActorType = 'sistem' | 'instansi' | 'moderator' | 'admin' | 'warga';

export interface AuditEntry {
  id: string;
  time: string;
  actorType: ActorType;
  actor: string;
  action: string;
  target: string;
  reason: string;
  /** Baru dibuat di sesi ini (disorot). */
  fresh?: boolean;
}
