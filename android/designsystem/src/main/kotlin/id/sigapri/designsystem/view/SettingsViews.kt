package id.sigapri.designsystem.view

import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.withStyledAttributes
import androidx.core.view.isVisible
import id.sigapri.designsystem.R

/*
 * Baris pengaturan/profil versi View (padanan component/screen/SettingsParts.kt ProfileRow, StatCard, StatRow).
 * [T2] mirip: LinearLayout + ViewGroup kustom (S4).
 */

/**
 * Baris profil (ProfileRow): ikon 22 brand-800 (error bila `danger`), label title-s + nilai body-s ink-3, chevron.
 * Tinggi min 56; seluruh baris bisa diketuk. XML: `app:symbol`, `android:text` (label), `app:rowValue`, `app:rowDanger`.
 */
class ProfileRowView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val icon = SigapIconView(context).apply { setIconSizePx(dpi(22f)) }
    private val label = context.sigapText(R.style.TextAppearance_Sigap_TitleS, R.color.sigap_ink_1)
    private val value = context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_3)
    private val chevron = SigapIconView(context).apply { this.icon = "chevron_right"; setIconSizePx(dpi(22f)); setTextColor(context.sigapColor(R.color.sigap_ink_3)) }

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dpi(56f)
        setPadding(0, dpi(10f), 0, dpi(10f))
        isClickable = true
        isFocusable = true
        background = context.getDrawable(context.obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackground)).run { val r = getResourceId(0, 0); recycle(); r })
        addView(icon, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = dpi(16f) })
        val col = LinearLayout(context).apply { orientation = VERTICAL }
        col.addView(label)
        col.addView(value, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(2f) })
        addView(col, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dpi(16f) })
        addView(chevron)
        var danger = false
        context.withStyledAttributes(attrs, R.styleable.ProfileRowView) {
            getString(R.styleable.ProfileRowView_symbol)?.let { icon.icon = it }
            getString(R.styleable.ProfileRowView_android_text)?.let { label.text = it }
            setValue(getString(R.styleable.ProfileRowView_rowValue))
            danger = getBoolean(R.styleable.ProfileRowView_rowDanger, false)
        }
        setDanger(danger)
    }

    fun setValue(text: CharSequence?) {
        value.text = text
        value.isVisible = text != null
    }

    /** Ganti ikon ujung (mis. expand_more/expand_less untuk baris yang membuka bagian di bawahnya). */
    fun setTrailingSymbol(symbol: String) { chevron.icon = symbol }

    /** Baris info tanpa tujuan. */
    fun hideChevron() { chevron.isVisible = false }

    fun setDanger(danger: Boolean) {
        val c = context.sigapColor(if (danger) R.color.sigap_error else R.color.sigap_brand_800)
        icon.setTextColor(c)
        label.setTextColor(context.sigapColor(if (danger) R.color.sigap_error else R.color.sigap_ink_1))
        chevron.isVisible = !danger
    }
}

/** Kartu angka kontribusi (StatCard): ikon 20, angka title-l, label body-s ink-2; putih, garis 1dp, radius-lg. */
class StatCardView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val icon = SigapIconView(context).apply { setIconSizePx(dpi(20f)); setTextColor(context.sigapColor(R.color.sigap_brand_800)) }
    private val value = context.sigapText(R.style.TextAppearance_Sigap_TitleL, R.color.sigap_ink_1)
    private val label = context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_2)

    init {
        orientation = VERTICAL
        setPadding(dpi(10f), dpi(12f), dpi(10f), dpi(12f))
        background = context.roundedBg(context.sigapColor(R.color.sigap_white), context.resources.getDimension(R.dimen.sigap_radius_lg), context.sigapColor(R.color.sigap_card_border))
        addView(icon, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { gravity = Gravity.START })
        addView(value, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(4f) })
        addView(label, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(4f) })
    }

    fun bind(symbol: String, value: String, label: String) {
        icon.icon = symbol
        this.value.text = value
        this.label.text = label
    }
}

/**
 * Deret kartu sama lebar (StatRow, grid 3 kolom). Bila kata terpanjang salah satu kartu tidak muat di kolomnya (skala
 * font besar), kartu menumpuk penuh lebar — kata tidak pernah patah.
 */
class StatRowLayout @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : ViewGroup(context, attrs) {
    private val gap = dpi(8f)
    private var stacked = false

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val kids = (0 until childCount).map { getChildAt(it) }
        if (kids.isEmpty()) { setMeasuredDimension(w, 0); return }
        val col = (w - gap * (kids.size - 1)) / kids.size
        // Lebar minimum = kata terpanjang tiap kartu (diukur tanpa batas lebar lalu dibandingkan per kata).
        stacked = kids.any { minWordWidth(it) > col }
        if (!stacked) {
            kids.forEach { it.measure(MeasureSpec.makeMeasureSpec(col, MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED) }
            val h = kids.maxOf { it.measuredHeight }
            kids.forEach { it.measure(MeasureSpec.makeMeasureSpec(col, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY)) }
            setMeasuredDimension(w, h)
        } else {
            kids.forEach { it.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED) }
            setMeasuredDimension(w, kids.sumOf { it.measuredHeight } + gap * (kids.size - 1))
        }
    }

    private fun minWordWidth(v: android.view.View): Int {
        val texts = (v as? ViewGroup)?.let { g -> (0 until g.childCount).mapNotNull { g.getChildAt(it) as? android.widget.TextView } }.orEmpty()
        val pad = v.paddingStart + v.paddingEnd
        return pad + (texts.maxOfOrNull { t -> t.text.split(' ').maxOfOrNull { t.paint.measureText(it).toInt() } ?: 0 } ?: 0)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        var x = 0
        var y = 0
        (0 until childCount).map { getChildAt(it) }.forEach { v ->
            if (!stacked) {
                v.layout(x, 0, x + v.measuredWidth, v.measuredHeight)
                x += v.measuredWidth + gap
            } else {
                v.layout(0, y, v.measuredWidth, y + v.measuredHeight)
                y += v.measuredHeight + gap
            }
        }
    }
}
