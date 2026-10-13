window.SIGAP_T3 = {
  onboarding: [
    { title: 'Laporkan yang kamu lihat', body: 'Banjir, kebakaran, jalan tertutup, atau longsor di sekitarmu. Laporan tetap tersimpan walau sinyal lemah.' },
    { title: 'Banyak laporan, satu kejadian', body: 'Laporan warga tentang kejadian yang sama digabung jadi satu. Peta tetap jelas: satu pin untuk satu kejadian.' },
    { title: 'Jelas sumbernya', body: 'Informasi dari instansi selalu diberi tanda Resmi. Laporan warga adalah sinyal, bukan kepastian.' }
  ],
  areas: [
    { id: 'current', kind: 'current', name: 'Lokasi saat ini', radius: 1000, address: 'Kampung Melayu, Jatinegara', note: 'Diperbarui 16.52 saat aplikasi dibuka', active: 3, enabled: true, x: 178, y: 372 },
    { id: 'home', kind: 'home', name: 'Rumah', radius: 1000, address: 'Jl. Bidara Raya No. 12, Bidara Cina', active: 2, enabled: true, x: 262, y: 262 },
    { id: 'work', kind: 'work', name: 'Kantor', radius: 500, address: 'Jl. H.R. Rasuna Said, Kuningan', active: 0, enabled: false, far: '6,8 km' }
  ],
  notifications: {
    today: [
      { id: 'n1', category: 'flood', status: 'active', context: 'Area Pantau · Rumah', title: 'Banjir 400 m dari Rumah', body: 'Jl. Bidara Raya, Bidara Cina · 11 laporan warga', time: '17.02', unread: true },
      { id: 'n2', icon: 'account_balance', agency: 'BPBD DKI Jakarta', title: 'Update resmi: Banjir di Jl. Jatinegara Barat', body: 'Pos Manggarai Siaga 2. Warga bantaran Ciliwung diimbau bersiap mengungsi.', time: '15.20', unread: true },
      { id: 'n3', icon: 'call_merge', context: 'Kejadian yang kamu ikuti', title: 'Incident ini telah digabung dengan kejadian lain', body: '“Genangan Jl. Kemanggisan Ilir” kini bagian dari “Banjir Jalan Kemanggisan Raya”. Ketuk untuk membuka.', time: '14.48', unread: true, merged: true },
      { id: 'n4', icon: 'assignment_turned_in', context: 'Laporan Saya', title: 'Laporanmu tergabung', body: 'Ke “Banjir Jalan Kemanggisan Raya” bersama 14 laporan warga lain.', time: '14.21' }
    ],
    yesterday: [
      { id: 'n5', category: 'landslide', status: 'monitoring', context: 'Area Pantau · Rumah', title: 'Longsor di Tebing Kali Ciliwung mereda', body: 'Warga sekitar melaporkan kondisi membaik. Pin kini pudar di peta · Bali Mester.', time: 'Kemarin, 21.40' },
      { id: 'n6', category: 'fire', status: 'resolved', context: 'Area Pantau · Lokasi saat ini', title: 'Kebakaran di Jl. Kebon Pala dinyatakan selesai', body: 'Diubah oleh Damkar Jakarta Timur · alasan: api padam, pendinginan selesai.', time: 'Kemarin, 19.05' }
    ]
  },
  detailMerged: {
    category: 'flood', status: 'active',
    title: 'Banjir Jalan Kemanggisan Raya',
    area: 'Kemanggisan, Palmerah, Jakarta Barat',
    time: 'Mulai 13.10 · laporan terakhir 17.05',
    reports: 15, confirmations: 12,
    redirectFrom: 'Genangan Jl. Kemanggisan Ilir',
    official: [ { agency: 'BPBD DKI Jakarta', time: '16.30', body: 'Genangan 40–60 cm di Jl. Kemanggisan Raya dan Kemanggisan Ilir. Pompa mobile dikerahkan. Hindari ruas ini; gunakan Jl. Palmerah Barat.' } ],
    ai: { updated: '4 menit lalu', basis: '15 laporan warga', summary: 'Genangan 40–60 cm dari pertigaan Kemanggisan Ilir sampai depan Pasar Kemanggisan. Arus dari Kali Grogol cukup deras. Kendaraan kecil dialihkan ke Jl. Palmerah Barat.' },
    media: [ { kind: 'photo', caption: '16.55' }, { kind: 'photo', caption: '16.20' }, { kind: 'photo', caption: '15.02' } ],
    mediaCount: 5,
    reportsList: [
      { name: 'Warga (anonim)', distance: '90 m dari lokasi', text: 'Air sudah sepaha di depan musala, arus deras dari arah Kali Grogol.', reportedAt: '14.05', sentAt: '14.20' },
      { name: 'Sari W.', distance: '200 m dari lokasi', text: 'Mobil putar balik di depan pasar.', reportedAt: '16.48' }
    ]
  },
  detailSparse: {
    category: 'road', status: 'single_report',
    title: 'Jalan tertutup di Jl. Otista Raya',
    area: 'Bidara Cina, Jatinegara, Jakarta Timur',
    time: 'Dilaporkan 16.40',
    reports: 1, confirmations: 0,
    official: [], ai: null, media: [], mediaCount: 0,
    reportsList: [ { name: 'Warga (anonim)', distance: '30 m dari lokasi', text: 'Pohon tumbang menutup dua lajur arah Cawang.', reportedAt: '16.40' } ]
  }
};
