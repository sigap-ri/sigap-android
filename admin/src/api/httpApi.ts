import { ApiError, type AdminApi } from './AdminApi';
import type { Me } from './types';

const TOKEN_KEY = 'sigap-panel-token';

/** Token sesi panel disimpan per tab (sessionStorage) — kenyamanan muat ulang; bila diblokir browser, tetap di memori. */
function storedToken(): string | null {
  try {
    return window.sessionStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}
function storeToken(token: string | null) {
  try {
    if (token) window.sessionStorage.setItem(TOKEN_KEY, token);
    else window.sessionStorage.removeItem(TOKEN_KEY);
  } catch {
    // diblokir (mode privat) — token hanya di memori
  }
}

/**
 * Klien HTTP panel untuk mode mock: endpoint `/api/*` dijawab MSW (src/mocks/handlers.ts) yang menegakkan aturan yang
 * sama dengan RPC usulan Supabase. Prod memakai `supabaseApi.ts`.
 */
export function createHttpApi(base = ''): AdminApi {
  let token: string | null = storedToken();

  async function call<T>(method: string, path: string, body?: unknown): Promise<T> {
    const origin = base || window.location.origin;
    const res = await fetch(origin + '/api' + path, {
      method,
      headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: 'Bearer ' + token } : {}) },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
    const text = await res.text();
    const data = text ? JSON.parse(text) : null;
    if (!res.ok) throw new ApiError(res.status, data?.code ?? 'http_' + res.status, data?.message ?? res.statusText, data ?? undefined);
    return data as T;
  }

  return {
    signIn: (email, password) => call('POST', '/auth/sign-in', { email, password }),
    async confirmCode(challengeId, code) {
      const r = await call<{ token: string; me: Me }>('POST', '/auth/code', { challengeId, code });
      token = r.token;
      storeToken(token);
      return r.me;
    },
    async restore() {
      if (!token) return null;
      try {
        return await call<Me>('GET', '/me');
      } catch {
        token = null;
        storeToken(null);
        return null;
      }
    },
    async signOut() {
      try {
        await call('POST', '/auth/sign-out');
      } finally {
        token = null;
        storeToken(null);
      }
    },
    content: () => call('GET', '/content'),
    decideContent: (id, decision, reason) => call('POST', `/content/${id}/decision`, { decision, reason }),
    appeals: () => call('GET', '/appeals'),
    decideAppeal: (id, decision, reason) => call('POST', `/appeals/${id}/decision`, { decision, reason }),
    commentControls: () => call('GET', '/comment-controls'),
    setComments: (id, open, reason) => call('POST', `/comment-controls/${id}`, { open, reason }),
    related: () => call('GET', '/related'),
    decideRelated: (id, decision, reason) => call('POST', `/related/${id}/decision`, { decision, reason }),
    disputes: () => call('GET', '/disputes'),
    decideDispute: (id, decision, reason) => call('POST', `/disputes/${id}/decision`, { decision, reason }),
    applications: () => call('GET', '/applications'),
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
