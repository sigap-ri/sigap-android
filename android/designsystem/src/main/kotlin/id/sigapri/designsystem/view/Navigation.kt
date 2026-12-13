package id.sigapri.designsystem.view

import android.content.Context
import android.graphics.drawable.StateListDrawable
import android.view.Menu
import androidx.annotation.IdRes
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import id.sigapri.designsystem.R

/*
 * Helper navigasi View system: ikon Material Symbols untuk toolbar, menu (S6), bottom navigation (S8), dan FAB.
 * Menu XML tidak bisa merujuk glyph font, jadi ikon dipasang setelah inflate.
 */

/** Ikon outline biasa, filled saat item terpilih/dicentang (BottomNav.kt: filled hanya untuk state aktif). */
fun Context.symbolStateIcon(name: String, sizeDp: Float = 24f): StateListDrawable = StateListDrawable().apply {
    addState(intArrayOf(android.R.attr.state_checked), SymbolDrawable(this@symbolStateIcon, name, sizeDp, filled = true))
    addState(intArrayOf(), SymbolDrawable(this@symbolStateIcon, name, sizeDp))
}

/** Pasang ikon Material Symbols ke item menu: `mapOf(R.id.action_share to "share")`. */
fun Menu.applySymbols(context: Context, icons: Map<Int, String>) {
    icons.forEach { (id, name) -> findItem(id)?.icon = SymbolDrawable(context, name) }
}

/** Top app bar: tombol kembali `arrow_back` (atau [icon]) dengan label TalkBack "Kembali". */
fun MaterialToolbar.setSigapNavigation(icon: String = "arrow_back", onClick: () -> Unit) {
    navigationIcon = SymbolDrawable(context, icon)
    navigationContentDescription = context.getString(R.string.sigap_back)
    setNavigationOnClickListener { onClick() }
}

/** Kunci tab navigasi bawah (navigation/Routes.kt Destinations). */
object SigapNav {
    const val HOME = "home"
    const val REPORTS = "reports"
    const val WATCH = "watch"
    const val PROFILE = "profile"

    @IdRes fun idOf(key: String): Int = when (key) {
        REPORTS -> R.id.sigap_nav_reports
        WATCH -> R.id.sigap_nav_watch
        PROFILE -> R.id.sigap_nav_profile
        else -> R.id.sigap_nav_home
    }

    fun keyOf(@IdRes id: Int): String = when (id) {
        R.id.sigap_nav_reports -> REPORTS
        R.id.sigap_nav_watch -> WATCH
        R.id.sigap_nav_profile -> PROFILE
        else -> HOME
    }
}

/**
 * Pasang ikon tab (BottomNav.jsx DEFAULT_NAV: map, assignment, radar, person) pada `BottomNavigationView`
 * yang memakai `@menu/sigap_bottom_nav`. Label hanya tab aktif (`labelVisibilityMode="selected"`, Keputusan #30).
 */
fun BottomNavigationView.installSigapIcons() {
    menu.applyStateSymbols(context, mapOf(
        R.id.sigap_nav_home to "map",
        R.id.sigap_nav_reports to "assignment",
        R.id.sigap_nav_watch to "radar",
        R.id.sigap_nav_profile to "person",
    ))
}

private fun Menu.applyStateSymbols(context: Context, icons: Map<Int, String>) {
    icons.forEach { (id, name) -> findItem(id)?.icon = context.symbolStateIcon(name) }
}

/** FAB "Lapor" berikon `add_location_alt` (Fab.jsx). */
fun ExtendedFloatingActionButton.installSigapIcon(name: String = "add_location_alt") {
    icon = SymbolDrawable(context, name)
}
