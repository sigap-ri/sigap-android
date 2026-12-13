package id.sigapri.ui

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/*
 * Edge-to-edge untuk layar Activity XML: padding sistem (status bar / navigasi / keyboard) ditambahkan ke padding asal
 * view. [T2] mirip: S4 layout — WindowInsets bukan bagian slide, tetapi wajib sejak targetSdk 35 (edge-to-edge paksa).
 */
fun View.padSystemBars(top: Boolean = true, bottom: Boolean = true, ime: Boolean = false) {
    // Padding asal keempat sisi disimpan (sebelumnya kiri/kanan ditimpa inset → padding samping layout hilang).
    val left0 = paddingLeft
    val right0 = paddingRight
    val top0 = paddingTop
    val bottom0 = paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(this) { v, insets ->
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
        val imeBottom = if (ime) insets.getInsets(WindowInsetsCompat.Type.ime()).bottom else 0
        v.updatePadding(
            left = left0 + bars.left,
            right = right0 + bars.right,
            top = top0 + if (top) bars.top else 0,
            bottom = bottom0 + if (bottom) maxOf(bars.bottom, imeBottom) else 0,
        )
        insets
    }
}
