import { http, HttpResponse, type DefaultBodyType, type PathParams, type StrictRequest } from 'msw';
import { ADMIN_CAT } from '../shell/sections';
import { disputeCategoryOk, disputeInScope, normalizePhone, reasonOk, relatedCategoryOk, relatedInScope } from '../api/rules';
import type { ActorType, AuditEntry, Me, Role, Scoped } from '../api/types';
import type { CategoryKey } from '../ds';
import { MAX_CODE_ATTEMPTS, MOCK_PASSWORD, WRONG_CODE } from './accounts';
import { db } from './db';

/**
 * Server panel tiruan (MSW) yang meniru backend NestJS (`/api`, docs/api.md §4): sesi cookie `sigap_panel`, header
 * anti-CSRF `X-Sigap-Panel: 1` untuk request yang mengubah data, peran per bagian (403), alasan wajib (422), log audit
 * append-only (405), peninjau banding ≠ penghapus (403), dua admin berbeda (409), nomor konfirmasi bukan nomor pemohon
 * (422), kewenangan kategori + wilayah petugas (403/disaring).
 */
const api = (path: string) => `*/api${path}`;
type Req = StrictRequest<DefaultBodyType>;

const fail = (status: number, code: string, message: string, extra: Record<string, unknown> = {}) =>
  HttpResponse.json({ code, message, ...extra }, { status });

const clock = () => {
  const d = new Date();
  return String(d.getHours()).padStart(2, '0') + '.' + String(d.getMinutes()).padStart(2, '0');
};

const SESSION_COOKIE = 'sigap_panel';

type Cookies = Record<string, string>;

/**
 * Sesi dari cookie `sigap_panel`. `cookies` dihitung MSW: header Cookie eksplisit (uji: cookie jar per klien) lebih
 * diutamakan daripada cookie browser/penyimpanan MSW (mode mock di browser, seperti cookie httpOnly sungguhan).
 */
function account(cookies: Cookies): Me | null {
  const token = cookies[SESSION_COOKIE];
  const id = token ? db.sessions.get(token) : undefined;
  return db.accounts.find((a) => a.id === id) ?? null;
}

/** Anti-CSRF seperti backend: request yang mengubah data wajib header X-Sigap-Panel: 1. */
function csrfRejected(req: Req): Response | null {
  return req.method !== 'GET' && req.headers.get('x-sigap-panel') !== '1' ? fail(403, 'csrf_rejected', 'Permintaan ditolak. Muat ulang halaman lalu coba lagi.') : null;
}

/** Sesi + peran wajib; mengembalikan akun atau Response penolakan. */
function guard(req: Req, cookies: Cookies, roles: Role[]): Me | Response {
  const csrf = csrfRejected(req);
  if (csrf) return csrf;
  const me = account(cookies);
  if (!me) return fail(401, 'unauthenticated', 'Sesi berakhir. Masuk lagi.');
  if (!roles.includes(me.role)) return fail(403, 'forbidden_role', 'Bagian ini tidak tersedia untuk peranmu.');
  return me;
}

const ACTOR: Record<Role, ActorType> = { moderator: 'moderator', agency: 'instansi', admin: 'admin' };

/** Satu entri audit per keputusan (app.jsx `log`). Tidak ada jalur ubah/hapus. */
function log(me: Me, action: string, target: string, reason: string) {
  const actor = me.org === 'Tim SIGAP RI' ? me.name + ' · ' + me.title : me.org + ' · ' + me.name;
  const entry: AuditEntry = { id: 'n' + db.audit.length + '-' + Date.now(), time: clock(), actorType: ACTOR[me.role], actor, action, target, reason, fresh: true };
  db.audit.unshift(entry);
}

async function body<T>(req: Req): Promise<T> {
  try {
    return (await req.json()) as T;
  } catch {
    return {} as T;
  }
}

const needReason = () => fail(422, 'reason_required', 'Alasan wajib diisi (minimal 5 karakter).');
const notFound = () => fail(404, 'not_found', 'Item tidak ditemukan atau sudah diputuskan.');

function scoped<T>(me: Me, all: T[], inScope: (me: Me, t: T) => boolean, categoryOk: (me: Me, t: T) => boolean, catOf: (t: T) => CategoryKey, handledBy: (t: T) => string | undefined): Scoped<T> {
  const items = all.filter((t) => inScope(me, t));
  const byCat = new Map<CategoryKey, { category: CategoryKey; handledBy?: string; count: number }>();
  let region = 0;
  for (const t of all) {
    if (inScope(me, t)) continue;
    if (!categoryOk(me, t)) {
      const c = catOf(t);
      const e = byCat.get(c) ?? { category: c, handledBy: handledBy(t), count: 0 };
      e.count++;
      byCat.set(c, e);
    } else region++;
  }
  return { items, outOfScope: { category: [...byCat.values()], region } };
}

export const handlers = [
  // ---------------- Masuk + 2FA (autentikator, tanpa SMS) ----------------
  http.post(api('/auth/sign-in'), async ({ request }) => {
    const csrf = csrfRejected(request);
    if (csrf) return csrf;
    const { email, password } = await body<{ email?: string; password?: string }>(request);
    const acc = db.accounts.find((a) => a.email.toLowerCase() === (email ?? '').trim().toLowerCase());
    if (!acc || password !== MOCK_PASSWORD) return fail(401, 'credentials_invalid', 'Email atau kata sandi salah.');
    const challengeId = crypto.randomUUID();
    db.challenges.set(challengeId, { accountId: acc.id, attemptsLeft: MAX_CODE_ATTEMPTS });
    return HttpResponse.json({ challengeId });
  }),
  http.post(api('/auth/code'), async ({ request }) => {
    const csrf = csrfRejected(request);
    if (csrf) return csrf;
    const { challengeId, code } = await body<{ challengeId?: string; code?: string }>(request);
    const ch = challengeId ? db.challenges.get(challengeId) : undefined;
    if (!ch) return fail(401, 'challenge_expired', 'Sesi masuk kedaluwarsa. Masuk lagi.');
    if (ch.attemptsLeft <= 0) return fail(423, 'locked', 'Akun dikunci 15 menit.');
    if (!/^\d{6}$/.test(code ?? '') || code === WRONG_CODE) {
      ch.attemptsLeft--;
      return fail(401, 'code_invalid', 'Kode salah.', { attemptsLeft: ch.attemptsLeft });
    }
    db.challenges.delete(challengeId!);
    const token = crypto.randomUUID();
    db.sessions.set(token, ch.accountId);
    // Backend memakai cookie httpOnly; di mock (browser) MSW menulis cookie ke document.cookie, jadi tanpa HttpOnly.
    return HttpResponse.json(db.accounts.find((a) => a.id === ch.accountId), { headers: { 'Set-Cookie': `${SESSION_COOKIE}=${token}; Path=/api; SameSite=Strict` } });
  }),
  http.get(api('/me'), ({ cookies }) => {
    const me = account(cookies);
    return me ? HttpResponse.json(me) : fail(401, 'unauthenticated', 'Sesi berakhir.');
  }),
  http.post(api('/auth/sign-out'), ({ cookies }) => {
    const token = cookies[SESSION_COOKIE];
    if (token) db.sessions.delete(token);
    return new HttpResponse(null, { status: 204, headers: { 'Set-Cookie': `${SESSION_COOKIE}=; Path=/api; Max-Age=0` } });
  }),

  // ---------------- Moderator: antrean konten, banding, kontrol komentar ----------------
  http.get(api('/content'), ({ request, cookies }) => {
    const me = guard(request, cookies, ['moderator']);
    return me instanceof Response ? me : HttpResponse.json(db.content);
  }),
  http.post<PathParams<'id'>>(api('/content/:id/decision'), async ({ request, params, cookies }) => {
    const me = guard(request, cookies, ['moderator']);
    if (me instanceof Response) return me;
    const { decision, reason } = await body<{ decision?: string; reason?: string }>(request);
    if (!reasonOk(reason)) return needReason();
    const item = db.content.find((i) => i.id === params.id);
    if (!item) return notFound();
    const label = ({ restore: 'Konten ditampilkan lagi', remove: 'Konten dihapus', remove_warn: 'Konten dihapus + peringatan akun' } as Record<string, string>)[decision ?? ''];
    if (!label) return fail(422, 'decision_invalid', 'Pilih keputusan.');
    db.content = db.content.filter((i) => i.id !== item.id);
    log(me, label, (item.type === 'comment' ? 'Komentar · ' : 'Laporan · ') + item.incident, reason!.trim());
    return new HttpResponse(null, { status: 204 });
  }),
  http.get(api('/appeals'), ({ request, cookies }) => {
    const me = guard(request, cookies, ['moderator']);
    return me instanceof Response ? me : HttpResponse.json(db.appeals);
  }),
  http.post<PathParams<'id'>>(api('/appeals/:id/decision'), async ({ request, params, cookies }) => {
    const me = guard(request, cookies, ['moderator']);
    if (me instanceof Response) return me;
    const { decision, reason } = await body<{ decision?: string; reason?: string }>(request);
    if (!reasonOk(reason)) return needReason();
    const item = db.appeals.find((i) => i.id === params.id);
    if (!item) return notFound();
    if (item.removedBy === me.name) {
      return fail(403, 'same_moderator', 'Banding harus ditinjau moderator yang berbeda dari yang menghapus.');
    }
    if (decision !== 'accept' && decision !== 'reject') return fail(422, 'decision_invalid', 'Pilih keputusan.');
    db.appeals = db.appeals.filter((i) => i.id !== item.id);
    log(me, decision === 'accept' ? 'Banding diterima · konten ditampilkan lagi' : 'Banding ditolak', (item.type === 'comment' ? 'Komentar · ' : 'Laporan · ') + item.incident, reason!.trim());
    return new HttpResponse(null, { status: 204 });
  }),
  http.get(api('/comment-controls'), ({ request, cookies }) => {
    const me = guard(request, cookies, ['moderator']);
    return me instanceof Response ? me : HttpResponse.json(db.incidents);
  }),
  http.post<PathParams<'id'>>(api('/comment-controls/:id'), async ({ request, params, cookies }) => {
    const me = guard(request, cookies, ['moderator']);
    if (me instanceof Response) return me;
    const { open, reason } = await body<{ open?: boolean; reason?: string }>(request);
    if (!reasonOk(reason)) return needReason();
    const item = db.incidents.find((i) => i.id === params.id);
    if (!item) return notFound();
    db.incidents = db.incidents.map((i) => (i.id !== item.id ? i : open
      ? { ...i, open: true, closedBy: undefined, closedAt: undefined, closedReason: undefined }
      : { ...i, open: false, surge: false, closedBy: me.name, closedAt: 'Hari ini, ' + clock(), closedReason: reason!.trim() }));
    log(me, open ? 'Komentar dibuka lagi' : 'Komentar ditutup sementara (6 jam)', item.title, reason!.trim());
    return new HttpResponse(null, { status: 204 });
  }),

  // ---------------- Petugas instansi: mungkin terkait, sengketa kategori (kategori + wilayah) ----------------
  http.get(api('/related'), ({ request, cookies }) => {
    const me = guard(request, cookies, ['agency']);
    return me instanceof Response ? me : HttpResponse.json(scoped(me, db.related, relatedInScope, relatedCategoryOk, (r) => r.category, () => undefined));
  }),
  http.post<PathParams<'id'>>(api('/related/:id/decision'), async ({ request, params, cookies }) => {
    const me = guard(request, cookies, ['agency']);
    if (me instanceof Response) return me;
    const { decision, reason } = await body<{ decision?: string; reason?: string }>(request);
    if (!reasonOk(reason)) return needReason();
    const item = db.related.find((i) => i.id === params.id);
    if (!item) return notFound();
    if (!relatedInScope(me, item)) return fail(403, 'out_of_scope', 'Di luar kategori atau wilayah kewenanganmu.');
    if (decision !== 'merge' && decision !== 'keep') return fail(422, 'decision_invalid', 'Pilih keputusan.');
    db.related = db.related.filter((i) => i.id !== item.id);
    log(me, decision === 'merge' ? 'Laporan digabung manual' : 'Laporan dibiarkan terpisah', item.place + ' → ' + item.incident, reason!.trim());
    return new HttpResponse(null, { status: 204 });
  }),
  http.get(api('/disputes'), ({ request, cookies }) => {
    const me = guard(request, cookies, ['agency']);
    if (me instanceof Response) return me;
    const res = scoped(me, db.disputes, disputeInScope, disputeCategoryOk, (d) => d.canonical, (d) => d.handledBy);
    return HttpResponse.json({ ...res, items: res.items.map(({ handledBy: _h, ...d }) => d) });
  }),
  http.post<PathParams<'id'>>(api('/disputes/:id/decision'), async ({ request, params, cookies }) => {
    const me = guard(request, cookies, ['agency']);
    if (me instanceof Response) return me;
    const { decision, reason } = await body<{ decision?: string; reason?: string }>(request);
    if (!reasonOk(reason)) return needReason();
    const item = db.disputes.find((i) => i.id === params.id);
    if (!item) return notFound();
    if (!disputeInScope(me, item)) return fail(403, 'out_of_scope', 'Di luar kategori atau wilayah kewenanganmu.');
    if (decision !== 'keep' && decision !== 'change') return fail(422, 'decision_invalid', 'Pilih keputusan.');
    db.disputes = db.disputes.filter((i) => i.id !== item.id);
    log(me, decision === 'keep' ? 'Kategori ' + ADMIN_CAT[item.canonical] + ' dipertahankan' : 'Kategori kanonik ' + ADMIN_CAT[item.canonical] + ' → ' + ADMIN_CAT[item.suggested], item.subject, reason!.trim());
    return new HttpResponse(null, { status: 204 });
  }),

  // ---------------- Admin akun: pengajuan akun instansi ----------------
  http.get(api('/applications'), ({ request, cookies }) => {
    const me = guard(request, cookies, ['admin']);
    return me instanceof Response ? me : HttpResponse.json(db.applications.map(({ applicantPhone: _p, ...a }) => a));
  }),
  http.post<PathParams<'id'>>(api('/applications/:id/document-check'), ({ request, params, cookies }) => {
    const me = guard(request, cookies, ['admin']);
    if (me instanceof Response) return me;
    const app = db.applications.find((a) => a.id === params.id);
    if (!app) return notFound();
    app.documentCheckedBy = me.name;
    return new HttpResponse(null, { status: 204 });
  }),
  http.post<PathParams<'id'>>(api('/applications/:id/phone-check'), async ({ request, params, cookies }) => {
    const me = guard(request, cookies, ['admin']);
    if (me instanceof Response) return me;
    const app = db.applications.find((a) => a.id === params.id);
    if (!app) return notFound();
    const c = await body<{ number?: string; source?: string; result?: string }>(request);
    const number = (c.number ?? '').trim(), source = (c.source ?? '').trim(), result = (c.result ?? '').trim();
    if (number.replace(/\D/g, '').length < 6 || source.length < 4 || result.length < 4) {
      return fail(422, 'phone_check_incomplete', 'Isi nomor, sumber, dan hasil konfirmasi.');
    }
    // accounts.jsx: "Ambil nomor dari sumber publik … Jangan pakai nomor dari pemohon."
    if (normalizePhone(number) === normalizePhone(app.applicantPhone)) {
      return fail(422, 'phone_from_applicant', 'Jangan pakai nomor dari pemohon.');
    }
    app.phoneCheck = { number, source, result, by: me.name, at: 'Hari ini, ' + clock() };
    return new HttpResponse(null, { status: 204 });
  }),
  http.post<PathParams<'id'>>(api('/applications/:id/approve'), async ({ request, params, cookies }) => {
    const me = guard(request, cookies, ['admin']);
    if (me instanceof Response) return me;
    const { reason } = await body<{ reason?: string }>(request);
    if (!reasonOk(reason)) return needReason();
    const app = db.applications.find((a) => a.id === params.id);
    if (!app) return notFound();
    if (app.approvals.some((a) => a.by === me.name)) {
      return fail(409, 'same_admin', 'Kamu sudah menyetujui. Persetujuan kedua harus dari admin lain.');
    }
    if (!app.documentCheckedBy && !app.phoneCheck) return fail(422, 'document_check_required', 'Periksa dokumen dulu.');
    if (!app.phoneCheck) return fail(422, 'phone_check_required', 'Konfirmasi lewat nomor resmi dulu.');
    const second = app.approvals.length >= 1;
    const target = 'Pengajuan ' + app.agency + ' · ' + app.applicant;
    if (second) db.applications = db.applications.filter((a) => a.id !== app.id);
    else app.approvals.push({ by: me.name, at: 'Hari ini, ' + clock() });
    log(me, second ? 'Persetujuan 2 dari 2 · akun aktif' : 'Persetujuan 1 dari 2', target, reason!.trim());
    return HttpResponse.json({ status: second ? 'approved' : 'pending_second_approval' });
  }),
  http.post<PathParams<'id'>>(api('/applications/:id/reject'), async ({ request, params, cookies }) => {
    const me = guard(request, cookies, ['admin']);
    if (me instanceof Response) return me;
    const { reason } = await body<{ reason?: string }>(request);
    if (!reasonOk(reason)) return needReason();
    const app = db.applications.find((a) => a.id === params.id);
    if (!app) return notFound();
    db.applications = db.applications.filter((a) => a.id !== app.id);
    log(me, 'Pengajuan ditolak', 'Pengajuan ' + app.agency + ' · ' + app.applicant, reason!.trim());
    return new HttpResponse(null, { status: 204 });
  }),

  // ---------------- Log audit: baca saja ----------------
  http.get(api('/audit'), ({ request, cookies }) => {
    const me = guard(request, cookies, ['moderator', 'agency', 'admin']);
    if (me instanceof Response) return me;
    // audit-log.jsx: aksi admin akun tidak terlihat dari peran petugas instansi.
    return HttpResponse.json(me.role === 'agency' ? db.audit.filter((e) => e.actorType !== 'admin') : db.audit);
  }),
  ...(['put', 'patch', 'delete', 'post'] as const).flatMap((m) => [
    http[m](api('/audit'), () => fail(405, 'audit_immutable', 'Log audit tidak bisa diubah atau dihapus.')),
    http[m](api('/audit/:id'), () => fail(405, 'audit_immutable', 'Log audit tidak bisa diubah atau dihapus.')),
  ]),
];
