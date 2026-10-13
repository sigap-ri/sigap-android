Empty/error message with optional actions. Always say what happened and what the user can still do.

```jsx
<EmptyState title="Tidak ada kejadian di sekitarmu" body="Dalam 2 km dari Kampung Melayu belum ada laporan aktif." secondaryLabel="Lihat Riwayat" />
<EmptyState variant="error" title="Gagal memuat kejadian" primaryLabel="Coba lagi" />
<EmptyState layout="inline" icon="account_balance" title="Belum ada informasi resmi" />
```
