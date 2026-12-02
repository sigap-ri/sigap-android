import '@design/styles.css';
import './styles/admin.css';
import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { App } from './App';
import { createHttpApi } from './api/httpApi';
import type { MockLogin } from './pages/MockAccounts';

/** `npm run dev:backend`: panel tersambung ke backend lokal (`npm run dev` di repo SIGAPRI_BE). */
const LOCAL_BACKEND = 'http://localhost:3000';

/**
 * Mode: VITE_API_URL (.env.local) terisi → backend NestJS (produksi/staging); `--mode backend` → backend lokal;
 * selain itu mode mock (MSW meniru `/api` dengan data design) — HANYA saat pengembangan. Cabang mock dijaga
 * `import.meta.env.DEV`, jadi kode & data mock (termasuk kata sandi uji) tidak ikut bundel produksi sama sekali.
 */
async function boot() {
  const root = createRoot(document.getElementById('root')!);
  const apiUrl = (import.meta.env.VITE_API_URL as string | undefined) || (import.meta.env.MODE === 'backend' ? LOCAL_BACKEND : undefined);
  if (!apiUrl && !import.meta.env.DEV) {
    // Build produksi tanpa VITE_API_URL: berhenti di sini, tidak pernah jatuh diam-diam ke data tiruan.
    // Bukan dari design — layar konfigurasi untuk tim, tidak pernah dilihat pengguna bila deploy benar.
    root.render(
      <main style={{ padding: 'var(--space-6)', font: 'var(--type-body-m)', color: 'var(--ink-1)' }}>
        Panel belum dikonfigurasi: VITE_API_URL kosong saat build. Lihat admin/README.md.
      </main>,
    );
    return;
  }
  let mock: MockLogin | undefined;
  if (import.meta.env.DEV && !apiUrl) {
    const [{ worker }, { db }, { MOCK_PASSWORD }] = await Promise.all([import('./mocks/browser'), import('./mocks/db'), import('./mocks/accounts')]);
    await worker.start({ onUnhandledRequest: 'bypass', quiet: true });
    mock = { accounts: db.accounts.map(a => ({ email: a.email, name: a.name, title: a.title, org: a.org })), password: MOCK_PASSWORD };
  }
  const api = apiUrl ? createHttpApi(apiUrl.replace(/\/$/, ''), { files: true }) : createHttpApi();
  root.render(
    <StrictMode>
      <App api={api} mock={mock} />
    </StrictMode>,
  );
}

boot();
