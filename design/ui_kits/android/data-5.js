window.SIGAP_T5 = {
  profile: {
    name: 'Rina Saraswati', phone: '+62 812 3456 7890', initials: 'RS',
    joined: 'Bergabung Maret 2026', area: 'Kampung Melayu, Jakarta Timur',
    stats: [
      { key: 'reports', icon: 'assignment', value: '14', label: 'Laporan terkirim' },
      { key: 'merged', icon: 'call_merge', value: '11', label: 'Tergabung ke kejadian' },
      { key: 'confirm', icon: 'groups', value: '38', label: 'Konfirmasi diberikan' }
    ],
    anonDefault: true
  },
  history: [
    { id: 'h1', category: 'fire', place: 'Jl. Kebon Pala', area: 'Kampung Melayu', reports: 14, closedBy: 'Damkar Jakarta Timur', period: 'Kemarin, 19.20 – 22.05', duration: 'Berlangsung 2 jam 45 menit', mine: true },
    { id: 'h2', category: 'flood', place: 'Jl. Jatinegara Barat', area: 'Kampung Melayu', reports: 31, closedBy: 'BPBD DKI Jakarta', period: '23 Sep, 05.10 – 14.30', duration: 'Berlangsung 9 jam 20 menit', mine: true },
    { id: 'h3', category: 'road', place: 'Jl. Otista Raya', area: 'Bidara Cina', reports: 6, closedBy: 'Dishub DKI Jakarta', period: '22 Sep, 07.40 – 09.15', duration: 'Berlangsung 1 jam 35 menit' },
    { id: 'h4', category: 'landslide', place: 'Tebing Kali Ciliwung', area: 'Bali Mester', reports: 9, closedBy: 'BPBD DKI Jakarta', period: '20 Sep, 16.00 – 21 Sep, 08.30', duration: 'Berlangsung 16 jam 30 menit' },
    { id: 'h5', category: 'other', place: 'Jl. Matraman Raya', area: 'Palmeriam', reports: 4, closedBy: 'Sistem SIGAP', period: '19 Sep, 13.15 – 15.40', duration: 'Pohon tumbang · 2 jam 25 menit' }
  ],
  search: {
    recent: ['Jl. Jatinegara Barat', 'Kampung Melayu', 'Jl. Otista Raya'],
    results: [
      { kind: 'street', name: 'Jl. Jatinegara Barat', detail: 'Kampung Melayu, Jatinegara · 350 m', active: 'Banjir berlangsung' },
      { kind: 'area', name: 'Kampung Melayu', detail: 'Kelurahan · Jatinegara, Jakarta Timur', active: '2 kejadian berlangsung' },
      { kind: 'street', name: 'Jl. Jatinegara Timur', detail: 'Bali Mester, Jatinegara · 900 m' },
      { kind: 'place', name: 'Terminal Kampung Melayu', detail: 'Patokan · Jl. Jatinegara Barat · 420 m' },
      { kind: 'area', name: 'Jatinegara Kaum', detail: 'Kelurahan · Pulo Gadung, Jakarta Timur' }
    ]
  },
  gallery: { items: [ { kind: 'photo', caption: 'Dilaporkan Rina S. · 16.10' }, { kind: 'photo', caption: 'Dilaporkan Dimas A. · 15.58' }, { kind: 'photo', sensitive: true, caption: 'Dilaporkan Warga (anonim) · 15.42' }, { kind: 'photo', caption: 'Dilaporkan Bayu P. · 15.20' } ] }
};
