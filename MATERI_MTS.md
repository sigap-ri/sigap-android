# MATERI MTS — Referensi Kode Android (Kotlin + XML) untuk AI Agent

> **Mata kuliah:** Mobile Technology Solution (BINUS) · Dosen: Muhamad Keenan Ario · 2026
> **Buku acuan slide:** Forrester, Boudjnah & Dumbravan (2025), *How to Build Android Apps with Kotlin*, Packt.
> **Sumber file ini:** 12 deck slide sesi 1–12 (versi lengkap, sumber utama) + daftar topik silabus versi lama (untuk topik yang tidak ada kodenya, mis. bound service, threading, external storage, publishing).
>
> **Cara pakai:** taruh file ini di root project, lalu di `CLAUDE.md` / `AGENTS.md` tulis:
> `Sebelum menulis kode apa pun, baca dan patuhi MATERI_MTS.md (terutama Bagian 0).`

---

## Daftar Isi

- [0. Aturan wajib untuk agent](#0-aturan-wajib-untuk-agent)
- [1. Peta silabus 13 sesi](#1-peta-silabus-13-sesi)
- [2. Lookup cepat: kebutuhan fitur → materi](#2-lookup-cepat-kebutuhan-fitur--materi)
- [3. UI GUIDELINE — dasar desain](#3-ui-guideline--dasar-desain)
- [4. Materi per sesi + kode](#4-materi-per-sesi--kode)
  - [S1 Introduction to Android](#s1--introduction-to-android) · [S2 Activity Lifecycle](#s2--activity-lifecycle) · [S3 Multiple Activities & Intent](#s3--multiple-activities-intent--app-structure) · [S4 User Interface](#s4--user-interface-layout) · [S5 RecyclerView](#s5--recyclerview--adapter) · [S6 Menu, Themes, Settings](#s6--menu-themes--settings) · [S7 Data Persistence](#s7--data-persistence) · [S8 Fragment](#s8--fragment) · [S9 Services & WorkManager](#s9--services-foreground-service--workmanager) · [S10 Web Services](#s10--web-services-retrofit) · [S11 Location Based Services](#s11--location-based-services--maps) · [S12 Push Notification](#s12--notification--push-notification-fcm) · [S13 Publishing](#s13--project--publishing-app)
- [5. Gradle & Manifest cheat sheet](#5-gradle--manifest-cheat-sheet)
- [6. Errata slide (kode slide yang harus dikoreksi)](#6-errata-slide)
- [7. Larangan & anti-pattern](#7-larangan--anti-pattern)
- [8. Slot kode tambahan dari dosen/praktikum](#8-slot-kode-tambahan-dari-dosenpraktikum)

---

## 0. Aturan wajib untuk agent

### 0.1 Prioritas sumber kode (3 tingkat)

| Tier | Kapan dipakai | Yang harus dilakukan |
|---|---|---|
| **T1 — Ada di materi** | Fitur/sintaks yang kodenya ADA di slide (ditandai `[T1 · Sx]` di file ini) | **Pakai pola itu apa adanya**: class, method, API, struktur, dan urutan langkah yang sama. Boleh ganti nama variabel/teks/warna/field, **jangan ganti pendekatannya**. Kalau slide punya typo, pakai versi yang sudah dikoreksi di file ini (lihat [§6 Errata](#6-errata-slide)). |
| **T2 — Mirip, masih satu konteks** | Fitur tidak ada persis di slide, tapi topiknya disebut di slide/silabus atau merupakan lanjutan langsung dari pola slide (ditandai `[T2]`) | Pakai snippet `[T2]` di file ini. Kalau tidak ada juga, tulis kode baru yang **mengikuti gaya T1**: Kotlin, Activity/Fragment + layout XML, `findViewById`, Retrofit `Call` + `enqueue`, `SQLiteOpenHelper`/Room, `SharedPreferences`/DataStore, `NotificationCompat`, dst. Tandai di kode: `// [T2] mirip: <topik materi>` |
| **T3 — Di luar materi** | Hanya jika T1 dan T2 benar-benar tidak bisa memenuhi kebutuhan, atau user secara eksplisit minta | Pilih library resmi/populer yang paling kecil dampaknya (AndroidX, Google, Square). Tandai: `// [T3] di luar materi: <alasan>`. **Wajib disebut di ringkasan akhir.** |

### 0.2 Aturan keras (tidak boleh dilanggar tanpa izin user)

1. **Bahasa: Kotlin.** Bukan Java.
2. **UI: layout XML (View system).** Slide S4 eksplisit: *"This course will be focus on creating a layout with XML."* **Jetpack Compose = T3**, jangan dipakai kecuali diminta.
3. **Template project:** *Empty **Views** Activity* (bukan "Empty Activity" yang Compose), Language Kotlin, **Minimum SDK API 29**, build config **Kotlin DSL (`build.gradle.kts`)**.
4. **Ikuti konvensi project yang sudah ada dulu** (nama package, struktur folder, `findViewById` vs ViewBinding, version catalog `libs.versions.toml` vs string langsung). Konsistensi project > preferensi agent.
5. **Jangan jalankan network / database / I/O berat di main thread** (lihat [S9 Threading](#t2-threading-java-thread--coroutines)).
6. **Setiap permission** = deklarasi di `AndroidManifest.xml` + (jika runtime permission) request di kode dengan pola `registerForActivityResult` (pola slide S11).
7. **Jangan simpan API key / secret di source code.** Pakai `local.properties` (pola slide S11).
8. Desain mengikuti **[§3 UI Guideline](#3-ui-guideline--dasar-desain)** (Material 3).

### 0.3 Alur kerja agent per fitur

1. Identifikasi fitur → cari di [§2 Lookup](#2-lookup-cepat-kebutuhan-fitur--materi).
2. Buka section sesi yang dirujuk → ambil snippet `[T1]`; kalau kurang, lengkapi dengan `[T2]` di section yang sama.
3. Cek [§6 Errata](#6-errata-slide) untuk snippet yang dipakai.
4. Cek [§5 Gradle & Manifest](#5-gradle--manifest-cheat-sheet): dependency + permission + deklarasi komponen (`<activity>`, `<service>`).
5. Tulis kode + tandai `[T2]` / `[T3]` bila bukan T1.
6. Tutup dengan laporan (format 0.4).

### 0.4 Format laporan akhir agent

```
| Fitur              | Tier | Sumber di MATERI_MTS.md          | Catatan            |
|--------------------|------|----------------------------------|--------------------|
| List laporan       | T1   | S5 RecyclerView                  | + click listener T2|
| Simpan sesi login  | T1   | S7 SharedPreferences             |                    |
| Load gambar URL    | T3   | — (Glide)                        | tidak ada di materi|
```
Tabel ini berguna untuk presentasi project (S13): bisa langsung menunjukkan fitur mana memakai materi sesi berapa.

### 0.5 Legenda label di file ini

- `[T1 · S7]` → kode/konsep diambil dari slide sesi 7 (sudah dirapikan agar compile; koreksi dicatat).
- `[T2]` → bukan dari slide; pelengkap yang masih satu konteks dengan pola slide.
- `> ⚠️ Koreksi slide:` → bagian slide yang salah/tidak compile dan versi benarnya.

---

## 1. Peta silabus 13 sesi

| Sesi | Judul | LO | Topik (isi slide) |
|---|---|---|---|
| S1 | Introduction to Android | LO1 | What is Android, Kotlin vs Java, Android Architecture, Android Studio, Running first app (emulator/AVD) |
| S2 | Activity Lifecycle | LO2, LO3 | Activity, lifecycle callbacks, activity monitoring (lifetime), kill likelihood, **Android (Material 3) Components = UI guideline** |
| S3 | Multiple Activities & Intent | LO2, LO3 | Multiple activities (task), Intent explicit/implicit, komponen Intent, Action (VIEW/SEND/DIAL/EDIT), App Structure (UI/Data/Domain layer) |
| S4 | User Interface | LO2, LO3 | View & ViewGroup, layout XML, `setContentView`, LinearLayout, RelativeLayout, ConstraintLayout (+CardView), Compose (hanya pengenalan) |
| S5 | RecyclerView & Adapter | LO2, LO3 | RecyclerView, ViewHolder, Adapter, LayoutManager, implementasi lengkap |
| S6 | Menu, Themes & Settings | LO2, LO3 | Option menu, Context menu, Popup menu, Styles & Themes, Settings (Preference library) |
| S7 | Data Persistence | LO2, LO3 | App-specific storage (internal), SharedPreferences, DataStore, SQLite (`SQLiteOpenHelper`), Room |
| S8 | Fragment | LO2–LO4 | Fragment, lifecycle, `FragmentContainerView`, FragmentManager, FragmentTransaction |
| S9 | Services | LO2–LO4 | Background work (async / background / foreground), Service (started/bound), Foreground Service, WorkManager |
| S10 | Web Services | LO2–LO4 | REST, URI, HTTP method, JSON, Retrofit + Gson, `enqueue` |
| S11 | Location Based Services | LO2–LO4 | GPS / Cell-ID / WPS, location permission (foreground/background, coarse/fine), Maps SDK |
| S12 | Push Notification | LO2–LO4 | Notification anatomy, channel, `NotificationCompat`, POST_NOTIFICATIONS, push vs local, FCM |
| S13 | Project & Publishing App | LO2–LO4 | Launching app on Google Play, project presentation *(tidak ada deck lengkap → isi [T2])* |

LO1: Explain the Kotlin Programming language concept on Android · LO2: Describe the main features of Android Programming and Android Software Development · LO3: Produce simple Mobile Application using the main features of Android · LO4: Mobile Application based on Android platform.

---

## 2. Lookup cepat: kebutuhan fitur → materi

| Kebutuhan | Pakai | Tier | Lihat |
|---|---|---|---|
| Halaman/layar baru | Activity + layout XML, daftar di manifest | T1 | S1, S3 |
| Pindah layar + kirim data | Intent eksplisit + `putExtra` / `getStringExtra` | T1/T2 | S3 |
| Kirim object antar layar | `@Parcelize` + `putExtra` | T2 | S3 |
| Terima hasil balik dari layar lain / buka kamera / galeri | Activity Result API (`registerForActivityResult`) | T2 | S3 |
| Buka browser / telepon / share | Intent implisit `ACTION_VIEW` / `ACTION_DIAL` / `ACTION_SEND` | T1 (konsep) / T2 (kode) | S3 |
| Susun form / layar | LinearLayout, RelativeLayout, ConstraintLayout | T1 | S4 |
| Tombol, card, dialog, list, badge, progress, nav bar, checkbox, radio, switch, date/time picker, text field | Komponen Material 3 | T1 (desain) / T2 (kode) | §3 |
| Daftar data (list/grid) | RecyclerView + Adapter + ViewHolder + LayoutManager | T1 | S5 |
| Klik item list | Lambda callback di Adapter | T2 | S5 |
| Menu titik tiga / ikon di app bar | Option menu | T1 | S6 |
| Aksi pada item (edit/hapus) | Popup menu (disarankan untuk RecyclerView) / Context menu | T1 | S6 |
| Warna, font, gaya konsisten, dark mode | Styles & Themes (`themes.xml`) | T1 | S6, §3 |
| Halaman pengaturan | Preference library (`PreferenceFragmentCompat`) | T1 | S6 |
| Simpan file teks/JSON lokal | `filesDir`, `openFileOutput`, `openFileInput` | T1 | S7 |
| Simpan data kecil (sesi login, flag, setting) | SharedPreferences (atau DataStore) | T1 | S7 |
| Simpan data terstruktur offline | SQLite (`SQLiteOpenHelper`) atau Room | T1 | S7 |
| Satu layar dengan beberapa bagian / tab / bottom nav | Fragment + FragmentManager | T1 | S8 |
| Proses jalan terus walau layar ditutup (musik, upload, tracking) | Foreground Service | T1 + T2 | S9 |
| Tugas latar yang boleh ditunda / berkala / harus tetap jalan setelah restart | WorkManager | T1 | S9 |
| Proses berat tanpa freeze UI | Thread / coroutine | T2 | S9 |
| Ambil / kirim data ke server (REST API) | Retrofit + Gson + `enqueue` | T1 | S10 |
| Upload foto ke server | Retrofit `@Multipart` | T2 | S10 |
| Minta izin lokasi | `RequestMultiplePermissions` | T1 | S11 |
| Ambil koordinat pengguna | FusedLocationProviderClient | T2 | S11 |
| Tampilkan peta + marker | Maps SDK (`SupportMapFragment`, `addMarker`, `moveCamera`) | T1 | S11 |
| Notifikasi lokal | NotificationChannel + NotificationCompat + permission | T1 | S12 |
| Notifikasi dari server | Firebase Cloud Messaging | T1 (konsep) / T2 (kode) | S12 |
| Rilis ke Play Store / build release | Signed AAB + Play Console | T2 | S13 |
| Load gambar dari URL | Glide / Coil | **T3** | — |
| UI deklaratif (Compose) | — | **T3 (dilarang default)** | S4 |

---

## 3. UI GUIDELINE — dasar desain

> Sumber: S2 *Android Components* (Material 3, m3.material.io), S6 *Why Design Matters* / *Styles & Themes*, S12 *Notification anatomy & reminder*, S11 *Best practices*, S8 *Large vs small screen*. **Jadikan bagian ini acuan desain semua layar.**

### 3.1 Prinsip desain (dari slide)

1. **Pakai komponen Material 3 sesuai fungsinya** — 6 kategori: *Action, Containment, Communication, Navigation, Selection, Text input* (S2).
2. **Hierarki aksi yang jelas** (S6, contoh layar LOG IN ❌ vs ✅):
   - ❌ Semua tombol filled sama kuat (LOGIN ME, SIGN UP, FORGOT PASSWORD? semuanya biru penuh).
   - ✅ **Satu aksi utama = filled button** (LOGIN ME) · **aksi kedua = outlined button** (SIGN UP) · **aksi ketiga = text button/link** (Forgot Password?).
3. **Setiap tombol punya state** (S6): **Default, Pressed, Hover, Disabled, Loading**. Disabled = abu-abu & tidak bisa diklik; Loading = indikator berputar, tombol tidak bisa diklik ulang.
4. **Dukung tema Light & Dark** (S6, contoh *Material Light* vs *Material Dark*) → pakai parent theme `DayNight`, warna lewat atribut tema, bukan hardcode.
5. **Konsistensi lewat Style & Theme** (S6): ulangan atribut → jadikan `style`; extend style yang sudah ada; theme dipasang di `<application>`/`<activity>`.
6. **Menu**: aksi penting tampil sebagai ikon di app bar (`showAsAction="ifRoom"`), sisanya di overflow (⋮); aksi untuk satu item → contextual/popup menu (S6).
7. **Layout responsif**: layar besar → navigation drawer + grid; layar kecil → bottom navigation + list linear. Pisahkan bagian UI dengan Fragment (S8).
8. **Notifikasi** (S12): judul & teks jelas dan ringkas, tanpa jargon; ikon mudah dikenali; tambahkan action button untuk aksi cepat.
9. **Lokasi** (S11): minta *approximate* (coarse) bila cukup; jelaskan alasan sebelum minta; aplikasi **tetap bisa dipakai** walau izin ditolak; hindari background location.
10. **[T2] Tambahan praktis**: ukuran teks pakai `sp`, dimensi pakai `dp`; target sentuh min. 48dp; ikon tanpa teks wajib punya `android:contentDescription`; semua teks di `res/values/strings.xml` (pola slide S4: `@string/to`, `@string/send`).

### 3.2 Katalog komponen M3 → widget XML

Komponen di kolom kiri = isi slide S2 (T1 sebagai desain). Kolom widget = implementasi XML yang dipakai (T2 karena slide hanya gambar). Dengan tema `Theme.Material3.*`, tag biasa `<Button>`, `<CheckBox>`, `<RadioButton>`, `<TextView>` otomatis di-inflate jadi versi Material.

| Kategori | Komponen (slide S2) | Widget XML |
|---|---|---|
| **Action** | Common Button ("Make a Payment") | `<Button>` (filled) / style `Widget.Material3.Button.OutlinedButton` / `...TextButton` / `...TonalButton` |
| | Floating Action Button (ikon pensil) | `com.google.android.material.floatingactionbutton.FloatingActionButton` |
| | Icon Button (⚙) | `<ImageButton>` atau `<Button style="?attr/materialIconButtonStyle" app:icon=...>` |
| | Segmented Button (Songs/Albums/Podcasts) | `com.google.android.material.button.MaterialButtonToggleGroup` |
| **Containment** | Card ("Bruno Mars World Tour" + Buy Ticket) | `com.google.android.material.card.MaterialCardView` |
| | Dialog ("Purchase Confirmation", Cancel/Confirm) | `MaterialAlertDialogBuilder` |
| | List (avatar + nama bold + teks + waktu, dipisah divider) | `RecyclerView` + item layout (S5) |
| **Communication** | Badges (angka merah di ikon) | `BadgeDrawable` via `bottomNav.getOrCreateBadge(...)` |
| | Progress Indicator (garis di bawah app bar) | `LinearProgressIndicator` / `CircularProgressIndicator` |
| | Tooltip ("Calendar") | `android:tooltipText="..."` |
| **Navigation** | Top app bar (← Title + ikon aksi + ⋮) | `com.google.android.material.appbar.MaterialToolbar` |
| | Navigation Bar (bawah, 3–5 tujuan) | `BottomNavigationView` |
| | Bottom App Bar (ikon + FAB) | `BottomAppBar` |
| | Navigation Drawer (Title, Section header, Label 100+) | `DrawerLayout` + `NavigationView` |
| **Selection** | Checkbox | `<CheckBox>` |
| | Radio Button | `<RadioGroup>` + `<RadioButton>` |
| | Switch | `com.google.android.material.materialswitch.MaterialSwitch` |
| | Date & Time Picker | `MaterialDatePicker`, `MaterialTimePicker` |
| **Text input** | Text field filled & outlined + ikon clear (ⓧ) | `TextInputLayout` + `TextInputEditText`, `app:endIconMode="clear_text"` |

### 3.3 Snippet komponen `[T2]`

**Hierarki tombol (primary / secondary / tertiary)** — implementasi contoh LOG IN ✅ di slide S6:

```xml
<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:padding="16dp">

    <com.google.android.material.textfield.TextInputLayout
        android:id="@+id/emailLayout"
        style="@style/Widget.Material3.TextInputLayout.OutlinedBox"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:hint="@string/email"
        app:endIconMode="clear_text">
        <com.google.android.material.textfield.TextInputEditText
            android:id="@+id/emailEditText"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:inputType="textEmailAddress" />
    </com.google.android.material.textfield.TextInputLayout>

    <com.google.android.material.textfield.TextInputLayout
        android:id="@+id/passwordLayout"
        style="@style/Widget.Material3.TextInputLayout.OutlinedBox"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="8dp"
        android:hint="@string/password"
        app:endIconMode="password_toggle">
        <com.google.android.material.textfield.TextInputEditText
            android:id="@+id/passwordEditText"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:inputType="textPassword" />
    </com.google.android.material.textfield.TextInputLayout>

    <!-- Primary: filled (satu saja per layar) -->
    <Button
        android:id="@+id/loginButton"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="16dp"
        android:text="@string/login" />

    <!-- Secondary: outlined -->
    <Button
        android:id="@+id/signUpButton"
        style="@style/Widget.Material3.Button.OutlinedButton"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:text="@string/sign_up" />

    <!-- Tertiary: text button -->
    <Button
        android:id="@+id/forgotButton"
        style="@style/Widget.Material3.Button.TextButton"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="center_horizontal"
        android:text="@string/forgot_password" />
</LinearLayout>
```
> Root layout yang memakai atribut `app:` wajib punya `xmlns:app="http://schemas.android.com/apk/res-auto"`.

**State tombol (Disabled & Loading)**:

```kotlin
// Disabled
loginButton.isEnabled = emailEditText.text?.isNotBlank() == true

// Loading: kunci tombol selama proses, kembalikan setelah selesai
fun setLoading(isLoading: Boolean) {
    loginButton.isEnabled = !isLoading
    loginButton.text = if (isLoading) getString(R.string.loading) else getString(R.string.login)
    progressIndicator.visibility = if (isLoading) View.VISIBLE else View.GONE
}
// Pressed & hover sudah otomatis (ripple Material).
```

**Validasi text field (error state)**:

```kotlin
val email = emailEditText.text.toString().trim()
if (email.isEmpty()) {
    emailLayout.error = getString(R.string.error_required)
    return
} else {
    emailLayout.error = null
}
```

**Dialog konfirmasi** (pola "Purchase Confirmation" di slide):

```kotlin
MaterialAlertDialogBuilder(this)
    .setTitle("Purchase Confirmation")
    .setMessage("Are you sure to purchase this ticket? The payment will be deducted automatically to your bank account.")
    .setNegativeButton("Cancel") { dialog, _ -> dialog.dismiss() }
    .setPositiveButton("Confirm") { _, _ -> /* jalankan proses */ }
    .show()
```

**Card** (pola "Bruno Mars World Tour / Buy Ticket"):

```xml
<com.google.android.material.card.MaterialCardView
    style="@style/Widget.Material3.CardView.Outlined"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_margin="16dp">
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical">
        <ImageView
            android:id="@+id/cardImage"
            android:layout_width="match_parent"
            android:layout_height="120dp"
            android:scaleType="centerCrop"
            android:contentDescription="@string/event_image" />
        <TextView
            android:id="@+id/cardTitle"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_margin="16dp"
            android:text="Bruno Mars World Tour"
            android:textAppearance="?attr/textAppearanceTitleMedium" />
        <Button
            android:id="@+id/buyButton"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_gravity="end"
            android:layout_margin="16dp"
            android:text="Buy Ticket" />
    </LinearLayout>
</com.google.android.material.card.MaterialCardView>
```

**Selection: checkbox, radio, switch**:

```xml
<CheckBox
    android:id="@+id/agreeCheckBox"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:text="@string/agree_terms" />

<RadioGroup
    android:id="@+id/visitTypeGroup"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content">
    <RadioButton android:id="@+id/radioBusiness" android:layout_width="wrap_content"
        android:layout_height="wrap_content" android:text="Business" android:checked="true" />
    <RadioButton android:id="@+id/radioSocial" android:layout_width="wrap_content"
        android:layout_height="wrap_content" android:text="Social" />
</RadioGroup>

<com.google.android.material.materialswitch.MaterialSwitch
    android:id="@+id/notifSwitch"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:text="@string/enable_notification" />
```

```kotlin
agreeCheckBox.setOnCheckedChangeListener { _, isChecked -> loginButton.isEnabled = isChecked }
visitTypeGroup.setOnCheckedChangeListener { _, checkedId ->
    val type = when (checkedId) {
        R.id.radioBusiness -> "Business"
        R.id.radioSocial -> "Social"
        else -> ""
    }
}
notifSwitch.setOnCheckedChangeListener { _, isChecked -> /* simpan ke SharedPreferences (S7) */ }
```

**Date & Time Picker**:

```kotlin
val datePicker = MaterialDatePicker.Builder.datePicker()
    .setTitleText("Select date")
    .build()
datePicker.addOnPositiveButtonClickListener { selectionMillis ->
    val text = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(selectionMillis))
    dateTextView.text = text
}
datePicker.show(supportFragmentManager, "DATE_PICKER")

val timePicker = MaterialTimePicker.Builder()
    .setTimeFormat(TimeFormat.CLOCK_24H)
    .setHour(7).setMinute(0)
    .setTitleText("Select time")
    .build()
timePicker.addOnPositiveButtonClickListener {
    timeTextView.text = String.format(Locale.getDefault(), "%02d:%02d", timePicker.hour, timePicker.minute)
}
timePicker.show(supportFragmentManager, "TIME_PICKER")
```

**Communication: progress, badge, tooltip, FAB**:

```xml
<com.google.android.material.progressindicator.LinearProgressIndicator
    android:id="@+id/progressIndicator"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:indeterminate="true"
    android:visibility="gone" />

<ImageButton
    android:id="@+id/calendarButton"
    android:layout_width="48dp"
    android:layout_height="48dp"
    android:src="@drawable/ic_calendar"
    android:background="?attr/selectableItemBackgroundBorderless"
    android:contentDescription="@string/calendar"
    android:tooltipText="@string/calendar" />

<com.google.android.material.floatingactionbutton.FloatingActionButton
    android:id="@+id/addFab"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_gravity="bottom|end"
    android:layout_margin="16dp"
    android:src="@drawable/ic_edit"
    android:contentDescription="@string/add" />
```

```kotlin
// Badge pada item bottom navigation
bottomNav.getOrCreateBadge(R.id.nav_notification).apply {
    isVisible = true
    number = 1
}
```

**Segmented button**:

```xml
<com.google.android.material.button.MaterialButtonToggleGroup
    android:id="@+id/categoryToggle"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    app:singleSelection="true"
    app:selectionRequired="true"
    app:checkedButton="@+id/btnSongs">
    <Button android:id="@+id/btnSongs" style="?attr/materialButtonOutlinedStyle"
        android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="Songs" />
    <Button android:id="@+id/btnAlbums" style="?attr/materialButtonOutlinedStyle"
        android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="Albums" />
    <Button android:id="@+id/btnPodcasts" style="?attr/materialButtonOutlinedStyle"
        android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="Podcasts" />
</com.google.android.material.button.MaterialButtonToggleGroup>
```

```kotlin
categoryToggle.addOnButtonCheckedListener { _, checkedId, isChecked ->
    if (isChecked) { /* filter data sesuai checkedId */ }
}
```

**Navigation: top app bar + bottom navigation** → lihat [S6 Toolbar](#t2-app-bar-wajib-untuk-option-menu-kalau-tema-noactionbar) dan [S8 Bottom navigation](#t2-bottom-navigation--fragment).

### 3.4 Tema aplikasi `[T2]` (versi project baru, konsisten dengan S6)

Project baru Android Studio memakai `res/values/themes.xml` (bukan `styles.xml` seperti slide). Ubah warna di sini, bukan di layout:

```xml
<!-- res/values/themes.xml -->
<resources>
    <style name="Base.Theme.MyApp" parent="Theme.Material3.DayNight.NoActionBar">
        <item name="colorPrimary">@color/primary</item>
        <item name="colorOnPrimary">@color/on_primary</item>
        <item name="colorSecondary">@color/secondary</item>
        <item name="colorError">@color/error</item>
    </style>
    <style name="Theme.MyApp" parent="Base.Theme.MyApp" />
</resources>
```
- Override warna mode gelap di `res/values-night/themes.xml`.
- Warna di `res/values/colors.xml`. Palet M3 bisa dibuat dengan Material Theme Builder.
- Style komponen yang diulang → buat `style` sendiri yang extend style Material (pola S6 "Extend and Customize Style").

### 3.5 Anatomi notifikasi (S12)

1 Small icon (wajib, `setSmallIcon`) · 2 App name (sistem) · 3 Timestamp (sistem) · 4 Large icon (opsional, `setLargeIcon`) · 5 Title (`setContentTitle`) · 6 Text (`setContentText`). Disarankan menambah action button (`addAction`).

---

## 4. Materi per sesi + kode

### S1 — Introduction to Android

**Konsep [T1 · S1]**
- Android: OS berbasis Linux, dibeli Google 2005. Versi terbaru di slide: Android 16. Sejak Android 10 banyak perubahan (permission, struktur kode, library deprecated).
- Kotlin diperkenalkan 2016, jadi bahasa utama (preferred) sejak 2019. **Seluruh mata kuliah memakai Kotlin.** Kelebihan: expressive & concise, safer code (null safety), interoperable dengan Java, structured concurrency (coroutines).
- Arsitektur Android (5 layer): Linux Kernel → Libraries & Android Runtime (ART) → Application Framework → Applications.
- Android Studio = IDE resmi. Buat project: **New Project → Empty Views Activity → Language Kotlin → Minimum SDK API 29 ("Q"; Android 10) → Build configuration language Kotlin DSL (build.gradle.kts)**.
- Emulator: Device Manager → (+) → pilih device → pilih system image (pakai image **Google Play** kalau butuh Maps/FCM) → beri nama AVD → Run ▶.

| Android | Code name | API |
|---|---|---|
| 10 | Q | 29 |
| 11 | R | 30 |
| 12 / 12L | S / Sv2 | 31 / 32 |
| 13 | Tiramisu | 33 |
| 14 | Upside Down Cake | 34 |
| 15 | Vanilla Ice Cream | 35 |
| 16 | Baklava | 36 |

**Activity pertama [T1 · S1]**

```kotlin
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
    }
}
```

**Kotlin vs Java [T1 · S1]**

```kotlin
// Kotlin: class + constructor + getter/setter ringkas
class MyClass(private var myField: Int) {
    fun getMyField() = myField
    fun setMyField(value: Int) { myField = value }
}

// Kotlin: click listener pakai lambda (bukan anonymous class seperti Java)
saveBtn.setOnClickListener {
    // do process here
}
```

**Kotlin dasar yang sering dipakai [T2]**

```kotlin
val name = "Budi"                 // immutable
var count = 0                     // mutable
val email: String? = null         // nullable
val length = email?.length ?: 0   // safe call + elvis
email?.let { Log.d("TAG", it) }   // jalan kalau tidak null
lateinit var recyclerView: RecyclerView

data class User(val id: Int, val name: String, val email: String?)

val users = listOf(User(1, "John", null), User(2, "Jane", "jane@mail.com"))
val names = users.filter { it.email != null }.map { it.name }

val label = when (count) {
    0 -> "kosong"
    in 1..9 -> "sedikit"
    else -> "banyak"
}

object Constants { const val BASE_URL = "https://testapi.io/" }

class MainActivity : AppCompatActivity() {
    companion object { private const val TAG = "MainActivity" }
}
```

> **[T2] Catatan template baru:** kalau `targetSdk` ≥ 35, template Android Studio menambahkan `enableEdgeToEdge()` + `ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) {...}` di `onCreate`. **Jangan dihapus**; pastikan root layout punya `android:id="@+id/main"`, supaya konten tidak tertutup status bar.

---

### S2 — Activity Lifecycle

**Konsep [T1 · S2]**
- Activity = satu window/halaman + satu hierarki view; menangani interaksi user; bisa memanggil activity lain (di app yang sama atau app lain).
- Activity dikelola dalam *activity stack*. Foreground = running; kehilangan fokus = paused; tertutup penuh = stopped; paused/stopped bisa di-kill sistem.
- Callback: `onCreate()` (dibuat) → `onStart()` (terlihat) → `onResume()` (mulai interaksi) → `onPause()` (di-pause) → `onStop()` (tidak terlihat) → `onDestroy()` (dihancurkan); `onRestart()` (dari stopped kembali jalan).
- **Lifetime:** Entire = `onCreate`→`onDestroy` (setup global & release resource) · Visible = `onStart`→`onStop` · Foreground = `onResume`→`onPause` (kode di sini harus ringan).

| Kemungkinan di-kill | Process state | Activity state |
|---|---|---|
| Paling kecil | Foreground (focus) | Resumed |
| Kecil | Visible (no focus) | Started/Paused |
| Lebih besar | Background (invisible) | Stopped |
| Paling besar | Empty | Destroyed |

**Contoh lifecycle: Music Player [T1 · S2]**

```kotlin
class MainActivity : AppCompatActivity() {
    private var mediaPlayer: MediaPlayer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        val musicUrl = "https://...../music.mp3"
        mediaPlayer = MediaPlayer().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build()
            )
            setDataSource(musicUrl)
            prepare()
            start()
        }
    }

    override fun onResume() {
        super.onResume()
        mediaPlayer?.start()
    }

    override fun onPause() {
        super.onPause()
        mediaPlayer?.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        mediaPlayer?.release()
    }
}
```
> ⚠️ Koreksi slide: deklarasikan `private var mediaPlayer: MediaPlayer? = null` (tidak ada di slide). URL online butuh permission `INTERNET`. `prepare()` untuk URL online memblok UI → **[T2]** ganti dengan `prepareAsync()` + `setOnPreparedListener { it.start() }`.

**Log semua callback + simpan state saat rotasi [T2]**

```kotlin
class MainActivity : AppCompatActivity() {
    private var counter = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        counter = savedInstanceState?.getInt(KEY_COUNTER) ?: 0
        Log.d(TAG, "onCreate")
    }
    override fun onStart() { super.onStart(); Log.d(TAG, "onStart") }
    override fun onResume() { super.onResume(); Log.d(TAG, "onResume") }
    override fun onPause() { super.onPause(); Log.d(TAG, "onPause") }
    override fun onStop() { super.onStop(); Log.d(TAG, "onStop") }
    override fun onRestart() { super.onRestart(); Log.d(TAG, "onRestart") }
    override fun onDestroy() { super.onDestroy(); Log.d(TAG, "onDestroy") }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_COUNTER, counter)
    }

    companion object {
        private const val TAG = "MainActivity"
        private const val KEY_COUNTER = "counter"
    }
}
```
Lihat hasilnya di **Logcat** (filter `tag:MainActivity`).

**Android Components (Material 3)** → sudah dirangkum di [§3 UI Guideline](#3-ui-guideline--dasar-desain).

---

### S3 — Multiple Activities, Intent & App Structure

**Konsep [T1 · S3]**
- Rangkaian beberapa activity = *task*. Pindah antar komponen memakai **Intent** (messaging object). Kegunaan: start Activity, start Service, deliver Broadcast.
- **Explicit intent**: tujuan disebut jelas (nama class). **Implicit intent**: hanya menyebut aksi umum, app lain yang menangani.
- Isi Intent: Component name, Action, Data, Category, Extras, Flags.
- Action umum: `ACTION_VIEW`, `ACTION_SEND`, `ACTION_DIAL`, `ACTION_EDIT`.

**Kirim data ke activity lain [T1 · S3]**

```kotlin
const val EXTRA_MESSAGE = "com.example.myfirstapp.MESSAGE"

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
    }

    /** Called when the user taps the Send button */
    fun sendMessage(view: View) {
        val editText = findViewById<EditText>(R.id.editTextTextPersonName)
        val message = editText.text.toString()
        val intent = Intent(this, DisplayMessageActivity::class.java).apply {
            putExtra(EXTRA_MESSAGE, message)
        }
        startActivity(intent)
    }
}
```
Tombol di XML memanggil `android:onClick="sendMessage"`. **[T2]** alternatif yang lebih umum: `findViewById<Button>(R.id.sendButton).setOnClickListener { ... }` (gaya slide S1).

**Terima data + daftar activity [T2]**

```kotlin
class DisplayMessageActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_display_message)
        val message = intent.getStringExtra(EXTRA_MESSAGE)
        findViewById<TextView>(R.id.textView).text = message
    }
}
```
```xml
<!-- AndroidManifest.xml, di dalam <application> -->
<activity
    android:name=".DisplayMessageActivity"
    android:parentActivityName=".MainActivity" />
```

**Kirim object (Parcelable) [T2]**

```kotlin
// build.gradle.kts (app): plugins { id("kotlin-parcelize") }
@Parcelize
data class Report(val id: Int, val title: String, val description: String) : Parcelable

// kirim
startActivity(Intent(this, DetailActivity::class.java).putExtra(EXTRA_REPORT, report))
// terima (aman untuk semua API level)
val report = IntentCompat.getParcelableExtra(intent, EXTRA_REPORT, Report::class.java)
```

**Intent implisit [T2]** (action-nya ada di slide)

```kotlin
// ACTION_VIEW: buka URL / aplikasi peta
startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://binus.ac.id")))
startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:-6.2,106.8?q=-6.2,106.8")))

// ACTION_DIAL: buka dialer (tanpa permission CALL_PHONE)
startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:112")))

// ACTION_SEND: share teks
val send = Intent(Intent.ACTION_SEND).apply {
    type = "text/plain"
    putExtra(Intent.EXTRA_TEXT, "Halo dari aplikasi kami!")
}
startActivity(Intent.createChooser(send, "Bagikan via"))
```

**Terima hasil balik / kamera / galeri — Activity Result API [T2]**

```kotlin
// 1) Ambil hasil dari activity sendiri (pengganti startActivityForResult yang deprecated)
private val editLauncher = registerForActivityResult(
    ActivityResultContracts.StartActivityForResult()
) { result ->
    if (result.resultCode == Activity.RESULT_OK) {
        val newName = result.data?.getStringExtra(EXTRA_NAME)
    }
}
// panggil: editLauncher.launch(Intent(this, EditActivity::class.java))
// di EditActivity: setResult(RESULT_OK, Intent().putExtra(EXTRA_NAME, "Baru")); finish()

// 2) Pilih foto dari galeri (tanpa permission storage)
private val pickImage = registerForActivityResult(
    ActivityResultContracts.PickVisualMedia()
) { uri ->
    if (uri != null) imageView.setImageURI(uri)
}
// panggil: pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))

// 3) Ambil foto dari kamera (butuh FileProvider)
private var photoUri: Uri? = null
private val takePicture = registerForActivityResult(
    ActivityResultContracts.TakePicture()
) { success ->
    if (success) imageView.setImageURI(photoUri)
}
private fun openCamera() {
    val dir = File(cacheDir, "images").apply { mkdirs() }
    val file = File.createTempFile("IMG_", ".jpg", dir)
    val uri = FileProvider.getUriForFile(this, "$packageName.fileprovider", file)
    photoUri = uri
    takePicture.launch(uri)
}
```
```xml
<!-- AndroidManifest.xml (dalam <application>) -->
<provider
    android:name="androidx.core.content.FileProvider"
    android:authorities="${applicationId}.fileprovider"
    android:exported="false"
    android:grantUriPermissions="true">
    <meta-data
        android:name="android.support.FILE_PROVIDER_PATHS"
        android:resource="@xml/file_paths" />
</provider>

<!-- res/xml/file_paths.xml -->
<paths>
    <cache-path name="images" path="images/" />
</paths>
```
> Kalau manifest mendeklarasikan `android.permission.CAMERA`, permission itu wajib di-grant dulu sebelum `TakePicture`. Kalau tidak dideklarasikan, tidak perlu.

**App Structure [T1 · S3]** (rekomendasi arsitektur dari slide)
- **UI Layer**: *UI elements* (Activity/Fragment/View) + *State holders* (menyimpan data, expose ke UI, handle logic).
- **Data Layer**: business logic; terdiri dari *Repositories* yang masing-masing punya 0..n *Data Sources* (lokal: SQLite/Room/SharedPreferences; remote: Retrofit). Fungsi: expose data, sentralisasi perubahan, resolve konflik antar sumber, abstraksi sumber data.
- **Domain Layer (opsional)**: *use case/interactor*, satu use case = satu fungsi; pakai hanya kalau logic kompleks/dipakai ulang.

**Struktur package yang disarankan [T2]**

```
com.example.app/
├── ui/                 ← UI layer: Activity, Fragment, Adapter, ViewModel (state holder)
│   ├── main/
│   ├── detail/
│   └── settings/
├── data/               ← Data layer
│   ├── local/          ← SQLiteOpenHelper / Room / SharedPreferences / DataStore
│   ├── remote/         ← RetrofitAPI, RetrofitHelper, model response
│   └── repository/     ← XxxRepository (gabung local + remote)
├── domain/             ← (opsional) use case
└── util/               ← NotificationHelper, PermissionHelper, dsb.
```

**State holder sederhana (ViewModel) [T2]** — opsional; logic di Activity seperti slide masih boleh untuk skala tugas.

```kotlin
// dependency: androidx.activity:activity-ktx, androidx.lifecycle:lifecycle-viewmodel-ktx, lifecycle-livedata-ktx
class UserViewModel : ViewModel() {
    private val _users = MutableLiveData<List<UserData>>(emptyList())
    val users: LiveData<List<UserData>> = _users
    fun setUsers(list: List<UserData>) { _users.value = list }
}

// di Activity
private val viewModel: UserViewModel by viewModels()
viewModel.users.observe(this) { list -> adapter.updateData(list) }
```

---

### S4 — User Interface (Layout)

**Konsep [T1 · S4]**
- Layout = struktur UI; dibangun dari hierarki **View** (widget yang terlihat: Button, TextView) dan **ViewGroup** (container tak terlihat: LinearLayout, ConstraintLayout).
- Deklarasi layout: (1) **XML** — dipakai di mata kuliah ini, atau (2) instansiasi saat runtime.
- Setiap file layout punya **tepat satu root element** (View/ViewGroup).
- Load di `onCreate()` lewat `setContentView(R.layout.nama_file)`.
- Layout umum: Linear, Relative, Constraint, Frame, List, Grid.

**Layout XML + load di Activity [T1 · S4]**

```xml
<!-- res/layout/main_layout.xml -->
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical">
    <TextView android:id="@+id/text"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="Hello, I am a TextView" />
    <Button android:id="@+id/button"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="Hello, I am a Button" />
</LinearLayout>
```
```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.main_layout)
    val myButton: Button = findViewById(R.id.button)
}
```

**LinearLayout — semua child satu arah (vertical/horizontal) [T1 · S4]**

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:paddingLeft="16dp"
    android:paddingRight="16dp"
    android:orientation="vertical">
    <EditText
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:hint="@string/to" />
    <EditText
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:hint="@string/subject" />
    <Button
        android:layout_width="100dp"
        android:layout_height="wrap_content"
        android:layout_gravity="right"
        android:text="@string/send" />
</LinearLayout>
```

**RelativeLayout — posisi relatif ke parent/sibling [T1 · S4]** (EditText `name` & Spinner `dates` ditambahkan supaya referensi id valid)

```xml
<?xml version="1.0" encoding="utf-8"?>
<RelativeLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:paddingLeft="16dp"
    android:paddingRight="16dp">
    <EditText
        android:id="@+id/name"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:hint="@string/reminder" />
    <Spinner
        android:id="@+id/dates"
        android:layout_width="0dp"
        android:layout_height="48dp"
        android:layout_below="@id/name"
        android:layout_alignParentLeft="true"
        android:layout_toLeftOf="@+id/times" />
    <Spinner
        android:id="@id/times"
        android:layout_width="120dp"
        android:layout_height="48dp"
        android:layout_below="@id/name"
        android:entries="@array/spinner2"
        android:layout_alignParentRight="true" />
    <Button
        android:layout_width="120dp"
        android:layout_height="48dp"
        android:layout_below="@id/times"
        android:layout_alignParentRight="true"
        android:text="Done" />
</RelativeLayout>
```
Atribut penting: `layout_below`, `layout_above`, `layout_toLeftOf/toStartOf`, `layout_toRightOf/toEndOf`, `layout_alignParentTop/Bottom/Left/Right/Start/End`, `layout_centerInParent`.

**ConstraintLayout + CardView [T1 · S4]**

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    xmlns:tools="http://schemas.android.com/tools"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:paddingLeft="16dp"
    android:paddingRight="16dp"
    android:background="@color/material_dynamic_primary50"
    tools:context=".MainActivity">

    <androidx.cardview.widget.CardView
        android:id="@+id/cardView"
        android:layout_width="300dp"
        android:layout_height="50dp"
        android:layout_marginBottom="50dp"
        app:layout_constraintEnd_toEndOf="parent"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintBottom_toBottomOf="parent"
        app:cardCornerRadius="15dp"
        app:cardElevation="20dp"
        app:cardBackgroundColor="@color/cardview_dark_background" />
</androidx.constraintlayout.widget.ConstraintLayout>
```
ConstraintLayout = fleksibel seperti RelativeLayout, lebih mudah lewat Layout Editor. Setiap view minimal butuh 1 constraint horizontal + 1 vertikal.

**Jetpack Compose [T1 · S4 — hanya pengenalan]**: slide menunjukkan `@Composable fun ArtistCardColumn() { Column { Text(...) } }` sebagai "Next level", tapi **mata kuliah fokus XML → Compose = T3**.

**Cheat sheet atribut layout [T2]**

| Atribut | Arti |
|---|---|
| `layout_width/height` = `match_parent` / `wrap_content` / `0dp` | penuhi parent / sesuai isi / diatur constraint/weight |
| `layout_weight` (LinearLayout) | bagi sisa ruang proporsional (pasangkan dengan `0dp`) |
| `gravity` vs `layout_gravity` | posisi isi di dalam view vs posisi view di dalam parent |
| `padding` vs `layout_margin` | jarak di dalam view vs jarak ke luar view |
| `dp` vs `sp` | dimensi vs ukuran teks |

**GridLayout & ScrollView [T2]** (disebut di "Common layouts")

```xml
<ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent">
    <GridLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:columnCount="2"
        android:padding="16dp">
        <Button android:layout_width="0dp" android:layout_height="wrap_content"
            android:layout_columnWeight="1" android:text="Menu 1" />
        <Button android:layout_width="0dp" android:layout_height="wrap_content"
            android:layout_columnWeight="1" android:text="Menu 2" />
        <Button android:layout_width="0dp" android:layout_height="wrap_content"
            android:layout_columnWeight="1" android:text="Menu 3" />
        <Button android:layout_width="0dp" android:layout_height="wrap_content"
            android:layout_columnWeight="1" android:text="Menu 4" />
    </GridLayout>
</ScrollView>
```
Untuk grid data dinamis, pakai RecyclerView + `GridLayoutManager` (S5).

---

### S5 — RecyclerView & Adapter

**Konsep [T1 · S5]**
- RecyclerView = container scrollable untuk data besar; penerus ListView/GridView; efisien karena **me-recycle view** yang keluar dari layar.
- Komponen: **Card/item layout** (XML satu item), **ViewHolder** (menyimpan referensi view item), **Data class** (struktur data item).
- Class kunci: `RecyclerView`, `RecyclerView.ViewHolder`, `RecyclerView.Adapter` (perantara data ↔ view), `LayoutManager` (mengatur posisi item).
- Adapter wajib override 3 method: `onCreateViewHolder()` (inflate item layout), `onBindViewHolder()` (map data ke view), `getItemCount()` (jumlah data).

**Implementasi lengkap [T1 · S5]**

```xml
<!-- res/layout/activity_main.xml -->
<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent">
    <androidx.recyclerview.widget.RecyclerView
        android:id="@+id/recyclerViewContainer"
        android:layout_width="match_parent"
        android:layout_height="match_parent" />
</androidx.constraintlayout.widget.ConstraintLayout>
```
```xml
<!-- res/layout/text_row_item.xml -->
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:padding="16dp">
    <TextView
        android:id="@+id/itemNameTV"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="Item" />
</LinearLayout>
```
```kotlin
class CustomAdapter(private val dataSet: Array<String>) :
    RecyclerView.Adapter<CustomAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val textView: TextView
        init {
            // Define click listener for the ViewHolder's View
            textView = view.findViewById(R.id.itemNameTV)
        }
    }

    override fun onCreateViewHolder(viewGroup: ViewGroup, viewType: Int): ViewHolder {
        // Create a new view, which defines the UI of the list item
        val view = LayoutInflater.from(viewGroup.context)
            .inflate(R.layout.text_row_item, viewGroup, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, position: Int) {
        viewHolder.textView.text = dataSet[position]
    }

    override fun getItemCount() = dataSet.size
}
```
```kotlin
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val dataset = arrayOf("John", "Jane", "Joko")
        val customAdapter = CustomAdapter(dataset)
        val layoutManager = LinearLayoutManager(this, LinearLayoutManager.VERTICAL, false)

        val recyclerView: RecyclerView = findViewById(R.id.recyclerViewContainer)
        recyclerView.adapter = customAdapter
        recyclerView.layoutManager = layoutManager
    }
}
```

**Adapter dengan data class + click listener + update data [T2]** (struktur sama dengan slide)

```kotlin
class UserAdapter(
    private val dataSet: MutableList<UserData>,
    private val onItemClick: (UserData) -> Unit,
    private val onItemLongClick: (UserData, View) -> Unit = { _, _ -> }
) : RecyclerView.Adapter<UserAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val nameTV: TextView = view.findViewById(R.id.itemNameTV)
        val emailTV: TextView = view.findViewById(R.id.itemEmailTV)
    }

    override fun onCreateViewHolder(viewGroup: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(viewGroup.context)
            .inflate(R.layout.item_user, viewGroup, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(viewHolder: ViewHolder, position: Int) {
        val user = dataSet[position]
        viewHolder.nameTV.text = user.name
        viewHolder.emailTV.text = user.email
        viewHolder.itemView.setOnClickListener { onItemClick(user) }
        viewHolder.itemView.setOnLongClickListener { onItemLongClick(user, it); true }
    }

    override fun getItemCount() = dataSet.size

    @SuppressLint("NotifyDataSetChanged")
    fun updateData(newData: List<UserData>) {
        dataSet.clear()
        dataSet.addAll(newData)
        notifyDataSetChanged()
    }

    fun addItem(item: UserData) {
        dataSet.add(item)
        notifyItemInserted(dataSet.size - 1)
    }

    fun removeAt(position: Int) {
        dataSet.removeAt(position)
        notifyItemRemoved(position)
    }
}

// di Activity
val adapter = UserAdapter(mutableListOf(), onItemClick = { user ->
    startActivity(Intent(this, DetailActivity::class.java).putExtra("USER_ID", user.id))
})
recyclerView.adapter = adapter
recyclerView.layoutManager = LinearLayoutManager(this)   // list
// recyclerView.layoutManager = GridLayoutManager(this, 2) // grid 2 kolom
recyclerView.addItemDecoration(DividerItemDecoration(this, DividerItemDecoration.VERTICAL))
```
Item list sesuai UI guideline (avatar bulat + nama tebal + teks + waktu) → susun di `item_user.xml` dengan LinearLayout horizontal: `ImageView` 48dp + LinearLayout vertical (TextView judul `textStyle="bold"`, TextView isi, TextView waktu).

---

### S6 — Menu, Themes & Settings

**Konsep [T1 · S6]**
- 3 jenis menu: **Option menu & App bar**, **Context menu & Contextual action mode**, **Popup menu**.
- Definisikan menu di **XML resource** (`res/menu/`): lebih mudah divisualisasi, memisahkan konten menu dari kode, bisa beda per versi/ukuran layar.
- Elemen: `<menu>` (container), `<item>` (satu item), `<group>` (pengelompokan, opsional).
- Option menu: Home action, Title activity, ikon yang terlihat, action overflow (⋮).

**Menu XML [T1 · S6]**

```xml
<!-- res/menu/our_menu.xml -->
<?xml version="1.0" encoding="utf-8"?>
<menu xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto">
    <item android:id="@+id/notification"
        android:icon="@drawable/ic_notification"
        android:title="@string/notification"
        app:showAsAction="ifRoom" />
    <item android:id="@+id/help"
        android:icon="@drawable/ic_help"
        android:title="@string/help" />
</menu>
```

**Option menu [T1 · S6]**

```kotlin
override fun onCreateOptionsMenu(menu: Menu): Boolean {
    val inflater: MenuInflater = menuInflater
    inflater.inflate(R.menu.our_menu, menu)
    return true
}

override fun onOptionsItemSelected(item: MenuItem): Boolean {
    return when (item.itemId) {
        R.id.notification -> {
            showNotification()
            true
        }
        R.id.help -> {
            showHelp()
            true
        }
        else -> super.onOptionsItemSelected(item)
    }
}
```

#### [T2] App bar wajib untuk option menu kalau tema NoActionBar

Tema template baru (`Theme.Material3.DayNight.NoActionBar`) tidak punya action bar → menu tidak muncul sampai ditambah Toolbar:

```xml
<com.google.android.material.appbar.MaterialToolbar
    android:id="@+id/toolbar"
    android:layout_width="match_parent"
    android:layout_height="?attr/actionBarSize"
    app:title="@string/app_name" />
```
```kotlin
setSupportActionBar(findViewById(R.id.toolbar))
supportActionBar?.setDisplayHomeAsUpEnabled(true)   // tombol ← (Home action) di activity anak

// handle tombol ← : tambahkan di onOptionsItemSelected
// android.R.id.home -> { finish(); true }
```

**Context menu [T1 · S6]** — langkah: buat menu XML → `registerForContextMenu(view)` → `onCreateContextMenu()` → `onContextItemSelected()`.

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_main)
    registerForContextMenu(listView)
}

override fun onCreateContextMenu(menu: ContextMenu, v: View, menuInfo: ContextMenu.ContextMenuInfo?) {
    super.onCreateContextMenu(menu, v, menuInfo)
    val inflater: MenuInflater = menuInflater
    inflater.inflate(R.menu.context_menu, menu)
}

override fun onContextItemSelected(item: MenuItem): Boolean {
    val info = item.menuInfo as AdapterView.AdapterContextMenuInfo
    return when (item.itemId) {
        R.id.edit -> {
            editNote(info.id)
            true
        }
        R.id.delete -> {
            deleteNote(info.id)
            true
        }
        else -> super.onContextItemSelected(item)
    }
}
```
> ⚠️ Koreksi slide: slide memanggil `registerForContextMenu(recyclerView)` lalu cast ke `AdapterView.AdapterContextMenuInfo`. **Itu hanya bekerja untuk ListView/GridView.** Pada RecyclerView `menuInfo` = null → crash. Untuk aksi per item RecyclerView pakai **Popup menu** dari long-click (lihat bawah) — masih materi S6.

**Popup menu [T1 · S6]** — tampil di bawah anchor (atau di atas kalau tidak muat), hilang kalau klik di luar.

```kotlin
// Cara 1: langsung di click listener
findViewById<ImageButton>(R.id.dropdown_menu).setOnClickListener {
    val popup = PopupMenu(this, it)
    val inflater: MenuInflater = popup.menuInflater
    inflater.inflate(R.menu.actions, popup.menu)
    popup.show()
}

// Cara 2: Activity implement PopupMenu.OnMenuItemClickListener
class MainActivity : AppCompatActivity(), PopupMenu.OnMenuItemClickListener {

    fun showMenu(v: View) {
        PopupMenu(this, v).apply {
            // MainActivity implements OnMenuItemClickListener.
            setOnMenuItemClickListener(this@MainActivity)
            inflate(R.menu.actions)
            show()
        }
    }

    override fun onMenuItemClick(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.archive -> {
                archive(item)
                true
            }
            R.id.delete -> {
                delete(item)
                true
            }
            else -> false
        }
    }
}
```

**Popup menu untuk item RecyclerView [T2]** (pakai `onItemLongClick` dari adapter S5)

```kotlin
val adapter = UserAdapter(mutableListOf(),
    onItemClick = { user -> /* buka detail */ },
    onItemLongClick = { user, anchor ->
        PopupMenu(this, anchor).apply {
            inflate(R.menu.item_actions)   // berisi @+id/edit dan @+id/delete
            setOnMenuItemClickListener { menuItem ->
                when (menuItem.itemId) {
                    R.id.edit -> { editUser(user); true }
                    R.id.delete -> { confirmDelete(user); true }   // pakai dialog konfirmasi §3.3
                    else -> false
                }
            }
            show()
        }
    })
```

**Styles & Themes [T1 · S6]**
- Style = kumpulan properti tampilan View (mirip CSS). Theme = style yang diterapkan ke seluruh Activity/App. Didefinisikan di `res/values/` (slide: `styles.xml`; project baru: `themes.xml`).

```xml
<!-- Tanpa style: atribut diulang di tiap view -->
<TextView
    android:id="@+id/txtView"
    android:text="Hello World"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:textSize="18sp"
    android:textColor="#000000" />

<!-- Dengan style: lebih ringkas -->
<TextView
    android:id="@+id/txtView"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:text="Hello World"
    style="@style/TextAppearance.AppCompat" />
```
```xml
<!-- Extend style yang sudah ada (parent) -->
<style name="GreenText" parent="TextAppearance.AppCompat">
    <item name="android:textColor">#00FF00</item>
</style>

<!-- Inherit dengan dot notation -->
<style name="GreenText.Large">
    <item name="android:textSize">22sp</item>
</style>
```
```xml
<!-- Pasang theme di manifest (application atau activity) -->
<manifest ... >
    <application android:theme="@style/Theme.AppCompat" ... >
    </application>
</manifest>
```
```xml
<!-- Customize default theme (versi slide, AppCompat) -->
<style name="AppTheme" parent="Theme.AppCompat.Light.DarkActionBar">
    <!-- Customize your theme here. -->
    <item name="colorPrimary">@color/colorPrimary</item>
    <item name="colorPrimaryDark">@color/colorPrimaryDark</item>
    <item name="colorAccent">@color/colorAccent</item>
</style>
```
> Untuk project baru, pola yang sama diterapkan di `themes.xml` dengan parent `Theme.Material3.*` → lihat [§3.4](#34-tema-aplikasi-t2-versi-project-baru-konsisten-dengan-s6). **Jangan campur** tema AppCompat lama dengan komponen Material 3.

**Settings [T1 · S6]** — butuh Preference library; hierarki di `res/xml/`.

```kotlin
// build.gradle.kts (app)
dependencies {
    implementation("androidx.preference:preference-ktx:1.2.0")
}
```
```xml
<!-- res/xml/preferences.xml -->
<PreferenceScreen
    xmlns:app="http://schemas.android.com/apk/res-auto">
    <SwitchPreferenceCompat
        app:key="notifications"
        app:title="Enable message notifications" />
    <Preference
        app:key="feedback"
        app:title="Send feedback"
        app:summary="Report technical issues or suggest new features" />
</PreferenceScreen>
```
```kotlin
class MySettingsFragment : PreferenceFragmentCompat() {
    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        setPreferencesFromResource(R.xml.preferences, rootKey)

        // Pantau perubahan nilai
        findPreference<SwitchPreferenceCompat>("notifications")
            ?.setOnPreferenceChangeListener { _, newValue ->
                Log.d("Preferences", "Notifications enabled: $newValue")
                true // Return true if the event is handled.
            }

        findPreference<Preference>("feedback")
            ?.setOnPreferenceClickListener {
                Log.d("Preferences", "Feedback was clicked")
                true // Return true if the click is handled.
            }
    }
}

class MySettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)   // berisi FrameLayout @+id/settings_container
        supportFragmentManager
            .beginTransaction()
            .replace(R.id.settings_container, MySettingsFragment())
            .commit()
    }
}
```
```kotlin
// Baca nilai preference (dari mana saja)
val preferences = PreferenceManager.getDefaultSharedPreferences(this).all
preferences.forEach {
    Log.d("Preferences", "${it.key} -> ${it.value}")
}
// Baca satu nilai [T2]
val notifEnabled = PreferenceManager.getDefaultSharedPreferences(this).getBoolean("notifications", true)
```
> `PreferenceManager` yang dipakai = `androidx.preference.PreferenceManager` (yang `android.preference.*` sudah deprecated).

**Dark mode dari Settings [T2]**

```xml
<SwitchPreferenceCompat app:key="dark_mode" app:title="Dark mode" app:defaultValue="false" />
```
```kotlin
findPreference<SwitchPreferenceCompat>("dark_mode")?.setOnPreferenceChangeListener { _, newValue ->
    AppCompatDelegate.setDefaultNightMode(
        if (newValue as Boolean) AppCompatDelegate.MODE_NIGHT_YES else AppCompatDelegate.MODE_NIGHT_NO
    )
    true
}
// Terapkan saat app start (Application.onCreate atau MainActivity.onCreate sebelum setContentView)
```

---

### S7 — Data Persistence

**Konsep [T1 · S7]** — *persist* = data tetap ada walau app ditutup.

| Jenis | Isi | Cara akses | Permission | App lain bisa akses? | Terhapus saat uninstall? |
|---|---|---|---|---|---|
| App-specific files | File khusus app | `filesDir` / `cacheDir` | Tidak | Tidak | Ya |
| Media | Media yang bisa dibagi | MediaStore API | READ/WRITE_EXTERNAL_STORAGE* | Ya | Tidak |
| Documents & other files | File lain yang bisa dibagi | Storage Access Framework | Tidak | Ya | Tidak |
| App preferences | Key-value | Preferences / SharedPreferences / DataStore | Tidak | Tidak | Ya |
| Database | Data terstruktur | Room / SQLite | Tidak | Tidak | Ya |

\* Untuk ambil foto user tanpa permission, pakai Photo Picker (lihat S3 [T2]).

Memilih storage: berapa besar datanya, seberapa harus selalu tersedia, jenis datanya, dan apakah harus privat. Data sensitif → internal storage, preferences, atau database. Data terstruktur >2 kolom → database.

**App-specific internal storage [T1 · S7]**

```kotlin
// Akses file di folder internal app
val file = File(context.filesDir, filename)

// Tulis file
val filename = "myfile"
val fileContents = "Hello world!"
context.openFileOutput(filename, Context.MODE_PRIVATE).use {
    it.write(fileContents.toByteArray())
}

// Baca file (stream)
context.openFileInput(filename).bufferedReader().useLines { lines ->
    lines.fold("") { some, text ->
        "$some\n$text"
    }
}
```
> Di dalam Activity, `context.` boleh dihilangkan (Activity adalah Context). **[T2]** versi ringkas: `File(filesDir, "myfile").writeText("...")` dan `File(filesDir, "myfile").readText()`.

**[T2] External app-specific storage & cache** (silabus lama: "Saving to External Storage")

```kotlin
fun isExternalStorageWritable() =
    Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED

// /Android/data/<package>/files/Documents — tidak butuh permission
val docFile = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "catatan.txt")
if (isExternalStorageWritable()) docFile.writeText("Hello external!")
val text = if (docFile.exists()) docFile.readText() else ""

// Cache (boleh dihapus sistem kapan saja)
val tempFile = File(context.cacheDir, "temp.json")
```

**[T2] Static resources** (silabus lama: "Using Static Resource")

```kotlin
// res/raw/provinces.json
val json = resources.openRawResource(R.raw.provinces).bufferedReader().use { it.readText() }
// app/src/main/assets/faq.txt
val faq = assets.open("faq.txt").bufferedReader().use { it.readText() }
// res/values/arrays.xml → <string-array name="categories">...</string-array>
val categories: Array<String> = resources.getStringArray(R.array.categories)
```

**SharedPreferences [T1 · S7]** — untuk key-value kecil (Int, String, Float, Boolean, Long, Set<String>).
- `getSharedPreferences(name, mode)` → banyak file preference, dibedakan nama.
- `getPreferences(mode)` → satu file preference per Activity.

```kotlin
// Buat / ambil SharedPreferences (contoh slide dari Fragment → pakai activity?.)
// for multiple sharedpreferences
val sharedPref = activity?.getSharedPreferences(
    getString(R.string.preference_file_key), Context.MODE_PRIVATE)
// for single sharedpreferences
val sharedPref = activity?.getPreferences(Context.MODE_PRIVATE)
```
```kotlin
// Simpan
val newHighScore = 985
val newHighScoreName = "John Doe"
val sharedPref = activity?.getPreferences(Context.MODE_PRIVATE) ?: return
with(sharedPref.edit()) {
    putInt(getString(R.string.saved_high_score_key), newHighScore)
    putString(getString(R.string.saved_high_score_name_key), newHighScoreName)
    apply()
}
```
```kotlin
// Baca
val sharedPref = activity?.getPreferences(Context.MODE_PRIVATE) ?: return
val defaultValue = 0
val highScore = sharedPref.getInt(
    getString(R.string.saved_high_score_key), defaultValue)
val defaultName = "Guest"
val highScoreName = sharedPref.getString(
    getString(R.string.saved_high_score_name_key), defaultName)
```
> Di Activity: ganti `activity?.getPreferences(...) ?: return` menjadi `getPreferences(Context.MODE_PRIVATE)`. Key string didefinisikan di `strings.xml`.

**[T2] Session manager (login) dengan pola SharedPreferences slide**

```kotlin
class SessionManager(context: Context) {
    private val sharedPref = context.getSharedPreferences("session_pref", Context.MODE_PRIVATE)

    fun saveLogin(userId: Int, name: String, token: String) {
        with(sharedPref.edit()) {
            putBoolean(KEY_IS_LOGIN, true)
            putInt(KEY_USER_ID, userId)
            putString(KEY_NAME, name)
            putString(KEY_TOKEN, token)
            apply()
        }
    }

    fun isLoggedIn() = sharedPref.getBoolean(KEY_IS_LOGIN, false)
    fun getName(): String? = sharedPref.getString(KEY_NAME, null)
    fun getToken(): String? = sharedPref.getString(KEY_TOKEN, null)

    fun logout() {
        with(sharedPref.edit()) { clear(); apply() }
    }

    companion object {
        private const val KEY_IS_LOGIN = "is_login"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_NAME = "name"
        private const val KEY_TOKEN = "token"
    }
}

// Splash/Main: arahkan sesuai status login
if (!SessionManager(this).isLoggedIn()) {
    startActivity(Intent(this, LoginActivity::class.java))
    finish()
}
```
> Jangan simpan password user dalam bentuk teks biasa.

**Jetpack DataStore [T1 · S7]** — alternatif SharedPreferences; async & transaksional memakai coroutines + Flow.
Aturan: jangan buat >1 DataStore untuk file yang sama dalam satu proses; tipe generic harus immutable; jangan campur SingleProcess & MultiProcess DataStore untuk file yang sama.

```kotlin
// build.gradle.kts (app)
dependencies {
    implementation("androidx.datastore:datastore-preferences:1.0.0")
}
```
```kotlin
// Buat DataStore (top-level, di luar class)
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user")

// Key
private val USER_FIRST_NAME = stringPreferencesKey("user_first_name")
private val USER_LAST_NAME = stringPreferencesKey("user_last_name")
private val USER_BIRTH_DAY = longPreferencesKey("user_birth_day")

// Tulis
suspend fun saveUserToPreferencesStore(user: User) {
    context.dataStore.edit { preferences ->
        preferences[USER_FIRST_NAME] = user.firstName
        preferences[USER_LAST_NAME] = user.lastName
        preferences[USER_BIRTH_DAY] = user.birthDay
    }
}

// Baca (Flow)
val getDataUserFlow: Flow<User> = context.dataStore.data
    .map { preferences ->
        User(
            firstName = preferences[USER_FIRST_NAME] ?: "",
            lastName = preferences[USER_LAST_NAME] ?: "",
            birthDay = preferences[USER_BIRTH_DAY] ?: 0
        )
    }
```

**[T2] DataStore dirangkai jadi satu class + dipanggil dari Activity**

```kotlin
// UserPreferences.kt
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "user")

data class UserPref(val firstName: String, val lastName: String, val birthDay: Long)

class UserPreferences(private val context: Context) {
    private val USER_FIRST_NAME = stringPreferencesKey("user_first_name")
    private val USER_LAST_NAME = stringPreferencesKey("user_last_name")
    private val USER_BIRTH_DAY = longPreferencesKey("user_birth_day")

    suspend fun saveUserToPreferencesStore(user: UserPref) {
        context.dataStore.edit { preferences ->
            preferences[USER_FIRST_NAME] = user.firstName
            preferences[USER_LAST_NAME] = user.lastName
            preferences[USER_BIRTH_DAY] = user.birthDay
        }
    }

    val getDataUserFlow: Flow<UserPref> = context.dataStore.data.map { preferences ->
        UserPref(
            firstName = preferences[USER_FIRST_NAME] ?: "",
            lastName = preferences[USER_LAST_NAME] ?: "",
            birthDay = preferences[USER_BIRTH_DAY] ?: 0L
        )
    }
}

// Activity
private val userPreferences by lazy { UserPreferences(applicationContext) }

lifecycleScope.launch {
    userPreferences.saveUserToPreferencesStore(UserPref("Budi", "Santoso", 0L))
}
lifecycleScope.launch {
    userPreferences.getDataUserFlow.collect { user -> nameTextView.text = user.firstName }
}
```
> Nama data class diganti `UserPref` supaya tidak bentrok dengan entity Room `User`.

**SQLite [T1 · S7]** — database SQL bawaan Android, tanpa setup. Prinsip: *schema* + *contract class* (konstanta nama tabel & kolom). Kelola dengan `SQLiteOpenHelper`; `writableDatabase` untuk tulis, `readableDatabase` untuk baca.

```kotlin
// FeedReaderContract.kt
object FeedReaderContract {
    // Table contents are grouped together in an anonymous object.
    object FeedEntry : BaseColumns {
        const val TABLE_NAME = "entry"
        const val COLUMN_NAME_TITLE = "title"
        const val COLUMN_NAME_SUBTITLE = "subtitle"
    }
}
```
```kotlin
// FeedReaderDbHelper.kt
import com.example.app.FeedReaderContract.FeedEntry

private const val SQL_CREATE_ENTRIES =
    "CREATE TABLE ${FeedEntry.TABLE_NAME} (" +
        "${BaseColumns._ID} INTEGER PRIMARY KEY," +
        "${FeedEntry.COLUMN_NAME_TITLE} TEXT," +
        "${FeedEntry.COLUMN_NAME_SUBTITLE} TEXT)"

private const val SQL_DELETE_ENTRIES = "DROP TABLE IF EXISTS ${FeedEntry.TABLE_NAME}"

class FeedReaderDbHelper(context: Context) :
    SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(SQL_CREATE_ENTRIES)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL(SQL_DELETE_ENTRIES)
        onCreate(db)
    }

    companion object {
        // If you change the database schema, you must increment the database version.
        const val DATABASE_VERSION = 1
        const val DATABASE_NAME = "FeedReader.db"
    }
}
```
Override wajib: `onCreate()` (DB dibuat pertama kali), `onUpgrade()` (versi naik). Opsional: `onDowngrade()`, `onOpen()`.

```kotlin
// Akses dari Activity / Fragment
val dbHelper = FeedReaderDbHelper(context)

// INSERT
val db = dbHelper.writableDatabase
val values = ContentValues().apply {
    put(FeedEntry.COLUMN_NAME_TITLE, title)
    put(FeedEntry.COLUMN_NAME_SUBTITLE, subtitle)
}
val newRowId = db.insert(FeedEntry.TABLE_NAME, null, values)

// READ
val cursor = db.query(
    FeedEntry.TABLE_NAME,   // The table to query
    projection,             // The array of columns to return (pass null to get all)
    selection,              // The columns for the WHERE clause
    selectionArgs,          // The values for the WHERE clause
    null,                   // don't group the rows
    null,                   // don't filter by row groups
    sortOrder               // The sort order
)
```

**[T2] Lanjutan SQLite: isi parameter query, baca cursor, UPDATE, DELETE, close**

```kotlin
val db = dbHelper.readableDatabase
val projection = arrayOf(BaseColumns._ID, FeedEntry.COLUMN_NAME_TITLE, FeedEntry.COLUMN_NAME_SUBTITLE)
val selection = "${FeedEntry.COLUMN_NAME_TITLE} = ?"
val selectionArgs = arrayOf("My Title")
val sortOrder = "${FeedEntry.COLUMN_NAME_SUBTITLE} DESC"

val cursor = db.query(FeedEntry.TABLE_NAME, projection, selection, selectionArgs, null, null, sortOrder)

data class Entry(val id: Long, val title: String, val subtitle: String?)
val entries = mutableListOf<Entry>()
with(cursor) {
    while (moveToNext()) {
        entries.add(
            Entry(
                id = getLong(getColumnIndexOrThrow(BaseColumns._ID)),
                title = getString(getColumnIndexOrThrow(FeedEntry.COLUMN_NAME_TITLE)),
                subtitle = getString(getColumnIndexOrThrow(FeedEntry.COLUMN_NAME_SUBTITLE))
            )
        )
    }
}
cursor.close()

// Ambil semua baris: selection & selectionArgs = null
// Cari (LIKE): selection = "${FeedEntry.COLUMN_NAME_TITLE} LIKE ?", selectionArgs = arrayOf("%$keyword%")

// UPDATE
val newValues = ContentValues().apply { put(FeedEntry.COLUMN_NAME_TITLE, "New title") }
val count = dbHelper.writableDatabase.update(
    FeedEntry.TABLE_NAME, newValues, "${BaseColumns._ID} = ?", arrayOf(id.toString())
)

// DELETE
val deletedRows = dbHelper.writableDatabase.delete(
    FeedEntry.TABLE_NAME, "${BaseColumns._ID} = ?", arrayOf(id.toString())
)

// Tutup koneksi saat Activity dihancurkan
override fun onDestroy() {
    dbHelper.close()
    super.onDestroy()
}
```
> Taruh fungsi CRUD di dalam `FeedReaderDbHelper` (mis. `fun getAllEntries(): List<Entry>`) supaya Activity tetap bersih (pola *data source* di S3).

**Room [T1 · S7]** — wrapper di atas SQLite yang menangani CRUD. Komponen: **Entity** (tabel), **DAO** (method CRUD), **Database** (holder + access point).

```kotlin
// build.gradle.kts (app)
plugins {
    id("kotlin-kapt")   // dibutuhkan oleh kapt(...)
}
dependencies {
    implementation("androidx.room:room-runtime:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")
    // optional - Kotlin Extensions and Coroutines support for Room
    implementation("androidx.room:room-ktx:2.6.1")
}
```
```kotlin
@Entity
data class User(
    @PrimaryKey val uid: Int,
    @ColumnInfo(name = "first_name") val firstName: String?,
    @ColumnInfo(name = "last_name") val lastName: String?
)
```
Anotasi: `@Entity` (nama tabel, default = nama class) · `@ColumnInfo` (konfigurasi kolom) · `@PrimaryKey` (kunci unik; **[T2]** `@PrimaryKey(autoGenerate = true) val uid: Int = 0` untuk auto-increment).

```kotlin
@Dao
interface UserDao {
    @Query("SELECT * FROM user")
    fun getAll(): List<User>

    @Query("SELECT * FROM user WHERE uid IN (:userIds)")
    fun loadAllByIds(userIds: IntArray): List<User>

    @Query("SELECT * FROM user WHERE first_name LIKE :first AND " +
           "last_name LIKE :last LIMIT 1")
    fun findByName(first: String, last: String): User

    @Insert
    fun insertAll(vararg users: User)

    @Delete
    fun delete(user: User)
}
```
```kotlin
@Database(entities = [User::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
}
```
```kotlin
// Di Activity
val db = Room.databaseBuilder(
    applicationContext,
    AppDatabase::class.java, "database-name"
).build()
val userDao = db.userDao()
val users: List<User> = userDao.getAll()   // ⚠️ harus di background thread, lihat bawah
```
> ⚠️ Koreksi slide: Room **melempar exception kalau query di main thread**. Panggil DAO di background (opsi A/B di bawah).

**[T2] Room yang benar dipakai: singleton + background**

```kotlin
@Database(entities = [User::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java, "database-name"
                ).build().also { INSTANCE = it }
            }
    }
}

// Opsi A — tanpa coroutine (Thread, sesuai silabus "Threading")
Thread {
    val users = AppDatabase.getInstance(this).userDao().getAll()
    runOnUiThread { adapter.updateData(users.map { ... }) }
}.start()

// Opsi B — room-ktx (sudah ada di dependency slide): DAO suspend + lifecycleScope
@Dao
interface UserDao {
    @Query("SELECT * FROM user") suspend fun getAll(): List<User>
    @Insert suspend fun insertAll(vararg users: User)
    @Update suspend fun update(user: User)
    @Delete suspend fun delete(user: User)
}
lifecycleScope.launch {
    val users = AppDatabase.getInstance(this@MainActivity).userDao().getAll()  // otomatis di background
    adapter.updateData(users.map { ... })                                       // kembali di main thread
}
```
> Pilih **salah satu**: SQLiteOpenHelper **atau** Room untuk satu project, jangan campur untuk tabel yang sama.

---

### S8 — Fragment

**Konsep [T1 · S8]**
- Fragment = bagian UI yang **reusable**, punya layout, lifecycle, dan input event sendiri; **harus di-host** oleh Activity atau Fragment lain.
- Kegunaan: modularity & reusability; mudah mengubah tampilan saat runtime; satu class bisa dipakai di banyak activity. Contoh: layar besar → drawer + grid; layar kecil → bottom nav + list.
- Lifecycle state: `INITIALIZED → CREATED → STARTED → RESUMED → DESTROYED` (Fragment implement `LifecycleOwner`). View fragment punya lifecycle sendiri (`onCreateView` … `onDestroyView`).
- **Fragment bukan Activity**: tidak bisa di-Intent langsung; Intent ke Activity induknya, lalu Activity menampilkan fragment.

```kotlin
// build.gradle.kts (app)
dependencies {
    implementation("androidx.fragment:fragment-ktx:1.6.2")
}
```

**Membuat Fragment [T1 · S8]**

```kotlin
// Class dasar: extend androidx.fragment.app.Fragment, lalu definisikan layout-nya
class ExampleFragment : Fragment()

// Cara 1: layout lewat constructor
class ExampleFragment : Fragment(R.layout.example_fragment)

// Cara 2: inflate di onCreateView
class SecondFragment : Fragment() {
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_second, container, false)
    }
}
```

**Menambahkan Fragment ke Activity [T1 · S8]**

```xml
<!-- Cara 1: statis di XML layout activity -->
<androidx.fragment.app.FragmentContainerView
    xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/fragment_container_view"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:name="com.example.ExampleFragment" />
```
```kotlin
// Cara 2: programmatically — FragmentManager + FragmentTransaction
// FragmentManager di Activity host:
val fragmentManager: FragmentManager = supportFragmentManager
// FragmentManager di Fragment host (untuk child fragment):
// val fragmentManager: FragmentManager = childFragmentManager

val transaction: FragmentTransaction = fragmentManager.beginTransaction()
transaction.replace(R.id.fragmentContainer, CustomFragment())   // add() / replace() / remove()
transaction.commit()

// Atau versi ringkas (fragment-ktx)
supportFragmentManager.commit {
    replace<CustomFragment>(R.id.fragmentContainer)
}
```
`R.id.fragmentContainer` = `FragmentContainerView` kosong (tanpa `android:name`) di layout activity.

**[T2] Akses view di Fragment + kirim data ke Fragment**

```kotlin
class DetailFragment : Fragment(R.layout.fragment_detail) {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val title = requireArguments().getString(ARG_TITLE)
        view.findViewById<TextView>(R.id.titleTV).text = title
        view.findViewById<Button>(R.id.backButton).setOnClickListener {
            parentFragmentManager.popBackStack()
        }
    }

    companion object {
        private const val ARG_TITLE = "title"
        fun newInstance(title: String) = DetailFragment().apply {
            arguments = bundleOf(ARG_TITLE to title)
        }
    }
}

// Activity
supportFragmentManager.commit {
    setReorderingAllowed(true)
    replace(R.id.fragmentContainer, DetailFragment.newInstance("Judul"))
    addToBackStack(null)   // tombol back kembali ke fragment sebelumnya
}
```
> Di Fragment: pakai `requireContext()` untuk Context, `requireActivity()` untuk Activity, dan `viewLifecycleOwner` (bukan `this`) saat observe LiveData.

#### [T2] Bottom navigation + Fragment

```xml
<!-- res/layout/activity_main.xml -->
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical">
    <androidx.fragment.app.FragmentContainerView
        android:id="@+id/fragmentContainer"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1" />
    <com.google.android.material.bottomnavigation.BottomNavigationView
        android:id="@+id/bottomNav"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        app:menu="@menu/bottom_nav_menu" />
</LinearLayout>
```
```xml
<!-- res/menu/bottom_nav_menu.xml (3–5 item) -->
<menu xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:id="@+id/nav_home" android:icon="@drawable/ic_home" android:title="@string/home" />
    <item android:id="@+id/nav_notification" android:icon="@drawable/ic_notification" android:title="@string/notification" />
    <item android:id="@+id/nav_profile" android:icon="@drawable/ic_person" android:title="@string/profile" />
</menu>
```
```kotlin
val bottomNav = findViewById<BottomNavigationView>(R.id.bottomNav)
bottomNav.setOnItemSelectedListener { item ->
    when (item.itemId) {
        R.id.nav_home -> supportFragmentManager.commit { replace<HomeFragment>(R.id.fragmentContainer) }
        R.id.nav_notification -> supportFragmentManager.commit { replace<NotificationFragment>(R.id.fragmentContainer) }
        R.id.nav_profile -> supportFragmentManager.commit { replace<ProfileFragment>(R.id.fragmentContainer) }
    }
    true
}
if (savedInstanceState == null) bottomNav.selectedItemId = R.id.nav_home
```

---

### S9 — Services, Foreground Service & WorkManager

**Konsep [T1 · S9]**
- Cara menangani multitask/background: **Services**, **Java Threads & Coroutines**, **WorkManager**. Salah pilih API → boros baterai, performa turun, bahkan bisa ditolak Play Store.
- *Background* = tidak ada activity yang terlihat dan tidak ada foreground service yang berjalan.
- Pilih API (diagram slide):
  - Tugas **tidak perlu lanjut** saat app ke background → **Asynchronous work** (thread/coroutine).
  - Tugas harus lanjut, **boleh ditunda/diinterupsi** → **Background work = WorkManager** (contoh: fetch data berkala, upload berdasarkan trigger).
  - Tugas harus lanjut, **pendek & kritis / tidak boleh diinterupsi** → **Foreground Service** (terlihat lewat notifikasi; dibatasi sistem, umumnya tidak bisa dimulai saat app di background).
- Jenis service: **Foreground** (memberi tahu user, mis. download), **Background** (tanpa interaksi, mis. sync), **Bound** (komponen lain bind ke service; hidup selama ada yang bind).
- Lifecycle: *Started* (`startService()` → `onCreate` → `onStartCommand` → berhenti oleh `stopSelf()`/`stopService()` → `onDestroy`) · *Bound* (`bindService()` → `onCreate` → `onBind` → semua client `unbindService()` → `onUnbind` → `onDestroy`).
- Method service: `onStartCommand()` (dipanggil `startService()`), `onBind()` (dipanggil `bindService()`), `onCreate()` (setup sekali), `onDestroy()` (bersih-bersih).
- Return `onStartCommand()`: `START_NOT_STICKY` (jangan dibuat ulang — paling aman), `START_STICKY` (dibuat ulang tanpa intent terakhir — media player), `START_REDELIVER_INTENT` (dibuat ulang dengan intent terakhir — download).

**Started service [T1 · S9]**

```xml
<!-- Semua service wajib dideklarasikan di manifest -->
<manifest ... >
    <application ... >
        <service android:name=".MusicService" />
    </application>
</manifest>
```
```kotlin
class MusicService : Service() {
    private lateinit var player: MediaPlayer

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        player = MediaPlayer.create(this, Settings.System.DEFAULT_RINGTONE_URI)
        player.isLooping = true
        player.start()
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        player.stop()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
```
```kotlin
// Start / stop dari Activity atau Fragment
startService(Intent(this, MusicService::class.java))
stopService(Intent(this, MusicService::class.java))
```
> `Settings` di sini = `android.provider.Settings`. Started service biasa akan dihentikan sistem tidak lama setelah app ke background (Android 8+) → untuk proses panjang pakai Foreground Service.

**Foreground Service — deklarasi [T1 · S9]**

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android" ...>
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />
    <!-- permission per tipe, harus SESUAI foregroundServiceType -->
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />

    <application ...>
        <service
            android:name=".MyMediaPlaybackService"
            android:foregroundServiceType="mediaPlayback"
            android:exported="false" />
        <!-- lebih dari satu tipe: android:foregroundServiceType="mediaPlayback|microphone" -->
    </application>
</manifest>
```
Aturan permission (slide): Android 10+ → FGS yang pakai lokasi wajib dideklarasikan; Android 11+ → kamera/mikrofon wajib; Android 13+ → semua FGS wajib dideklarasikan. **[T2]** Dalam praktiknya, app yang menargetkan Android 14 (API 34)+ wajib mengisi `foregroundServiceType` **dan** permission tipe yang cocok untuk setiap FGS. Tipe umum: `mediaPlayback`, `location`, `camera`, `microphone`, `dataSync`, `shortService`; permission pasangannya `FOREGROUND_SERVICE_<TIPE>` (mis. `FOREGROUND_SERVICE_LOCATION`).

```kotlin
// Start [T1 · S9]
val intent = Intent(this, MyMediaPlaybackService::class.java) // Build the intent for the service
startForegroundService(intent)   // atau ContextCompat.startForegroundService(this, intent)

// Stop (dari luar service)
stopService(intent)
```

**[T2] Foreground Service lengkap** (slide tidak menunjukkan isi service — ini lanjutan pola `MusicService` + notifikasi S12)

```kotlin
class MyMediaPlaybackService : Service() {
    private var player: MediaPlayer? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // 1) WAJIB: segera tampilkan notifikasi & masuk foreground (beberapa detik setelah startForegroundService)
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Memutar musik")
            .setContentText("Ketuk untuk kembali ke aplikasi")
            .setContentIntent(
                PendingIntent.getActivity(
                    this, 0, Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setOngoing(true)
            .build()
        ServiceCompat.startForeground(
            this, NOTIFICATION_ID, notification,
            ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        )

        // 2) Kerjakan tugasnya (pola MusicService)
        if (player == null) {
            player = MediaPlayer.create(this, Settings.System.DEFAULT_RINGTONE_URI)?.apply {
                isLooping = true
                start()
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        player?.release()
        player = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "playback_channel"   // buat channel dulu (S12 createNotificationChannel)
        const val NOTIFICATION_ID = 1
    }
}
```
- Selesai sendiri dari dalam service: `ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)` lalu `stopSelf()`.
- Untuk tracking lokasi: `foregroundServiceType="location"`, permission `FOREGROUND_SERVICE_LOCATION`, konstanta `ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION`, dan izin lokasi (S11) **harus sudah diberikan sebelum** service dimulai.
- Minta `POST_NOTIFICATIONS` (S12) agar notifikasi FGS terlihat di Android 13+.

**[T2] Bound service** (konsep ada di slide: Bound Services, `bindService()`/`onBind()`)

```kotlin
class TimerService : Service() {
    inner class LocalBinder : Binder() {
        fun getService(): TimerService = this@TimerService
    }
    private val binder = LocalBinder()
    private val startTime = System.currentTimeMillis()

    override fun onBind(intent: Intent?): IBinder = binder

    fun getElapsedSeconds(): Long = (System.currentTimeMillis() - startTime) / 1000
}

// Activity
private var timerService: TimerService? = null
private var isBound = false

private val connection = object : ServiceConnection {
    override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
        timerService = (service as TimerService.LocalBinder).getService()
        isBound = true
    }
    override fun onServiceDisconnected(name: ComponentName?) {
        timerService = null
        isBound = false
    }
}

override fun onStart() {
    super.onStart()
    bindService(Intent(this, TimerService::class.java), connection, Context.BIND_AUTO_CREATE)
}

override fun onStop() {
    super.onStop()
    if (isBound) { unbindService(connection); isBound = false }
}

// pakai: val seconds = timerService?.getElapsedSeconds()
```

**[T2] Service → Activity lewat broadcast** (silabus lama: "Communication between Services and Activity")

```kotlin
// Di service: kirim progress
sendBroadcast(Intent(ACTION_PROGRESS).setPackage(packageName).putExtra(EXTRA_PROGRESS, progress))

// Di Activity
private val progressReceiver = object : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val progress = intent.getIntExtra(EXTRA_PROGRESS, 0)
        progressTextView.text = "Progress: $progress%"
    }
}
override fun onStart() {
    super.onStart()
    ContextCompat.registerReceiver(
        this, progressReceiver, IntentFilter(ACTION_PROGRESS), ContextCompat.RECEIVER_NOT_EXPORTED
    )
}
override fun onStop() {
    unregisterReceiver(progressReceiver)
    super.onStop()
}
```

#### [T2] Threading: Java Thread & Coroutines

Slide menyebut "Java Threads and Coroutines" sebagai cara asynchronous work. Service juga berjalan di **main thread** secara default → kerja berat di service tetap harus dipindah ke thread lain.

```kotlin
// Thread + kembali ke UI
Thread {
    val result = doHeavyWork()
    runOnUiThread { resultTextView.text = result }
}.start()

// Handler: jalankan sesuatu nanti di main thread
private val mainHandler = Handler(Looper.getMainLooper())
mainHandler.postDelayed({ /* ... */ }, 2000)
// onDestroy: mainHandler.removeCallbacksAndMessages(null)

// Coroutine (dibatalkan otomatis saat Activity destroyed)
lifecycleScope.launch {
    val result = withContext(Dispatchers.IO) { doHeavyWork() }   // background
    resultTextView.text = result                                   // main thread
}
// Di Fragment: viewLifecycleOwner.lifecycleScope.launch { ... }
```

**WorkManager [T1 · S9]** — solusi untuk *persistent work* (tetap terjadwal walau app restart / HP reboot). Tipe: **Immediate**, **Long running** (>10 menit), **Deferrable** (nanti/berkala). Fitur: constraint, scheduling, expedited work, retry policy.

```kotlin
// build.gradle.kts (app)
dependencies {
    // (Java only)
    implementation("androidx.work:work-runtime:2.9.0")
    // Kotlin + coroutines
    implementation("androidx.work:work-runtime-ktx:2.9.0")
}
```
```kotlin
class UploadWorker(appContext: Context, workerParams: WorkerParameters) :
    Worker(appContext, workerParams) {
    override fun doWork(): Result {
        // Do the work here--in this case, upload the images.
        uploadImages()
        // Indicate whether the work finished successfully with the Result
        return Result.success()   // Result.retry() = coba lagi nanti, Result.failure() = gagal
    }
}
```
```kotlin
// One-time
val uploadWorkRequest: WorkRequest =
    OneTimeWorkRequestBuilder<UploadWorker>().build()
WorkManager.getInstance(myContext).enqueue(uploadWorkRequest)

// One-time (static method)
val myWorkRequest = OneTimeWorkRequest.from(UploadWorker::class.java)

// Periodic (minimal interval 15 menit)
val periodicRequest = PeriodicWorkRequestBuilder<UploadWorker>(1, TimeUnit.HOURS).build()

// Delayed
val delayedRequest = OneTimeWorkRequestBuilder<UploadWorker>()
    .setInitialDelay(10, TimeUnit.MINUTES)
    .build()
```

**[T2] Constraint, input data, retry, status** (disebut di slide "Define the Work Request" tanpa kode)

```kotlin
val constraints = Constraints.Builder()
    .setRequiredNetworkType(NetworkType.CONNECTED)   // butuh internet
    .setRequiresCharging(false)
    .build()

val request = OneTimeWorkRequestBuilder<UploadWorker>()
    .setConstraints(constraints)
    .setInputData(workDataOf("REPORT_ID" to 42))
    .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 10, TimeUnit.SECONDS)
    .build()

WorkManager.getInstance(this).enqueue(request)

// Pantau status
WorkManager.getInstance(this).getWorkInfoByIdLiveData(request.id).observe(this) { info ->
    if (info?.state == WorkInfo.State.SUCCEEDED) Toast.makeText(this, "Upload selesai", Toast.LENGTH_SHORT).show()
}

// Periodic tanpa dobel saat app dibuka ulang
WorkManager.getInstance(this).enqueueUniquePeriodicWork(
    "sync_data", ExistingPeriodicWorkPolicy.KEEP, periodicRequest
)

// Di dalam Worker: baca input
val reportId = inputData.getInt("REPORT_ID", -1)
```
> Worker yang memanggil API secara suspend → **[T2]** pakai `CoroutineWorker` (`override suspend fun doWork(): Result`).

---

### S10 — Web Services (Retrofit)

**Konsep [T1 · S10]**
- Data modern umumnya di cloud; Android mengaksesnya lewat **Web Service / API** melalui HTTP + REST.
- **REST** (REpresentational State Transfer): arsitektur web service stateless; request lewat **URI**. Struktur URL: `protocol://subdomain.domain/path?query` (contoh slide: `https://newbinusmaya.binus.ac.id/login/authorize?client_id=ad123`).
- HTTP method: **GET** (ambil), **POST** (buat), **PUT** (update), **DELETE** (hapus).
- **JSON** (JavaScript Object Notation): format teks, language-independent. **Object** `{ "key": value, ... }` · **Array** `[ value, value ]`.
- **Retrofit** = HTTP client type-safe untuk Android, dibangun di atas **OkHttp**; converter **Gson** mengubah JSON ↔ object Kotlin.

```json
{ "id": 1, "name": "John Doe", "email": "johndoe@mail.com" }
```
```json
{
  "users": [
    { "id": 1, "name": "John Doe", "email": "johndoe@mail.com" },
    { "id": 2, "name": "Jane Foster", "email": "janefoster@mail.com" }
  ]
}
```

**Langkah implementasi [T1 · S10]**

```xml
<!-- 1. AndroidManifest.xml — permissions for INTERNET -->
<uses-permission android:name="android.permission.INTERNET" />
```
```kotlin
// 2. build.gradle.kts (app)
dependencies {
    // Retrofit
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    // GSON Converter
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")
}
```
```kotlin
// 3. Data class sesuai JSON response
data class UserData(
    val id: Int,
    val name: String,
    val email: String
)
```
```kotlin
// 4. Interface API
import retrofit2.Call
import retrofit2.http.GET

interface RetrofitAPI {
    @GET("user")
    fun getUser(): Call<UserData?>?
}
```
```kotlin
// 5. Retrofit object
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitHelper {
    val baseUrl = "https://testapi.io/"   // wajib diakhiri "/"

    fun getInstance(): Retrofit {
        return Retrofit.Builder().baseUrl(baseUrl)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
```
```kotlin
// 6. Di Activity: buat instance API + Call, lalu enqueue
val retrofitAPI = RetrofitHelper.getInstance().create(RetrofitAPI::class.java)
val call: Call<UserData?>? = retrofitAPI.getUser()

call!!.enqueue(object : Callback<UserData?> {
    override fun onResponse(call: Call<UserData?>, response: Response<UserData?>) {
        if (response.isSuccessful) {
            // do something on success getting data
            val user = response.body()
        } else {
            // do something on failed getting data
        }
    }

    override fun onFailure(call: Call<UserData?>, t: Throwable) {
        // displaying on error connection
    }
})
```
`onResponse()` = koneksi berhasil (cek `isSuccessful` untuk status 2xx); `onFailure()` = koneksi gagal (tidak ada internet, timeout, dll). Callback Retrofit di Android sudah kembali ke **main thread** → aman update UI.

**[T2] Endpoint lain dengan gaya yang sama** (`Call` + `enqueue`)

```kotlin
// JSON berbentuk {"users": [...]} → wrapper
data class UsersResponse(val users: List<UserData>)

// Nama field JSON snake_case → @SerializedName
data class ReportResponse(
    @SerializedName("id") val id: Int,
    @SerializedName("title") val title: String,
    @SerializedName("created_at") val createdAt: String
)
data class CreateReportRequest(val title: String, val description: String, val latitude: Double, val longitude: Double)

interface RetrofitAPI {
    @GET("user")
    fun getUser(): Call<UserData?>?

    @GET("users")
    fun getUsers(): Call<UsersResponse>

    @GET("users/{id}")
    fun getUserById(@Path("id") id: Int): Call<UserData>

    @GET("reports")
    fun getReports(@Query("page") page: Int): Call<List<ReportResponse>>

    @POST("reports")
    fun createReport(@Body body: CreateReportRequest): Call<ReportResponse>

    @PUT("reports/{id}")
    fun updateReport(@Path("id") id: Int, @Body body: CreateReportRequest): Call<ReportResponse>

    @DELETE("reports/{id}")
    fun deleteReport(@Path("id") id: Int): Call<Unit>

    @FormUrlEncoded
    @POST("login")
    fun login(@Field("email") email: String, @Field("password") password: String): Call<LoginResponse>
}

// Pemakaian list ke RecyclerView (S5)
retrofitAPI.getUsers().enqueue(object : Callback<UsersResponse> {
    override fun onResponse(call: Call<UsersResponse>, response: Response<UsersResponse>) {
        if (response.isSuccessful) {
            adapter.updateData(response.body()?.users.orEmpty())
        } else {
            Toast.makeText(this@MainActivity, "Gagal: ${response.code()}", Toast.LENGTH_SHORT).show()
        }
    }
    override fun onFailure(call: Call<UsersResponse>, t: Throwable) {
        Toast.makeText(this@MainActivity, "Koneksi gagal: ${t.message}", Toast.LENGTH_SHORT).show()
    }
})
```

**[T2] OkHttp: logging + header token** (silabus lama: "Retrofit and OkHttp")

```kotlin
// dependency: implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
object RetrofitHelper {
    val baseUrl = "https://testapi.io/"

    fun getInstance(token: String? = null): Retrofit {
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }
        val client = OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request().newBuilder().apply {
                    if (token != null) addHeader("Authorization", "Bearer $token")
                }.build()
                chain.proceed(request)
            }
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder().baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
// pakai token dari SessionManager (S7): RetrofitHelper.getInstance(session.getToken())
```

**[T2] Upload foto (Multipart)**

```kotlin
interface RetrofitAPI {
    @Multipart
    @POST("reports/upload")
    fun uploadReport(
        @Part("title") title: RequestBody,
        @Part photo: MultipartBody.Part
    ): Call<ReportResponse>
}

// Uri dari galeri/kamera (S3) → File di cache → part
fun uriToFile(context: Context, uri: Uri): File {
    val file = File(context.cacheDir, "upload_${System.currentTimeMillis()}.jpg")
    context.contentResolver.openInputStream(uri)?.use { input ->
        file.outputStream().use { output -> input.copyTo(output) }
    }
    return file
}

val file = uriToFile(this, selectedUri)
val photoPart = MultipartBody.Part.createFormData(
    "photo", file.name, file.asRequestBody("image/jpeg".toMediaTypeOrNull())
)
val titlePart = "Banjir di Jl. Sudirman".toRequestBody("text/plain".toMediaTypeOrNull())
retrofitAPI.uploadReport(titlePart, photoPart).enqueue(/* Callback seperti di atas */)
```
> Import ekstensi OkHttp 4: `okhttp3.MediaType.Companion.toMediaTypeOrNull`, `okhttp3.RequestBody.Companion.asRequestBody`, `okhttp3.RequestBody.Companion.toRequestBody` (tersedia setelah menambah `logging-interceptor:4.12.0`).

**[T2] Versi coroutine** (referensi slide menautkan "Retrofit with Kotlin Coroutine")

```kotlin
interface RetrofitAPI {
    @GET("users")
    suspend fun getUsersSuspend(): Response<UsersResponse>
}

lifecycleScope.launch {
    try {
        val response = retrofitAPI.getUsersSuspend()
        if (response.isSuccessful) adapter.updateData(response.body()?.users.orEmpty())
        else Toast.makeText(this@MainActivity, "Gagal: ${response.code()}", Toast.LENGTH_SHORT).show()
    } catch (e: IOException) {
        Toast.makeText(this@MainActivity, "Koneksi gagal", Toast.LENGTH_SHORT).show()
    }
}
```
> Pilih satu gaya per project: `Call` + `enqueue` (T1, default) **atau** `suspend` (T2).

**[T2] Server lokal saat development**: dari emulator, `localhost` laptop = `http://10.0.2.2:<port>/`. HTTP (bukan HTTPS) diblok default → untuk dev saja tambahkan `android:usesCleartextTraffic="true"` di `<application>`; hapus untuk rilis.

---

### S11 — Location Based Services & Maps

**Konsep [T1 · S11]**
- Lokasi ditentukan dengan **GPS** (satelit; akurat; tiap satelit mengirim sinyal unik, receiver menghitung jarak dari waktu tempuh sinyal), **Cell-ID** (BTS terdekat; akurasi 200–1000 m; opsi terakhir), **WPS** (MAC address Wi-Fi access point terdekat; bisa indoor).
- Permission punya 2 karakteristik: **Category** (foreground / background) dan **Accuracy** (precise / approximate).
- **Foreground location**: dipakai saat activity terlihat atau app menjalankan foreground service (navigasi, share lokasi). **Background location**: berbagi lokasi terus-menerus / geofencing — hindari kecuali benar-benar perlu.
- `ACCESS_COARSE_LOCATION` = approximate; `ACCESS_FINE_LOCATION` = precise. Untuk precise, **deklarasikan keduanya**. Disarankan cukup coarse bila memungkinkan.
- Best practices: hindari background location; Android 11+ tampilkan UI edukasi sebelum minta background location; **kalau user menolak, app tetap harus bisa dipakai**.

**Manifest [T1 · S11]**

```xml
<!-- Always include this permission -->
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<!-- Include only if your app benefits from precise location access. -->
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />

<!-- Required only when requesting background location access on Android 10 (API level 29) and higher. -->
<uses-permission android:name="android.permission.ACCESS_BACKGROUND_LOCATION" />

<!-- Recommended for Android 9 (API level 28) and lower. -->
<!-- Required for Android 10 (API level 29) and higher. -->
<service
    android:name="MyNavigationService"
    android:foregroundServiceType="location" />
```

**Request permission di kode [T1 · S11]**

```kotlin
val locationPermissionRequest = registerForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions()
) { permissions ->
    when {
        permissions.getOrDefault(Manifest.permission.ACCESS_FINE_LOCATION, false) -> {
            // Precise location access granted.
        }
        permissions.getOrDefault(Manifest.permission.ACCESS_COARSE_LOCATION, false) -> {
            // Only approximate location access granted.
        }
        else -> {
            // No location access granted.
        }
    }
}

// check if app already have permission, kalau belum:
locationPermissionRequest.launch(arrayOf(
    Manifest.permission.ACCESS_FINE_LOCATION,
    Manifest.permission.ACCESS_COARSE_LOCATION))
```
> `registerForActivityResult` harus dipanggil sebagai **property** Activity/Fragment (sebelum `STARTED`), bukan di dalam click listener.

**[T2] Cek permission yang sudah ada**

```kotlin
private fun hasLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

private fun requestLocation() {
    if (hasLocationPermission()) {
        getCurrentLocation()
    } else {
        locationPermissionRequest.launch(arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION))
    }
}
```

**[T2] Ambil lokasi user — Fused Location (Google Play services)** (silabus lama: "GPS Mini App", "Installing the Google Play services API")

```kotlin
// build.gradle.kts (app): implementation("com.google.android.gms:play-services-location:<versi>")
private lateinit var fusedLocationClient: FusedLocationProviderClient

override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContentView(R.layout.activity_main)
    fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
}

// Lokasi saat ini (sekali)
@SuppressLint("MissingPermission")   // dipanggil hanya setelah hasLocationPermission() == true
private fun getCurrentLocation() {
    fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, CancellationTokenSource().token)
        .addOnSuccessListener { location: Location? ->
            if (location != null) {
                locationTextView.text = "${location.latitude}, ${location.longitude}"
            } else {
                Toast.makeText(this, "Lokasi belum tersedia, pastikan GPS aktif", Toast.LENGTH_SHORT).show()
            }
        }
        .addOnFailureListener { e -> Log.e("Location", "Gagal ambil lokasi", e) }
}

// Update lokasi berkala (mis. tiap 10 detik) — hentikan di onPause
private val locationCallback = object : LocationCallback() {
    override fun onLocationResult(result: LocationResult) {
        result.lastLocation?.let { loc -> /* update UI / marker */ }
    }
}

@SuppressLint("MissingPermission")
private fun startLocationUpdates() {
    val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 10_000L)
        .setMinUpdateIntervalMillis(5_000L)
        .build()
    fusedLocationClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper())
}

override fun onPause() {
    super.onPause()
    fusedLocationClient.removeLocationUpdates(locationCallback)
}
```

**Maps SDK [T1 · S11]** — bagian dari Google Play services. Butuh **API key** dari Google Cloud (ikuti https://developers.google.com/maps/documentation/android-sdk/start). Cara tercepat: **New → Google → Google Maps Views Activity** (membuat `MapsActivity.kt` + layout + konfigurasi).

```properties
# local.properties (JANGAN di-commit)
MAPS_API_KEY=--your api key here--
```
```xml
<!-- AndroidManifest.xml, di dalam <application> -->
<meta-data
    android:name="com.google.android.geo.API_KEY"
    android:value="${MAPS_API_KEY}" />
```
```xml
<!-- res/layout/activity_maps.xml -->
<fragment xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools"
    android:id="@+id/map"
    android:name="com.google.android.gms.maps.SupportMapFragment"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    tools:context=".MapsActivity" />
```
```kotlin
class MapsActivity : AppCompatActivity(), OnMapReadyCallback {

    private lateinit var mMap: GoogleMap

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_maps)
        // Obtain the SupportMapFragment and get notified when the map is ready to be used.
        val mapFragment = supportFragmentManager
            .findFragmentById(R.id.map) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        mMap = googleMap
        // Add a marker in Sydney and move the camera
        val sydney = LatLng(-34.0, 151.0)
        mMap.addMarker(MarkerOptions()
            .position(sydney)
            .title("Marker in Sydney"))
        mMap.moveCamera(CameraUpdateFactory.newLatLng(sydney))
    }
}
```
Elemen utama: `SupportMapFragment` (kelola lifecycle peta), `GoogleMap` (akses data & view peta), `moveCamera` (pusatkan kamera), `addMarker` (marker di koordinat). Peta tanpa tracking lokasi user **tidak butuh** permission lokasi.

**[T2] `${MAPS_API_KEY}` dari local.properties** (kalau tidak pakai template/Secrets Gradle Plugin)

```kotlin
// build.gradle.kts (app) — baris import di paling atas file
import java.util.Properties

val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}

android {
    defaultConfig {
        manifestPlaceholders["MAPS_API_KEY"] = localProperties.getProperty("MAPS_API_KEY", "")
    }
}
// dependency: implementation("com.google.android.gms:play-services-maps:<versi>")
```

**[T2] Peta interaktif: zoom, lokasi user, pilih titik**

```kotlin
override fun onMapReady(googleMap: GoogleMap) {
    mMap = googleMap
    mMap.uiSettings.isZoomControlsEnabled = true

    val jakarta = LatLng(-6.175392, 106.827153)
    mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(jakarta, 15f))   // zoom 15 ≈ level jalan

    enableMyLocation()

    // Pilih titik dengan tap
    mMap.setOnMapClickListener { latLng ->
        mMap.clear()
        mMap.addMarker(MarkerOptions().position(latLng).title("Lokasi dipilih"))
        selectedLatLng = latLng
    }
}

@SuppressLint("MissingPermission")
private fun enableMyLocation() {
    if (hasLocationPermission()) {
        mMap.isMyLocationEnabled = true   // titik biru + tombol "my location"
    } else {
        locationPermissionRequest.launch(arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION))
    }
}

// Pindahkan kamera ke lokasi user (hasil getCurrentLocation)
val userLatLng = LatLng(location.latitude, location.longitude)
mMap.addMarker(MarkerOptions().position(userLatLng).title("Posisi saya"))
mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(userLatLng, 16f))
```
> Emulator untuk Maps & Fused Location harus pakai system image **Google Play / Google APIs**. Lokasi emulator bisa diatur di *Extended Controls → Location*.

---

### S12 — Notification & Push Notification (FCM)

**Konsep [T1 · S12]**
- Notifikasi = pesan di luar app (reminder, komunikasi, info tepat waktu). Muncul di: status bar & notification drawer, heads-up, lock screen, icon badge, Wear OS.
- Penting untuk engagement, informasi & update, personalisasi, re-engagement, komunikasi.
- Anatomi & aturan penulisan → [§3.5](#35-anatomi-notifikasi-s12) dan [§3.1 no. 8](#31-prinsip-desain-dari-slide).
- **Android 13 (API 33)+**: wajib permission `POST_NOTIFICATIONS`. **Android 8 (API 26)+**: setiap notifikasi wajib punya **channel** (user bisa mematikan per channel).
- **Local notification**: dibuat app sendiri (reminder, alarm); tidak butuh internet. **Push notification**: dikirim server; real-time; bisa sampai walau app tidak aktif; butuh internet.
- **FCM (Firebase Cloud Messaging)**: gratis, cross-platform; bisa kirim *notification message* atau *data message*; target: satu device (token), group, atau **topic**; client juga bisa kirim balik ke server.

**Local notification [T1 · S12]**

```xml
<manifest>
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
</manifest>
```
```kotlin
class MainActivity : AppCompatActivity() {

    companion object {
        const val CHANNEL_ID = "default_channel"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        createNotificationChannel()   // aman dipanggil berkali-kali
    }

    private fun createNotificationChannel() {
        val channelName = "Channel Name"
        val channelDescription = "Channel description"
        val importance = NotificationManager.IMPORTANCE_DEFAULT
        val channel = NotificationChannel(CHANNEL_ID, channelName, importance).apply {
            description = channelDescription
        }
        val notificationManager: NotificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channel)
    }

    private fun createNotification() {
        val NOTIFICATION_ID = 123
        val title = "Notification title"
        val text = "Notification text description"

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
        builder.setSmallIcon(R.drawable.ic_launcher_foreground)   // wajib
        builder.setContentTitle(title)                            // wajib (slide)
        builder.setContentText(text)                              // wajib (slide)
        builder.setAutoCancel(true)

        with(NotificationManagerCompat.from(this)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ActivityCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                // request notification permission
                return@with
            }
            notify(NOTIFICATION_ID, builder.build())
        }
    }
}
```
> minSdk project = 29 (≥ 26), jadi `NotificationChannel` tidak perlu cek versi.

**[T2] Minta permission notifikasi** (pola sama dengan S11)

```kotlin
private val notificationPermissionRequest = registerForActivityResult(
    ActivityResultContracts.RequestPermission()
) { granted ->
    if (granted) createNotification()
    else Toast.makeText(this, "Notifikasi dimatikan, kamu bisa mengaktifkannya di Settings", Toast.LENGTH_SHORT).show()
}

private fun askNotificationPermission() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
    ) {
        notificationPermissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
}
```

**[T2] Notifikasi yang bisa diklik + action button + teks panjang**

```kotlin
val openIntent = Intent(this, DetailActivity::class.java).apply {
    putExtra("REPORT_ID", 42)
    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
}
val pendingIntent = PendingIntent.getActivity(
    this, 0, openIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
)

val builder = NotificationCompat.Builder(this, CHANNEL_ID)
    .setSmallIcon(R.drawable.ic_notification)
    .setContentTitle("Laporan diperbarui")
    .setContentText("Status laporanmu sekarang: Diproses")
    .setStyle(NotificationCompat.BigTextStyle().bigText("Status laporanmu sekarang: Diproses. Petugas sedang menuju lokasi."))
    .setContentIntent(pendingIntent)                                  // tap = buka DetailActivity
    .addAction(R.drawable.ic_open, "Lihat", pendingIntent)            // action button (disarankan slide)
    .setAutoCancel(true)
```
> Saran: buat `object NotificationHelper` di `util/` berisi `createChannel()` dan `show(context, id, title, text)` supaya bisa dipanggil dari Activity, Service (S9), maupun FCM service.

**Push notification dengan FCM — setup [T1 · S12]**
1. Buka **console.firebase.google.com** → Add project.
2. Tambah aplikasi Android (package name = `applicationId`), download **`google-services.json`** → taruh di folder `app/`.
3. Ikuti langkah di console / https://firebase.google.com/docs/android/setup.

**[T2] FCM — kode client**

```kotlin
// build.gradle.kts (project/root)
plugins {
    id("com.google.gms.google-services") version "<versi>" apply false
}

// build.gradle.kts (app)
plugins {
    id("com.google.gms.google-services")
}
dependencies {
    implementation(platform("com.google.firebase:firebase-bom:<versi>"))
    implementation("com.google.firebase:firebase-messaging")
}
```
```kotlin
class MyFirebaseMessagingService : FirebaseMessagingService() {

    // Token device baru / berubah → kirim ke backend (S10) supaya server bisa push ke device ini
    override fun onNewToken(token: String) {
        Log.d("FCM", "Token baru: $token")
    }

    // Dipanggil saat pesan masuk (lihat tabel perilaku di bawah)
    override fun onMessageReceived(message: RemoteMessage) {
        val title = message.notification?.title ?: message.data["title"] ?: getString(R.string.app_name)
        val body = message.notification?.body ?: message.data["body"] ?: ""

        val builder = NotificationCompat.Builder(this, MainActivity.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        ) {
            NotificationManagerCompat.from(this).notify(System.currentTimeMillis().toInt(), builder.build())
        }
    }
}
```
```xml
<!-- AndroidManifest.xml, di dalam <application> -->
<service
    android:name=".MyFirebaseMessagingService"
    android:exported="false">
    <intent-filter>
        <action android:name="com.google.firebase.MESSAGING_EVENT" />
    </intent-filter>
</service>
<meta-data
    android:name="com.google.firebase.messaging.default_notification_channel_id"
    android:value="default_channel" />
<meta-data
    android:name="com.google.firebase.messaging.default_notification_icon"
    android:resource="@drawable/ic_notification" />
```
```kotlin
// Ambil token (mis. setelah login) & subscribe topic
FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
    if (task.isSuccessful) Log.d("FCM", "Token: ${task.result}")
}
FirebaseMessaging.getInstance().subscribeToTopic("pengumuman")
```

| Kondisi app | Notification message | Data message |
|---|---|---|
| Foreground | `onMessageReceived()` dipanggil → app yang menampilkan | `onMessageReceived()` |
| Background / ditutup | Ditampilkan otomatis oleh sistem di tray; data ikut di `intent.extras` launcher activity saat diklik | `onMessageReceived()` |

- Tes: Firebase console → **Messaging** → buat campaign / *Send test message* ke token device.
- Kirim dari server: pakai **FCM HTTP v1 API** / Firebase Admin SDK **di backend**. **Jangan** simpan kredensial server (service account) di aplikasi Android.

---

### S13 — Project & Publishing App

> Sesi 13 (silabus): *Launching App on Google Play* & *Project Presentation*. Tidak ada deck lengkap → seluruh isi **[T2]**.

**Checklist build rilis**

```kotlin
// build.gradle.kts (app)
android {
    defaultConfig {
        applicationId = "com.kelompok.namaapp"   // unik, tidak bisa diganti setelah rilis
        versionCode = 1                          // naikkan setiap upload
        versionName = "1.0.0"
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
}
```
```proguard
# proguard-rules.pro — model Gson/Retrofit jangan di-obfuscate
-keep class com.kelompok.namaapp.data.remote.model.** { *; }
```
1. Ganti nama app (`strings.xml` → `app_name`) & ikon (**New → Image Asset**).
2. Hapus `usesCleartextTraffic`, data dummy, dan log sensitif.
3. **Build → Generate Signed App Bundle** → buat keystore (`.jks`) → hasil `.aab`. **Simpan keystore & password**; jangan di-commit.
4. **Play Console** → Create app → isi Store listing (ikon 512×512, feature graphic 1024×500, screenshot), **Privacy policy** (wajib bila pakai lokasi/kamera/data pribadi), **Data safety**, content rating, target audience.
5. Upload ke **Internal testing** → Closed testing → Production. Akun developer personal baru wajib menjalankan closed testing dengan sejumlah tester selama beberapa hari sebelum production (cek syarat terbaru di Play Console).
6. Pastikan `targetSdk` memenuhi syarat Play terbaru.

**Checklist presentasi project**
- Tabel fitur → tier → sesi materi (format [§0.4](#04-format-laporan-akhir-agent)).
- Demo alur utama di device/emulator; siapkan data contoh.
- Jelaskan arsitektur (UI layer / Data layer, S3) dan permission yang diminta beserta alasannya (S11, S12).

---

## 5. Gradle & Manifest cheat sheet

**Dependency dari slide [T1]** — versi sesuai slide. Kalau Gradle sync gagal karena versi terlalu lama untuk `compileSdk`/AGP project, naikkan ke versi stabil terbaru (T2) dan catat.

```kotlin
// build.gradle.kts (app)
plugins {
    id("kotlin-kapt")        // untuk Room (kapt)
    // id("kotlin-parcelize")                  // [T2] @Parcelize
    // id("com.google.gms.google-services")     // [T2] FCM
}

dependencies {
    implementation("androidx.preference:preference-ktx:1.2.0")          // S6 Settings
    implementation("androidx.datastore:datastore-preferences:1.0.0")    // S7 DataStore
    implementation("androidx.room:room-runtime:2.6.1")                  // S7 Room
    kapt("androidx.room:room-compiler:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    implementation("androidx.fragment:fragment-ktx:1.6.2")              // S8 Fragment
    implementation("androidx.work:work-runtime-ktx:2.9.0")              // S9 WorkManager
    implementation("com.squareup.retrofit2:retrofit:2.9.0")             // S10 Retrofit
    implementation("com.squareup.retrofit2:converter-gson:2.9.0")

    // [T2] — pakai versi stabil terbaru
    // implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    // implementation("com.google.android.gms:play-services-location:<versi>")
    // implementation("com.google.android.gms:play-services-maps:<versi>")
    // implementation(platform("com.google.firebase:firebase-bom:<versi>"))
    // implementation("com.google.firebase:firebase-messaging")
}
```
Template *Empty Views Activity* biasanya sudah membawa `androidx.core:core-ktx`, `androidx.appcompat:appcompat`, `com.google.android.material:material`, `androidx.activity:activity`, `androidx.constraintlayout:constraintlayout`. RecyclerView, CardView, dan `lifecycleScope` biasanya ikut transitif; kalau tidak ditemukan, tambahkan `androidx.recyclerview:recyclerview` / `androidx.lifecycle:lifecycle-runtime-ktx`.

Kalau project memakai **version catalog** (`gradle/libs.versions.toml`), tambahkan di sana:
```toml
[versions]
retrofit = "2.9.0"

[libraries]
retrofit = { group = "com.squareup.retrofit2", name = "retrofit", version.ref = "retrofit" }
retrofit-converter-gson = { group = "com.squareup.retrofit2", name = "converter-gson", version.ref = "retrofit" }
```
lalu `implementation(libs.retrofit)`.

**Manifest lengkap (pilih yang dipakai saja)**

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">

    <uses-permission android:name="android.permission.INTERNET" />                       <!-- S10 -->
    <uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />         <!-- S11 -->
    <uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />           <!-- S11 -->
    <uses-permission android:name="android.permission.POST_NOTIFICATIONS" />             <!-- S12 -->
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE" />             <!-- S9 -->
    <uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" /> <!-- S9, sesuai tipe -->
    <!-- <uses-permission android:name="android.permission.FOREGROUND_SERVICE_LOCATION" /> -->
    <!-- <uses-permission android:name="android.permission.ACCESS_BACKGROUND_LOCATION" /> hindari -->

    <application
        android:name=".MyApp"
        android:theme="@style/Theme.MyApp"
        ... >

        <activity android:name=".MainActivity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
        <activity android:name=".DisplayMessageActivity" android:parentActivityName=".MainActivity" />
        <activity android:name=".MySettingsActivity" />
        <activity android:name=".MapsActivity" />

        <service android:name=".MusicService" />
        <service
            android:name=".MyMediaPlaybackService"
            android:foregroundServiceType="mediaPlayback"
            android:exported="false" />

        <meta-data
            android:name="com.google.android.geo.API_KEY"
            android:value="${MAPS_API_KEY}" />
    </application>
</manifest>
```
`android:name=".MyApp"` hanya kalau ada class `Application` custom (mis. untuk membuat notification channel & menerapkan dark mode saat start).

---

## 6. Errata slide

Kode slide yang **tidak compile / salah logika** dan versi yang dipakai di file ini:

| Sesi | Di slide | Masalah | Pakai ini |
|---|---|---|---|
| S2 | `mediaPLayer?...` tanpa deklarasi; `prepare()` dengan URL | variabel tidak dideklarasikan; `prepare()` memblok UI | `private var mediaPlayer: MediaPlayer? = null`; `prepareAsync()` + listener (T2) |
| S4 | `fun onCreate(savedInstanceState: Bundle)` | kurang `override`, Bundle harus nullable | `override fun onCreate(savedInstanceState: Bundle?)` |
| S4 | RelativeLayout `@id/times`, `layout_below="@id/name"` | id tidak dideklarasikan di potongan slide | tambahkan view `@+id/name` & deklarasi `@+id/times` (lihat S4) |
| S5 | `recyclerView.layoutManager = layoutmanager` | beda huruf besar/kecil | `layoutManager` |
| S5 | item layout dengan `itemNameTV`, inflate `R.layout.text_row_item` | nama file harus sama | simpan item layout sebagai `text_row_item.xml` |
| S6 | Menu XML pakai `app:showAsAction` | `xmlns:app` tidak dideklarasikan | tambah `xmlns:app="http://schemas.android.com/apk/res-auto"` |
| S6 | Option menu dengan tema project baru | tema `NoActionBar` → menu tidak tampil | tambah `MaterialToolbar` + `setSupportActionBar` (T2) |
| S6 | `menuInfo: ContextMenu.ContextMenuInfo` | parameter harus nullable | `ContextMenu.ContextMenuInfo?` |
| S6 | `registerForContextMenu(recyclerView)` + `AdapterContextMenuInfo` | hanya untuk ListView/GridView; di RecyclerView `menuInfo` null → crash | Popup menu via long-click (T2) |
| S6 | `findPreference("notifications")` | butuh type parameter | `findPreference<SwitchPreferenceCompat>("notifications")` |
| S6 | `MySettingsActivity` tanpa `setContentView` | `R.id.settings_container` tidak ada → crash | `setContentView(R.layout.activity_settings)` berisi container |
| S6 | `<item name="android:textSize">22dp</item>` | ukuran teks pakai sp | `22sp` |
| S7 | key `saved_high_scorename_key` vs `saved_high_score_name_key` | key simpan & baca berbeda → data tidak terbaca | pakai satu key: `saved_high_score_name_key` |
| S7 | DataStore `edit { preferences -> settings[...] = ... }` | `settings` tidak ada | `preferences[USER_FIRST_NAME] = ...` |
| S7 | Room: `annotationProcessor(...)` + `kapt(...)` bersamaan | `annotationProcessor` untuk Java; kapt butuh plugin | plugin `id("kotlin-kapt")` + `kapt(...)` saja |
| S7 | `userDao.getAll()` langsung di Activity | Room melarang query di main thread → crash | Thread atau DAO `suspend` + `lifecycleScope` (T2) |
| S7 | `getWriteableDatabase()` (teks slide) | nama method | Kotlin: `writableDatabase` / `readableDatabase` |
| S9 | `onStartCommand(intent: Intent, ...)` | dengan `START_STICKY`, intent bisa null saat restart → crash | `intent: Intent?` |
| S9 | `context.stopForeground(service)` | method itu tidak ada di Context | dari luar: `stopService(intent)`; dari dalam: `ServiceCompat.stopForeground(this, STOP_FOREGROUND_REMOVE)` |
| S9 | `foregroundServiceType="mediaPlayback"` + permission `FOREGROUND_SERVICE_CAMERA` | permission tipe harus sama dengan tipe service | `FOREGROUND_SERVICE_MEDIA_PLAYBACK` |
| S9 | Foreground service tanpa `startForeground()` | service di-crash sistem bila tidak masuk foreground beberapa detik setelah start | panggil `ServiceCompat.startForeground(...)` di `onStartCommand` (T2) |
| S10 | `data class User{ val id: Int ... }` | pseudo-code (kurung kurawal) | `data class UserData(val id: Int, ...)` |
| S10 | `RetrofitHelper.create(RetrofitAPI::class.java)` | `RetrofitHelper` tidak punya `create` | `RetrofitHelper.getInstance().create(RetrofitAPI::class.java)` |
| S10 | `response: Response<UserData>?` + `response.isSuccessful()` | tipe tidak cocok dengan `Callback<UserData?>`; nullable | `response: Response<UserData?>` + `response.isSuccessful` |
| S11 | layout `android:id="@+id/mapContainer"`, kode `findFragmentById(R.id.map)` | id tidak sama → crash | samakan, mis. `@+id/map` |
| S12 | `return @with` | sintaks label salah | `return@with` |
| S12 | cek `POST_NOTIFICATIONS` tanpa cek versi | bukan error; permission ini baru ada di API 33, jadi perilaku di Android 10–12 bergantung versi androidx.core | pengaman: cek hanya jika `SDK_INT >= TIRAMISU` (dipakai di file ini) |

---

## 7. Larangan & anti-pattern

| Jangan | Gunakan |
|---|---|
| Jetpack Compose (tanpa permintaan user) | Layout XML |
| Java | Kotlin |
| `kotlinx.android.synthetic` (sudah dihapus) | `findViewById` (gaya slide) atau ViewBinding |
| `AsyncTask` (deprecated) | Thread / coroutine / WorkManager |
| `startActivityForResult` / `onActivityResult` (deprecated) | `registerForActivityResult` |
| `LocalBroadcastManager` (deprecated) | Bound service / broadcast `RECEIVER_NOT_EXPORTED` |
| `android.preference.*` | `androidx.preference.*` |
| `GlobalScope.launch` | `lifecycleScope` / `viewLifecycleOwner.lifecycleScope` / WorkManager |
| Network, DB, file besar di main thread | `enqueue`, Thread, coroutine `Dispatchers.IO` |
| `allowMainThreadQueries()` di Room | DAO `suspend` / Thread |
| API key / token / server key di source code | `local.properties`, backend |
| Password disimpan teks biasa di SharedPreferences | simpan token sesi saja |
| `!!` sembarangan | `?.`, `?:`, `let` (pakai `!!` hanya jika benar-benar pasti non-null) |
| Minta `ACCESS_BACKGROUND_LOCATION` tanpa alasan kuat | foreground location / foreground service type `location` |
| App berhenti berfungsi saat permission ditolak | tampilkan penjelasan, fitur lain tetap jalan |
| Hardcode warna/teks di layout | `colors.xml`, `themes.xml`, `strings.xml` |
| Banyak tombol filled sejajar di satu layar | hierarki filled → outlined → text (§3.1) |

---

## 8. Slot kode tambahan dari dosen/praktikum

> Kalau ada kode dari modul praktikum, demo kelas, atau feedback dosen, tempel di sini. **Kode di bagian ini mengalahkan semua snippet lain di file ini (prioritas tertinggi, di atas T1).**

~~~markdown
### [Sesi X] — [judul]
Sumber: (modul praktikum / demo kelas / catatan dosen, tanggal)

```kotlin
// tempel kode di sini
```

Catatan: (kapan dipakai, aturan khusus dari dosen)
~~~
