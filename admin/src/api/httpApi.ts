import { ApiError, type AdminApi } from './AdminApi';
import type { Me } from './types';

export interface HttpApiOptions {
  /**
   * `fetch` kustom. Bawaan: fetch browser — cookie sesi httpOnly diatur browser dan TIDAK PERNAH terlihat JavaScript.
   * Uji memberi fetch dengan cookie jar per klien (src/test/helpers.tsx) agar beberapa akun bisa masuk bersamaan.
   */
  fetch?: typeof fetch;
  /** Server menyediakan foto antrean & dokumen pengajuan (backend NestJS). Mode mock: false (fixture tanpa file). */
  files?: boolean;
}

/**
 * Klien panel untuk backend NestJS (`/api`, docs/api.md §4) — dipakai juga mode mock, karena MSW (src/mocks/handlers.ts)
 * meniru server yang sama. Sesi: cookie httpOnly `sigap_panel` (credentials: 'include'); setiap request membawa header
 * anti-CSRF `X-Sigap-Panel: 1`.
 */
export function createHttpApi(base = '', options: HttpApiOptions = {}): AdminApi {
  const send = options.fetch ?? ((input: RequestInfo | URL, init?: RequestInit) => fetch(input, init));
  const root = () => (base || window.location.origin) + '/api';

  async function call<T>(method: string, path: string, body?: unknown): Promise<T> {
    const res = await send(root() + path, {
      method,
      credentials: 'include',
      headers: { 'Content-Type': 'application/json', 'X-Sigap-Panel': '1' },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
    const text = await res.text();
    const data = text ? (JSON.parse(text) as Record<string, unknown> | null) : null;
    if (!res.ok) {
      throw new ApiError(res.status, typeof data?.code === 'string' ? data.code : 'http_' + res.status, typeof data?.message === 'string' ? data.message : res.statusText, data ?? undefined);
    }
    return data as T;
  }

  return {
    signIn: (email, password) => call('POST', '/auth/sign-in', { email, password }),
    confirmCode: (challengeId, code) => call<Me>('POST', '/auth/code', { challengeId, code }),
    async restore() {
      try {
        return await call<Me>('GET', '/me');
      } catch {
        return null;
      }
    },
    async signOut() {
      await call('POST', '/auth/sign-out');
    },
    content: () => call('GET', '/content'),
    decideContent: (id, decision, reason) => call('POST', `/content/${id}/decision`, { decision, reason }),
    contentMediaUrl: (id, n) => (options.files ? `${root()}/content/${id}/media/${n}` : undefined),
    appeals: () => call('GET', '/appeals'),
    decideAppeal: (id, decision, reason) => call('POST', `/appeals/${id}/decision`, { decision, reason }),
    commentControls: () => call('GET', '/comment-controls'),
    setComments: (id, open, reason) => call('POST', `/comment-controls/${id}`, { open, reason }),
    related: () => call('GET', '/related'),
    decideRelated: (id, decision, reason) => call('POST', `/related/${id}/decision`, { decision, reason }),
    disputes: () => call('GET', '/disputes'),
    decideDispute: (id, decision, reason) => call('POST', `/disputes/${id}/decision`, { decision, reason }),
    applications: () => call('GET', '/applications'),
    applicationDocumentUrl: (id) => (options.files ? `${root()}/applications/${id}/document` : undefined),
    recordDocumentCheck: (id) => call('POST', `/applications/${id}/document-check`, {}),
    recordPhoneCheck: (id, check) => call('POST', `/applications/${id}/phone-check`, check),
    async approveApplication(id, reason) {
      const r = await call<{ status: 'approved' | 'pending_second_approval' }>('POST', `/applications/${id}/approve`, { reason });
      return r.status;
    },
    rejectApplication: (id, reason) => call('POST', `/applications/${id}/reject`, { reason }),
    audit: () => call('GET', '/audit'),
  };
}
