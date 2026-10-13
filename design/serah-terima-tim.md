# Serah Terima ke Tim — SIGAP RI

Dokumen ini untuk dipakai saat menjelaskan hasil desain ke tim dan menyepakati urutan kerja. Tiga bagian: cara menjelaskan, soal data dummy, dan urutan pengerjaan.

---

## 1. Cara menjelaskan ke tim

Jangan mulai dari layar. Mulai dari satu kalimat yang menjelaskan seluruh produk:

> **Banyak laporan warga digabung jadi satu kejadian, supaya peta menampilkan satu titik per kejadian — bukan satu titik per laporan.**

Kalau tim paham kalimat itu, sebagian besar keputusan desain jadi masuk akal sendiri. Kalau tidak, mereka akan menganggap penggabungan sebagai fitur tambahan, padahal itu inti produknya.

Setelah itu, jelaskan **tiga pembedaan** yang menentukan hampir semua tampilan:

1. **Report ≠ Incident.** Report itu kiriman satu orang. Incident itu kejadiannya. Keduanya punya siklus status sendiri.
2. **Resmi ≠ AI ≠ warga.** Tiga tingkat kepastian, tiga tampilan berbeda: kartu navy bergaris solid untuk instansi, kartu bergaris putus-putus untuk ringkasan AI, baris biasa untuk laporan warga. Ini bukan selera visual — ini mencegah orang salah menilai keandalan informasi.
3. **Status ≠ kategori.** Kategori dibedakan lewat **warna + ikon** (merah kebakaran, oranye banjir, kuning jalan tertutup, coklat longsor). Status dibedakan lewat **gaya pin** (penuh, garis luar, pudar, abu-abu). Kalau keduanya pakai warna, keduanya jadi tidak terbaca.

Lalu barulah tunjukkan layarnya, lewat `ui_kits/android/index.html`. Pakai tombol Berikutnya, jangan memilih-milih layar — biar tim melihat alurnya berurutan seperti pengguna.

**Urutan bacaan yang saya sarankan:**

| Untuk | Baca |
|---|---|
| Semua orang | `ui_kits/android/index.html` (prototipe), lalu `keputusan-produk.md` |
| Backend | `keputusan-produk.md` bagian 2–7, lalu file `ui_kits/android/data-*.js` |
| Frontend | `readme.md` bagian Visual Foundations, tab Design System, `components/*/*.prompt.md` |
| Tim AI | `keputusan-produk.md` bagian 2, 4, 5, dan 9 |
| QA | `guidelines/accessibility.html` dan `guidelines/type-mobile-rules.html` |

**Tiga hal yang harus disampaikan tegas**, karena kalau terlewat akan mahal diperbaiki:

- Kata `verified` tidak boleh muncul di nama field, endpoint, atau enum. Alurnya **Corroborate**, bukan Verify.
- Semua ukuran teks ditulis dalam **sp**, bukan dp.
- Kirim laporan **tidak boleh** menunggu jaringan. Selalu simpan lokal dulu.

---

## 2. Soal data dummy — tidak akan bentrok

Ini sudah diantisipasi. Data dummy **tidak tertanam di dalam komponen**. Semuanya terpisah di file sendiri:

```
ui_kits/android/data.js      data-2.js … data-7.js
```

Komponen dan layar membacanya lewat `window.SIGAP_*`. Jadi tidak ada satu pun nilai dummy yang perlu dicari-cari di dalam kode UI.

**Manfaatkan ini, jangan dibuang.** File-file itu adalah **contoh bentuk data yang harus dikembalikan backend**. Cara pakainya:

1. Backend membaca `data-*.js` sebagai acuan bentuk respons, lalu menulis skema API resminya.
2. Skema itu jadi satu sumber kebenaran. Kalau bentuknya beda dari dummy, **ubah dummy-nya**, jangan biarkan dua versi hidup bersamaan.
3. Jadikan file dummy itu sebagai **mock API** (bisa lewat MSW atau JSON statis). Frontend bekerja di atas mock, bukan menunggu backend.
4. Setelah API nyata siap, cukup ganti sumber datanya. Komponen tidak perlu disentuh.

Yang **tidak boleh** dilakukan: mengubah nilai dummy langsung di dalam komponen, atau frontend menunggu backend selesai sebelum mulai. Keduanya bikin pekerjaan dobel.

**Catatan penting:** dummy yang ada sekarang sengaja memakai nama jalan dan kelurahan Jakarta yang nyata (Jl. Jatinegara Barat, Kampung Melayu, Bidara Cina). Pertahankan saat membuat fixture baru. Lorem ipsum menyembunyikan masalah tata letak yang baru muncul di data asli — nama jalan Indonesia itu panjang.

---

## 3. Urutan pengerjaan

**Jangan serial FE → BE → AI.** Kalau serial, FE selesai duluan lalu menganggur, backend dikejar-kejar, dan AI datang paling akhir saat kontrak sudah beku sehingga harus dipaksakan masuk.

**Jangan juga tiga-tiganya jalan bebas dari hari pertama.** Tanpa kontrak yang disepakati, ketiganya akan mengarang bentuk data masing-masing dan bertemu dalam keadaan tidak cocok.

### Yang saya sarankan

**Minggu 0 — kontrak data, semua orang, satu meja.**
Belum ada yang ngoding. Keluarannya: skema entitas (User, Report, Incident, OfficialUpdate, AISummary, WatchArea, Notification) dan daftar endpoint. Bahannya sudah ada: `keputusan-produk.md` bagian 2–7 dan file `data-*.js`. Satu minggu di sini menghemat sebulan nanti.

Yang wajib disepakati di minggu ini:
- `Incident.status` empat nilai, dan siapa yang boleh mengubahnya.
- ID laporan **dibuat di klien** sebagai kunci idempotensi. Tanpa ini, kirim ulang saat sinyal timbul-tenggelam menghasilkan laporan ganda.
- **Dua timestamp**: waktu lapor dari jam HP, waktu terima dari server. Jam HP bisa salah; server yang menengahi.
- Media diunggah **terpisah** dari teks laporan.
- Operasi **split**, bukan hanya merge. Penggabungan harus bisa dibatalkan.

**Minggu 1 dan setelahnya — backend dan frontend berbarengan, di atas mock.**
Frontend bekerja melawan mock API dari `data-*.js`. Backend membangun yang nyata. Keduanya diuji terhadap kontrak yang sama, jadi penggabungannya tidak mengagetkan.

**AI: mulai dari aturan, bukan model.**
Ini bagian terpenting. Pencocokan yang sudah diputuskan — kategori sama, jarak ≤ 300 m, selisih ≤ 90 menit — itu **bukan AI, itu aturan deterministik**. Bisa ditulis dalam sehari, tanpa data latih, tanpa GPU.

Jadi:
- **Rilis pertama:** pencocokan pakai aturan tersebut. Ringkasan pakai LLM lewat API, karena itu memang tidak bisa diaturankan.
- **Setelah rilis:** data laporan nyata mulai terkumpul. Baru dari situ model pencocokan dilatih untuk menggantikan aturannya, tanpa mengubah kontrak API.

Keuntungannya: rilis tidak tersandera pekerjaan AI, dan model yang dibuat nanti dilatih dari data Jakarta asli, bukan data karangan.

**Urutan layar yang dikerjakan frontend:**
1. Peta + Detail kejadian (inti produk, dan yang paling sering dibuka)
2. Form Lapor + Laporan Saya (mekanisme offline, bagian paling rumit — kerjakan saat tenaga masih penuh)
3. Onboarding + masuk
4. Area Pantau + notifikasi
5. Feed
6. Mode petugas
7. Profil + halaman dokumen

Alasan urutannya: yang paling berisiko dikerjakan lebih awal. Kalau di tengah jalan ada yang harus dipotong, yang tersisa di bawah adalah yang paling bisa ditunda.

### Yang harus diuji di perangkat nyata, bukan di emulator

Tiga hal ini tidak akan terlihat di emulator dan paling sering jadi sumber masalah:
- Keterbacaan pin di atas peta asli pada HP kelas menengah ke bawah.
- Kirim laporan saat sinyal timbul-tenggelam, bukan saat mode pesawat. Mode pesawat itu keadaan bersih; sinyal lemah yang naik-turun jauh lebih kejam.
- Skala font 200% di Pengaturan HP.
