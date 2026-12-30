package id.sigapri.designsystem.view

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Checkable
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import id.sigapri.designsystem.R
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.OtherSubtype

/*
 * Komponen form Lapor versi View (padanan component/incident/CategoryTile.kt, component/report/ReportParts.kt
 * AccuracyChip & MediaAddTile, screen/LocationPicker.kt MapHint). [T2] mirip: LinearLayout + ViewGroup kustom (S4).
 */

/**
 * Ubin ikon kategori/subtipe (CategoryTile/SubtypeTile, 2026-12-07): ilustrasi Icons8 besar di atas, label pendek
 * label-m di bawah. Terpilih = brand-50 + garis 2dp brand-800 (label brand-800). Tinggi min 80, radius-lg.
 */
class CategoryTileView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs), Checkable {
    private val art = ImageView(context)
    private val label = context.sigapText(R.style.TextAppearance_Sigap_LabelM, R.color.sigap_ink_1).apply { gravity = Gravity.CENTER }
    private var checked = false
    private var tone: CategoryColorRes? = null

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        minimumHeight = dpi(80f)
        setPadding(dpi(6f), dpi(10f), dpi(6f), dpi(10f))
        isClickable = true
        isFocusable = true
        foreground = context.getDrawable(R.drawable.sigap_ripple_md)
        addView(art, LayoutParams(dpi(44f), dpi(44f)))
        addView(label, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(6f) })
        art.importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        render()
    }

    fun bind(category: CategoryKey) {
        art.setImageDrawable(ContextCompat.getDrawable(context, category.art)?.mutate())
        art.layoutParams = LayoutParams(dpi(44f), dpi(44f))
        (label.layoutParams as LayoutParams).topMargin = dpi(8f)
        label.setText(category.labelRes)
        tone = category.colorRes
        render()
    }

    fun bind(subtype: OtherSubtype) {
        art.setImageDrawable(ContextCompat.getDrawable(context, subtype.art)?.mutate())
        art.layoutParams = LayoutParams(dpi(36f), dpi(36f))
        (label.layoutParams as LayoutParams).topMargin = dpi(6f)
        label.setText(subtype.labelRes)
        render()
    }

    override fun setChecked(checked: Boolean) { this.checked = checked; render() }
    override fun isChecked() = checked
    override fun toggle() { isChecked = !checked }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = android.widget.RadioButton::class.java.name
        info.isCheckable = true
        info.isChecked = checked
    }

    private fun render() {
        val r = context.resources.getDimension(R.dimen.sigap_radius_lg)
        val fill = tone?.color ?: R.color.sigap_block
        val on = tone?.on ?: R.color.sigap_on_block
        // Terpilih = ubin penuh warna kejadian, ikon di kotak putih; lain = kartu putih, ikon di kotak berwarna.
        background = context.roundedBg(
            context.sigapColor(if (checked) fill else R.color.sigap_surface_card), r,
            context.sigapColor(if (checked) fill else R.color.sigap_card_border), dpi(1f),
        )
        art.background = context.roundedBg(context.sigapColor(if (checked) on else fill), dp(14f))
        art.setPadding(dpi(9f), dpi(9f), dpi(9f), dpi(9f))
        art.drawable?.setTint(context.sigapColor(if (checked) fill else on))
        label.setTextColor(context.sigapColor(if (checked) on else R.color.sigap_ink_1))
    }
}

/**
 * Kisi ubin (TileGrid): 3 kolom, 2 kolom bila skala font ≥ 1,5 (label panjang tidak patah di tengah kata). Ubin satu
 * baris setinggi ubin tertinggi; jarak 8dp.
 */
class TileGridLayout @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : ViewGroup(context, attrs) {
    private val gap = dpi(8f)
    private val columns get() = if (resources.configuration.fontScale >= 1.5f) 2 else 3

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val cols = columns
        val cell = (w - gap * (cols - 1)) / cols
        val kids = (0 until childCount).map { getChildAt(it) }.filter { it.visibility != GONE }
        var total = 0
        kids.chunked(cols).forEachIndexed { i, row ->
            row.forEach { it.measure(MeasureSpec.makeMeasureSpec(cell, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)) }
            val h = row.maxOf { it.measuredHeight }
            row.forEach { it.measure(MeasureSpec.makeMeasureSpec(cell, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)) }
            total += h + if (i > 0) gap else 0
        }
        setMeasuredDimension(w, total)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val cols = columns
        val cell = (measuredWidth - gap * (cols - 1)) / cols
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        var y = 0
        (0 until childCount).map { getChildAt(it) }.filter { it.visibility != GONE }.chunked(cols).forEach { row ->
            row.forEachIndexed { c, v ->
                val x = if (rtl) measuredWidth - (c + 1) * cell - c * gap else c * (cell + gap)
                v.layout(x, y, x + cell, y + v.measuredHeight)
            }
            y += row.maxOf { it.measuredHeight } + gap
        }
    }
}

/** Chip akurasi lokasi (AccuracyChip.jsx): "Akurasi ±N m"; ≤ 25 m dianggap baik (brand). Tinggi 26. */
class AccuracyChipView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val icon = SigapIconView(context).apply { setIconSizePx(dpi(16f)) }
    private val label = context.sigapText(R.style.TextAppearance_Sigap_LabelM_Bold, R.color.sigap_ink_2)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dpi(26f)
        setPaddingRelative(dpi(7f), dpi(2f), dpi(10f), dpi(2f))
        addView(icon, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = dpi(5f) })
        addView(label)
    }

    fun bind(meters: Int?) {
        val good = meters != null && meters <= 25
        icon.icon = if (good) "gps_fixed" else "gps_not_fixed"
        val fg = context.sigapColor(if (good) R.color.sigap_brand_800 else R.color.sigap_ink_2)
        icon.setTextColor(fg)
        label.setTextColor(fg)
        label.text = context.getString(R.string.sigap_accuracy, meters ?: 0)
        background = context.roundedBg(
            context.sigapColor(if (good) R.color.sigap_brand_50 else R.color.sigap_white),
            stroke = context.sigapColor(if (good) R.color.sigap_brand_100 else R.color.sigap_line_strong),
        )
    }
}

/** Chip petunjuk putih di atas peta (MapHint): tinggi 26, ikon 14, label-m ink-2, bayangan E1. Dekoratif. */
class MapHintView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val icon = SigapIconView(context).apply { setIconSizePx(dpi(14f)); setTextColor(context.sigapColor(R.color.sigap_ink_2)) }
    private val label = context.sigapText(R.style.TextAppearance_Sigap_LabelM, R.color.sigap_ink_2)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dpi(26f)
        setPaddingRelative(dpi(7f), dpi(2f), dpi(10f), dpi(2f))
        background = context.roundedBg(context.sigapColor(R.color.sigap_white))
        elevation = dp(1f)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        addView(icon, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = dpi(4f) })
        addView(label)
    }

    fun bind(symbol: String, text: CharSequence) {
        icon.icon = symbol
        label.text = text
    }
}

/**
 * Ubin tambah foto (MediaAddTile.jsx): putih, garis PUTUS-PUTUS 1,5dp line-strong, radius-md; ikon add_a_photo 26 +
 * "Tambah foto" + "Maks 3 foto". Ukuran default 104dp.
 */
class MediaAddTileView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val icon = SigapIconView(context).apply { icon = "add_a_photo"; setIconSizePx(dpi(26f)) }
    private val label = context.sigapText(R.style.TextAppearance_Sigap_LabelM_Bold, R.color.sigap_brand_800).apply {
        setText(R.string.sigap_media_add_label); gravity = Gravity.CENTER
    }
    private val hint = context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_3).apply {
        setText(R.string.sigap_media_add_hint); gravity = Gravity.CENTER
    }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER
        setPadding(dpi(8f), dpi(8f), dpi(8f), dpi(8f))
        isClickable = true
        isFocusable = true
        background = context.roundedBg(
            context.sigapColor(R.color.sigap_white), context.resources.getDimension(R.dimen.sigap_radius_md),
            context.sigapColor(R.color.sigap_line_strong), dpi(1.5f), dash = 5f,
        )
        foreground = context.getDrawable(R.drawable.sigap_ripple_md)
        addView(icon)
        addView(label, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(4f) })
        addView(hint, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(4f) })
        render()
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        render()
    }

    private fun render() {
        val fg = context.sigapColor(if (isEnabled) R.color.sigap_brand_800 else R.color.sigap_ink_disabled)
        icon.setTextColor(fg)
        label.setTextColor(fg)
    }
}

/** Judul bagian form (FormSection): ikon 20 terisi brand-800 + judul title-s + petunjuk kanan body-s ink-3. */
@android.annotation.SuppressLint("ResourceType") // obtainStyledAttributes dengan array atribut terurut (bukan styleable)
class FormSectionHeadView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val icon = SigapIconView(context).apply {
        setIconSizePx(context.resources.getDimensionPixelSize(R.dimen.sigap_layout_icon_20)); filled = true
        setTextColor(context.sigapColor(R.color.sigap_ink_2))
    }
    private val title = context.sigapText(R.style.TextAppearance_Sigap_TitleS, R.color.sigap_ink_1).apply { isAccessibilityHeading = true }
    private val hint = context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_3)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(icon, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = dpi(8f) })
        addView(title, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        addView(hint, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginStart = dpi(8f) })
        context.obtainStyledAttributes(attrs, intArrayOf(android.R.attr.text, R.attr.symbol)).apply {
            getString(0)?.let { title.text = it }
            getString(1)?.let { icon.icon = it } ?: run { icon.visibility = View.GONE }
            recycle()
        }
        hint.visibility = View.GONE
    }

    fun setHint(text: CharSequence?) {
        hint.text = text
        hint.visibility = if (text == null) View.GONE else View.VISIBLE
    }

    /** Teks judul tebal (tanpa ikon) untuk bagian tanpa simbol. */
    fun setTitle(text: CharSequence) {
        title.text = text
        title.interWeight(700)
    }
}

/** Ubah lebar/tinggi tetap sebuah view (dp). */
fun View.sizeDp(w: Float, h: Float) {
    layoutParams = (layoutParams ?: ViewGroup.LayoutParams(0, 0)).apply { width = dpi(w); height = dpi(h) }
}

