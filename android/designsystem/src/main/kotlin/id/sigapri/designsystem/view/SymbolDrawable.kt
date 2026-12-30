package id.sigapri.designsystem.view

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.util.TypedValue
import androidx.core.content.res.ResourcesCompat
import id.sigapri.designsystem.R

/**
 * Glyph Material Symbols Rounded sebagai [Drawable] — untuk tempat yang butuh drawable: ikon `MaterialButton`,
 * item menu toolbar (S6), `BottomNavigationView`, `Chip`. Padanan `icon/Icon.kt` (ligatur, FILL/wght/opsz).
 * [T2] mirip: drawable + tint (MATERI_MTS.md S6 Styles & Themes).
 */
class SymbolDrawable(
    context: Context,
    val name: String,
    sizeDp: Float = 24f,
    filled: Boolean = false,
    weight: Int = 400,
) : Drawable() {
    private val sizePx = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, sizeDp, context.resources.displayMetrics)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, R.font.material_symbols_rounded)
        textSize = sizePx
        textAlign = Paint.Align.CENTER
        fontFeatureSettings = "liga"
        fontVariationSettings = "'FILL' ${if (filled) 1 else 0}, 'wght' $weight, 'GRAD' 0, 'opsz' ${sizeDp.coerceIn(20f, 48f)}"
        color = context.sigapColor(R.color.sigap_ink_1)
    }
    private var tint: ColorStateList? = null

    override fun draw(canvas: Canvas) {
        val b = bounds
        val fm = paint.fontMetrics
        val baseline = b.exactCenterY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(name, b.exactCenterX(), baseline, paint)
    }

    override fun getIntrinsicWidth(): Int = sizePx.toInt()
    override fun getIntrinsicHeight(): Int = sizePx.toInt()

    override fun setTintList(tint: ColorStateList?) {
        this.tint = tint
        updateColor(state)
    }

    override fun isStateful(): Boolean = tint?.isStateful == true

    override fun onStateChange(state: IntArray): Boolean = updateColor(state)

    private fun updateColor(state: IntArray): Boolean {
        val t = tint ?: return false
        val c = t.getColorForState(state, t.defaultColor)
        if (c == paint.color) return false
        paint.color = c
        invalidateSelf()
        return true
    }

    override fun setAlpha(alpha: Int) { paint.alpha = alpha; invalidateSelf() }
    override fun setColorFilter(colorFilter: ColorFilter?) { paint.colorFilter = colorFilter; invalidateSelf() }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
