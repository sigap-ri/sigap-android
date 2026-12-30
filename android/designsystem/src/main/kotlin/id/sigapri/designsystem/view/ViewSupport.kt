package id.sigapri.designsystem.view

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.text.style.TypefaceSpan
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.StyleRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import id.sigapri.designsystem.R
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey

/* Helper bersama komponen View: warna tema, dp, tipografi. */

internal fun Context.dp(v: Float): Float = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, resources.displayMetrics)
internal fun Context.dpi(v: Float): Int = dp(v).toInt()
internal fun View.dp(v: Float): Float = context.dp(v)
internal fun View.dpi(v: Float): Int = context.dpi(v)

/** Warna token dari resource (otomatis terang/gelap lewat values-night). */
fun Context.sigapColor(@ColorRes res: Int): Int = ContextCompat.getColor(this, res)

/** TextView dengan gaya teks token. */
fun Context.sigapText(@StyleRes appearance: Int, @ColorRes color: Int): TextView = TextView(this).apply {
    setTextAppearance(appearance)
    setTextColor(sigapColor(color))
}

private fun interFont(weight: Int): Int = when {
    weight >= 800 -> R.font.inter_extrabold
    weight >= 700 -> R.font.inter_bold
    weight >= 600 -> R.font.inter_semibold
    else -> R.font.inter_regular
}

/** Berat Inter 400/600/700/800 lewat file font tunggal (Typeface.BOLD di atas semibold = tebal tiruan). */
fun TextView.interWeight(weight: Int) {
    typeface = ResourcesCompat.getFont(context, interFont(weight))
}

/**
 * Span berat Inter untuk sebagian teks. StyleSpan(NORMAL) tidak bisa menipiskan teks yang gayanya memakai file font
 * tebal tunggal (text_appearances.xml), jadi pakai span ini.
 */
fun Context.interSpan(weight: Int): TypefaceSpan = TypefaceSpan(ResourcesCompat.getFont(this, interFont(weight))!!)

/** Latar pill/rounded dengan garis opsional. [dash] > 0 = garis putus-putus. */
fun Context.roundedBg(
    fill: Int,
    radiusPx: Float = 999f * resources.displayMetrics.density,
    stroke: Int? = null,
    strokePx: Int = dpi(1f),
    dash: Float = 0f,
): GradientDrawable = GradientDrawable().apply {
    shape = GradientDrawable.RECTANGLE
    cornerRadius = radiusPx
    color = ColorStateList.valueOf(fill)
    if (stroke != null) {
        if (dash > 0f) setStroke(strokePx, stroke, dp(dash), dp(dash * 0.75f)) else setStroke(strokePx, stroke)
    }
}

/** Warna kategori (resource): isi, teks ≥ 4,5:1, lembut, ikon di atas isi. */
data class CategoryColorRes(@ColorRes val color: Int, @ColorRes val ink: Int, @ColorRes val soft: Int, @ColorRes val on: Int)

val CategoryKey.colorRes: CategoryColorRes
    get() = when (this) {
        CategoryKey.Fire -> CategoryColorRes(R.color.sigap_cat_fire, R.color.sigap_cat_fire_ink, R.color.sigap_cat_fire_soft, R.color.sigap_cat_fire_on)
        CategoryKey.Flood -> CategoryColorRes(R.color.sigap_cat_flood, R.color.sigap_cat_flood_ink, R.color.sigap_cat_flood_soft, R.color.sigap_cat_flood_on)
        CategoryKey.Road -> CategoryColorRes(R.color.sigap_cat_road, R.color.sigap_cat_road_ink, R.color.sigap_cat_road_soft, R.color.sigap_cat_road_on)
        CategoryKey.Landslide -> CategoryColorRes(R.color.sigap_cat_slide, R.color.sigap_cat_slide_ink, R.color.sigap_cat_slide_soft, R.color.sigap_cat_slide_on)
        CategoryKey.Other -> CategoryColorRes(R.color.sigap_cat_other, R.color.sigap_cat_other_ink, R.color.sigap_cat_other_soft, R.color.sigap_cat_other_on)
    }

/** Blok rona kejadian + gambarnya di kanan bawah (sampul kartu Feed). Selesai = abu. */
fun Context.categoryBlock(category: CategoryKey, status: StatusKey, artDp: Float): Drawable {
    val resolved = status == StatusKey.Resolved
    val art = ContextCompat.getDrawable(this, category.art)!!.mutate().apply {
        if (resolved) colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
    }
    val fill = sigapColor(if (resolved) R.color.sigap_paper_2 else category.colorRes.soft)
    return LayerDrawable(arrayOf(roundedBg(fill, 0f), art)).apply {
        setLayerGravity(1, Gravity.END or Gravity.BOTTOM)
        setLayerSize(1, dpi(artDp), dpi(artDp))
        setLayerInsetEnd(1, dpi(16f))
        setLayerInsetBottom(1, dpi(12f))
    }
}

/** Nilai enum dari atribut XML (`app:category`, `app:status`). */
internal fun categoryFromAttr(i: Int): CategoryKey = CategoryKey.entries.getOrElse(i) { CategoryKey.Flood }
internal fun statusFromAttr(i: Int): StatusKey = StatusKey.entries.getOrElse(i) { StatusKey.Active }

/**
 * Getar halus "aksi diterima" (Keputusan #36): Kirim Laporan, Saya lihat. Mengikuti setelan getar sentuh sistem
 * (tanpa izin VIBRATE). CONFIRM baru ada di API 30; Android 10 memakai KEYBOARD_TAP yang paling ringan.
 */
fun View.sigapHapticConfirm() {
    val effect = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
        android.view.HapticFeedbackConstants.CONFIRM
    } else {
        android.view.HapticFeedbackConstants.KEYBOARD_TAP
    }
    performHapticFeedback(effect)
}
