package id.sigapri.feature.home

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import coil3.load
import id.sigapri.R
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.view.CategoryGlyphView
import id.sigapri.designsystem.view.FeedCardData
import id.sigapri.designsystem.view.InfoNoteView
import id.sigapri.designsystem.view.NoteTone
import id.sigapri.designsystem.view.OfficialBadgeView
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.StatusChipView
import id.sigapri.designsystem.view.bindFeedCard
import id.sigapri.designsystem.R as DsR

/*
 * Adapter RecyclerView Beranda — MATERI_MTS.md S5 [T1]: RecyclerView + Adapter + ViewHolder + LayoutManager;
 * klik item lewat lambda (S5 [T2]). ListAdapter + DiffUtil agar pembaruan data dari Room tidak mengedipkan daftar.
 */

/**
 * Isi daftar sheet Beranda (Keputusan #39, opsi B): kejadian dikelompokkan per status (Berlangsung → Belum
 * terkonfirmasi → Mereda), tiap kelompok satu kartu bergaris (CardGroupDecoration), jarak & umur di kanan.
 */
sealed interface NearbyItem {
    data class Header(val status: StatusKey, val count: Int) : NearbyItem
    data class Row(
        val id: String,
        val category: CategoryKey,
        val status: StatusKey,
        val title: String,
        val meta: String?,
        val official: String?,
        val distance: String?,
        val age: String?,
        val description: String,
    ) : NearbyItem
}

/** Adapter daftar sekitar (item `item_nearby_header.xml` + `item_nearby_row.xml`). */
class NearbyAdapter(private val onOpen: (String) -> Unit) : ListAdapter<NearbyItem, NearbyAdapter.Holder>(DIFF) {
    class Holder(view: View) : RecyclerView.ViewHolder(view)

    override fun getItemViewType(position: Int) = if (getItem(position) is NearbyItem.Header) TYPE_HEADER else TYPE_ROW

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(if (viewType == TYPE_HEADER) R.layout.item_nearby_header else R.layout.item_nearby_row, parent, false),
    )

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val v = holder.itemView
        when (val item = getItem(position)) {
            is NearbyItem.Header -> {
                v.findViewById<StatusChipView>(R.id.nearby_group_status).bind(item.status)
                v.findViewById<TextView>(R.id.nearby_group_count).text = v.context.getString(R.string.home_group_count, item.count)
                v.contentDescription = v.context.getString(R.string.home_group_a11y, v.context.getString(item.status.labelRes), item.count)
                // Kelompok pertama tidak butuh jarak atas penuh (langsung di bawah kepala sheet).
                v.updatePadding(top = if (position == 0) v.resources.getDimensionPixelSize(DsR.dimen.sigap_space_1) else v.resources.getDimensionPixelSize(DsR.dimen.sigap_space_4))
            }
            is NearbyItem.Row -> {
                v.findViewById<CategoryGlyphView>(R.id.nearby_glyph).bind(item.category, item.status)
                v.findViewById<TextView>(R.id.nearby_title).text = item.title
                v.findViewById<TextView>(R.id.nearby_meta).apply { text = item.meta; isVisible = item.meta != null }
                v.findViewById<OfficialBadgeView>(R.id.nearby_official).apply {
                    isVisible = item.official != null
                    item.official?.let { bind(it, small = true) }
                }
                v.findViewById<TextView>(R.id.nearby_distance).apply { text = item.distance; isVisible = item.distance != null }
                v.findViewById<TextView>(R.id.nearby_age).apply { text = item.age; isVisible = item.age != null }
                v.contentDescription = item.description
                v.setOnClickListener { onOpen(item.id) }
            }
        }
    }

    companion object {
        const val TYPE_HEADER = 0
        const val TYPE_ROW = 1
        private val DIFF = object : DiffUtil.ItemCallback<NearbyItem>() {
            override fun areItemsTheSame(a: NearbyItem, b: NearbyItem) = when {
                a is NearbyItem.Row && b is NearbyItem.Row -> a.id == b.id
                a is NearbyItem.Header && b is NearbyItem.Header -> a.status == b.status
                else -> false
            }
            override fun areContentsTheSame(a: NearbyItem, b: NearbyItem) = a == b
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
            is FeedRow.Card -> {
                v.bindFeedCard(
                    row.data,
                    onOpen = { onOpen(row.id) },
                    onConfirm = { onConfirm(row.id, !row.corroborated) },
                    onComment = { onComment(row.id) },
                )
                // Foto sensitif tidak pernah dimuat di Feed. null mengosongkan foto kartu yang didaur ulang.
                v.findViewById<ImageView>(DsR.id.feed_photo).load(row.data.media.firstOrNull()?.takeIf { !it.sensitive }?.url)
            }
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
