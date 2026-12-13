package id.sigapri.designsystem.view

import android.content.Context
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.res.ResourcesCompat
import id.sigapri.designsystem.R

/**
 * Ikon Material Symbols **Rounded** untuk layout XML — padanan `icon/Icon.kt` (design/readme.md » Iconography).
 * [T2] mirip: TextView + font (MATERI_MTS.md S4/S6) — ligatur font ikon, bukan vector drawable, agar glyph identik
 * dengan versi Compose.
 * - Ukuran glyph tetap `app:symbolSize` dp (default 24) — tidak ikut skala font pengguna (ikon bukan teks).
 * - Sumbu opsz = ukuran di-clamp 20–48, GRAD 0; `app:symbolFilled` hanya untuk state aktif.
 * - Tanpa `android:contentDescription` ikon dekoratif (tidak dibacakan TalkBack); nama ligatur tidak pernah dibacakan.
 */
class SigapIconView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : AppCompatTextView(context, attrs, defStyleAttr) {

    private var sizePx: Int
    var filled: Boolean = false
        set(value) { field = value; applyVariation() }
    var weight: Int = 400
        set(value) { field = value; applyVariation() }

    /** Nama ligatur ikon. */
    var icon: String
        get() = text.toString()
        set(value) { text = value }

    init {
        val a = context.obtainStyledAttributes(attrs, R.styleable.SigapIconView, defStyleAttr, 0)
        sizePx = a.getDimensionPixelSize(
            R.styleable.SigapIconView_symbolSize,
            TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 24f, resources.displayMetrics).toInt(),
        )
        a.getString(R.styleable.SigapIconView_symbol)?.let { text = it }
        filled = a.getBoolean(R.styleable.SigapIconView_symbolFilled, false)
        weight = a.getInt(R.styleable.SigapIconView_symbolWeight, 400)
        a.recycle()

        typeface = ResourcesCompat.getFont(context, R.font.material_symbols_rounded)
        includeFontPadding = false
        maxLines = 1
        gravity = Gravity.CENTER
        fontFeatureSettings = "liga"
        setTextSize(TypedValue.COMPLEX_UNIT_PX, sizePx.toFloat())
        setLineHeight(sizePx)
        if (contentDescription == null) importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        applyVariation()
    }

    /**
     * Ikon tidak ikut penyelarasan baseline LinearLayout (padanan Row Compose: rata atas). Tanpa ini teks di sebelah
     * ikon terdorong turun dan baris terakhirnya terpotong (InfoNote di layar Masuk).
     */
    override fun getBaseline(): Int = -1

    /** Ubah ukuran glyph (px). */
    fun setIconSizePx(px: Int) {
        sizePx = px
        setTextSize(TypedValue.COMPLEX_UNIT_PX, px.toFloat())
        setLineHeight(px)
        applyVariation()
        requestLayout()
    }

    override fun setContentDescription(contentDescription: CharSequence?) {
        super.setContentDescription(contentDescription)
        importantForAccessibility =
            if (contentDescription == null) View.IMPORTANT_FOR_ACCESSIBILITY_NO else View.IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    override fun onInitializeAccessibilityNodeInfo(info: android.view.accessibility.AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        // Yang dibacakan hanya contentDescription, bukan nama ligatur.
        info.text = null
        info.className = android.widget.ImageView::class.java.name
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = resolveSize(sizePx + paddingLeft + paddingRight, widthMeasureSpec)
        val h = resolveSize(sizePx + paddingTop + paddingBottom, heightMeasureSpec)
        super.onMeasure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
    }

    private fun applyVariation() {
        val opsz = (sizePx / resources.displayMetrics.density).coerceIn(20f, 48f)
        fontVariationSettings = "'FILL' ${if (filled) 1 else 0}, 'wght' $weight, 'GRAD' 0, 'opsz' $opsz"
    }
}
