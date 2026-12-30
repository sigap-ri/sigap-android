package id.sigapri.designsystem.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import id.sigapri.designsystem.R
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey

/** Thumbnail bukti di kartu feed. */
data class FeedMediaItem(val video: Boolean = false, val sensitive: Boolean = false, val url: String? = null)

/** Data kartu Feed (padanan parameter `IncidentFeedCard`). */
data class FeedCardData(
    val category: CategoryKey,
    val title: String,
    val status: StatusKey,
    val statusMeta: String?,
    val area: String?,
    val distance: String?,
    val age: String?,
    val reports: Int?,
    val confirmations: Int?,
    val comments: Int,
    val official: String?,
    val summary: String?,
    val summaryUpdated: String?,
    val media: List<FeedMediaItem>,
    val mediaCount: Int,
    val inconsistent: Boolean,
    val confirmed: Boolean,
    val confirmEnabled: Boolean,
    val showComments: Boolean,
)

/** Ikat `sigap_item_feed_card.xml` (Adapter RecyclerView Feed — S5). */
fun View.bindFeedCard(d: FeedCardData, onOpen: () -> Unit, onConfirm: () -> Unit, onComment: () -> Unit) {
    val c = context
    val sep = c.getString(R.string.sigap_meta_separator)
    clipToOutline = true
    findViewById<CategoryGlyphView>(R.id.feed_glyph).apply {
        bind(d.category, d.status)
        // Label kategori dibacakan dari ikon (judul sudah memuatnya, 2026-12-07).
        contentDescription = c.getString(d.category.labelRes)
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
    }
    findViewById<TextView>(R.id.feed_title).text = d.title
    val meta = listOfNotNull(d.area, d.distance, d.age)
    findViewById<TextView>(R.id.feed_meta).apply { text = meta.joinToString(sep); isVisible = meta.isNotEmpty() }
    findViewById<StatusChipView>(R.id.feed_status).bind(d.status, d.statusMeta)
    findViewById<OfficialBadgeView>(R.id.feed_official).apply { isVisible = d.official != null; d.official?.let { bind(it, small = true) } }
    findViewById<View>(R.id.feed_inconsistent).apply {
        isVisible = d.inconsistent
        background = c.roundedBg(c.sigapColor(R.color.sigap_white), dp(11f), c.sigapColor(R.color.sigap_line_strong), dash = 3f)
    }
    findViewById<View>(R.id.feed_summary_box).isVisible = d.summary != null
    findViewById<TextView>(R.id.feed_summary).text = d.summary
    findViewById<TextView>(R.id.feed_summary_updated).apply { text = d.summaryUpdated; isVisible = d.summaryUpdated != null }

    // Foto bukti lebar penuh + "+N" (Keputusan #36, sebelumnya thumbnail 56 dp); galeri lengkap ada di Detail.
    // Tanpa URL foto → blok rona kejadian; foto dimuat pemanggil ke R.id.feed_photo (HomeAdapters).
    val first = d.media.firstOrNull()
    findViewById<FrameLayout>(R.id.feed_thumb).apply {
        isVisible = first != null
        if (first != null) {
            background = if (first.sensitive) {
                StripeDrawable(c.sigapColor(R.color.sigap_sensitive_bg_a), c.sigapColor(R.color.sigap_sensitive_bg_b), dp(10f))
            } else {
                c.categoryBlock(d.category, d.status, 116f)
            }
        }
    }
    if (first != null) {
        findViewById<SigapIconView>(R.id.feed_thumb_icon).apply {
            isVisible = first.sensitive
            icon = "visibility_off"
            setTextColor(c.sigapColor(R.color.sigap_on_sensitive))
        }
        // Konten sensitif tidak pernah tampil di Feed; dibuka di Detail/penampil foto.
        findViewById<TextView>(R.id.feed_thumb_label).isVisible = first.sensitive
        findViewById<TextView>(R.id.feed_thumb_more).apply {
            text = c.getString(R.string.sigap_feed_photos, d.mediaCount)
            setTextColor(c.sigapColor(R.color.sigap_block))
        }
    }

    // Angka sebagai teks ringkas "23 laporan · 18 konfirmasi" (Keputusan #33: ikon dokumen & orang mirip, sulit
    // dibaca); kalimat lengkap tetap dibacakan TalkBack.
    val countsShort = listOfNotNull(
        d.reports?.let { c.getString(R.string.sigap_reports_count, it) },
        d.confirmations?.let { c.getString(R.string.sigap_confirmations_short, it) },
    ).joinToString(sep)
    val countsText = listOfNotNull(
        d.reports?.let { c.getString(R.string.sigap_reports_count, it) },
        d.confirmations?.let { c.getString(R.string.sigap_confirmations_near, it) },
    ).joinToString(sep)
    findViewById<TextView>(R.id.feed_counts).apply {
        isVisible = countsShort.isNotEmpty()
        text = countsShort
        contentDescription = countsText
    }

    val confirmFg = c.sigapColor(if (d.confirmed) R.color.sigap_on_action else R.color.sigap_brand_800)
    findViewById<View>(R.id.feed_confirm).apply {
        background = c.roundedBg(c.sigapColor(if (d.confirmed) R.color.sigap_brand_800 else R.color.sigap_brand_100))
        clipToOutline = true
        isEnabled = d.confirmEnabled
        isActivated = d.confirmed
        // ViewCompat: View.stateDescription baru ada di API 30 (minSdk 29 — crash di Android 10).
        ViewCompat.setStateDescription(this, c.getString(if (d.confirmed) R.string.sigap_feed_confirmed else R.string.sigap_feed_confirm))
        // Getar halus hanya saat menambah konfirmasi (Keputusan #36).
        setOnClickListener { if (!d.confirmed && d.confirmEnabled) sigapHapticConfirm(); onConfirm() }
    }
    findViewById<SigapIconView>(R.id.feed_confirm_action_icon).apply { icon = if (d.confirmed) "check" else "visibility"; setTextColor(confirmFg) }
    findViewById<TextView>(R.id.feed_confirm_label).apply {
        setText(if (d.confirmed) R.string.sigap_feed_confirmed else R.string.sigap_feed_confirm)
        setTextColor(confirmFg)
    }
    findViewById<View>(R.id.feed_actions_rule).isVisible = d.showComments
    findViewById<View>(R.id.feed_comment).apply {
        isVisible = d.showComments
        contentDescription = if (d.comments > 0) c.getString(R.string.sigap_feed_comment_count, d.comments) else c.getString(R.string.sigap_feed_comment)
        setOnClickListener { onComment() }
    }
    findViewById<TextView>(R.id.feed_comment_count).apply { isVisible = d.comments > 0; text = d.comments.toString() }
    findViewById<View>(R.id.feed_open).setOnClickListener { onOpen() }
}

/**
 * Dua aksi kartu feed: berdampingan sama lebar bila kedua label muat; menumpuk penuh lebar bila tidak (skala font besar),
 * berjarak 8 dp. Anak: [aksi 1, jarak, aksi 2] (padanan `FeedActions`).
 */
class FeedActionsLayout @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : ViewGroup(context, attrs) {
    private var stacked = false

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val a = getChildAt(0)
        val rule = getChildAt(1)
        val b = getChildAt(2)
        val line = dpi(8f)
        if (b == null || b.visibility == GONE) {
            a.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
            stacked = false
            setMeasuredDimension(width, a.measuredHeight)
            return
        }
        val half = (width - line) / 2
        val unspec = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        a.measure(unspec, unspec)
        b.measure(unspec, unspec)
        stacked = a.measuredWidth > half || b.measuredWidth > half
        if (!stacked) {
            a.measure(MeasureSpec.makeMeasureSpec(half, MeasureSpec.EXACTLY), unspec)
            b.measure(MeasureSpec.makeMeasureSpec(width - half - line, MeasureSpec.EXACTLY), unspec)
            val h = maxOf(a.measuredHeight, b.measuredHeight)
            a.measure(MeasureSpec.makeMeasureSpec(half, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
            b.measure(MeasureSpec.makeMeasureSpec(width - half - line, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
            rule.measure(MeasureSpec.makeMeasureSpec(line, MeasureSpec.EXACTLY), MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
            setMeasuredDimension(width, h)
        } else {
            val full = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY)
            a.measure(full, unspec)
            b.measure(full, unspec)
            rule.measure(full, MeasureSpec.makeMeasureSpec(line, MeasureSpec.EXACTLY))
            setMeasuredDimension(width, a.measuredHeight + line + b.measuredHeight)
        }
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val a = getChildAt(0)
        val rule = getChildAt(1)
        val bv = getChildAt(2)
        if (bv == null || bv.visibility == GONE) { a.layout(0, 0, a.measuredWidth, a.measuredHeight); return }
        if (!stacked) {
            a.layout(0, 0, a.measuredWidth, a.measuredHeight)
            rule.layout(a.measuredWidth, 0, a.measuredWidth + rule.measuredWidth, rule.measuredHeight)
            val x = a.measuredWidth + rule.measuredWidth
            bv.layout(x, 0, x + bv.measuredWidth, bv.measuredHeight)
        } else {
            a.layout(0, 0, a.measuredWidth, a.measuredHeight)
            rule.layout(0, a.measuredHeight, rule.measuredWidth, a.measuredHeight + rule.measuredHeight)
            val y = a.measuredHeight + rule.measuredHeight
            bv.layout(0, y, bv.measuredWidth, y + bv.measuredHeight)
        }
    }
}

/**
 * Latar bergaris diagonal 45° (CSS `repeating-linear-gradient(135deg, a 0 Npx, b Npx 2Npx)`): placeholder media,
 * konten sensitif, latar penampil foto. [radius] = sudut membulat.
 */
class StripeDrawable(private val a: Int, private val b: Int, private val stripe: Float, private val radius: Float = 0f) : Drawable() {
    private val pa = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = a }
    private val pb = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = b; strokeWidth = stripe; style = Paint.Style.STROKE }
    private val clip = Path()

    override fun draw(canvas: Canvas) {
        val r = bounds
        canvas.save()
        clip.reset()
        clip.addRoundRect(r.left.toFloat(), r.top.toFloat(), r.right.toFloat(), r.bottom.toFloat(), radius, radius, Path.Direction.CW)
        canvas.clipPath(clip)
        canvas.drawRect(r, pa)
        val period = stripe * 2
        val span = r.width() + r.height()
        var x = -r.height().toFloat()
        while (x < span) {
            val cx = r.left + x + stripe * 1.5f
            canvas.drawLine(cx, r.top.toFloat(), cx + r.height(), r.bottom.toFloat(), pb)
            x += period * 1.4142f
        }
        canvas.restore()
    }

    override fun setAlpha(alpha: Int) { pa.alpha = alpha; pb.alpha = alpha }
    override fun setColorFilter(colorFilter: ColorFilter?) { pa.colorFilter = colorFilter; pb.colorFilter = colorFilter }
    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.OPAQUE
}
