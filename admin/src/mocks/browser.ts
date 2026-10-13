import { setupWorker } from 'msw/browser';
import { handlers } from './handlers';

/** Mode mock di browser: service worker MSW (public/mockServiceWorker.js) menjawab `/api/*`. */
export const worker = setupWorker(...handlers);
