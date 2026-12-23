package id.sigapri.designsystem.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.google.android.material.materialswitch.MaterialSwitch
import com.google.android.material.slider.Slider
import id.sigapri.designsystem.R
import id.sigapri.designsystem.model.SliderMark
import id.sigapri.designsystem.model.WatchAreaKind
import kotlin.math.roundToInt

/*
 * Area Pantau versi View (padanan map/AreaOverlay.kt AreaCircles, alerts/Alerts.kt WatchAreaItem, forms/Controls.kt
 * Slider). [T2] mirip: custom View + Canvas (S4), Slider Material 3 (§3.2).
 */

/** Satu lingkaran Area Pantau di layar (posisi & jari-jari dalam px). */
data class AreaCircleData(
    val id: String,
    val kind: WatchAreaKind,
    val name: String,
    val x: Float,
    val y: Float,
    val radius: Float,
    val enabled: Boolean,
    val selected: Boolean = false,
)

/**
 * Lingkaran + label Area Pantau di atas peta (watch-areas.jsx `AreaCircle`): isi brand 8% (terpilih 15%), garis brand-600
 * 1,5 (terpilih 2); "Lokasi saat ini" dan area mati bergaris putus-putus, area mati abu. Label chip 28 dengan ikon
 * jenis area; area saat ini menampilkan titik pengguna dan label 28dp di bawahnya. Dekoratif untuk pembaca layar.
 */
class AreaOverlayView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {
    private var areas: List<AreaCircleData> = emptyList()
    private var newName = ""
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val dash = DashPathEffect(floatArrayOf(dp(6f), dp(4f)), 0f)

    init {
        setWillNotDraw(false)
        clipChildren = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
    }

    fun bind(list: List<AreaCircleData>, newAreaName: String) {
        areas = list
        newName = newAreaName
        removeAllViews()
        list.filter { it.kind == WatchAreaKind.Current }.forEach { a ->
            val s = dpi(44f)
            addView(UserDotView(context), LayoutParams(s, s).apply { leftMargin = (a.x - s / 2).roundToInt(); topMargin = (a.y - s / 2).roundToInt() })
        }
        list.forEach { a ->
            val chip = label(a)
            chip.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED)
            val cy = a.y + if (a.kind == WatchAreaKind.Current) dp(28f) else 0f
            addView(chip, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                leftMargin = (a.x - chip.measuredWidth / 2f).roundToInt()
                topMargin = (cy - chip.measuredHeight / 2f).roundToInt()
            })
        }
        invalidate()
    }

    private fun label(a: AreaCircleData): View {
        val current = a.kind == WatchAreaKind.Current
        val fg = context.sigapColor(
            when {
                a.selected -> R.color.sigap_on_action
                !a.enabled -> R.color.sigap_ink_3
                else -> R.color.sigap_brand_800
            },
        )
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dpi(28f)
            setPaddingRelative(dpi(6f), dpi(2f), dpi(10f), dpi(2f))
            background = context.roundedBg(context.sigapColor(if (a.selected) R.color.sigap_brand_800 else R.color.sigap_white))
            elevation = dp(3f)
            addView(SigapIconView(context).apply { icon = a.kind.icon; filled = !current; setIconSizePx(dpi(16f)); setTextColor(fg) },
                LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dpi(4f) })
            addView(context.sigapText(R.style.TextAppearance_Sigap_LabelM, R.color.sigap_ink_1).apply {
                text = a.name.ifBlank { newName }; setTextColor(fg); maxLines = 1
            })
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val brand = context.sigapColor(R.color.sigap_brand_800)
        val ink3 = context.sigapColor(R.color.sigap_ink_3)
        areas.forEach { a ->
            val off = !a.enabled
            fill.color = withAlpha(if (off) ink3 else brand, if (off) 0.08f else if (a.selected) 0.15f else 0.08f)
            canvas.drawCircle(a.x, a.y, a.radius, fill)
            line.color = if (off) ink3 else context.sigapColor(R.color.sigap_brand_600)
            line.strokeWidth = dp(if (a.selected) 2f else 1.5f)
            line.pathEffect = if (off || a.kind == WatchAreaKind.Current) dash else null
            canvas.drawCircle(a.x, a.y, a.radius, line)
        }
    }

    private fun withAlpha(color: Int, a: Float) = (color and 0x00FFFFFF) or ((a * 255).roundToInt() shl 24)
}

/**
 * Satu Area Pantau (WatchAreaItem.jsx): ketuk baris = ubah, sakelar = nyala/mati notifikasi. Ikon jenis area dalam
 * lingkaran 40 (brand-100 / paper-2), nama + radius, alamat, jumlah kejadian aktif, catatan.
 */
class WatchAreaItemView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val row = LinearLayout(context).apply {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dpi(72f)
        setPaddingRelative(dpi(16f), dpi(12f), dpi(8f), dpi(12f))
        background = context.getDrawable(context.obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackground)).run { val r = getResourceId(0, 0); recycle(); r })
    }
    private val icon = SigapIconView(context).apply { setIconSizePx(dpi(22f)) }
    private val title = context.sigapText(R.style.TextAppearance_Sigap_TitleS, R.color.sigap_ink_1)
    // Keputusan #36: alamat area = metadata utama → Meta 14 sp ink-2.
    private val address = context.sigapText(R.style.TextAppearance_Sigap_Meta, R.color.sigap_ink_2).apply { maxLines = 1; ellipsize = android.text.TextUtils.TruncateAt.END }
    private val active = context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_3)
    private val note = context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_3)
    val toggle = MaterialSwitch(context)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPaddingRelative(0, 0, dpi(8f), 0)
        row.addView(icon, LayoutParams(dpi(40f), dpi(40f)).apply { marginEnd = dpi(12f) })
        val col = LinearLayout(context).apply { orientation = VERTICAL }
        listOf(title, address, active, note).forEachIndexed { i, v ->
            col.addView(v, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { if (i > 0) topMargin = dpi(2f) })
        }
        row.addView(col, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        addView(row, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dpi(4f) })
        addView(toggle)
    }

    fun bind(
        name: String,
        enabled: Boolean,
        kind: WatchAreaKind,
        address: String?,
        radiusText: String?,
        activeCount: Int?,
        note: String?,
        onToggle: (Boolean) -> Unit,
        onEdit: () -> Unit,
    ) {
        val sep = context.getString(R.string.sigap_meta_separator)
        icon.icon = kind.icon
        icon.filled = kind != WatchAreaKind.Current
        icon.setTextColor(context.sigapColor(if (enabled) R.color.sigap_brand_800 else R.color.sigap_ink_3))
        icon.background = context.roundedBg(context.sigapColor(if (enabled) R.color.sigap_brand_100 else R.color.sigap_paper_2))
        title.text = SpannableStringBuilder(name).apply {
            if (radiusText != null) {
                val start = length
                append(sep + radiusText)
                setSpan(ForegroundColorSpan(context.sigapColor(R.color.sigap_ink_3)), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                setSpan(context.interSpan(400), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
        this.address.text = address
        this.address.isVisible = address != null
        active.isVisible = activeCount != null
        if (activeCount != null) {
            active.text = if (activeCount > 0) context.getString(R.string.sigap_area_active, activeCount) else context.getString(R.string.sigap_area_none)
            active.setTextAppearance(if (activeCount > 0) R.style.TextAppearance_Sigap_BodyS_Semibold else R.style.TextAppearance_Sigap_BodyS)
            active.setTextColor(context.sigapColor(if (activeCount > 0) R.color.sigap_ink_1 else R.color.sigap_ink_3))
        }
        this.note.text = note
        this.note.isVisible = note != null
        toggle.setOnCheckedChangeListener(null)
        toggle.isChecked = enabled
        toggle.contentDescription = name
        toggle.setOnCheckedChangeListener { _, on -> onToggle(on) }
        row.setOnClickListener { onEdit() }
    }
}

/**
 * Slider rentang (Slider.jsx), mis. radius Area Pantau 500 m–3 km langkah 500: label + nilai tebal brand-800 di atas,
 * Slider Material (rail 4dp brand-100/brand-800, thumb 20dp), label tanda di bawah.
 */
class SigapSliderView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val label = context.sigapText(R.style.TextAppearance_Sigap_TitleS, R.color.sigap_ink_1)
    private val value = context.sigapText(R.style.TextAppearance_Sigap_TitleS, R.color.sigap_brand_800).apply { interWeight(700) }
    val slider = Slider(context, null, R.attr.sigapSliderStyle)
    private val marksRow = FrameLayout(context)
    private var format: (Float) -> String = { it.roundToInt().toString() }
    private var marks: List<SliderMark> = emptyList()

    init {
        orientation = VERTICAL
        val head = LinearLayout(context).apply { orientation = HORIZONTAL }
        head.addView(label, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        head.addView(value)
        addView(head)
        addView(slider, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(4f) })
        addView(marksRow, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { setMargins(dpi(10f), 0, dpi(10f), 0) })
        slider.setLabelFormatter { format(it) }
        slider.labelBehavior = com.google.android.material.slider.LabelFormatter.LABEL_GONE
        slider.addOnChangeListener { _, v, _ -> value.text = format(v); renderMarks() }
        marksRow.addOnLayoutChangeListener { _, l, _, r, _, ol, _, or, _ -> if (r - l != or - ol) post { renderMarks() } }
    }

    fun configure(label: String, min: Float, max: Float, step: Float, marks: List<SliderMark>, format: (Float) -> String) {
        this.label.text = label
        this.format = format
        this.marks = marks
        slider.valueFrom = min
        slider.valueTo = max
        slider.stepSize = step
        slider.contentDescription = label
        renderMarks()
    }

    fun setValue(v: Float) {
        val snapped = v.coerceIn(slider.valueFrom, slider.valueTo)
        if (slider.value != snapped) slider.value = snapped
        value.text = format(snapped)
        renderMarks()
    }

    /** Label tanda diposisikan seperti sumber (0% → 10%, 100% → 90%, lainnya di tengah); yang bertabrakan disembunyikan. */
    private fun renderMarks() {
        val w = marksRow.width
        marksRow.removeAllViews()
        if (w == 0 || marks.isEmpty()) return
        var lastRight = -1f
        marks.forEachIndexed { i, m ->
            val p = (m.value - slider.valueFrom) / (slider.valueTo - slider.valueFrom)
            val tv = context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_3).apply {
                text = m.label
                if (m.value == slider.value) { interWeight(700); setTextColor(context.sigapColor(R.color.sigap_ink_1)) }
            }
            tv.measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED)
            val anchor = when (i) { 0 -> 0.1f; marks.lastIndex -> 0.9f; else -> 0.5f }
            val left = (w * p - tv.measuredWidth * anchor).coerceIn(0f, (w - tv.measuredWidth).toFloat())
            if (left < lastRight + dp(4f) && i != marks.lastIndex) return@forEachIndexed
            lastRight = left + tv.measuredWidth
            marksRow.addView(tv, FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT).apply { leftMargin = left.roundToInt() })
        }
    }
}
