# SIGAP RI — Panel moderasi (web)

Panel desktop untuk tim SIGAP RI dan petugas instansi. Memakai token dan komponen design system yang sama dengan aplikasi Android; tata letaknya cair (sidebar + daftar + panel detail, menumpuk di bawah 1180 px).

| File | Isi |
|---|---|
| `index.html` | Entry point, `body[data-sigap-board="admin"]` |
| `shell.jsx` | Sidebar per peran, header halaman, `Pill`, `QueueRow`, `Panel`, `DecisionForm` (keputusan + alasan wajib), `SplitView` |
| `content-queue.jsx` | Antrean konten — diurutkan menurut risiko, tenggat 2×24 jam kerja, keragaman pelapor, tanda pelaporan terkoordinasi |
| `agency-queues.jsx` | Mungkin terkait (3 aturan pencocokan + jarak dari titik pusat) dan Sengketa kategori (pilihan pelapor / kanonik / usulan) |
| `accounts.jsx` | Pengajuan akun instansi — email dinas, dokumen, konfirmasi lewat nomor resmi dari sumber publik, persetujuan dua admin berbeda |
| `controls.jsx` | Masuk + 2FA (autentikator, tanpa SMS), Banding (peninjau harus berbeda dari penghapus), Kontrol komentar per kejadian (tutup 6 jam saat lonjakan) |
| `audit-log.jsx` | Log audit semua aktor, termasuk Sistem; tidak bisa diubah |
| `app.jsx` | State bersama: setiap keputusan di antrean langsung tercatat di Log audit |
| `data.js` | Data contoh Jakarta |

## Peran
- **Moderator konten** — Antrean konten, Banding, Kontrol komentar, Log audit.
- **Petugas instansi** (BPBD DKI Jakarta) — Mungkin terkait dan Sengketa kategori, dibatasi kategori + wilayah kewenangan; Log audit tanpa aksi admin akun.
- **Admin akun** — Akun instansi, Log audit.

Pengalih "Lihat sebagai" di sidebar hanya untuk prototipe; di produksi peran berasal dari akun.

## Belum dibuat
Pengaturan pemetaan kewenangan instansi (kategori × wilayah) dan manajemen akun panel (tambah moderator, reset 2FA).
