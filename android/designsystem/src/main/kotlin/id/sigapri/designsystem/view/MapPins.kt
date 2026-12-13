package id.sigapri.designsystem.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import id.sigapri.designsystem.R
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import kotlin.math.hypot

/*
 * Penanda peta (padanan component/incident/MapPin.kt + ClusterPin.kt). Digambar dengan Canvas; parent overlay harus
 * `clipChildren="false"` karena badge & caption digambar di luar kotak sentuh. [T2] mirip: custom View (S4).
 */

private fun Context.interPaint(weight: Int, sizeSp: Float): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = Typeface.create(ResourcesCompat.getFont(this@interPaint, R.font.inter), weight, false)
    textSize = sizeSp * resources.displayMetrics.scaledDensity
    textAlign = Paint.Align.CENTER
}

/** Caption pil putih di bawah pin/cluster (PinCaption): label-m ink-2, padding 8/2, bayangan elev-1. */
private class Caption(private val view: View) {
    private val ctx = view.context
    private val text = ctx.interPaint(600, 12f).apply { color = ctx.sigapColor(R.color.sigap_ink_2) }
    private val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ctx.sigapColor(R.color.sigap_white)
        setShadowLayer(ctx.dp(2f), 0f, ctx.dp(1f), 0x24000000)
    }

    fun draw(canvas: Canvas, label: String, centerX: Float, top: Float) {
        val w = text.measureText(label) + ctx.dp(16f)
        val h = ctx.dp(16f) + ctx.dp(4f)
        val r = RectF(centerX - w / 2, top, centerX + w / 2, top + h)
        canvas.drawRoundRect(r, h / 2, h / 2, bg)
        val fm = text.fontMetrics
        canvas.drawText(label, centerX, r.centerY() - (fm.ascent + fm.descent) / 2, text)
    }
}

/**
 * Pin satu kejadian (MapPin.jsx): kotak 48×52 dp, ujung di (24, 52). Gaya = status: penuh (Berlangsung), outline +
 * label "Belum terkonfirmasi", pudar 50% (Mereda), abu (Selesai). Badge jumlah bila > 1, caption di bawah ujung.
 */
class MapPinView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    var category: CategoryKey = CategoryKey.Flood
    var status: StatusKey = StatusKey.Active
    var count: Int? = null
    var label: String? = null
    var pinSelected: Boolean = false
        set(value) {
            field = value
            animate().scaleX(if (value) 1.15f else 1f).scaleY(if (value) 1.15f else 1f)
                .setDuration(resources.getInteger(R.integer.sigap_dur_medium).toLong()).start()
        }

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val disc = Paint(Paint.ANTI_ALIAS_FLAG)
    private val badgeBg = Paint(Paint.ANTI_ALIAS_FLAG)
    private val badgeRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val badgeText = context.interPaint(700, 12f)
    private val caption = Caption(this)
    private val grayscale = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
    private val drop = Path()

    init {
        isClickable = true
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
    }

    fun bind(category: CategoryKey, status: StatusKey, count: Int?, label: String?) {
        this.category = category
        this.status = status
        this.count = count
        this.label = label ?: if (status == StatusKey.SingleReport) context.getString(R.string.sigap_status_single_report) else null
        val reports = count?.let { context.getString(R.string.sigap_reports_count, it) }
        contentDescription = listOfNotNull(context.getString(category.labelRes), this.label, reports).joinToString(", ")
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) = setMeasuredDimension(dpi(48f), dpi(52f))

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        pivotX = width / 2f
        pivotY = height.toFloat()
    }

    override fun onDraw(canvas: Canvas) {
        val c = context
        val cc = category.colorRes
        val outline = status == StatusKey.SingleReport
        val resolved = status == StatusKey.Resolved
        val bodyAlpha = if (status == StatusKey.Monitoring) 127 else 255

        canvas.saveLayerAlpha(-dp(12f), -dp(12f), width + dp(12f), height + dp(12f), bodyAlpha)
        // Tetes 40×40 di (4, 2), sudut kiri-bawah tajam, diputar −45° di pusatnya → ujung menghadap bawah.
        val s = dp(40f)
        val ox = dp(4f)
        val oy = dp(2f)
        drop.reset()
        val r = s / 2
        drop.moveTo(ox, oy + r)
        drop.arcTo(RectF(ox, oy, ox + s, oy + s), 180f, 180f)
        drop.arcTo(RectF(ox, oy, ox + s, oy + s), 0f, 90f)
        drop.lineTo(ox, oy + s)
        drop.close()
        canvas.save()
        canvas.rotate(-45f, ox + r, oy + r)
        val base = when {
            outline -> c.sigapColor(R.color.sigap_white)
            resolved -> c.sigapColor(R.color.sigap_cat_resolved)
            else -> c.sigapColor(cc.color)
        }
        if (outline) {
            fill.shader = null
            fill.color = base
        } else {
            // Rona tunggal 18% lebih terang di puncak (V85), dari sudut kanan-atas ke kiri-bawah kotak (sebelum rotasi).
            fill.shader = LinearGradient(ox + s, oy, ox, oy + s, ColorUtils.blendARGB(base, 0xFFFFFFFF.toInt(), 0.18f), base, Shader.TileMode.CLAMP)
        }
        fill.setShadowLayer(dp(if (pinSelected) 8f else 3f), 0f, dp(if (pinSelected) 6f else 2f), if (pinSelected) 0x2E000000 else 0x29000000)
        canvas.drawPath(drop, fill)
        stroke.strokeWidth = dp(if (outline) 3f else 2f)
        stroke.color = if (outline) c.sigapColor(cc.color) else c.sigapColor(R.color.sigap_pin_ring)
        canvas.drawPath(drop, stroke)
        canvas.restore()

        // Cakram kartu 30 di (9, 7) berisi ilustrasi 22.
        val dcx = dp(9f) + dp(15f)
        val dcy = dp(7f) + dp(15f)
        if (!outline) {
            disc.color = c.sigapColor(R.color.sigap_surface_card)
            canvas.drawCircle(dcx, dcy, dp(15f), disc)
        }
        ContextCompat.getDrawable(c, category.art)?.let { art ->
            val half = dp(11f)
            art.setBounds((dcx - half).toInt(), (dcy - half).toInt(), (dcx + half).toInt(), (dcy + half).toInt())
            art.colorFilter = if (resolved) grayscale else null
            art.draw(canvas)
        }
        canvas.restore()

        count?.takeIf { it > 1 }?.let { n ->
            val txt = n.toString()
            val w = maxOf(dp(24f), badgeText.measureText(txt) + dp(12f))
            val h = dp(24f)
            val right = width + dp(6f)
            val rect = RectF(right - w, -dp(6f), right, -dp(6f) + h)
            badgeBg.color = c.sigapColor(R.color.sigap_brand_800)
            canvas.drawRoundRect(rect, h / 2, h / 2, badgeBg)
            badgeRing.strokeWidth = dp(2f)
            badgeRing.color = c.sigapColor(R.color.sigap_pin_ring)
            canvas.drawRoundRect(rect, h / 2, h / 2, badgeRing)
            badgeText.color = c.sigapColor(R.color.sigap_on_action)
            val fm = badgeText.fontMetrics
            canvas.drawText(txt, rect.centerX(), rect.centerY() - (fm.ascent + fm.descent) / 2, badgeText)
        }
        label?.let { caption.draw(canvas, it, width / 2f, dp(54f)) }
    }
}

/** Kelompok kejadian bertumpuk (ClusterPin.jsx): kotak 56, lingkaran 48 aksi + jumlah + hingga 3 titik kategori. */
class ClusterPinView(context: Context) : View(context) {
    private var count = 0
    private var categories: List<CategoryKey> = emptyList()
    private val circle = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val text = context.interPaint(700, 17f)
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val caption = Caption(this)

    init { isClickable = true }

    fun bind(count: Int, categories: List<CategoryKey>) {
        this.count = count
        this.categories = categories.take(3)
        contentDescription = context.getString(R.string.sigap_cluster_description, count)
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) = setMeasuredDimension(dpi(56f), dpi(56f))

    override fun onDraw(canvas: Canvas) {
        val c = context
        val cx = width / 2f
        val cy = height / 2f
        circle.color = c.sigapColor(R.color.sigap_brand_800)
        circle.setShadowLayer(dp(3f), 0f, dp(2f), 0x29000000)
        canvas.drawCircle(cx, cy, dp(24f), circle)
        ring.strokeWidth = dp(2.5f)
        ring.color = c.sigapColor(R.color.sigap_pin_ring)
        canvas.drawCircle(cx, cy, dp(24f) - dp(1.25f), ring)
        text.color = c.sigapColor(R.color.sigap_on_action)
        val dotsH = if (categories.isEmpty()) 0f else dp(7f)
        val fm = text.fontMetrics
        val textH = dp(18f)
        val top = cy - (textH + dotsH) / 2
        canvas.drawText(count.toString(), cx, top + textH / 2 - (fm.ascent + fm.descent) / 2, text)
        val dotR = dp(3f)
        val total = categories.size * dp(6f) + (categories.size - 1).coerceAtLeast(0) * dp(2f)
        var x = cx - total / 2 + dotR
        val y = top + textH + dp(1f) + dotR
        categories.forEach { k ->
            dot.style = Paint.Style.FILL
            dot.color = c.sigapColor(k.colorRes.color)
            canvas.drawCircle(x, y, dotR, dot)
            dot.style = Paint.Style.STROKE
            dot.strokeWidth = dp(1f)
            dot.color = c.sigapColor(R.color.sigap_cluster_dot_ring)
            canvas.drawCircle(x, y, dotR - dp(0.5f), dot)
            x += dp(8f)
        }
        caption.draw(canvas, c.getString(R.string.sigap_cluster_caption, count), cx, dp(54f))
    }
}

/** Titik lokasi pengguna (UserDot): halo 44 (18%), titik 16 dengan cincin 3 + bayangan elev-2. */
class UserDotView(context: Context) : View(context) {
    private val halo = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    init {
        contentDescription = context.getString(R.string.sigap_user_location)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) = setMeasuredDimension(dpi(44f), dpi(44f))

    override fun onDraw(canvas: Canvas) {
        val loc = context.sigapColor(R.color.sigap_user_location)
        val cx = width / 2f
        halo.color = ColorUtils.setAlphaComponent(loc, (0.18f * 255).toInt())
        canvas.drawCircle(cx, cx, dp(22f), halo)
        dotPaint.color = loc
        dotPaint.setShadowLayer(dp(3f), 0f, dp(2f), 0x29000000)
        canvas.drawCircle(cx, cx, dp(8f), dotPaint)
        ringPaint.strokeWidth = dp(3f)
        ringPaint.color = context.sigapColor(R.color.sigap_pin_ring)
        canvas.drawCircle(cx, cx, dp(8f) - dp(1.5f), ringPaint)
    }
}

/** Satu pin atau cluster hasil [clusterPoints]; [x]/[y] = titik jangkar layar (px). */
data class PinGroupPx<T>(val items: List<T>, val x: Float, val y: Float) {
    val isCluster: Boolean get() = items.size > 1
}

/**
 * Gabungkan pin yang jaraknya < [minDistancePx] (48 dp = target sentuh) menjadi cluster. Urutan = prioritas jangkar;
 * posisi cluster = rata-rata anggota; diulang sampai tidak ada dua grup berjarak < batas (padanan map/Clustering.kt).
 */
fun <T> clusterPoints(points: List<Pair<T, android.graphics.PointF>>, minDistancePx: Float): List<PinGroupPx<T>> {
    class Group(val items: MutableList<T>, var sx: Float, var sy: Float) {
        val x get() = sx / items.size
        val y get() = sy / items.size
    }
    val groups = mutableListOf<Group>()
    for ((item, p) in points) {
        val near = groups.firstOrNull { hypot(it.x - p.x, it.y - p.y) < minDistancePx }
        if (near != null) { near.items += item; near.sx += p.x; near.sy += p.y } else groups += Group(mutableListOf(item), p.x, p.y)
    }
    var merged = true
    while (merged) {
        merged = false
        loop@ for (i in groups.indices) for (j in i + 1 until groups.size) {
            val a = groups[i]
            val b = groups[j]
            if (hypot(a.x - b.x, a.y - b.y) < minDistancePx) {
                a.items += b.items; a.sx += b.sx; a.sy += b.sy
                groups.removeAt(j)
                merged = true
                break@loop
            }
        }
    }
    return groups.map { PinGroupPx(it.items.toList(), it.x, it.y) }
}
