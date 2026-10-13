package id.sigapri.designsystem.theme

import androidx.compose.ui.graphics.Color

/**
 * Warna literal yang ditulis langsung di file komponen sumber (bukan token CSS). Dikumpulkan di sini supaya
 * tidak ada literal warna di luar paket tema (`checkDesignRules`). Setiap konstanta menyebut asalnya.
 * Catatan: `#FFFFFF` teks di atas navy di CategoryChip.jsx TIDAK disalin — diganti `on-action`
 * (CLAUDE.md » Keputusan tambahan 2026-10-03 #7).
 */
object SigapComponentColors {
    /** Ikon di atas isi abu `--cat-resolved` (CategoryGlyph.jsx:12, MapPin.jsx:20). Sama di kedua tema. */
    val ResolvedIcon: Color = Color(0xFFFFFFFF)

    /** Cincin 1,5 px di sekeliling titik kategori pada chip terpilih (CategoryChip.jsx:13). */
    val ChipDotRing: Color = Color(0xFFFFFFFF)

    /** Cincin titik kategori di ClusterPin: rgba(255,255,255,.65) (ClusterPin.jsx:16). */
    val ClusterDotRing: Color = Color(red = 255, green = 255, blue = 255, alpha = 166)

    /** Titik tanda (tick) di bagian rail Slider yang terisi: rgba(255,255,255,.7) (Slider.jsx). */
    val SliderTickOnTrack: Color = Color(red = 255, green = 255, blue = 255, alpha = 179)

    /** Pola garis konten sensitif / placeholder media gelap (MediaTile.jsx, IncidentFeedCard.jsx). */
    val SensitiveStripeA: Color = Color(0xFF2B3442)
    val SensitiveStripeB: Color = Color(0xFF323C4B)

    /** Teks/ikon putih di atas overlay konten sensitif dan lencana video (MediaTile.jsx). */
    val OnOverlay: Color = Color(0xFFFFFFFF)

    /** Pin logo di atas latar gelap bila `onDark` (Logo.jsx:23 `#FFFFFF`). */
    val LogoPinOnDark: Color = Color(0xFFFFFFFF)

    /** Palet gelap kamera & penampil foto (capture.jsx: #0B0F15, #171E27, #1C242F, #5E6673, #fff). */
    val CameraBackground: Color = Color(0xFF0B0F15)
    val CameraSurface: Color = Color(0xFF171E27)
    val CameraSurfaceRaised: Color = Color(0xFF1C242F)
    val CameraMuted: Color = Color(0xFF5E6673)
    val CameraForeground: Color = Color(0xFFFFFFFF)

    /** Chip "Lokasi & waktu ikut tersimpan" `rgba(255,255,255,.14)` (capture.jsx CameraScreen). */
    val CameraChip: Color = Color(red = 255, green = 255, blue = 255, alpha = 36)

    /** Catatan privasi di kamera `rgba(255,255,255,.12)` (capture.jsx). */
    val CameraNote: Color = Color(red = 255, green = 255, blue = 255, alpha = 31)

    /** Isi tombol rana mode foto `rgba(255,255,255,.22)` (capture.jsx). */
    val CameraShutterFill: Color = Color(red = 255, green = 255, blue = 255, alpha = 56)

    /** Lapis bawah kamera `linear-gradient(to top, rgba(11,15,21,.92), rgba(11,15,21,0))` (capture.jsx) — keterbacaan kontrol di atas pratinjau. */
    val CameraScrim: Color = Color(red = 11, green = 15, blue = 21, alpha = 235)
    val CameraScrimClear: Color = Color(red = 11, green = 15, blue = 21, alpha = 0)

    /** Latar foto di penampil (capture.jsx PhotoViewer `repeating-linear-gradient(135deg,#1A222D 0 16px,#202935 16px 32px)`). */
    val ViewerStripeA: Color = Color(0xFF1A222D)
    val ViewerStripeB: Color = Color(0xFF202935)
}
