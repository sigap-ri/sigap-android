package id.sigapri.designsystem.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.withStyledAttributes
import id.sigapri.designsystem.R
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import kotlin.math.max

/**
 * Ikon kategori bergaya status: ubin squircle warna penuh + ikon satu warna. Status dibedakan lewat GAYA, bukan warna:
 * Berlangsung = penuh · Belum terkonfirmasi = garis · Mereda = pudar 50% · Selesai = abu.
 * Dekoratif — label kategori tetap ada di sebelahnya.
 * XML: `app:category="flood"`, `app:status="active"`, ukuran = lebar view (default 40dp).
 * [T2] mirip: custom View + Canvas (MATERI_MTS.md S4 View/ViewGroup).
 */
class CategoryGlyphView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    var category: CategoryKey = CategoryKey.Flood
        set(value) { field = value; invalidate() }
    var status: StatusKey = StatusKey.Active
        set(value) { field = value; alpha = if (value == StatusKey.Monitoring) 0.5f else 1f; invalidate() }

    /** Di atas blok warna kategori (kepala Detail): ubin putih, ikon berwarna. */
    var onBlock: Boolean = false
        set(value) { field = value; invalidate() }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val path = Path()

    init {
        context.withStyledAttributes(attrs, R.styleable.CategoryGlyphView, defStyleAttr, 0) {
            category = categoryFromAttr(getInt(R.styleable.CategoryGlyphView_category, CategoryKey.Flood.ordinal))
            status = statusFromAttr(getInt(R.styleable.CategoryGlyphView_status, StatusKey.Active.ordinal))
        }
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun bind(category: CategoryKey, status: StatusKey) {
        this.category = category
        this.status = status
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val def = dpi(40f)
        val w = resolveSize(def, widthMeasureSpec)
        setMeasuredDimension(w, resolveSize(w, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        val size = width.toFloat()
        val sizeDp = size / resources.displayMetrics.density
        val outline = status == StatusKey.SingleReport
        val resolved = status == StatusKey.Resolved
        val cc = category.colorRes
        val borderW = dp(max(1.5f, sizeDp / 24f))

        squirclePath(path, RectF(borderW / 2, borderW / 2, size - borderW / 2, size - borderW / 2), (size - borderW) * GLYPH_RADIUS)
        fillPaint.color = context.sigapColor(
            when {
                onBlock -> R.color.sigap_on_block
                outline -> R.color.sigap_surface_card
                resolved -> R.color.sigap_paper_2
                else -> cc.color
            },
        )
        canvas.drawPath(path, fillPaint)
        if (outline && !onBlock) {
            strokePaint.strokeWidth = borderW
            strokePaint.color = context.sigapColor(cc.color)
            canvas.drawPath(path, strokePaint)
        }

        val art = ContextCompat.getDrawable(context, category.art)?.mutate() ?: return
        val half = size * 0.3f
        art.setBounds((size / 2 - half).toInt(), (size / 2 - half).toInt(), (size / 2 + half).toInt(), (size / 2 + half).toInt())
        art.setTint(
            when {
                onBlock -> ContextCompat.getColor(context, cc.color).takeIf { category != CategoryKey.Road } ?: context.sigapColor(cc.on)
                outline -> context.sigapColor(cc.ink)
                resolved -> context.sigapColor(R.color.sigap_ink_3)
                else -> context.sigapColor(cc.on)
            },
        )
        art.draw(canvas)
    }

    companion object {
        private const val GLYPH_RADIUS = 0.3f
        private const val SMOOTHING = 0.6f

        /**
         * Squircle (sudut kontinu gaya ikon iOS, smoothing 0,6):
         * kurva sudut dimulai (1 + smoothing) × radius dari pojok, satu kubik per sudut.
         */
        fun squirclePath(path: Path, r: RectF, radius: Float) {
            val p = minOf(radius * (1 + SMOOTHING), r.width() / 2, r.height() / 2)
            val c = p * 0.24f // titik kendali dekat pojok → lengkung rata (bukan busur lingkaran)
            path.reset()
            path.moveTo(r.left + p, r.top)
            path.lineTo(r.right - p, r.top)
            path.cubicTo(r.right - c, r.top, r.right, r.top + c, r.right, r.top + p)
            path.lineTo(r.right, r.bottom - p)
            path.cubicTo(r.right, r.bottom - c, r.right - c, r.bottom, r.right - p, r.bottom)
            path.lineTo(r.left + p, r.bottom)
            path.cubicTo(r.left + c, r.bottom, r.left, r.bottom - c, r.left, r.bottom - p)
            path.lineTo(r.left, r.top + p)
            path.cubicTo(r.left, r.top + c, r.left + c, r.top, r.left + p, r.top)
            path.close()
        }
    }
}
