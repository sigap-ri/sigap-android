package id.sigapri.feature.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import id.sigapri.R
import id.sigapri.designsystem.view.FeedCardData
import id.sigapri.designsystem.view.IncidentRowData
import id.sigapri.designsystem.view.InfoNoteView
import id.sigapri.designsystem.view.NoteTone
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.bindFeedCard
import id.sigapri.designsystem.view.bindIncidentRow
import id.sigapri.designsystem.R as DsR

/*
 * Adapter RecyclerView Beranda — MATERI_MTS.md S5 [T1]: RecyclerView + Adapter + ViewHolder + LayoutManager;
 * klik item lewat lambda (S5 [T2]). ListAdapter + DiffUtil agar pembaruan data dari Room tidak mengedipkan daftar.
 */

/** Satu baris daftar sheet. */
data class IncidentRow(val id: String, val data: IncidentRowData)

/** Daftar kejadian di sheet Beranda (item `sigap_item_incident_row.xml`, pemisah inset 68 di [IncidentDivider]). */
class IncidentRowAdapter(private val onOpen: (String) -> Unit) : ListAdapter<IncidentRow, IncidentRowAdapter.Holder>(DIFF) {
    class Holder(view: View) : RecyclerView.ViewHolder(view)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(LayoutInflater.from(parent.context).inflate(DsR.layout.sigap_item_incident_row, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val row = getItem(position)
        holder.itemView.bindIncidentRow(row.data) { onOpen(row.id) }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<IncidentRow>() {
            override fun areItemsTheSame(a: IncidentRow, b: IncidentRow) = a.id == b.id
            override fun areContentsTheSame(a: IncidentRow, b: IncidentRow) = a == b
        }
    }
}

/** Pemisah daftar sheet: garis 1dp `line`, inset kiri 68 (home-screen.jsx), tidak di atas baris pertama. */
class IncidentDivider(context: android.content.Context, private val insetPx: Int) : RecyclerView.ItemDecoration() {
    private val paint = android.graphics.Paint().apply {
        color = context.getColor(DsR.color.sigap_line)
    }
    private val h = context.resources.getDimensionPixelSize(DsR.dimen.sigap_layout_hairline)

    override fun onDraw(c: android.graphics.Canvas, parent: RecyclerView, state: RecyclerView.State) {
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            if (parent.getChildAdapterPosition(child) <= 0) continue
            val top = child.top + child.translationY
            c.drawRect((parent.paddingLeft + insetPx).toFloat(), top, (parent.width - parent.paddingRight).toFloat(), top + h, paint)
        }
    }
}

/** Isi Feed: kepala (jumlah + urutan), kartu, catatan penutup. */
sealed interface FeedRow {
    data class Header(val count: Int, val byReports: Boolean) : FeedRow
    data class Card(val id: String, val data: FeedCardData, val corroborated: Boolean) : FeedRow
    data object Footer : FeedRow
}

/** Adapter Feed (item `sigap_item_feed_card.xml` + `item_feed_header.xml` + `item_feed_footer.xml`). */
class FeedAdapter(
    private val onOpen: (String) -> Unit,
    private val onConfirm: (String, Boolean) -> Unit,
    private val onComment: (String) -> Unit,
    private val onSort: () -> Unit,
) : ListAdapter<FeedRow, FeedAdapter.Holder>(DIFF) {
    class Holder(view: View) : RecyclerView.ViewHolder(view)

    override fun getItemViewType(position: Int) = when (getItem(position)) {
        is FeedRow.Header -> 0
        is FeedRow.Card -> 1
        FeedRow.Footer -> 2
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val inf = LayoutInflater.from(parent.context)
        return Holder(
            when (viewType) {
                0 -> inf.inflate(R.layout.item_feed_header, parent, false)
                1 -> inf.inflate(DsR.layout.sigap_item_feed_card, parent, false)
                else -> inf.inflate(R.layout.item_feed_footer, parent, false)
            },
        )
    }

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val v = holder.itemView
        when (val row = getItem(position)) {
            is FeedRow.Header -> {
                v.findViewById<TextView>(R.id.feed_count).text = v.context.getString(R.string.feed_count, row.count)
                v.findViewById<SigapButton>(R.id.feed_sort).apply {
                    setText(if (row.byReports) R.string.feed_sort_most else R.string.feed_sort_nearest)
                    setOnClickListener { onSort() }
                }
            }
            is FeedRow.Card -> v.bindFeedCard(
                row.data,
                onOpen = { onOpen(row.id) },
                onConfirm = { onConfirm(row.id, !row.corroborated) },
                onComment = { onComment(row.id) },
            )
            FeedRow.Footer -> (v as InfoNoteView).bind("view_agenda", v.context.getString(R.string.feed_footer), NoteTone.Paper2)
        }
    }

    companion object {
        private val DIFF = object : DiffUtil.ItemCallback<FeedRow>() {
            override fun areItemsTheSame(a: FeedRow, b: FeedRow) = when {
                a is FeedRow.Card && b is FeedRow.Card -> a.id == b.id
                else -> a::class == b::class
            }
            override fun areContentsTheSame(a: FeedRow, b: FeedRow) = a == b
        }
    }
}

/** Jarak antarkartu Feed 12dp (`spacedBy(space3)`). */
class FeedSpacing(private val gapPx: Int) : RecyclerView.ItemDecoration() {
    override fun getItemOffsets(outRect: android.graphics.Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
        if (parent.getChildAdapterPosition(view) > 0) outRect.top = gapPx
    }
}
