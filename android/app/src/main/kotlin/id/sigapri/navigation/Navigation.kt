package id.sigapri.navigation

import androidx.annotation.StringRes

/*
 * Navigasi View system: Activity + Intent (MATERI_MTS.md S3) dan Fragment tab (S8). Pintu varian & konstanta deep link.
 */

/** Pintu khusus varian (mock: menu debug & petunjuk masuk; prod: kosong). */
interface FlavorNavigation {
    /** Isi tambahan tab Profil (mock: tombol "Menu debug"). */
    fun profileExtra(container: android.view.ViewGroup) {}

    /** Petunjuk di layar Masuk (mock: "Ketik 00000000 …"). */
    @get:StringRes val loginHint: Int? get() = null
}

/** Deep link aplikasi (notifikasi sistem, berbagi). */
object DeepLinks {
    const val SCHEME = "sigapri"
    const val MAP = "$SCHEME://map"
    const val AREAS = "$SCHEME://areas"
    const val NOTIFICATIONS = "$SCHEME://notifications"
}
