# Prompt Claude Code — SIGAP RI

Folder ini berisi prompt siap pakai. Penjelasan lengkap dan alasannya ada di `../prompt-claude-code.md`.

## Langkah

1. Taruh seluruh proyek design system ini di repo kode sebagai folder `design/`.
2. Salin `CLAUDE.md` dari folder ini ke **root repo kode**. Claude Code membacanya otomatis di setiap sesi.
3. Buka Claude Code di root repo, lalu tempel isi file tahap satu per satu, berurutan. Satu file = satu sesi = satu PR.
4. Sebelum lanjut ke tahap berikutnya, cek bagian "Selesai jika" di akhir prompt.

| Tahap | File | Isi |
|---|---|---|
| 0 | `tahap-0-audit-dan-rencana-tanpa-kode.txt` | Audit dan rencana (tanpa kode) |
| 1 | `tahap-1-fondasi-tema.txt` | Fondasi tema |
| 2 | `tahap-2-komponen.txt` | Komponen |
| 3 | `tahap-3-data-mock-dan-outbox-offline.txt` | Data, mock, dan outbox offline |
| 4 | `tahap-4-layar-beranda-peta-feed-detail.txt` | Layar: Beranda, peta, feed, detail |
| 5 | `tahap-5-layar-membuat-laporan-dan-laporan-saya.txt` | Layar: membuat laporan dan Laporan Saya |
| 6 | `tahap-6-layar-onboarding-izin-area-pantau-notifikasi-profil-petugas.txt` | Layar: onboarding, izin, Area Pantau, notifikasi, profil, petugas |
| 7 | `tahap-7-panel-moderasi-web.txt` | Panel moderasi web |
| 8 | `tahap-8-pemeriksaan-akhir.txt` | Pemeriksaan akhir |

Stack di `CLAUDE.md` (Kotlin + Compose untuk Android, React + TypeScript + Vite untuk panel admin) adalah default. Ganti di bagian "Stack" kalau tim memilih lain.
