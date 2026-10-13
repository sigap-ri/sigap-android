window.SIGAP_T7 = {
  feed: [
    { id: 'flood-jatinegara', category: 'flood', status: 'active', title: 'Banjir di Jl. Jatinegara Barat', area: 'Kampung Melayu', distance: '350 m', age: '25 mnt lalu',
      reports: 23, confirmations: 18, comments: 7, official: 'BPBD DKI Jakarta',
      summary: 'Genangan 50–70 cm dari depan Terminal Kampung Melayu ke arah Kampung Pulo. Motor tidak bisa melintas. Sebagian warga RT 04 dan RT 05 memindahkan barang ke lantai atas.',
      summaryUpdated: 'diperbarui 6 menit lalu', media: [{ kind: 'photo' }, { kind: 'photo' }, { sensitive: true }, { kind: 'photo' }, { kind: 'photo' }, { kind: 'photo' }] },
    { id: 'fire-palmeriam', category: 'fire', status: 'active', title: 'Kebakaran rumah tinggal di Jl. Tegalan', area: 'Palmeriam, Matraman', distance: '1,4 km', age: '40 mnt lalu',
      reports: 9, confirmations: 6, comments: 3, official: 'Damkar Jakarta Timur', inconsistent: true,
      summary: 'Api terlihat dari lantai dua rumah di deret padat Jl. Tegalan. Asap tebal ke arah barat. Empat unit Damkar sudah di lokasi.',
      summaryUpdated: 'diperbarui 3 menit lalu', media: [{ kind: 'photo' }, { sensitive: true }] },
    { id: 'road-otista', category: 'road', status: 'single_report', title: 'Jalan tertutup di Jl. Otista Raya', area: 'Bidara Cina', distance: '600 m', age: '1 jam lalu',
      reports: 1, confirmations: 0, comments: 0, media: [] },
    { id: 'slide-ciliwung', category: 'landslide', status: 'monitoring', statusMeta: '3 jam lalu', title: 'Longsor di tebing Kali Ciliwung', area: 'Bali Mester', distance: '700 m', age: '3 jam lalu',
      reports: 4, confirmations: 5, comments: 2,
      summary: 'Tebing sepanjang sekitar 8 meter turun ke arah kali. Tidak ada rumah yang terdampak langsung. Warga diminta menjauh dari bibir tebing.',
      summaryUpdated: 'diperbarui 1 jam lalu', media: [{ kind: 'photo' }] },
    { id: 'other-matraman', category: 'other', status: 'active', title: 'Pohon tumbang di Jl. Matraman Raya', area: 'Palmeriam', distance: '1,1 km', age: '2 jam lalu',
      reports: 3, confirmations: 4, comments: 1,
      summary: 'Pohon menutup satu lajur arah Salemba. Kendaraan dialihkan petugas. Belum ada petugas pemotong pohon di lokasi.',
      summaryUpdated: 'diperbarui 18 menit lalu', media: [{ kind: 'photo' }, { kind: 'photo' }] }
  ],
  comments: [
    { id: 'c1', agency: 'BPBD DKI Jakarta', text: 'Posko pengungsian di GOR Jatinegara buka 24 jam. Bawa KTP bila memungkinkan.', time: '16.40', helpfulCount: 34 },
    { id: 'c2', name: 'Sari W.', distance: '600 m dari lokasi', text: 'Jalur alternatif lewat Jl. Otista Raya masih bisa dilewati motor, tapi macet panjang.', time: '17.02', helpfulCount: 12 },
    { id: 'c3', name: 'Warga (anonim)', distance: '1,2 km dari lokasi', text: 'Ada yang tahu apakah SD Kampung Melayu 01 diliburkan besok?', time: '17.10', helpfulCount: 2 },
    { id: 'c4', name: 'Hendra T.', distance: '300 m dari lokasi', text: 'Pompa di Kampung Melayu sudah jalan sejak 14.45, air di gang saya turun sedikit.', time: '17.18', helpfulCount: 8 }
  ],
  inconsistency: {
    title: 'Laporan belum sejalan soal lokasi',
    body: 'Sebagian laporan menyebut Jl. Tegalan, sebagian menyebut Jl. Kayu Manis. Jaraknya sekitar 900 m. Petugas sedang meninjau apakah ini satu kejadian atau dua.',
    time: '16.52'
  },
  adjustment: {
    title: 'Kategori disesuaikan menjadi Banjir',
    body: 'Kamu memilih Lainnya. Lokasi, waktu, dan isi laporanmu lebih cocok dengan kejadian banjir di sekitarnya. Kategori bisa dikoreksi kalau ini keliru.',
    time: '17.14'
  }
};
