window.SIGAP_T4 = {
  guidance: { text: 'Hindari Jl. Jatinegara Barat · genangan 50–70 cm', source: 'Imbauan BPBD DKI Jakarta · 15.20' },
  changes: [
    { kind: 'update', official: true, actor: 'BPBD DKI Jakarta · Andi P.', action: 'Update resmi diterbitkan', time: '15.20' },
    { kind: 'merge', actor: 'Sistem SIGAP', action: '3 laporan baru digabung ke kejadian ini', time: '14.48' },
    { kind: 'status', actor: 'Sistem SIGAP · aturan otomatis', action: 'Status diubah Belum terkonfirmasi → Berlangsung', reason: 'tiga akun berbeda melapor atau mengonfirmasi dalam radius 500 m', time: '13.58' },
    { kind: 'create', actor: 'Sistem SIGAP', action: 'Kejadian dibuat dari 1 laporan warga', time: '13.40' }
  ],
  dense: {
    pins: [
      { id: 'd1', category: 'flood', status: 'active', reports: 23, x: 160, y: 300 },
      { id: 'd2', category: 'road', status: 'single_report', x: 283, y: 300 },
      { id: 'd3', category: 'landslide', status: 'monitoring', reports: 4, x: 150, y: 446, pinLabel: 'Mereda · 3 jam lalu' },
      { id: 'd4', category: 'fire', status: 'active', reports: 9, x: 64, y: 178 },
      { id: 'd5', category: 'other', status: 'active', reports: 3, x: 296, y: 200 },
      { id: 'd6', category: 'flood', status: 'active', reports: 6, x: 96, y: 258 }
    ],
    clusters: [
      { id: 'c1', count: 4, categories: ['flood', 'road', 'other'], x: 250, y: 352 },
      { id: 'c2', count: 7, categories: ['flood', 'fire', 'landslide'], x: 96, y: 352 }
    ]
  },
  otherReport: { subtype: 'Pohon tumbang', place: 'Jl. Matraman Raya' },
  detailFire: {
    category: 'fire', status: 'active',
    title: 'Kebakaran rumah tinggal di Jl. Tegalan',
    area: 'Palmeriam, Matraman, Jakarta Timur',
    time: 'Mulai 16.10 · laporan terakhir 16.58',
    reports: 9, confirmations: 6,
    guidance: { text: 'Beri jalan untuk unit Damkar dari arah Jl. Matraman Raya', source: 'Imbauan Damkar Jakarta Timur · 16.40' },
    official: [ { agency: 'Damkar Jakarta Timur', time: '16.40', body: 'Empat unit dikerahkan. Warga diminta menjauh 50 meter dari lokasi dan memberi jalan untuk kendaraan pemadam.' } ],
    ai: { updated: '3 menit lalu', basis: '9 laporan warga', summary: 'Api terlihat dari lantai dua rumah di deret padat Jl. Tegalan. Asap tebal ke arah barat. Warga sekitar sudah keluar rumah.' },
    media: [ { kind: 'photo', caption: '16.32' }, { kind: 'photo', sensitive: true } ], mediaCount: 4,
    reportsList: [ { name: 'Warga (anonim)', distance: '60 m dari lokasi', text: 'Api dari lantai dua, asap tebal.', reportedAt: '16.12' }, { name: 'Bayu P.', distance: '150 m dari lokasi', text: 'Damkar sudah masuk gang, warga diminta menyingkir.', reportedAt: '16.45' } ],
    changes: [
      { kind: 'status', official: true, actor: 'Damkar Jakarta Timur · Rizal H.', action: 'Status diubah Belum terkonfirmasi → Berlangsung', reason: 'unit tiba di lokasi', time: '16.25' },
      { kind: 'create', actor: 'Sistem SIGAP', action: 'Kejadian dibuat dari 1 laporan warga', time: '16.10', last: true }
    ]
  },
  notifSettings: {
    types: [
      { key: 'area', label: 'Kejadian baru di Area Pantau', desc: 'Kejadian baru di dalam lingkaran yang kamu pilih.', on: true },
      { key: 'official', label: 'Update resmi dari instansi', desc: 'BPBD, Damkar, Dinas SDA, dan instansi lain.', on: true },
      { key: 'following', label: 'Kejadian yang kamu ikuti', desc: 'Termasuk perubahan status dan penggabungan.', on: true },
      { key: 'mine', label: 'Laporan Saya', desc: 'Saat laporanmu terkirim atau tergabung.', on: true },
      { key: 'ask', label: 'Pertanyaan “Masih terjadi?”', desc: 'Hanya untuk kejadian yang statusnya mereda.', on: false }
    ],
    quiet: { on: true, from: '22.00', to: '05.00' }
  },
  safety: {
    incident: 'Banjir · Jl. Bidara Raya (400 m dari Rumah)',
    contacts: [
      { name: 'Ibu', detail: 'Kontak darurat · WhatsApp', on: true },
      { name: 'Andi (suami)', detail: 'Kontak darurat · SMS', on: true },
      { name: 'Grup RT 04', detail: 'WhatsApp', on: false }
    ]
  }
};
