package id.sigapri.ui

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.view.View
import androidx.annotation.IdRes
import androidx.recyclerview.widget.RecyclerView
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.designsystem.R as DsR

/*
 * Kartu bergrup untuk RecyclerView (Pengaturan bergaya kartu — Keputusan #37; daftar Kejadian di sekitarmu per status —
 * Keputusan #39). [T2] mirip S5: RecyclerView.ItemDecoration menggambar kartu di belakang baris.
 */

/** Baris di dalam kartu (tag view root item). */
const val TAG_CARD_ROW = "card_row"

/** Baris di dalam kartu tanpa garis pemisah di atasnya (menempel ke baris sebelumnya). */
const val TAG_CARD_ROW_ATTACHED = "card_row_attached"

/**
 * Kartu gading bergaris `sigap_card_border` radius-lg di belakang baris berurutan (tag `card_row`/`card_row_attached`),
 * dipisah item lain (kepala bagian, kotak info). Garis antarbaris `sigap_line` mulai sejajar judul baris ([titleId]),
 * bukan di bawah ikon.
 * Tanpa bayangan (kartu di atas kertas). [flat] = hanya garis antarbaris (daftar di lembar putih).
 */
class CardGroupDecoration(
    context: Context,
    @IdRes private val titleId: Int = android.R.id.title,
    private val flat: Boolean = false,
) : RecyclerView.ItemDecoration() {
    private val radius = context.resources.getDimension(DsR.dimen.sigap_radius_lg)
    private val hairline = context.resources.getDimension(DsR.dimen.sigap_layout_hairline)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = context.sigapColor(DsR.color.sigap_white) }
    private val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = hairline
        color = context.sigapColor(DsR.color.sigap_card_border)
    }
    private val divider = Paint().apply { color = context.sigapColor(DsR.color.sigap_line) }

    /** Jenis view kepala bagian/kotak info yang pernah terlihat: dipakai menilai tetangga di luar layar. */
    private val separatorTypes = HashSet<Int>()
    private val rect = RectF()

    override fun onDraw(c: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val adapter = parent.adapter ?: return
        val rows = ArrayList<Pair<Int, View>>()
        for (i in 0 until parent.childCount) {
            val v = parent.getChildAt(i)
            val pos = parent.getChildAdapterPosition(v)
            if (pos == RecyclerView.NO_POSITION) continue
            if (v.isCardRow()) rows += pos to v else separatorTypes += parent.getChildViewHolder(v).itemViewType
        }
        rows.sortBy { it.first }
        var i = 0
        while (i < rows.size) {
            var j = i
            while (j + 1 < rows.size && rows[j + 1].first == rows[j].first + 1) j++
            val (firstPos, first) = rows[i]
            val (lastPos, last) = rows[j]
            // Kartu berlanjut di luar layar: sudutnya digeser ke luar agar tepi yang terlihat tetap lurus.
            val openTop = firstPos > 0 && adapter.getItemViewType(firstPos - 1) !in separatorTypes
            val openBottom = lastPos < adapter.itemCount - 1 && adapter.getItemViewType(lastPos + 1) !in separatorTypes
            val half = hairline / 2
            rect.set(
                first.left + half,
                first.top + first.translationY + half - if (openTop) radius * 2 else 0f,
                last.right - half,
                last.bottom + last.translationY - half + if (openBottom) radius * 2 else 0f,
            )
            if (!flat) {
                c.drawRoundRect(rect, radius, radius, fill)
                c.drawRoundRect(rect, radius, radius, border)
            }
            for (k in i + 1..j) {
                val v = rows[k].second
                if (v.tag == TAG_CARD_ROW_ATTACHED) continue
                val y = v.top + v.translationY
                c.drawRect(v.left + titleInset(v), y, v.right.toFloat() - half, y + hairline, divider)
            }
            i = j + 1
        }
    }

    private fun View.isCardRow() = tag == TAG_CARD_ROW || tag == TAG_CARD_ROW_ATTACHED

    /** Jarak dari tepi baris ke judulnya (garis pemisah mulai di sana). */
    private fun titleInset(row: View): Float {
        var v: View = row.findViewById<View>(titleId) ?: return row.paddingStart.toFloat()
        var x = 0f
        while (v !== row) {
            x += v.left
            v = v.parent as? View ?: return row.paddingStart.toFloat()
        }
        return x
    }
}

