# Keputusan Produk — SIGAP RI

Dokumen ini menutup pertanyaan terbuka yang muncul di Tahap 1–7. Ditulis dari sudut pandang pemilik produk supaya tim teknis punya satu acuan. Setiap keputusan menyebut alasannya, karena alasan lebih berguna daripada angkanya sendiri saat keadaan berubah.

Konteks yang mendasari semua keputusan di bawah: musim hujan di Indonesia berjalan Oktober–Maret, banjir Jakarta berulang setiap tahun, dan mayoritas pengguna sasaran memakai HP Android kelas menengah ke bawah dengan kuota terbatas. Risiko terbesar aplikasi ini bukan kekurangan fitur, tapi **dipercaya lalu salah**, dan **peta kosong saat pertama dibuka**.

---

## 1. Cakupan rilis pertama

**Satu kota, satu musim.** Rilis pertama hanya Jakarta Timur dan Jakarta Pusat, dimulai sebelum puncak musim hujan. Alasan: penggabungan laporan hanya terasa benar kalau kepadatan laporan cukup. Menyebar ke seluruh Indonesia sejak awal menghasilkan peta kosong di mana-mana, dan peta kosong membuat orang berhenti membuka aplikasi.

**Masuk rilis pertama:** Onboarding, masuk dengan OTP, Peta, Feed, Form Lapor (offline-first), Laporan Saya, Detail kejadian, Area Pantau, notifikasi, mode petugas, Riwayat, Profil, dan halaman bantuan/aturan/privasi.

**Ditunda ke fase 2:**
- **Komentar.** Ini pemotongan terbesar dan paling sengaja. Komentar butuh moderasi aktif; tanpa tim moderasi yang siap, kolom komentar di aplikasi darurat berubah menjadi kanal kabar berantai, dan risikonya bukan hanya kualitas informasi tapi juga masalah hukum. Sebagai gantinya di rilis pertama: **hanya instansi yang bisa berkomentar**, dan warga menyampaikan tambahan lewat laporan baru. Kolom komentar warga dibuka setelah tim moderasi berjalan.
- **Video.** Rilis pertama foto saja, maksimal tiga foto per laporan. Video 30 detik di jaringan buruk sering gagal terunggah, memakan kuota yang tidak semua orang punya, dan paling sering memuat konten sensitif. Video masuk fase 2 dengan batas 15 detik dan wajib Wi-Fi.
- **Mode gelap.** Token sudah siap dan boleh ikut terbawa, tapi tidak masuk daftar uji rilis pertama. Jangan menahan rilis karenanya.

**Cold start:** peta tidak boleh kosong di hari pertama. Sebelum rilis, tarik data kejadian dari kanal resmi yang tersedia (BPBD DKI, Dishub) sebagai kejadian berlabel Resmi. Warga datang untuk melihat informasi dulu, melapor kemudian.

## 2. Ambang pencocokan laporan

Dua laporan digabung bila **ketiganya** terpenuhi:
- kategori sama,
- jarak titik ≤ **300 m**,
- selisih waktu lapor ≤ **90 menit**.

Alasan: 300 m kira-kira sepanjang satu ruas jalan kampung di Jakarta, cukup untuk menoleransi GPS yang melenceng tanpa menyatukan dua kejadian berbeda. Sembilan puluh menit menoleransi laporan yang terkirim terlambat karena offline.

**Kategori Lainnya tidak pernah digabung otomatis.** Subtipenya terlalu beragam. Laporan Lainnya menunggu peninjauan petugas atau digabung manual.

Pencocokan berjalan **asinkron**, bukan saat submit. UI sudah mengandaikan ini lewat status "Sedang dicocokkan".

## 3. Radius dan angka lain

| Hal | Keputusan | Alasan |
|---|---|---|
| Radius konfirmasi | **500 m** | Satu kilometer terlalu luas untuk Jakarta yang padat; orang tidak benar-benar melihat kejadian dari jarak itu. |
| Geser pin dari lokasi | **150 m** | Seratus meter terlalu ketat saat GPS melenceng di gang sempit. |
| Area Pantau | maks **5**, radius 500 m – 3 km | Lima cukup untuk rumah, kantor, sekolah anak, rumah orang tua, dan satu cadangan. |
| Masa simpan Riwayat | **90 hari** | Cukup untuk evaluasi satu musim. |
| Ringkasan AI | minimal **3 laporan**, diperbarui tiap 10 menit atau tiap 5 laporan baru | Di bawah tiga laporan, ringkasan hanya mengulang satu orang. |
| Video (fase 2) | 15 detik, wajib Wi-Fi | Kuota dan keberhasilan unggah. |

## 4. Perubahan status otomatis

- **Belum terkonfirmasi → Berlangsung:** tiga akun berbeda dalam radius konfirmasi melaporkan atau mengonfirmasi kejadian yang sama.
- **Berlangsung → Mereda:** tiga jawaban "Sudah selesai" dari akun berbeda dalam radius, **atau** tidak ada laporan dan konfirmasi baru selama 6 jam.
- **Mereda → Selesai:** tidak ada aktivitas 24 jam, atau instansi berwenang menutupnya.

Sistem **tidak pernah** menaikkan status kembali ke Berlangsung secara otomatis. Kenaikan status hanya oleh laporan baru atau petugas, supaya kejadian tidak berkedip.

## 5. Istilah: buang kata "Verify"

Alur inti diganti menjadi **Report → Group → Corroborate → Summarize → Inform**.

Di kode, nama field yang dipakai adalah `corroboration_count`. **Kata `verified` tidak boleh muncul di nama field, endpoint, atau enum manapun.** Alasan: nama di kode selalu bocor ke UI, lalu ke ekspektasi pengguna. Begitu aplikasi terkesan menyatakan sesuatu "terverifikasi", kita menanggung beban yang tidak bisa kita penuhi, dan satu kesalahan akan merusak kepercayaan pada seluruh sistem.

Field `status` dengan empat nilai `single_report | active | monitoring | resolved` **wajib** ada di model Incident. Nilai `unverified` di sini murni penanda internal "baru satu laporan", bukan pernyataan kebenaran; label yang dilihat warga tetap "Belum terkonfirmasi".

## 6. Pemilik kategori

Kategori pilihan warga **selalu disimpan** dan tidak ditimpa. Sistem boleh menetapkan kategori kanonik untuk Incident dan menampilkan catatan "Kategori disesuaikan". Kalau warga menyatakan penyesuaian itu keliru, kejadian masuk antrean peninjauan petugas — **tidak langsung berubah**, karena kalau bisa langsung diubah satu orang, ia bisa disalahgunakan.

## 7. Kewenangan instansi

Rilis pertama: **dua instansi**, BPBD DKI Jakarta (banjir, longsor, lainnya) dan Damkar (kebakaran). Jalan tertutup menunggu Dishub bergabung.

Akun petugas **dibuat oleh admin**, bukan pendaftaran mandiri. Layar pengajuan yang sudah didesain tetap dipakai, tapi di rilis pertama ia mengirim permintaan ke admin, bukan memverifikasi otomatis. Alasan: satu akun instansi palsu lebih merusak daripada seratus laporan palsu.

Setiap perubahan status dan update resmi wajib mencatat aktor dan alasan, dan tampil di Riwayat perubahan. Tidak ada pengecualian.

## 8. Moderasi

Dijalankan di **panel web terpisah**, bukan aplikasi Android. Antrean moderasi butuh layar lebar dan riwayat.

SLA 1×24 jam tidak realistis tanpa tim penuh waktu, jadi mekanismenya diubah: konten **otomatis disembunyikan** setelah tiga laporan warga dari akun berbeda, lalu ditinjau dalam **2×24 jam kerja**. Copy di aplikasi mengikuti angka ini. Lebih baik menjanjikan yang lebih lambat tapi ditepati.

## 9. Batas yang tidak boleh dilanggar

Empat hal ini bukan preferensi desain, tapi batas produk:

1. **Ringkasan AI tidak boleh menjadi imbauan.** Baris tindakan di atas Detail hanya berisi teks instansi. AI tidak pernah menyuruh orang mengungsi atau menghindari jalan.
2. **Ringkasan AI tidak masuk isi push notification.** Notifikasi hanya memuat fakta mekanis: kategori, lokasi, jumlah laporan, atau kutipan resmi.
3. **Tidak ada pelacakan lokasi di latar belakang.** Notifikasi dihitung server dari lingkaran Area Pantau.
4. **"Saya aman" tetap lewat aplikasi pesan milik pengguna.** Bukan kanal sendiri. Membuat kanal sendiri berarti menyiratkan ada yang memantau dan menolong, dan itu tidak benar.

## 10. Tolok ukur keberhasilan

Bukan jumlah laporan. Jumlah laporan mudah dinaikkan dan mudah menipu.

- **Rasio penggabungan:** berapa persen laporan masuk ke kejadian yang sudah ada. Target di atas 60% di area padat. Kalau rendah, ambang pencocokan salah dan janji "satu pin per kejadian" gagal.
- **Selisih waktu laporan pertama ke update resmi pertama.** Ini yang menentukan aplikasi ini berguna atau hanya jadi papan pengumuman.
- **Rasio laporan yang dilaporkan sebagai penyalahgunaan.** Kalau naik, ada masalah kepercayaan.
- **Keberhasilan kirim laporan offline.** Harus mendekati 100%, karena inilah janji utama produk.
