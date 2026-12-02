# Menyambungkan frontend ke backend

Backend NestJS ada di **repo terpisah `SIGAPRI_BE`** (CLAUDE.md » Keputusan tambahan #26). Panduan lengkapnya — termasuk
produksi (Supabase, Twilio, Firebase) — ada di `docs/setup.md` repo itu. Dokumen ini hanya langkah sisi frontend.

Clone kedua repo **berdampingan** agar skrip lintas repo saling menemukan:
```
Documents/
  SIGAPRI_FE/   ← repo ini (android/, admin/, design/)
  SIGAPRI_BE/   ← backend
```
Kredensial **tidak pernah** di-commit: `android/local.properties` dan `admin/.env.local` di repo ini, `.env` di repo backend.

## 1. Jalankan backend lokal (tanpa konfigurasi)
Butuh Node.js 24. Di repo backend:
```bash
npm ci
npm run dev
```
Kode OTP (tanpa SMS), akun petugas, akun warga contoh, dan kredensial panel contoh muncul di log. `npm run dev:reset`
membuat ulang data contoh.

## 2. Aplikasi Android → backend lokal
1. Android Studio › **Build Variants** › `app` = **`prodDebug`** › **Run ▶** di emulator. Build debug otomatis memakai `http://10.0.2.2:3000` bila `sigap.api.url` kosong.
2. HP fisik lewat USB: `adb reverse tcp:3000 tcp:3000`, lalu isi `android/local.properties` dengan `sigap.api.url=http://localhost:3000` dan Rebuild. (Build debug hanya mengizinkan HTTP ke `10.0.2.2`/`localhost`/`127.0.0.1`.)
3. Set lokasi emulator ke Jakarta Timur (**Extended controls › Location**, mis. `-6.2249, 106.8667`) agar data contoh terlihat.

## 3. Panel web → backend lokal
```bash
cd admin
npm run dev:backend      # http://localhost:5173, tersambung ke http://localhost:3000
```

## 4. Uji asap Android ↔ backend (tanpa emulator)
1. Di repo backend: `npm run dev:reset > .data/dev-local.log` (log dibaca uji untuk mengambil kode OTP).
2. Di repo ini (PowerShell):
   ```powershell
   .\scripts\gw.ps1 :app:testProdDebugUnitTest --tests "*LiveBackendSmokeTest*" "-Psigap.liveApi=http://localhost:3000"
   ```
   Bila repo backend bukan folder saudara `../SIGAPRI_BE`, tambahkan `"-Psigap.liveOtpLog=<path repo backend>\.data\dev-local.log"`.

## 5. Konfigurasi produksi sisi frontend
- Android rilis: `android/local.properties` → `sigap.api.url=https://api.<domain>` (atau `-Psigap.api.url=…` di CI). Build rilis hanya mengizinkan HTTPS.
- Push FCM: empat nilai `sigap.firebase.appId / apiKey / projectId / senderId` di `android/local.properties`, disalin dari `google-services.json` (file itu sendiri tidak masuk repo). Tanpa nilai ini push nonaktif, fitur lain tetap jalan.
- Panel: `admin/.env.local` → `VITE_API_URL=https://api.<domain>`, lalu `npm run build`.

## 6. Data contoh
Backend memakai **snapshot** data contoh repo ini untuk seed dev dan uji kontrak. Setelah data contoh berubah
(`node tools/generate.mjs`), kabari tim backend agar menjalankan `npm run fixtures:sync` (`docs/koordinasi-fe-be.md`).
