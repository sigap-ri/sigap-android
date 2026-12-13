package id.sigapri.designsystem.view

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isGone

/**
 * Dua tombol dalam satu baris (padanan `ButtonRow` Compose): anak pertama = sekunder, anak kedua = utama. Bila lebar
 * alami keduanya muat, berdampingan (sekunder selebar isinya, utama mengisi sisa); bila tidak, menumpuk penuh lebar
 * dengan utama di atas (Button.prompt.md). Label tidak pernah di-ellipsis (Keputusan #13). Jarak 8dp.
 * [T2] mirip: ViewGroup kustom (S4 View & ViewGroup).
 */
class ButtonRowLayout @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : ViewGroup(context, attrs) {
    private val gap = dpi(8f)
    private var stacked = false

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val maxW = MeasureSpec.getSize(widthMeasureSpec)
        val kids = (0 until childCount).map { getChildAt(it) }.filterNot { it.isGone }
        if (kids.size < 2) {
            kids.firstOrNull()?.measure(MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.EXACTLY), MeasureSpec.UNSPECIFIED)
            setMeasuredDimension(maxW, kids.firstOrNull()?.measuredHeight ?: 0)
            return
        }
        val (s, p) = kids
        val unspec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        s.measure(unspec, unspec)
        p.measure(unspec, unspec)
        val sNat = s.measuredWidth
        val pNat = p.measuredWidth
        stacked = sNat + gap + pNat > maxW
        if (!stacked) {
            s.measure(MeasureSpec.makeMeasureSpec(sNat, MeasureSpec.EXACTLY), unspec)
            p.measure(MeasureSpec.makeMeasureSpec(maxW - sNat - gap, MeasureSpec.EXACTLY), unspec)
            setMeasuredDimension(maxW, maxOf(s.measuredHeight, p.measuredHeight))
        } else {
            val full = MeasureSpec.makeMeasureSpec(maxW, MeasureSpec.EXACTLY)
            p.measure(full, unspec)
            s.measure(full, unspec)
            setMeasuredDimension(maxW, p.measuredHeight + gap + s.measuredHeight)
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val kids = (0 until childCount).map { getChildAt(it) }.filterNot { it.isGone }
        if (kids.size < 2) {
            kids.firstOrNull()?.let { it.layout(0, 0, it.measuredWidth, it.measuredHeight) }
            return
        }
        val (s, p) = kids
        val rtl = layoutDirection == View.LAYOUT_DIRECTION_RTL
        if (!stacked) {
            val h = measuredHeight
            val sTop = (h - s.measuredHeight) / 2
            val pTop = (h - p.measuredHeight) / 2
            if (!rtl) {
                s.layout(0, sTop, s.measuredWidth, sTop + s.measuredHeight)
                p.layout(s.measuredWidth + gap, pTop, measuredWidth, pTop + p.measuredHeight)
            } else {
                s.layout(measuredWidth - s.measuredWidth, sTop, measuredWidth, sTop + s.measuredHeight)
                p.layout(0, pTop, p.measuredWidth, pTop + p.measuredHeight)
            }
        } else {
            p.layout(0, 0, measuredWidth, p.measuredHeight)
            val y = p.measuredHeight + gap
            s.layout(0, y, measuredWidth, y + s.measuredHeight)
        }
    }
}
