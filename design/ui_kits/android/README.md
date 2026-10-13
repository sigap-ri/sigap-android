# SIGAP RI — Android UI kit

**Mulai dari `index.html`** — prototipe lengkap: satu frame 360×800, semua 60 layar tersusun per alur di rail kiri, bisa ditelusuri berurutan lewat Sebelumnya/Berikutnya, plus tombol mode gelap dan ukuran tampilan 130%. Papan artboard per tahap (`tahap-1.html` … `tahap-6.html`) tetap ada untuk melihat banyak layar berdampingan.

| File | Isi |
|---|---|
| `index.html` | Prototipe lengkap (entry point) |
| `prototype.jsx` | Daftar alur + router semua layar |
| `prototype-shell.jsx` | Rangka halaman: rail indeks, frame, navigasi berurutan |
| `tahap-1.html` … `tahap-7.html` | Papan artboard per tahap |

## Tahap 1 — `tahap-1.html`

360×800 dp artboards composing the design-system components (`window.SIGAPRIDesignSystem_796cd8`). No fake status bar.

| File | Screen |
|---|---|
| `index.html` | Board with all artboards; each artboard is independently interactive |
| `home-screen.jsx` | 01 Beranda Map + 02 Offline variant (`offline` prop) |
| `detail-screen.jsx` | 03 Detail Incident + 04 di luar radius (`outside`), 03b full-length (`fullLength`) |
| `still-happening.jsx` | 05 "Masih terjadi?" modal bottom sheet |
| `map-view.jsx` | Placeholder basemap (stylised SVG; replace with real tiles) + user-location dot |
| `data.js` | Realistic Jakarta Timur sample data (Kampung Melayu, Bidara Cina, Bali Mester) |

Interactions: category chips filter pins and list; "Riwayat" reveals resolved pins; tap a pin/row → detail, back arrow returns; "Saya melihat ini" / "Ikuti" toggle; sensitive tile reveals on tap; "Masih terjadi?" answers dismiss the sheet with a snackbar ("Ulangi" reopens).

## Tahap 2 — `tahap-2.html`
| File | Screen |
|---|---|
| `report-form.jsx` + `location-picker.jsx` | 06 Form Lapor (pin draggable, clamped to 150 m circle), 07 Offline (`offline`: pin locked to GPS), 06b full length |
| `report-saved.jsx` | 08 "Laporan tersimpan — akan dikirim otomatis saat ada sinyal" |
| `my-reports.jsx` | 09 Laporan Saya — ReportStatusTrack per report, UploadProgress per file (video upload animates) |
| `permissions.jsx` | 10 Izin lokasi, 11 Izin kamera — rationale screen → illustrative Android system dialog |
| `data-2.js` | Kemanggisan / Palmerah (Jakarta Barat) sample reports |
| `artboard.jsx` | Shared artboard frame (both boards) |

## Tahap 3 — `tahap-3.html`
| File | Screen |
|---|---|
| `onboarding.jsx` | 12–14 Onboarding, 15 Masuk nomor HP, 16 OTP |
| `watch-areas.jsx` | 17 Area Pantau (lingkaran di peta), 18 Ubah/Tambah area (radius live) |
| `notifications.jsx` | 19 Push (ilustrasi sistem), 20 Notifikasi; “telah digabung” → 21 Incident tujuan |
| `officer.jsx` | 22 Detail mode petugas, 23 Tulis Update Resmi, 24 Ubah status + alasan |
| `states.jsx` | 25–27 Beranda loading/kosong/error, 28–30 Detail loading/data minim/error |
| `data-3.js` | Data Tahap 3 |

Setiap papan dirender hanya jika `body[data-sigap-board]` cocok (t1/t2/t3).

## Tahap 4 — `tahap-4.html`
| File | Screen |
|---|---|
| `detail-screen.jsx` | 31 baris tindakan + riwayat perubahan + petunjuk, 32 koreksi penggabungan, 33 lapor penyalahgunaan (`initialSheet`, `tip`) |
| `officer.jsx` | 34 pisahkan laporan, 35 di luar kewenangan (`officer.scope`) |
| `home-screen.jsx` | 36 peta padat + cluster (`dense`), 37 daftar penuh (`initialSheet`) |
| `safety.jsx` | 38 "Kabari orang terdekat / Saya aman" |
| `settings.jsx` | 39 pengaturan notifikasi, 40 privasi & konten |
| `report-form.jsx` | 41 kategori Lainnya + subtipe + unggah via Wi-Fi (`startCategory`) |
| `app-4.jsx` | 42–43 mode gelap (`data-theme="dark"`), 44 ukuran tampilan 130% |
| `data-4.js` | Imbauan, riwayat perubahan, data peta padat, kontak "Saya aman", detail kebakaran |

## Tahap 5 — `tahap-5.html`
| File | Screen |
|---|---|
| `profile.jsx` | 45 Profil (tab keempat) + sheet keluar & pengajuan akun instansi |
| `history.jsx` | 46 Riwayat kejadian, filter kategori + "Laporan saya" |
| `capture.jsx` | 47 Kamera (foto/video 30 detik), 48 Penampil foto layar penuh |
| `search.jsx` | 49 Pencarian awal, 50 Hasil, 51 Tanpa hasil |
| `empty-states.jsx` | 52 Laporan Saya kosong, 53 Area Pantau kosong, 54 Notifikasi kosong |
| `permissions.jsx` | 55–56 Izin ditolak permanen (`PermissionDeniedScreen`) |
| `data-5.js` | Data profil, riwayat, pencarian, galeri |

Terhubung dari layar lama: search bar Beranda → 49, galeri Detail → 48, tile tambah media di form → 47, bottom nav → 45/46/52/53.

## Tahap 6 — `tahap-6.html`
| File | Screen |
|---|---|
| `docs.jsx` | 58 Cara SIGAP RI bekerja + shell dokumen (`DocScreen`, `DocSection`, `DocPoint`, `DocNote`, `Accordion`) |
| `rules.jsx` | 59 Aturan komunitas, 60 Kebijakan privasi |
| `agency-apply.jsx` | 61–63 Pengajuan akun instansi (`startStep`), 64 Pengajuan diperiksa |
| `data-6.js` | Naskah bantuan, aturan, privasi, dan data pengajuan |

Baris "Tentang" di Profil (45/57) kini membuka layar sebenarnya, dan sheet "Ajukan akun instansi" masuk ke formulir.

## Tahap 7 — `tahap-7.html`
| File | Screen |
|---|---|
| `feed.jsx` | 65 Beranda Feed + `HomeToggle` (Peta/Feed) |
| `home-screen.jsx` | 66 Peta dengan pengalih (`onMode`) |
| `detail-screen.jsx` | 67 Komentar (`focusComments`), 68 inkonsistensi (`inconsistency`), 69–70 penyesuaian kategori (`adjustment`, sheet `category`) |
| `my-reports.jsx` | 71 Catatan penyesuaian menempel di kartu laporan terkait |
| `data-7.js` | Data feed, komentar, teks inkonsistensi & penyesuaian |

Komentar dan Feed juga masuk ke prototipe lengkap (`index.html`) sebagai entri "Beranda Feed", "Komentar kejadian", "Laporan belum sejalan", dan "Kategori disesuaikan sistem".
