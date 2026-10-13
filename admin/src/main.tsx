import '@design/styles.css';
import './styles/admin.css';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { App } from './App';
import type { AdminApi } from './api/AdminApi';
import { createHttpApi } from './api/httpApi';
import type { MockLogin } from './pages/MockAccounts';

/**
 * Mode ditentukan .env.local: VITE_SUPABASE_URL + VITE_SUPABASE_ANON_KEY terisi → Supabase (prod); kosong → mock (MSW,
 * data design). Kode & data mock dimuat dinamis sehingga tidak ikut bundel prod.
 */
async function boot() {
  const url = import.meta.env.VITE_SUPABASE_URL as string | undefined;
  const key = import.meta.env.VITE_SUPABASE_ANON_KEY as string | undefined;
  let api: AdminApi;
  let mock: MockLogin | undefined;
  if (url && key) {
    const { createSupabaseApi } = await import('./api/supabaseApi');
    api = createSupabaseApi(url, key);
  } else {
    const [{ worker }, { db }, { MOCK_PASSWORD }] = await Promise.all([import('./mocks/browser'), import('./mocks/db'), import('./mocks/accounts')]);
    await worker.start({ onUnhandledRequest: 'bypass', quiet: true });
    api = createHttpApi();
    mock = { accounts: db.accounts.map(a => ({ email: a.email, name: a.name, title: a.title, org: a.org })), password: MOCK_PASSWORD };
  }
  createRoot(document.getElementById('root')!).render(
    <StrictMode>
      <App api={api} mock={mock} />
    </StrictMode>,
  );
}

boot();
