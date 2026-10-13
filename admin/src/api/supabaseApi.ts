import { createClient, type SupabaseClient } from '@supabase/supabase-js';
import { ApiError, type AdminApi } from './AdminApi';
import type { Me } from './types';

/** snake_case (kontrak SQL, docs/data-contract.md) → camelCase (tipe panel). */
function camel(v: unknown): unknown {
  if (Array.isArray(v)) return v.map(camel);
  if (v && typeof v === 'object') {
    return Object.fromEntries(Object.entries(v as Record<string, unknown>).map(([k, x]) => [k.replace(/_([a-z])/g, (_, c: string) => c.toUpperCase()), camel(x)]));
  }
  return v;
}

/**
 * Panel di atas Supabase (prod): email + kata sandi, lalu 2FA TOTP (AAL2) — tanpa SMS. Semua data & keputusan lewat
 * RPC panel (supabase/migrations/0001_proposal.sql §8) yang memeriksa peran, alasan, kewenangan, dan menulis
 * audit_entries. Hanya anon/publishable key; service_role tidak pernah dipakai di panel web.
 */
export function createSupabaseApi(url: string, anonKey: string, client?: SupabaseClient): AdminApi {
  const sb = client ?? createClient(url, anonKey, { auth: { persistSession: true, storageKey: 'sigap-panel-auth' } });

  async function rpc<T>(fn: string, args: Record<string, unknown> = {}): Promise<T> {
    const { data, error } = await sb.rpc(fn, args);
    if (error) {
      const status = error.code === '42501' ? 403 : error.code === '28000' ? 401 : 400;
      throw new ApiError(status, error.code || 'rpc_error', error.message);
    }
    return camel(data) as T;
  }

  return {
    async signIn(email, password) {
      const { error } = await sb.auth.signInWithPassword({ email, password });
      if (error) throw new ApiError(401, 'credentials_invalid', 'Email atau kata sandi salah.');
      const { data: factors, error: fErr } = await sb.auth.mfa.listFactors();
      // `totp` berisi faktor TOTP yang sudah selesai didaftarkan saja (supabase-js `listFactors`).
      const totp = factors?.totp[0];
      if (fErr || !totp) {
        await sb.auth.signOut();
        throw new ApiError(403, 'mfa_required', 'Akun panel belum memasang aplikasi autentikator. Hubungi admin lain.');
      }
      return { challengeId: totp.id };
    },
    async confirmCode(factorId, code) {
      const { error } = await sb.auth.mfa.challengeAndVerify({ factorId, code });
      if (error) throw new ApiError(401, 'code_invalid', 'Kode salah.');
      return rpc<Me>('panel_me');
    },
    async restore() {
      const { data } = await sb.auth.mfa.getAuthenticatorAssuranceLevel();
      if (data?.currentLevel !== 'aal2') return null;
      try {
        return await rpc<Me>('panel_me');
      } catch {
        return null;
      }
    },
    async signOut() {
      await sb.auth.signOut();
    },
    content: () => rpc('panel_content_queue'),
    decideContent: (id, decision, reason) => rpc('moderation_decide', { item_id: id, decision, reason }),
    appeals: () => rpc('panel_appeals'),
    decideAppeal: (id, decision, reason) => rpc('appeal_decide', { appeal_id: id, decision, reason }),
    commentControls: () => rpc('panel_comment_controls'),
    setComments: (id, open, reason) => rpc('comments_toggle', { incident_id: id, open, reason }),
    related: () => rpc('panel_related'),
    decideRelated: (id, decision, reason) => rpc('related_decide', { item_id: id, decision, reason }),
    disputes: () => rpc('panel_disputes'),
    decideDispute: (id, decision, reason) => rpc('dispute_decide', { dispute_id: id, decision, reason }),
    applications: () => rpc('panel_applications'),
    recordDocumentCheck: (id) => rpc('application_record_document_check', { application_id: id }),
    recordPhoneCheck: (id, c) => rpc('application_record_phone_check', { application_id: id, number: c.number, source: c.source, result: c.result }),
    approveApplication: (id, reason) => rpc('application_approve', { application_id: id, reason }),
    rejectApplication: (id, reason) => rpc('application_reject', { application_id: id, reason }),
    audit: () => rpc('panel_audit'),
  };
}
