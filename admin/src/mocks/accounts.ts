// Akun panel KHUSUS MODE MOCK (MSW, tidak pernah dikirim ke server mana pun). Satu kata sandi uji untuk semua akun;
// kode autentikator: 6 digit apa pun, kecuali 000000 = kode salah (controls.jsx). Daftar akun: src/mocks/fixtures/admin.json.
export const MOCK_PASSWORD = 'panel-uji-sigap';
export const WRONG_CODE = '000000';
export const MAX_CODE_ATTEMPTS = 5;
