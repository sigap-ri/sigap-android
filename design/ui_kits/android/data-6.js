window.SIGAP_T6 = {
  help: {
    intro: 'Laporan warga tentang kejadian yang sama digabung menjadi satu kejadian, supaya peta menampilkan satu titik per kejadian — bukan satu titik per laporan.',
    flow: [
      { icon: 'edit_note', title: '1. Kamu melapor', body: 'Pilih jenis kejadian, tandai titiknya, tulis apa yang kamu lihat. Laporan disimpan di HP dulu, jadi tombol kirim tidak pernah gagal karena jaringan.' },
      { icon: 'call_merge', title: '2. Laporan dicocokkan', body: 'Sistem membandingkan jenis, lokasi, dan waktu. Laporan yang cocok digabung ke kejadian yang sudah ada. Kalau belum ada yang cocok, laporanmu membentuk kejadian baru.' },
      { icon: 'map', title: '3. Satu titik di peta', body: 'Warga lain melihat satu pin berisi semua laporan, bukan tumpukan pin yang sama.' },
      { icon: 'update', title: '4. Kejadian diperbarui', body: 'Laporan baru, konfirmasi warga, dan update instansi menambah gambaran. Status berubah saat kondisi berubah.' }
    ],
    statuses: [
      { key: 'single_report', title: 'Belum terkonfirmasi', body: 'Baru satu laporan. Pin tampil sebagai garis luar. Belum tentu keliru, tapi belum ada yang menguatkan.' },
      { key: 'active', title: 'Berlangsung', body: 'Kejadian sedang terjadi. Pin tampil penuh dengan jumlah laporan.' },
      { key: 'monitoring', title: 'Mereda', body: 'Kondisi membaik tapi masih dipantau. Pin tampil pudar. Warga di dekat lokasi ditanya “Masih terjadi?”.' },
      { key: 'resolved', title: 'Selesai', body: 'Kejadian berakhir. Hilang dari peta dan pindah ke Riwayat.' }
    ],
    sources: [
      { kind: 'official', title: 'Informasi Resmi', body: 'Dari instansi seperti BPBD, Damkar, atau Dishub. Ini yang paling bisa dipegang. Selalu ditandai “Resmi” dengan nama instansinya.' },
      { kind: 'ai', title: 'Ringkasan SIGAP AI', body: 'Rangkuman otomatis dari laporan warga supaya kamu tidak perlu membaca semuanya. Dibuat mesin, jadi bisa keliru. Selalu ada waktu pembaruannya.' },
      { kind: 'citizen', title: 'Laporan & konfirmasi warga', body: 'Sinyal dari orang di sekitar lokasi, bukan bukti. “8 orang di sekitar lokasi mengonfirmasi” berarti delapan orang melihat hal serupa — bukan bahwa kejadian sudah terverifikasi.' }
    ],
    faq: [
      { q: 'Kenapa laporan saya digabung ke kejadian lain?', a: 'Karena jenis, lokasi, dan waktunya mirip dengan laporan yang sudah ada. Laporanmu tetap tercatat dan ikut menambah jumlah laporan kejadian itu. Kalau menurutmu penggabungannya keliru, buka kejadian tersebut dan ketuk “Bukan kejadian yang sama?”.' },
      { q: 'Apakah SIGAP RI mengirim petugas?', a: 'Tidak. SIGAP RI hanya membagikan informasi antarwarga dan menampilkan update instansi. Untuk keadaan yang mengancam nyawa, hubungi 112.' },
      { q: 'Apakah lokasi saya dilacak?', a: 'Tidak di latar belakang. Lokasi dipakai saat kamu membuka aplikasi dan saat membuat laporan. Notifikasi dikirim berdasarkan Area Pantau yang kamu pilih sendiri.' },
      { q: 'Bagaimana kalau tidak ada sinyal?', a: 'Kamu tetap bisa melapor. Laporan disimpan di HP dan dikirim otomatis saat sinyal kembali. Peta menampilkan data terakhir yang tersimpan beserta waktunya.' },
      { q: 'Siapa yang bisa menutup kejadian?', a: 'Instansi yang berwenang atas kategori itu, atau sistem setelah cukup banyak warga menjawab “Sudah selesai”. Setiap perubahan tercatat di Riwayat perubahan kejadian.' }
    ]
  },
  rules: {
    intro: 'SIGAP RI dipakai orang untuk mengambil keputusan cepat saat keadaan darurat. Empat aturan ini menjaga informasi tetap bisa dipercaya.',
    dos: [
      { icon: 'visibility', title: 'Laporkan yang kamu lihat sendiri', body: 'Bukan kabar dari grup pesan atau media sosial. Kalau kamu tidak di lokasi, gunakan “Ikuti” daripada membuat laporan baru.' },
      { icon: 'straighten', title: 'Sebutkan ukuran yang bisa dibayangkan', body: 'Tulis “air setinggi lutut di depan pasar”, bukan “banjir besar”. Patokan tempat membantu warga lain menilai.' },
      { icon: 'update', title: 'Perbarui kalau keadaan berubah', body: 'Jawab “Masih terjadi?” saat ditanya. Kejadian yang sudah selesai tapi dibiarkan aktif membuat orang salah ambil jalan.' },
      { icon: 'privacy_tip', title: 'Lindungi orang di dalam foto', body: 'Hindari menampilkan wajah korban, anak, atau kondisi tubuh yang parah. Tandai sebagai konten sensitif kalau perlu.' }
    ],
    donts: [
      { title: 'Melaporkan kejadian yang tidak ada', body: 'Laporan palsu bisa membuat orang lain mengambil jalan yang salah atau mengabaikan peringatan yang benar.' },
      { title: 'Menyalin kabar yang belum jelas sumbernya', body: 'Kabar berantai tanpa lokasi dan waktu yang pasti tidak bisa diverifikasi warga lain.' },
      { title: 'Foto korban yang bisa dikenali', body: 'Termasuk wajah, plat nomor, atau tanda pengenal.' },
      { title: 'Promosi, jualan, atau ajakan politik', body: 'SIGAP RI bukan media sosial dan bukan ruang kampanye.' },
      { title: 'Menyerang orang atau kelompok', body: 'Termasuk menyalahkan kelompok tertentu atas suatu kejadian.' }
    ],
    enforcement: [
      { icon: 'flag', title: 'Warga melaporkan', body: 'Setiap laporan punya tombol bendera. Konten yang dilaporkan disembunyikan sementara selama pemeriksaan.' },
      { icon: 'schedule', title: 'Diperiksa moderator', body: 'Target pemeriksaan 1×24 jam. Angka ini masih asumsi desain dan perlu dipastikan tim operasional.' },
      { icon: 'block', title: 'Akibatnya bertahap', body: 'Peringatan, lalu pembatasan melapor sementara, lalu penutupan akun untuk pelanggaran berulang atau berbahaya.' }
    ]
  },
  privacy: {
    updated: 'Diperbarui 1 September 2026',
    summary: [
      { icon: 'my_location', title: 'Lokasi dipakai saat aplikasi dibuka', body: 'Untuk menandai titik kejadian dan mengurutkan daftar menurut jarak. Tidak dilacak di latar belakang.' },
      { icon: 'visibility_off', title: 'Namamu bisa disembunyikan', body: 'Mode Anonim aktif secara default. Nomor HP tidak pernah ditampilkan ke warga lain.' },
      { icon: 'radar', title: 'Notifikasi dari area pilihanmu', body: 'Dikirim berdasarkan lingkaran Area Pantau, bukan dari pemantauan posisimu terus-menerus.' },
      { icon: 'sell', title: 'Data tidak dijual', body: 'Tidak ada iklan berbasis data pribadi di aplikasi ini.' }
    ],
    collected: [
      { title: 'Nomor HP', why: 'Untuk masuk dan mencegah akun palsu.', shown: 'Tidak pernah ditampilkan ke warga lain.' },
      { title: 'Lokasi titik kejadian', why: 'Untuk menempatkan pin dan mencocokkan laporan.', shown: 'Ditampilkan sebagai lokasi kejadian, bukan posisi kamu.' },
      { title: 'Isi laporan, foto, dan video', why: 'Untuk memberi gambaran kepada warga lain dan instansi.', shown: 'Ditampilkan publik di halaman kejadian.' },
      { title: 'Waktu lapor dan waktu terkirim', why: 'Untuk menilai kesegaran informasi.', shown: 'Ditampilkan sebagai “Dilaporkan 14.05 · terkirim 16.40”.' },
      { title: 'Area Pantau', why: 'Untuk menentukan notifikasi mana yang dikirim.', shown: 'Hanya kamu yang bisa melihatnya.' },
      { title: 'Jenis perangkat dan versi aplikasi', why: 'Untuk memperbaiki masalah teknis.', shown: 'Tidak ditampilkan.' }
    ],
    retention: [
      { label: 'Laporan & kejadian selesai', value: '90 hari di Riwayat' },
      { label: 'Foto & video', value: 'Ikut masa simpan kejadian' },
      { label: 'Akun dihapus', value: 'Data pribadi dihapus dalam 30 hari' }
    ],
    rights: [
      { icon: 'download', label: 'Minta salinan datamu' },
      { icon: 'edit', label: 'Perbaiki data yang salah' },
      { icon: 'delete', label: 'Hapus akun dan data pribadi' },
      { icon: 'mail', label: 'Hubungi: privasi@sigap.id' }
    ],
    note: 'Naskah ini adalah rancangan desain, bukan dokumen hukum final. Perlu ditinjau tim hukum dan disesuaikan dengan UU Pelindungan Data Pribadi.'
  },
  agency: {
    agencies: ['BPBD DKI Jakarta', 'Damkar Jakarta Timur', 'Dishub DKI Jakarta', 'Dinas SDA DKI Jakarta', 'Instansi lain'],
    scopes: [
      { key: 'flood', label: 'Banjir' }, { key: 'landslide', label: 'Longsor' },
      { key: 'fire', label: 'Kebakaran' }, { key: 'road', label: 'Jalan tertutup' }, { key: 'other', label: 'Lainnya' }
    ],
    pending: { agency: 'BPBD DKI Jakarta', submitted: '26 Sep 2026, 10.14', eta: 'Perkiraan selesai 29 Sep 2026' }
  }
};
