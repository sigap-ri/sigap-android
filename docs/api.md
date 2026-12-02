# API SIGAP RI — pindah ke repo backend

Sejak 2026-10-18 (CLAUDE.md » Keputusan tambahan #26) kontrak API **dimiliki repo backend `SIGAPRI_BE`**:

| File di repo backend | Isi |
|---|---|
| `openapi.yaml` | Kontrak 67 endpoint — sumber kebenaran bentuk request/respons |
| `docs/api.md` | Penjelasan untuk tim (nomor bagian sama dengan rujukan lama "docs/api.md §…"): §1 aturan umum & arti status HTTP, §3 endpoint Android (V1–V44), §4 endpoint panel (P1–P22), §6 kode error, §7 penyesuaian dari rencana, §8 asumsi server, §9 keputusan default, §10 celah tersisa |
| `docs/setup.md` | Menjalankan backend lokal, menyambungkan Android/panel, produksi |

Ringkas untuk tim frontend:
- `/v1` = aplikasi Android, JSON **snake_case** (`SigapJson`); `/api` = panel, JSON **camelCase** (`admin/src/api/types.ts`).
- Error selalu `{ "code", "message" }`. 4xx (kecuali 401/408/429) = ditolak permanen; 401/408/429/5xx = dicoba ulang
  (aturan di satu tempat: `android/app/src/prod/.../net/HttpFailures.kt`).
- Perubahan kontrak mengikuti alur di `docs/koordinasi-fe-be.md`.
