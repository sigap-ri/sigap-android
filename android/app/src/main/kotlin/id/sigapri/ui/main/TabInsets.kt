package id.sigapri.ui.main

import android.content.res.Resources
import id.sigapri.designsystem.R as DsR

/**
 * Ruang bawah untuk isi tab agar item terakhir tidak tertutup kapsul navigasi melayang (Keputusan #34).
 * Kapsul = tinggi navigasi + contentPadding 4 dp atas-bawah (space_2) + margin bawah space_3 (activity_main.xml), lalu
 * jarak napas space_6 di atasnya. Sebelumnya hanya tinggi navigasi + space_6 sehingga sisa jaraknya ±4 dp.
 */
fun Resources.tabBottomClearance(navInset: Int): Int =
    getDimensionPixelSize(DsR.dimen.sigap_layout_bottom_nav_height) +
        getDimensionPixelSize(DsR.dimen.sigap_space_2) +
        getDimensionPixelSize(DsR.dimen.sigap_space_3) +
        getDimensionPixelSize(DsR.dimen.sigap_space_6) +
        navInset
