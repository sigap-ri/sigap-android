# Daftar Kesepakatan — SIGAP RI

Tiga puluh hal yang perlu disepakati tim sebelum masuk produksi, lengkap dengan konteks setiap keputusan. Dipakai sebagai daftar periksa rapat: bahas berurutan dari bagian A, karena bagian A menentukan sisanya.

Sumber keputusan: `keputusan-produk.md`. Cara menjelaskan ke tim: `serah-terima-tim.md`.

---

## A. Kontrak data — harus selesai sebelum ada yang ngoding

**1. Report dan Incident adalah dua entitas terpisah.**
Report itu kiriman satu orang, Incident itu kejadiannya. Masing-masing punya status sendiri. Kalau tim menganggap ini satu entitas, seluruh konsep penggabungan runtuh dan peta kembali menampilkan satu pin per laporan.

**2. `Incident.status` wajib ada, empat nilai.**
`single_report | active | monitoring | resolved`. Ini belum ada di dokumen System Flow, padahal sudah dipakai di seluruh UI: gaya pin, filter Riwayat, prompt "Masih terjadi?", dan kewenangan petugas. Kalau terlewat di model data, semua itu tidak bisa dibangun.

**3. ID laporan dibuat di klien, bukan server.**
Dipakai sebagai kunci idempotensi. Konteksnya: pengguna melapor saat sinyal timbul-tenggelam, jadi kiriman yang sama bisa terkirim dua-tiga kali. Tanpa ID dari klien, satu kejadian bisa punya lima laporan kembar dari orang yang sama, dan jumlah laporan jadi bohong.

**4. Dua timestamp, bukan satu.**
Waktu lapor dari jam HP, dan waktu terima dari server. UI menampilkan keduanya: "Dilaporkan 14.05 · terkirim 16.40". Konteksnya: jam HP bisa salah setel, jadi server yang menengahi. Ini juga yang membuat pengguna offline tidak terlihat seperti melapor terlambat.

**5. Media diunggah terpisah dari teks.**
Teks laporan harus tetap diproses walau foto belum selesai terunggah. Kalau digabung dalam satu permintaan, satu foto gagal berarti seluruh laporan gagal — padahal informasi teksnya justru yang paling mendesak.

**6. Backend perlu operasi split, bukan hanya merge.**
Penggabungan otomatis pasti akan salah sesekali. Warga bisa bilang "bukan kejadian yang sama", petugas bisa memisahkan laporan. Kalau hanya ada merge, kesalahan penggabungan tidak bisa diperbaiki selamanya.

## B. Angka ambang

**7. Penggabungan: kategori sama, jarak ≤ 300 m, selisih waktu ≤ 90 menit.**
Tiga syarat sekaligus. Tiga ratus meter kira-kira sepanjang satu ruas jalan kampung, cukup menoleransi GPS melenceng tanpa menyatukan dua kejadian berbeda. Sembilan puluh menit menoleransi laporan yang terkirim terlambat karena offline.

**8. Kategori "Lainnya" tidak pernah digabung otomatis.**
Subtipenya terlalu beragam — pohon tumbang dan listrik padam bisa saja berdekatan tapi jelas bukan satu kejadian.

**9. Radius konfirmasi 500 m, bukan 1 km.**
Angka awal 1 km diturunkan. Di Jakarta yang padat, orang tidak benar-benar bisa melihat kejadian dari jarak satu kilometer, jadi konfirmasinya tidak bermakna.

**10. Pergeseran pin maksimal 150 m dari lokasi pengguna.**
Naik dari 100 m, karena di gang sempit GPS sering melenceng lebih dari itu dan pengguna jadi tidak bisa menandai titik yang benar.

**11. Perubahan status otomatis butuh tiga akun berbeda.**
Belum terkonfirmasi naik ke Berlangsung setelah tiga akun dalam radius melapor atau mengonfirmasi. Mereda setelah tiga jawaban "Sudah selesai", atau tidak ada aktivitas 6 jam. Selesai setelah 24 jam sepi.

**12. Sistem tidak pernah menaikkan status kembali ke Berlangsung.**
Hanya laporan baru atau petugas yang bisa. Kalau sistem boleh, status akan berkedip naik-turun dan orang berhenti mempercayainya.

**13. Pencocokan berjalan asinkron, bukan saat submit.**
UI sudah menyiapkan status "Sedang dicocokkan" untuk ini. Konteksnya: submit harus selesai dalam hitungan milidetik supaya terasa tidak pernah gagal.

## C. Istilah dan batas AI

**14. Kata `verified` dilarang muncul di kode.**
Alurnya diganti jadi Report → Group → **Corroborate** → Summarize → Inform, dan nama field-nya `corroboration_count`. Konteksnya penting: nama di kode selalu bocor ke UI, lalu ke ekspektasi pengguna. Begitu aplikasi terkesan menyatakan sesuatu "terverifikasi", kita menanggung beban yang tidak bisa dipenuhi — dan satu kesalahan merusak kepercayaan pada seluruh sistem. Dokumen System Flow sendiri (§8) menolak AI sebagai penentu benar/hoax, jadi kata "Verify" di §1 memang harus diganti.

**15. Ringkasan AI tidak boleh menjadi imbauan.**
Baris tindakan di atas halaman Detail hanya berisi teks instansi. AI tidak pernah menyuruh orang mengungsi atau menghindari jalan. Kalau AI salah dan orang menurutinya, itu tanggung jawab yang tidak bisa kita pikul.

**16. Ringkasan AI tidak masuk isi push notification.**
Notifikasi hanya memuat fakta mekanis: kategori, lokasi, jumlah laporan, atau kutipan resmi. Notifikasi dibaca sambil lalu, tanpa konteks penafian.

**17. Penanda inkonsistensi dipasang di level kejadian, bukan per laporan.**
Warnanya netral abu-abu, bukan merah. Menandai laporan orang tertentu sebagai "tidak konsisten" sama dengan menuduh orang yang mungkin jujur tapi salah lihat.

**18. Kategori pilihan warga selalu disimpan, tidak pernah ditimpa.**
Sistem boleh menetapkan kategori kanonik dan menampilkan catatan "Kategori disesuaikan". Kalau warga membantah, masuk antrean peninjauan petugas — tidak langsung berubah, karena kalau satu orang bisa mengubah langsung, itu bisa disalahgunakan.

## D. Kewenangan dan moderasi

**19. Kewenangan petugas dibatasi per kategori.**
BPBD tidak bisa menutup kejadian kebakaran. Perlu model otorisasi, bukan satu peran "Admin" seperti di dokumen sekarang.

**20. Akun instansi dibuat admin, bukan pendaftaran mandiri.**
Layar pengajuan yang sudah didesain tetap dipakai, tapi hasilnya permintaan ke admin. Konteksnya: satu akun instansi palsu lebih merusak daripada seratus laporan palsu, karena badge "Resmi" adalah sumber kepercayaan tertinggi di aplikasi ini.

**21. Setiap perubahan status dan update resmi wajib mencatat aktor dan alasan.**
Tampil di Riwayat perubahan, terlihat warga. Tanpa pengecualian.

**22. Moderasi dijalankan di panel web terpisah, bukan aplikasi Android.**
Antrean moderasi butuh layar lebar dan riwayat. Ini berarti ada satu produk lagi yang perlu dijadwalkan, dan sebaiknya disadari sekarang.

**23. Konten otomatis disembunyikan setelah tiga laporan warga, ditinjau 2×24 jam kerja.**
Diubah dari 1×24 jam. Konteksnya: SLA sehari tidak realistis tanpa tim penuh waktu, dan lebih baik menjanjikan yang lebih lambat tapi ditepati.

## E. Cakupan rilis pertama

**24. Satu kota, satu musim: Jakarta Timur dan Pusat, sebelum puncak musim hujan.**
Penggabungan hanya terasa benar kalau kepadatan laporan cukup. Menyebar ke seluruh Indonesia sejak awal menghasilkan peta kosong di mana-mana, dan peta kosong membuat orang berhenti membuka aplikasi.

**25. Komentar warga ditunda ke fase 2.**
Rilis pertama hanya instansi yang bisa berkomentar. Konteksnya: komentar butuh moderasi aktif; tanpa tim yang siap, kolom komentar di aplikasi darurat berubah jadi kanal kabar berantai, dan risikonya bukan cuma kualitas informasi tapi juga hukum. Komponennya sudah ada dan bisa dinyalakan kapan saja.

**26. Video ditunda. Foto saja, maksimal tiga.**
Video 30 detik di jaringan buruk sering gagal terunggah, makan kuota yang tidak semua orang punya, dan paling sering memuat konten sensitif. Fase 2 masuk dengan batas 15 detik dan wajib Wi-Fi.

**27. Mode gelap tidak masuk daftar uji rilis pertama.**
Tokennya sudah siap dan boleh ikut terbawa, tapi jangan menahan rilis karenanya.

**28. AI mulai dari aturan, bukan model.**
Pencocokan 300 m / 90 menit / kategori sama itu aturan deterministik, bisa ditulis sehari tanpa data latih dan tanpa GPU. Rilis pertama pakai aturan, ringkasan pakai LLM lewat API. Model pencocokan dilatih setelah data Jakarta asli terkumpul, tanpa mengubah kontrak. Dua keuntungannya: rilis tidak tersandera pekerjaan AI, dan model nanti dilatih dari data nyata, bukan data karangan.

## Dua hal di luar keputusan teknis

**29. Peta tidak boleh kosong di hari pertama.**
Perlu data awal dari kanal resmi yang tersedia (BPBD DKI, Dishub) sebelum rilis. Warga datang untuk melihat dulu, melapor kemudian. Ini tugas kerja sama kelembagaan, bukan pekerjaan desain atau kode.

**30. Ukuran keberhasilan bukan jumlah laporan.**
Yang dipantau: rasio penggabungan (target di atas 60% di area padat) dan selisih waktu dari laporan pertama ke update resmi pertama. Yang pertama menguji apakah konsep intinya bekerja. Yang kedua menguji apakah aplikasi ini berguna atau cuma papan pengumuman. Jumlah laporan mudah dinaikkan dan mudah menipu.
