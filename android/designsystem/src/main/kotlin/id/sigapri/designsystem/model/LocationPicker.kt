package id.sigapri.designsystem.model

/** Keadaan pemilih lokasi form Lapor. */
enum class LocationPickerMode {
    /** Lokasi GPS diketahui & online: pin bisa digeser dalam lingkaran batas. */
    Gps,

    /** Offline: pin terkunci di lokasi GPS (report-form.jsx "Saat offline pin tidak bisa digeser"). */
    Offline,

    /**
     * Lokasi tidak diketahui (izin ditolak / belum ada fix): peta digeser, pin tetap di tengah, tanpa lingkaran dan
     * tanpa indikator akurasi (permissions.jsx: "titik kejadian harus kamu pilih sendiri di peta").
     */
    Manual,
}

/** Batas geser pin dalam meter (CLAUDE.md » Angka ambang: geser pin maksimal 150 m). */
const val LOCATION_PICKER_MAX_SHIFT_M: Int = 150
