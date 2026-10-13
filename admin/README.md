# SIGAP RI — Panel moderasi (web)

React 18 + TypeScript + Vite. Sumber tampilan: `design/ui_kits/admin/` (read-only); token & font dari `design/styles.css`
yang diimpor apa adanya. Komponen design system yang dipakai panel di-port ke TSX di `src/ds/` dan dijaga identik dengan
JSX aslinya oleh `src/ds/parity.test.tsx`.

## Menjalankan

```bash
npm install
npm run dev        # http://localhost:5173
npm run check      # kata terlarang + ESLint + typecheck + Vitest + build
```

Tanpa `.env.local`, panel berjalan dalam **mode mock**: MSW (`src/mocks/`) menjawab `/api/*` dengan data dari
`design/ui_kits/admin/data.js` yang dinormalisasi oleh `tools/fixtures/admin.mjs` (`npm run fixtures`).

### Akun uji (mode mock saja)
Daftar akun juga tampil di bawah kartu Masuk saat mode mock. Kata sandi uji ada di `src/mocks/accounts.ts`; kode
autentikator: 6 digit apa pun, `000000` = kode salah.

| Akun | Peran | Bagian |
|---|---|---|
| sari.wulandari@sigap.id | Moderator konten (penghapus banding `p1`) | Antrean konten, Banding, Kontrol komentar, Log audit |
| yoga.pratama@sigap.id | Moderator konten (penghapus banding `p2`) | sama |
| andi.pratama@bpbd.jakarta.go.id | Petugas BPBD DKI Jakarta · Banjir, Longsor, Lainnya · Jakarta Timur & Jakarta Pusat | Mungkin terkait, Sengketa kategori, Log audit |
| dewi.lestari@sigap.id | Admin akun | Akun instansi, Log audit |
| budi.santika@sigap.id | Admin akun (sudah menyetujui pengajuan Dishub) | sama |

### Mode Supabase (prod)
Salin `.env.example` ke `.env.local` (tidak di-commit) dan isi URL proyek + anon/publishable key — **jangan pernah**
service_role. Masuk: email + kata sandi, lalu TOTP (AAL2). Data & keputusan lewat RPC panel di
`supabase/migrations/0001_proposal.sql` §8 (`panel_*`, `moderation_decide`, `appeal_decide`, `comments_toggle`,
`related_decide`, `dispute_decide`, `application_*`). Akun panel dibuat admin (tabel `panel_members`), bukan daftar sendiri.

## Aturan yang ditegakkan (server mock = RPC usulan) dan diuji
| Aturan | Uji |
|---|---|
| Peran dari sesi; tiap peran hanya melihat & memanggil bagiannya (403) | `src/roles.test.tsx` |
| Setiap keputusan wajib alasan ≥ 5 karakter (422) dan menulis entri log audit | `src/rules.test.tsx` |
| Log audit tidak bisa diubah/dihapus (405), tanpa kontrol ubah di panel | `src/rules.test.tsx` |
| Banding ditinjau moderator yang berbeda dari yang menghapus (403) | `src/rules.test.tsx` |
| Akun instansi aktif setelah dua admin berbeda menyetujui (409 untuk admin yang sama) | `src/rules.test.tsx` |
| Nomor konfirmasi dari sumber publik, bukan nomor pemohon (422) | `src/rules.test.tsx` |
| Petugas dibatasi kategori + wilayah (antrean disaring, keputusan di luar kewenangan 403) | `src/rules.test.tsx` |
| Buka/tutup komentar wajib alasan | `src/rules.test.tsx` |
| Teks ≥ 12 px, target ≥ 48 px, tanpa warna hardcode di luar `src/ds/` | `src/designRules.test.tsx` |
| Tata letak menumpuk < 1180 px (sidebar < 860 px) | `src/layout.test.ts` + cek browser |
| Port TSX identik dengan komponen JSX design | `src/ds/parity.test.tsx` |
| Kata terlarang (pola `config/banned-words.txt`) | `npm run check:words` |

Penyimpangan disengaja dari prototipe tercatat di `docs/visual-diff.md` (bagian Panel moderasi).
