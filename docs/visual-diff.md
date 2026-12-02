# Perbedaan visual yang disengaja (visual-diff)

Perbedaan antara aplikasi Android dan design di `design/` yang **disengaja**, dengan alasan. Perbedaan yang tidak tercatat di sini dianggap bug. Keputusan rujukan: `CLAUDE.md` » Keputusan tambahan (2026-10-03).

## Tema & token (Tahap 1)
| # | Area | Design | Aplikasi | Alasan |
|---|---|---|---|---|
| V1 | Kontras mode gelap: `--text-on-inverse-muted` (#2B3B55) di atas `--surface-inverse` (#1E2A3D) | Rasio 1,28:1 (detail `OfflineBanner` gelap) | Nilai token dipakai apa adanya; tercatat sebagai kegagalan gelap yang diketahui di `ThemeRulesTest` | Mode gelap tidak memblokir (Keputusan #3). Rekomendasi ke tim design: naikkan nilai gelap token ini (mis. ke `--navy-200` versi terang) |
| V2 | Kontras mode gelap: `--on-action` di atas `--navy-900` (`--action-primary-pressed`) | 1,30:1 | Aplikasi tidak memakai `action-primary-pressed` untuk latar; state pressed = overlay 12% `currentColor` (readme » State) | Sama dengan V1 |
| V3 | State pressed | CSS `::after` overlay 12% `currentColor` | `SigapIndication` (overlay 12% `LocalContentColor`, fade 150 ms standard), ripple Material dimatikan | Padanan langsung pola sumber |
| V4 | Ukuran ikon pada skala font besar | Ikon CSS dalam px tetap | Ikon tetap `size` dp, tidak ikut fontScale | Ikon bukan teks; mencegah ikon membengkak dan mendorong tata letak |
| V5 | Elevasi | `box-shadow` CSS berlapis | `Modifier.dropShadow` per lapis dengan offset/blur/warna persis | Padanan langsung |
| V6 | Slot ColorScheme Material | – | 48 slot diisi manual dari token (`docs/frontend-plan.md` §1.1) | CLAUDE.md: jangan hitung otomatis |

## Komponen (Tahap 2)
| # | Komponen | Design | Aplikasi | Alasan |
|---|---|---|---|---|
| V7 | `Button`, `StatusChip`, `OfficialBadge`, `CategoryChip`, `TopAppBar`, `BottomNav` | Tinggi tetap (48/56, 24, 22/26, 36, 64, 80) + `nowrap` | Tinggi **minimum**; label boleh membungkus (judul top app bar maks 2 baris) | Keputusan tambahan #13, `guidelines/accessibility.html` (font 200%) |
| V8 | `ButtonRow` (baru) | Dua tombol berdampingan, label bisa terpotong (`design/uploads/pasted-*.png`) | Berdampingan bila lebar alami muat; menumpuk penuh lebar, aksi utama di atas, bila tidak | `Button.prompt.md`: "…or stack the buttons vertically" |
| V9 | `IconButton` badge, `Logo` tagline | 10 px / min 11 px | 12 sp | Minimum 12 sp (Keputusan #6) |
| V10 | `CategoryChip` terpilih | Teks `#FFFFFF` di atas navy | `on-action` (gelap di mode gelap) | Keputusan #7 — putih di atas `#7FA7E8` gagal kontras |
| V11 | `OfficerModeBar` | "… · akun instansi [kata terlarang]" | "… · akun instansi resmi" | CLAUDE.md » Penggantian copy |
| V12 | `MediaAddTile` | Default "Foto/video", "Video maks 30 detik"; ukuran tetap 104 | Default "Tambah foto", "Maks 3 foto" (copy `report-form.jsx`); 104 dp minimum, membesar pada skala font besar | Foto saja (Keputusan #2); label tidak boleh patah |
| V13 | `MapPin`, `ClusterPin` | Props `x/y` + `translate(-50%,-100%)` | Kotak 48×52 / 56 tanpa posisi; penempatan lewat `Modifier.pinTipAt` / `centerAt` | Posisi berasal dari proyeksi peta (Tahap 4) |
| V14 | `ReportStatusTrack` | Empat kolom selalu | Empat kolom; **vertikal** (titik + label per baris) bila satu kata label tidak muat di kolomnya | Skala font ≥ ±1,3 memotong kata ("Menunggu jari|ngan") |
| V15 | `IncidentFeedCard` aksi | Dua tombol berdampingan sama lebar | Menumpuk penuh lebar bila label tidak muat di setengah lebar | Skala font 2,0 memotong "Dikonfirmasi" |
| V16 | `UploadProgress`, `CommentItem` | Status/waktu satu baris dengan nama/aksi | Status/waktu turun ke baris berikut bila tidak muat (FlowRow) | Mencegah kata patah |
| V17 | `RadioOption` dengan `trailing` | Trailing di kanan | Trailing turun ke bawah label bila tidak muat | Label "Berlangsung" patah di skala 2,0 |
| V18 | `Slider` label tanda | Semua label tanda selalu tampil | Label yang akan bertabrakan disembunyikan; pertama & terakhir diutamakan | Tumpang tindih di skala font besar |
| V19 | `BottomNav` label | Ikut skala font penuh | Skala label dibatasi 1,3 (`NAV_LABEL_MAX_FONT_SCALE`) | Empat label di kolom 90 dp tidak muat utuh di atas 1,3 ("Beranda" 24 sp > 86 dp); TalkBack tetap membaca label penuh |
| V20 | `MediaTile` konten sensitif | Keterangan penuh di ubin tetap | Pada skala font besar keterangan diklip elipsis; contentDescription memuat teks penuh | Ubin berukuran tetap dalam grid |
| V21 | `ReportItem`/`CommentItem` avatar | 36/32 tetap | Minimum 36/32, membesar mengikuti inisial | Inisial tidak boleh terpotong di skala 2,0 |
| V22 | `BottomSheet` modal | Elemen absolut di dalam frame | `ModalBottomSheetHost` di dalam layout layar (scrim + sheet), tombol kembali = tutup | Sama seperti prototipe; memudahkan screenshot & a11y test |
| V23 | Glyph "Berlangsung" | `icon-live.png` + CSS mask | Vector `ic_live` (IoU 0,962 terhadap PNG) di-tint warna teks | Tajam di semua densitas |
| V24 | State pressed `CategoryChip` | Tidak ada overlay | Overlay 12% di pil 36 dp | Prompt Tahap 2: semua state pressed memakai state layer 12% |

## Data & mock (Tahap 3)
| # | Area | Design | Aplikasi | Alasan |
|---|---|---|---|---|
| V25 | Menu debug (`DebugMenuScreen`, hanya varian `mock`) | Tidak ada di design | Layar alat pengembang: simulator jaringan Online / Offline / Putus-sambung / Lambat, dibangun dari komponen DS (`TopAppBar`, `RadioOption`). Dibuka dari Profil (Tahap 6) dan deep link `sigapri://debug`; tidak ada di varian `prod` | Kebutuhan uji offline-first (prompt Tahap 3); bukan layar warga |

## Beranda, peta, feed, detail (Tahap 4)
| # | Area | Design | Aplikasi | Alasan |
|---|---|---|---|---|
| V26 | Peta | Ilustrasi SVG (`MapCanvas`), label 9–9,5 px Plus Jakarta Sans | MapLibre + tile OpenFreeMap, style positron yang warnanya diganti token `map-*` (`tools/map-style/gen-styles.mjs`; varian gelap & offline grayscale 0,8 + opacity 0,7). Label peta memakai Noto Sans dari server glyph OpenFreeMap. Atribusi/logo bawaan MapLibre dimatikan; "© OpenStreetMap" milik design selalu tampil | Prompt Tahap 4 (MapLibre + OpenFreeMap). Glyph Plus Jakarta Sans tidak tersedia di server tile (frontend-plan Q7). Atribusi cukup "© OpenStreetMap" dan font Noto disetujui pemilik proyek (2026-10-11) |
| V27 | Beranda — error | Sheet setinggi 316 dp, isi di tengah | Sheet dibuka penuh, isi dari atas | Pada 316 dp "Darurat jiwa? Hubungi 112" terdorong keluar area terlihat; nomor darurat harus selalu terlihat |
| V28 | Beranda — kosong | Layar keadaan tanpa pengalih Peta/Feed, sheet 232 dp | Beranda biasa (dengan pengalih), sheet setengah | Keadaan kosong berasal dari data di Beranda yang sama; pengguna tetap bisa beralih ke Feed. Memuat & error mengikuti prototipe (tanpa pengalih; memuat 232 dp) |
| V29 | Detail — offline | Tidak ada varian | `OfflineBanner` di bawah app bar; "Saya melihat ini", "Ikuti", "Membantu", dan kolom komentar nonaktif; isi tersimpan tetap tampil | Aksi ini butuh server (konfirmasi dicek ≤ 500 m saat itu). Antre offline untuk konfirmasi = pertanyaan terbuka Q-T4-1 |
| V30 | Detail — app bar | Aksi "Bagikan" + "Lainnya" (`more_vert`) | Hanya "Bagikan" (share intent judul + area) | Isi menu "Lainnya" tidak didefinisikan di design (Q-T4-3); tombol tanpa fungsi tidak ditampilkan |
| V31 | Detail — laporan warga | Tombol "Lihat semua N laporan" | Tidak ditampilkan | Tidak ada layar/endpoint daftar semua laporan (api-gaps G20) |
| V32 | Detail — lokasi tidak diketahui | Selalu ada baris jarak | Baris jarak disembunyikan; hanya tombol "Ikuti" | Tanpa izin/fix lokasi, jarak tidak bisa dihitung dan konfirmasi tidak boleh aktif |
| V33 | Detail — copy | "Foto & video", "Belum ada foto atau video", toast penyalahgunaan "1×24 jam" | "Foto", "Belum ada foto", "2×24 jam kerja" | Keputusan tambahan, resolusi #2 (foto saja) dan #1 (SLA 2×24 jam kerja) |
| V34 | Penampil foto | Gambar contoh bergaris | Placeholder bergaris prototipe; "Simpan ke galeri" nonaktif; bendera membuka sheet "Laporkan penyalahgunaan" untuk foto itu | URL foto publik belum ada (api-gaps G15) |
| V35 | "Kabari orang terdekat" | Kepala "Banjir · Jl. Bidara Raya (400 m dari Rumah)" | "{Kategori} · {jalan} ({jarak} darimu)" dari kejadian Berlangsung terdekat ≤ 2 km | Data nyata; jarak ke Area Pantau "Rumah" baru tersedia di Tahap 6 |
| V36 | "Masih terjadi?" | Kejadian 120 m | Kejadian dari route; "Tidak tahu"/tutup tidak mengirim jawaban | Prototipe `choose(null)`; pemicu dari server (api-gaps G21) |
| V37 | Tab lain, lonceng, FAB "Lapor" | Layar masing-masing | Layar sementara (judul saja) | Dibangun di Tahap 5–6 |
| V38 | Pencarian — pilih hasil | Selalu membuka Detail | Hasil dengan kejadian berlangsung → Detail; lainnya → kembali ke peta dan memusatkan ke tempat itu; "Sekitarku" → peta di lokasi pengguna; "Area Pantau" → tab Area Pantau | Jalan/kelurahan bukan kejadian (Q-T4-2, api-gaps G18) |
| V39 | Placeholder bilah cari | Satu baris | Satu baris dengan ellipsis pada skala font besar (teks lengkap tetap dibaca TalkBack) | Bilah cari bertinggi tetap 56 dp; teks terpotong di skala 1,3 |
| V40 | Tombol "Kirim “Saya aman” ke N kontak" | Label maks. 2 baris (guidelines/accessibility.html) | Boleh 3 baris (`Button(maxLines = 3)`) | Copy design terlalu panjang untuk 2 baris pada skala font 200% di lebar 360 dp; teks tidak boleh dipotong |
| V41 | Baris berdampingan pada skala font besar (`SectionHead` keterangan "4 catatan", baris "Ada kejadian di areamu · Kabari keluarga", kepala Detail kategori + status, tab urutan komentar, tombol keadaan kosong) | Selalu satu baris | Elemen samping turun ke baris berikut bila tidak muat (`AdaptiveRow`, `FlowRow`) | Mencegah kata patah di tengah ("Terba|ru") pada skala 2,0 — ditemukan audit |
| V42 | Ikon aplikasi | `design/assets/app-icon.svg` | Adaptive icon (latar navy + glyph logo di zona aman 66 dp), juga monokrom untuk ikon bertema | Sumber yang sama; format Android |

## Membuat laporan & Laporan Saya (Tahap 5)
| # | Area | Design | Aplikasi | Alasan |
|---|---|---|---|---|
| V43 | Form, kamera, izin kamera — copy video | "Foto/video", "Video maks 30 detik", "Merekam video 30 detik", tombol mode video | Foto saja, maks 3; tanpa mode video | Keputusan tambahan #2. Komponen tetap menyimpan dukungan `kind = video` untuk fase 2 |
| V44 | Form — lokasi belum diketahui (izin ditolak / belum ada fix) | Tidak ada varian | Mode manual: peta bisa digeser, pin di tengah, tanpa chip akurasi; catatan "Tanpa izin lokasi, titik kejadian harus kamu pilih sendiri di peta dan indikator akurasi tidak tersedia." | Copy dari permissions.jsx (`denied-location`); laporan tetap bisa dibuat tanpa izin lokasi |
| V45 | Form — alamat titik | Selalu nama jalan + kelurahan | Nama jalan dari geocoder saat online; koordinat "-6,1912, 106,7879" bila alamat belum ada (offline / geocoder gagal); alamat dilengkapi dari server setelah terkirim | api-gaps G5 |

## Onboarding, Area Pantau, notifikasi, profil, petugas, dokumen (Tahap 6)
| # | Area | Design | Aplikasi | Alasan |
|---|---|---|---|---|
| V46 | Onboarding — panel ilustrasi | Kartu ilustrasi berbayangan; teks ilustrasi ikut skala font | Kartu ber-border 1 dp tanpa bayangan; panel diperlakukan sebagai gambar: tidak ikut skala font dan tidak dibacakan TalkBack | CLAUDE.md: bayangan hanya untuk elemen di atas peta. Judul + isi halaman membawa informasinya; pada skala 2,0 teks di dalam ilustrasi berukuran tetap terpotong |
| V47 | Push notification (`push`) | `PushShade` — ilustrasi tirai notifikasi dengan status bar | Notifikasi sistem Android sungguhan (kanal "Notifikasi", aksi "Lihat di peta" / "Atur area"); isi diuji `PushNotifierTest`, bukan screenshot | CLAUDE.md: tanpa status bar palsu. Isi hanya fakta mekanis / kutipan resmi |
| V48 | Notifikasi kosong — tombol "Atur Area Pantau" | Membuka Pengaturan notifikasi | Membuka Area Pantau | Label tombol menyebut Area Pantau; pengaturan tetap terjangkau dari ikon di app bar |
| V49 | Detail mode petugas — "Tinjau laporan" pada penanda laporan belum sejalan | Tidak tersambung | Membuka sheet "Pisahkan laporan" | Aksi petugas yang relevan untuk laporan yang tidak sejalan |
| V50 | Detail mode petugas — di luar kewenangan kategori | Tombol "Pisahkan laporan" tetap tampil | Disembunyikan; server menolak (`out_of_scope`) | Copy design: "… di luar kewenangan … Kamu masih bisa menulis update resmi" — hanya update; memisahkan laporan mengubah struktur kejadian seperti ubah status |
| V51 | Detail mode petugas — di luar wilayah | Hanya kasus kategori | Kalimat versi wilayah (ASUMSI, pola kalimat kategori) | Damkar Jakarta Timur berwenang untuk kebakaran di Jakarta Timur saja |
| V52 | Riwayat kejadian — ikon kalender | Ikon tanpa layar tujuan | Dialog pilih rentang tanggal (Material 3 DateRangePicker bertoken SIGAP) + chip rentang aktif yang bisa dihapus | Ikon tanpa fungsi tidak ditampilkan; filter tanggal disebut di FLOWS |
| V53 | Profil — "Nama tampilan" | Baris tanpa layar tujuan | Sheet ubah nama (2–40 karakter); tombol simpan ASUMSI mengikuti pola "Simpan area" | FLOWS: "Semua baris punya layar" |
| V54 | Kebijakan privasi — baris "Hubungi: privasi@sigap.id" & hak kamu | Baris statis | Membuka aplikasi email ke privasi@sigap.id dengan subjek hak yang dipilih | Belum ada endpoint ekspor/hapus data (api-gaps G25) |
| V55 | Masuk — tautan "Ketentuan" | Tautan tanpa dokumen | Membuka Aturan komunitas | Tidak ada dokumen ketentuan di design |
| V56 | Skala font besar (Tahap 6): 3 kartu kontribusi Profil, catatan + tombol "Atur" di Pengaturan notifikasi, badge + keterangan di pengajuan instansi | Selalu berdampingan | Kartu menumpuk penuh lebar (`StatRow`), tombol turun ke bawah catatan (`AdaptiveRow`), keterangan turun ke baris baru (`FlowRow`) | Audit skala 2,0: kata tidak boleh patah / teks terjepit selebar 0 |
| V57 | Tamu ("Lihat peta tanpa masuk") di Profil & Area Pantau | Tidak ada keadaan tamu | Profil: kartu ajakan masuk (copy layar Masuk: judul, isi, catatan tamu, tombol "Masuk"); baris akun, Area Pantau, Notifikasi, dan "Keluar" disembunyikan. Area Pantau: keadaan kosong design; "Tambah area" membuka layar Masuk. Notifikasi kosong, tanpa angka belum dibaca | Area Pantau & notifikasi milik akun (dihitung server); data akun sebelumnya tidak boleh tetap tampil setelah keluar |

## Panel moderasi web (Tahap 7)
| # | Area | Design | Panel | Alasan |
|---|---|---|---|---|
| V58 | Sidebar | Pengalih "Lihat sebagai (khusus prototipe)" | Dihapus; diganti tombol teks "Keluar". Peran dari sesi server | Prompt Tahap 7; README kit admin |
| V59 | Masuk | Email & kata sandi terisi contoh; helper "Isi 000000 …" | Isian kosong (autocomplete browser); helper 000000 dan daftar akun uji hanya di mode mock (tidak pernah di mode backend) | Panel prod tidak boleh memuat data contoh; mode mock setara menu debug Android |
| V60 | Akun instansi | Lencana "Email bukan domain instansi" + sakelar "Lanjutkan dengan email pribadi" | Dihapus; data contoh Damkar memakai email dinas | Keputusan tambahan #9 (email wajib .go.id, ditolak juga oleh aplikasi & SQL) |
| V61 | Kontrol komentar | "Buka lagi" langsung tanpa alasan | Membuka dialog "Buka komentar lagi?" dengan alasan wajib (copy ASUMSI mengikuti dialog tutup) | Prompt Tahap 7: setiap keputusan wajib alasan & tercatat |
| V62 | Log audit | "Ekspor CSV" hanya toast "tersedia di versi produksi" | Mengunduh CSV baris yang tampil (UTF-8 BOM) | Fungsi sederhana tanpa server; tidak mengubah log |
| V63 | Petugas instansi | Kewenangan BPBD memuat Jalan tertutup; antrean disaring kategori saja | BPBD = Banjir, Longsor, Lainnya; antrean disaring kategori **dan** wilayah (Jakarta Timur & Pusat, sesuai `scopeText`); catatan di luar wilayah (ASUMSI, pola kalimat design) | Keputusan tambahan #5; prompt Tahap 7 "dibatasi kategori + wilayah". Sengketa berkategori tanpa instansi (Jalan tertutup) ditangani instansi pemilik kategori usulan |
| V64 | Isian teks (TextField, TextArea) | Nama isian = seluruh isi label (termasuk helper & penghitung "0/280") | Nama = label saja (`aria-labelledby`), helper/galat/penghitung = deskripsi (`aria-describedby`) | Pembaca layar tidak membacakan "0/280" sebagai nama; tampilan tidak berubah |
| V65 | Akun instansi — pemeriksaan | Centang dokumen & catat nomor hanya di klien; alasan persetujuan teks tetap | Pemeriksaan dokumen & konfirmasi telepon dicatat server (nomor milik pemohon ditolak: "Jangan pakai nomor dari pemohon."); alasan persetujuan memakai teks design yang dikirim ke server | Aturan ditegakkan server, bukan hanya UI |
| V66 | Target sentuh | Navigasi sidebar 44 px, kolom cari log 40 px | 48 px | CLAUDE.md: target sentuh minimum 48 dp |
| V67 | Sengketa kategori < 520 px | Tiga kotak selalu berdampingan | Menumpuk di layar sempit | Label kategori terjepit di layar ponsel |

## Keputusan pemilik proyek 2026-10-11
| # | Area | Design | Aplikasi | Alasan |
|---|---|---|---|---|
| V68 | Form Lapor | Sheet "Ada laporan serupa di dekat sini" setelah Kirim (`form-similar`) | Dihapus; langsung "Laporan tersimpan" | CLAUDE.md #22: penggabungan otomatis |
| V69 | "Masih terjadi?" | Hanya warga sekitar, status Mereda | Juga pengingat pelapor tiap 3 jam dengan kalimat pelapor ("Kamu melaporkan kejadian ini…", "…dikirim setiap 3 jam…") | CLAUDE.md #22 |
| V70 | Beranda | Baris "Kabari keluarga" saat ada kejadian berlangsung | Disembunyikan (flag `safetyCheck` OFF) | CLAUDE.md #23: fitur dibekukan |
| V71 | Panel · Mungkin terkait | Lencana jawaban pelapor (melewati / kejadian lain / tidak ditanyakan); contoh r1 "melewati pertanyaan" | Lencana hanya "Pelapor: kejadian lain"; contoh r1 dibuang dari fixture | CLAUDE.md #22: pertanyaan "Ada laporan serupa" tidak ada lagi |

## Backend NestJS (B10, 2026-10-16)
| # | Area | Design | Aplikasi / panel | Alasan |
|---|---|---|---|---|
| V72 | Profil — "Hapus akun" | Tidak ada | Baris "Hapus akun" (ikon `delete`, gaya bahaya) di bawah "Keluar", hanya saat masuk; lembar "Hapus akun?" memakai pola lembar "Keluar" (Batal / Hapus akun) dengan copy baku bertanda "Bukan dari design". Screenshot `layar_profile-delete_*` | Kebijakan Google Play mewajibkan hapus akun di aplikasi; CLAUDE.md #25 (tanpa OTP ulang) |
| V73 | Detail (Media) & penampil foto | Placeholder bergaris | Varian prod menampilkan foto asli dari server (`GET /v1/photos/{id}`); di penampil, pola garis disembunyikan di balik foto. Foto sensitif tetap tertutup lapisan "konten sensitif" dan gambar kecilnya tidak pernah dipratinjau. Varian mock tetap placeholder | Prototipe tidak punya file foto; api-gaps G15 ditutup |
| V74 | Panel · Akun instansi | Nama dokumen teks biasa; "Kode verifikasi … sudah dikonfirmasi" | Mode backend: nama dokumen menjadi tautan yang membuka dokumen (P22, tercatat di log audit). Keterangan email: "Domain .go.id cocok dengan instansi." | Pemeriksaan dokumen harus benar-benar bisa dilakukan; tidak ada langkah kode email (CLAUDE.md #25, opsi B) |
| V75 | Panel · Antrean konten | Ubin foto placeholder | Mode backend: foto asli (P21), termasuk yang sedang disembunyikan (khusus moderator) | Moderator menilai isi foto sebelum memutuskan |
| V76 | Profil · Riwayat | Kejadian selesai dalam 20 km | Varian prod memuat paling jauh 10 km (batas `radius_m` server) | Angka usulan "radius maks 10 km" (CLAUDE.md #25) |
