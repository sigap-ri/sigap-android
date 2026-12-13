package id.sigapri.designsystem.model

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import id.sigapri.designsystem.R

/**
 * Kategori kejadian — padanan `CATEGORIES` di components/incident/categories.js. Selalu ikon + label.
 * [art] = ilustrasi berwarna Icons8 Fluency (design/assets/categories/, keputusan pemilik 2026-12-07); [icon] = ligatur
 * Material Symbols cadangan untuk tempat yang butuh glyph satu warna.
 */
enum class CategoryKey(val icon: String, @DrawableRes val art: Int, @StringRes val labelRes: Int) {
    Fire("local_fire_department", R.drawable.ic_cat_fire, R.string.sigap_cat_fire),
    Flood("flood", R.drawable.ic_cat_flood, R.string.sigap_cat_flood),
    Road("remove_road", R.drawable.ic_cat_road, R.string.sigap_cat_road),
    Landslide("landslide", R.drawable.ic_cat_landslide, R.string.sigap_cat_landslide),
    Other("report", R.drawable.ic_cat_other, R.string.sigap_cat_other),
}

/** Subtipe wajib untuk kategori Lainnya (categories.js `other.subtypes`); [art] = ilustrasi Icons8 Fluency. */
enum class OtherSubtype(@DrawableRes val art: Int, @StringRes val labelRes: Int) {
    FallenTree(R.drawable.ic_sub_fallen_tree, R.string.sigap_subtype_fallen_tree),
    PowerOutage(R.drawable.ic_sub_power_outage, R.string.sigap_subtype_power_outage),
    Earthquake(R.drawable.ic_sub_earthquake, R.string.sigap_subtype_earthquake),
    StrongWind(R.drawable.ic_sub_strong_wind, R.string.sigap_subtype_strong_wind),
    Accident(R.drawable.ic_sub_accident, R.string.sigap_subtype_accident),
    Other(R.drawable.ic_sub_other, R.string.sigap_subtype_other),
}

/** Status kejadian — dibedakan lewat GAYA (penuh / outline / pudar / abu), bukan warna. */
enum class StatusKey(@StringRes val labelRes: Int) {
    SingleReport(R.string.sigap_status_single_report),
    Active(R.string.sigap_status_active),
    Monitoring(R.string.sigap_status_monitoring),
    Resolved(R.string.sigap_status_resolved),
}
