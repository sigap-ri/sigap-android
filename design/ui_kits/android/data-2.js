window.SIGAP_REPORTS = {
  place: { street: 'Jl. Kemanggisan Raya', area: 'Kemanggisan, Palmerah, Jakarta Barat', coords: '-6,1912, 106,7879' },
  draftText: 'Genangan setinggi lutut di depan pertigaan Kemanggisan Ilir. Motor mulai mogok.',
  processing: [
    { id: 'r5', category: 'flood', place: 'Jl. Kemanggisan Raya', text: 'Genangan setinggi lutut di depan pertigaan Kemanggisan Ilir. Motor mulai mogok.', reportedAt: '17.12', step: 0, highlight: true,
      media: [{ kind: 'photo', name: 'Foto 1', state: 'waiting' }, { kind: 'photo', name: 'Foto 2', state: 'waiting', sizeText: '640 KB' }] },
    { id: 'r4', category: 'road', place: 'Jl. Palmerah Barat', text: 'Pohon tumbang menutup separuh jalan dekat Stasiun Palmerah.', reportedAt: '16.58', sentAt: '16.59', step: 1,
      media: [{ kind: 'photo', name: 'Foto 1', state: 'uploading', progress: 0.64, sizeText: '410 dari 640 KB' }] },
    { id: 'r3', category: 'flood', place: 'Jl. Kemanggisan Utama', text: 'Air masuk halaman rumah warga RT 07, sekitar 30 cm.', reportedAt: '15.40', sentAt: '15.41', step: 2,
      media: [{ kind: 'photo', name: 'Foto 1', state: 'done' }, { kind: 'photo', name: 'Foto 2', state: 'retrying', progress: 0.3 }] }
  ],
  done: [
    { id: 'r2', category: 'flood', place: 'Jl. Kemanggisan Ilir', text: 'Air sudah sepaha di depan musala, arus deras dari arah Kali Grogol.', reportedAt: '14.05', sentAt: '14.20', step: 3, outcome: 'merged', incidentTitle: 'Banjir Jalan Kemanggisan Raya', outcomeDetail: 'Bersama 14 laporan warga lain',
      media: [{ kind: 'photo', name: '2 foto', state: 'done' }] },
    { id: 'r6', category: 'road', place: 'Jl. Palmerah Utara', text: 'Ada galian kabel, satu lajur ditutup. Kendaraan antre sampai depan pasar.', reportedAt: 'Kemarin, 08.10', sentAt: '08.10', step: 3, outcome: 'new', incidentTitle: 'Jalan tertutup Jl. Palmerah Utara', outcomeDetail: 'Laporan pertama untuk kejadian ini.', moderation: { time: 'Kemarin, 19.50', removed: true, reason: 'tidak ada konfirmasi warga sekitar' } },
    { id: 'r1', category: 'fire', place: 'Jl. Rawa Belong', text: 'Asap tebal dari deretan kios dekat pasar bunga.', reportedAt: 'Kemarin, 21.30', sentAt: '21.30', step: 3, outcome: 'new', incidentTitle: 'Kebakaran Jl. Rawa Belong', outcomeDetail: 'Laporan pertama. Menunggu konfirmasi warga sekitar.' }
  ]
};
