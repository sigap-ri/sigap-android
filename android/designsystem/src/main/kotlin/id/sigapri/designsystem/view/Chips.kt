package id.sigapri.designsystem.view

import android.content.Context
import android.util.AttributeSet
import androidx.core.content.ContextCompat
import com.google.android.material.chip.Chip
import id.sigapri.designsystem.R
import id.sigapri.designsystem.model.CategoryKey

/**
 * Filter chip kategori (padanan `component/incident/CategoryChip.kt`) — selalu ikon + label, tidak pernah warna saja.
 * - [setCategory]: ilustrasi kategori 24dp (tetap berwarna saat terpilih).
 * - [setSymbol]: ikon Material Symbols 18dp; berganti `check` saat terpilih.
 * Gaya `Widget.Sigap.Chip`. [T2] mirip: komponen Chip Material 3 (MATERI_MTS.md §3.2).
 */
class CategoryChipView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = com.google.android.material.R.attr.chipStyle,
) : Chip(context, attrs, defStyleAttr) {

    private var symbol: String? = null

    init {
        setEnsureMinTouchTargetSize(true)
    }

    fun setSymbol(name: String?) {
        symbol = name
        chipIconSize = dp(18f)
        refreshIcon()
    }

    fun setCategory(category: CategoryKey) {
        symbol = null
        chipIconSize = dp(20f)
        chipIcon = ContextCompat.getDrawable(context, category.art)?.mutate()?.apply { setTint(context.sigapColor(category.colorRes.ink)) }
        isChipIconVisible = true
        chipIconTint = null
        chipStartPadding = dp(6f)
    }

    override fun setChecked(checked: Boolean) {
        super.setChecked(checked)
        if (symbol != null) refreshIcon()
    }

    private fun refreshIcon() {
        val name = symbol ?: return
        chipIcon = SymbolDrawable(context, if (isChecked) "check" else name, 18f)
        chipIconTint = ContextCompat.getColorStateList(context, R.color.sigap_chip_fg)
    }
}
