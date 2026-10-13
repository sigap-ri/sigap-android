import { createContext, useCallback, useContext, useEffect, useState } from 'react';
import type { AdminApi } from './api/AdminApi';
import type { AppealItem, Application, AuditEntry, CommentControl, ContentItem, DisputeItem, Me, RelatedItem, Scoped, Section } from './api/types';
import { Snackbar } from './ds';
import { AccountsQueue } from './pages/AccountsQueue';
import { AdminLogin } from './pages/AdminLogin';
import type { MockLogin } from './pages/MockAccounts';
import { AppealsQueue } from './pages/AppealsQueue';
import { AuditLog } from './pages/AuditLog';
import { CommentControls } from './pages/CommentControls';
import { ContentQueue } from './pages/ContentQueue';
import { DisputesQueue, RelatedQueue } from './pages/AgencyQueues';
import { AdminSidebar } from './shell/Shell';

const ApiContext = createContext<AdminApi | null>(null);
export const useApi = () => {
  const api = useContext(ApiContext);
  if (!api) throw new Error('ApiContext belum dipasang');
  return api;
};

/** Data panel milik peran yang masuk (app.jsx: state bersama, setiap keputusan langsung tercatat di Log audit). */
export interface PanelData {
  content: ContentItem[];
  appeals: AppealItem[];
  controls: CommentControl[];
  related: Scoped<RelatedItem>;
  disputes: Scoped<DisputeItem>;
  applications: Application[];
  audit: AuditEntry[];
}
const EMPTY_SCOPED = { items: [], outOfScope: { category: [], region: 0 } };
const EMPTY: PanelData = { content: [], appeals: [], controls: [], related: EMPTY_SCOPED, disputes: EMPTY_SCOPED, applications: [], audit: [] };

async function load(api: AdminApi, me: Me): Promise<PanelData> {
  const has = (s: Section) => me.sections.includes(s);
  const [content, appeals, controls, related, disputes, applications, audit] = await Promise.all([
    has('content') ? api.content() : [],
    has('appeals') ? api.appeals() : [],
    has('controls') ? api.commentControls() : [],
    has('related') ? api.related() : EMPTY_SCOPED,
    has('disputes') ? api.disputes() : EMPTY_SCOPED,
    has('accounts') ? api.applications() : [],
    has('audit') ? api.audit() : [],
  ]);
  return { content, appeals, controls, related, disputes, applications, audit };
}

export function App({ api, mock }: { api: AdminApi; mock?: MockLogin }) {
  const [me, setMe] = useState<Me | null>(null);
  const [restoring, setRestoring] = useState(true);
  const [section, setSection] = useState<Section | null>(null);
  const [data, setData] = useState<PanelData>(EMPTY);
  const [toast, setToast] = useState<string | null>(null);

  useEffect(() => {
    let alive = true;
    api.restore().then(m => { if (alive) { setMe(m); setSection(m?.sections[0] ?? null); } }).finally(() => alive && setRestoring(false));
    return () => { alive = false; };
  }, [api]);

  const reload = useCallback(async () => {
    if (me) setData(await load(api, me));
  }, [api, me]);

  useEffect(() => { reload().catch(() => setToast('Data belum bisa dimuat. Coba lagi.')); }, [reload]);

  useEffect(() => {
    if (!toast) return;
    const t = setTimeout(() => setToast(null), 3200);
    return () => clearTimeout(t);
  }, [toast]);

  /** Setelah keputusan: muat ulang antrean + log (entri baru dari server), lalu tampilkan konfirmasi. */
  const decided = useCallback(async (message: string) => {
    await reload();
    setToast(message);
  }, [reload]);

  const signOut = async () => {
    await api.signOut();
    setMe(null);
    setSection(null);
    setData(EMPTY);
  };

  if (restoring) return null;
  if (!me || !section) return <AdminLogin api={api} mock={mock} onDone={m => { setMe(m); setSection(m.sections[0]); }} />;

  const counts: Partial<Record<Section, number>> = {
    appeals: data.appeals.length,
    controls: data.controls.filter(i => i.surge && i.open).length,
    content: data.content.length,
    related: data.related.items.length,
    disputes: data.disputes.items.length,
    accounts: data.applications.length,
  };

  let page;
  if (section === 'appeals') page = <AppealsQueue key="p" items={data.appeals} me={me} onDecided={decided} onToast={setToast} />;
  else if (section === 'controls') page = <CommentControls key="k" items={data.controls} onDecided={decided} onToast={setToast} />;
  else if (section === 'content') page = <ContentQueue key="c" items={data.content} onDecided={decided} onToast={setToast} />;
  else if (section === 'related') page = <RelatedQueue key="r" data={data.related} me={me} onDecided={decided} onToast={setToast} />;
  else if (section === 'disputes') page = <DisputesQueue key="d" data={data.disputes} me={me} onDecided={decided} onToast={setToast} />;
  else if (section === 'accounts') page = <AccountsQueue key="a" items={data.applications} me={me} onDecided={decided} onToast={setToast} onChanged={reload} />;
  else page = <AuditLog key={'l' + me.role} entries={data.audit} me={me} onToast={setToast} />;

  return (
    <ApiContext.Provider value={api}>
      <div className="adm-root">
        <AdminSidebar me={me} section={section} counts={counts} onSection={setSection} onSignOut={signOut} />
        <main className="adm-main" style={{ minWidth: 0 }}>{page}</main>
        {toast ? <div style={{ position: 'fixed', left: '50%', bottom: 24, transform: 'translateX(-50%)', width: 'min(460px, calc(100vw - 32px))', zIndex: 30 }}><Snackbar message={toast} /></div> : null}
      </div>
    </ApiContext.Provider>
  );
}
