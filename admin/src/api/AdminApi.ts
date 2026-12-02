import type {
  AppealDecision, AppealItem, Application, AuditEntry, CommentControl, ContentDecision, ContentItem, DisputeDecision,
  DisputeItem, Me, RelatedDecision, RelatedItem, Scoped,
} from './types';

/**
 * Semua aksi panel (docs/api.md §4). Server (backend NestJS, atau mock MSW yang menirunya) menegakkan aturan: peran per bagian, alasan wajib, log audit
 * append-only, peninjau banding ≠ penghapus, dua admin berbeda, nomor konfirmasi dari sumber publik, kewenangan
 * kategori + wilayah petugas. UI hanya mencerminkan.
 */
export interface AdminApi {
  /** Langkah 1: email + kata sandi → tantangan 2FA (autentikator, tanpa SMS). */
  signIn(email: string, password: string): Promise<{ challengeId: string }>;
  /** Langkah 2: kode 6 digit autentikator. Kode salah → [ApiError] `code_invalid` dengan sisa percobaan. */
  confirmCode(challengeId: string, code: string): Promise<Me>;
  /** Sesi tersimpan (muat ulang halaman); null bila belum masuk. */
  restore(): Promise<Me | null>;
  signOut(): Promise<void>;

  content(): Promise<ContentItem[]>;
  decideContent(id: string, decision: ContentDecision, reason: string): Promise<void>;
  /** URL foto ke-[n] konten dalam antrean (P21); undefined bila server tidak menyediakan file (mode mock). */
  contentMediaUrl(id: string, n: number): string | undefined;
  appeals(): Promise<AppealItem[]>;
  decideAppeal(id: string, decision: AppealDecision, reason: string): Promise<void>;
  commentControls(): Promise<CommentControl[]>;
  setComments(id: string, open: boolean, reason: string): Promise<void>;

  related(): Promise<Scoped<RelatedItem>>;
  decideRelated(id: string, decision: RelatedDecision, reason: string): Promise<void>;
  disputes(): Promise<Scoped<DisputeItem>>;
  decideDispute(id: string, decision: DisputeDecision, reason: string): Promise<void>;

  applications(): Promise<Application[]>;
  /** URL dokumen pengajuan (P22, dibuka di tab baru; setiap pembukaan tercatat di log audit). */
  applicationDocumentUrl(id: string): string | undefined;
  recordDocumentCheck(id: string): Promise<void>;
  recordPhoneCheck(id: string, check: { number: string; source: string; result: string }): Promise<void>;
  approveApplication(id: string, reason: string): Promise<'approved' | 'pending_second_approval'>;
  rejectApplication(id: string, reason: string): Promise<void>;

  audit(): Promise<AuditEntry[]>;
}

/** Penolakan server. `code` stabil untuk UI & uji; `message` untuk manusia. */
export class ApiError extends Error {
  constructor(readonly status: number, readonly code: string, message: string, readonly detail?: Record<string, unknown>) {
    super(message);
    this.name = 'ApiError';
  }
}
