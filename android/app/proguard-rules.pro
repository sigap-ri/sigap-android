# Aturan R8 untuk build rilis (isMinifyEnabled). Pustaka yang dipakai (kotlinx.serialization, Hilt, Room, WorkManager,
# Ktor, OkHttp, Firebase, MapLibre, CameraX, Coil) membawa aturannya sendiri; file ini hanya untuk kebutuhan proyek.
# Setelah mengubah aturan, uji build rilis di emulator (docs/progress.md: "Build rilis").

# Nama baris di stack trace laporan crash tetap terbaca (file mapping.txt disimpan per rilis untuk de-obfuscate).
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
