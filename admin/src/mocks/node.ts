import { setupServer } from 'msw/node';
import { handlers } from './handlers';

/** Uji (Vitest): server MSW Node dengan handler yang sama dengan browser. */
export const server = setupServer(...handlers);
