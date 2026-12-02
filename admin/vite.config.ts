/// <reference types="vitest/config" />
import path from 'node:path';
import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// `@design` → design system (read-only). design/styles.css diimpor apa adanya; komponen JSX asli hanya dipakai uji
// paritas (src/ds/parity.test.tsx). React di-dedupe supaya berkas design/ (di luar admin/) memakai React yang sama.
export default defineConfig({
  plugins: [react()],
  resolve: {
    alias: { '@design': path.resolve(import.meta.dirname, '../design') },
    dedupe: ['react', 'react-dom'],
  },
  server: { fs: { allow: ['..'] } },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    css: false,
    restoreMocks: true,
    // Alur UI panel (masuk + 2FA + antrean) ±1–2,5 dtk di laptop; batas bawaan 5 dtk terlalu tipis untuk runner CI.
    testTimeout: 15_000,
  },
});
