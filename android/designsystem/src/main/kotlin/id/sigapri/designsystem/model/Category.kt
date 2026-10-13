package id.sigapri.designsystem.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import id.sigapri.designsystem.R
import id.sigapri.designsystem.theme.SigapColors
import id.sigapri.designsystem.theme.SigapTheme

/** Kategori kejadian — padanan `CATEGORIES` di components/incident/categories.js. Selalu ikon + label. */
enum class CategoryKey(val icon: String, @StringRes val labelRes: Int) {
    Fire("local_fire_department", R.string.sigap_cat_fire),
    Flood("flood", R.string.sigap_cat_flood),
    Road("remove_road", R.string.sigap_cat_road),
    Landslide("landslide", R.string.sigap_cat_landslide),
    Other("report", R.string.sigap_cat_other),
}

/** Subtipe wajib untuk kategori Lainnya (categories.js `other.subtypes`). */
enum class OtherSubtype(@StringRes val labelRes: Int) {
    FallenTree(R.string.sigap_subtype_fallen_tree),
    PowerOutage(R.string.sigap_subtype_power_outage),
    Earthquake(R.string.sigap_subtype_earthquake),
    StrongWind(R.string.sigap_subtype_strong_wind),
    Accident(R.string.sigap_subtype_accident),
    Other(R.string.sigap_subtype_other),
}

/** Status kejadian — dibedakan lewat GAYA (penuh / outline / pudar / abu), bukan warna. */
enum class StatusKey(@StringRes val labelRes: Int) {
    SingleReport(R.string.sigap_status_single_report),
    Active(R.string.sigap_status_active),
    Monitoring(R.string.sigap_status_monitoring),
    Resolved(R.string.sigap_status_resolved),
}

/** Warna kategori: isi (`color`), teks ≥ 4,5:1 (`ink`), lembut (`soft`), dan ikon di atas isi (`on`). */
@Immutable
data class CategoryColors(val color: Color, val ink: Color, val soft: Color, val on: Color)

fun CategoryKey.colors(c: SigapColors): CategoryColors = when (this) {
    CategoryKey.Fire -> CategoryColors(c.catFire, c.catFireInk, c.catFireSoft, c.catFireOn)
    CategoryKey.Flood -> CategoryColors(c.catFlood, c.catFloodInk, c.catFloodSoft, c.catFloodOn)
    CategoryKey.Road -> CategoryColors(c.catRoad, c.catRoadInk, c.catRoadSoft, c.catRoadOn)
    CategoryKey.Landslide -> CategoryColors(c.catSlide, c.catSlideInk, c.catSlideSoft, c.catSlideOn)
    CategoryKey.Other -> CategoryColors(c.catOther, c.catOtherInk, c.catOtherSoft, c.catOtherOn)
}

val CategoryKey.colors: CategoryColors
    @Composable @ReadOnlyComposable
    get() = colors(SigapTheme.colors)

val CategoryKey.label: String
    @Composable @ReadOnlyComposable
    get() = stringResource(labelRes)

val StatusKey.label: String
    @Composable @ReadOnlyComposable
    get() = stringResource(labelRes)
