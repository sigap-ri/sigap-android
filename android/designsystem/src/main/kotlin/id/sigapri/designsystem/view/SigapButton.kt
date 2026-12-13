package id.sigapri.designsystem.view

import android.content.Context
import android.util.AttributeSet
import android.view.ContextThemeWrapper
import androidx.annotation.StyleRes
import androidx.core.content.withStyledAttributes
import com.google.android.material.button.MaterialButton
import id.sigapri.designsystem.R

/**
 * Tombol pill SIGAP (padanan `component/core/Button.kt`, components/core/Button.jsx). Varian lewat style:
 * `Widget.Sigap.Button` (utama, satu per layar), `.Secondary` (outlined), `.Tonal`, `.Text`, `.Danger`, `.Large`;
 * ikon bulat 48 dp: `Widget.Sigap.IconButton.*`. Hierarki filled → outlined → text sesuai MATERI_MTS.md §3.1.
 * - `app:symbol` = ikon depan, `app:symbolEnd` = ikon belakang (Material Symbols, lewat [SymbolDrawable]).
 * - Padding samping berkurang 6 dp bila berikon (md 24 → 18, lg 28 → 22), seperti sumber.
 * - Label tidak pernah di-ellipsis (maks 2 baris, Keputusan #13). Ditekan = riak 12% + mengecil 0,95 (`animator/sigap_press_scale`).
 * [T2] mirip: MaterialButton + style (S6 "Extend and Customize Style").
 */
class SigapButton @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = com.google.android.material.R.attr.materialButtonStyle,
) : MaterialButton(context, attrs, defStyleAttr) {

    private var symbolSizeDp = 18f

    companion object {
        private val overlays = mapOf(
            R.style.Widget_Sigap_Button to R.style.ThemeOverlay_Sigap_Button,
            R.style.Widget_Sigap_Button_Secondary to R.style.ThemeOverlay_Sigap_Button_Secondary,
            R.style.Widget_Sigap_Button_Tonal to R.style.ThemeOverlay_Sigap_Button_Tonal,
            R.style.Widget_Sigap_Button_Text to R.style.ThemeOverlay_Sigap_Button_Text,
            R.style.Widget_Sigap_Button_Text_Danger to R.style.ThemeOverlay_Sigap_Button_Text_Danger,
            R.style.Widget_Sigap_Button_Large to R.style.ThemeOverlay_Sigap_Button_Large,
            R.style.Widget_Sigap_Button_Large_Secondary to R.style.ThemeOverlay_Sigap_Button_Large_Secondary,
            R.style.Widget_Sigap_IconButton to R.style.ThemeOverlay_Sigap_IconButton,
            R.style.Widget_Sigap_IconButton_Filled to R.style.ThemeOverlay_Sigap_IconButton_Filled,
            R.style.Widget_Sigap_IconButton_Tonal to R.style.ThemeOverlay_Sigap_IconButton_Tonal,
            R.style.Widget_Sigap_IconButton_Outlined to R.style.ThemeOverlay_Sigap_IconButton_Outlined,
            R.style.Widget_Sigap_IconButton_Surface to R.style.ThemeOverlay_Sigap_IconButton_Surface,
        )

        /** Tombol dari kode dengan gaya [style] (`R.style.Widget_Sigap_Button*` / `Widget_Sigap_IconButton*`). */
        fun create(context: Context, @StyleRes style: Int): SigapButton =
            SigapButton(ContextThemeWrapper(context, overlays[style] ?: error("Gaya tombol tanpa overlay: $style")))
    }

    init {
        context.withStyledAttributes(attrs, R.styleable.SigapButton, defStyleAttr, 0) {
            val sizePx = getDimension(R.styleable.SigapButton_symbolSize, 0f)
            if (sizePx > 0f) symbolSizeDp = sizePx / resources.displayMetrics.density
            val filled = getBoolean(R.styleable.SigapButton_symbolFilled, false)
            val start = getString(R.styleable.SigapButton_symbol)
            val end = getString(R.styleable.SigapButton_symbolEnd)
            when {
                start != null -> setSymbol(start, filled)
                end != null -> setSymbol(end, filled, trailing = true)
            }
        }
        ellipsize = null
    }

    /** Varian warna yang bisa diganti saat runtime (mis. "Saya melihat ini" Primary → Tonal setelah dikonfirmasi). */
    enum class Variant { Primary, Secondary, Tonal }

    /** Ganti warna sesuai [Variant] tanpa mengganti style (padding & bentuk tetap). Sama dengan `styles_button.xml`. */
    fun setVariant(v: Variant) {
        val (bg, stroke, fg, ripple) = when (v) {
            Variant.Primary -> listOf(R.color.sigap_btn_primary_bg, R.color.sigap_btn_primary_bg, R.color.sigap_btn_primary_fg, R.color.sigap_ripple_on_action)
            Variant.Secondary -> listOf(R.color.sigap_btn_secondary_bg, R.color.sigap_btn_secondary_stroke, R.color.sigap_btn_brand_fg, R.color.sigap_ripple_brand)
            Variant.Tonal -> listOf(R.color.sigap_btn_tonal_bg, R.color.sigap_btn_tonal_bg, R.color.sigap_btn_brand_fg, R.color.sigap_ripple_brand)
        }
        backgroundTintList = androidx.core.content.ContextCompat.getColorStateList(context, bg)
        strokeColor = androidx.core.content.ContextCompat.getColorStateList(context, stroke)
        setTextColor(androidx.core.content.ContextCompat.getColorStateList(context, fg))
        iconTint = androidx.core.content.ContextCompat.getColorStateList(context, fg)
        rippleColor = androidx.core.content.ContextCompat.getColorStateList(context, ripple)
    }

    /** Pasang ikon Material Symbols; null = tanpa ikon. */
    fun setSymbol(name: String?, filled: Boolean = false, trailing: Boolean = false) {
        val hadIcon = icon != null
        // Gravity dulu: setIcon memasang drawable di sisi sesuai gravity saat itu (ikon belakang sempat tampil di depan).
        iconGravity = if (trailing) ICON_GRAVITY_TEXT_END else ICON_GRAVITY_TEXT_START
        icon = name?.let { SymbolDrawable(context, it, symbolSizeDp, filled) }
        val isIconOnly = text.isNullOrEmpty()
        if (!isIconOnly && hadIcon != (name != null)) {
            val delta = ((if (name != null) -6 else 6) * resources.displayMetrics.density).toInt()
            setPaddingRelative(paddingStart + delta, paddingTop, paddingEnd + delta, paddingBottom)
        }
    }
}
