package id.sigapri.designsystem.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.Gravity
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Checkable
import android.widget.LinearLayout
import androidx.core.content.withStyledAttributes
import androidx.core.view.isVisible
import com.google.android.material.materialswitch.MaterialSwitch
import id.sigapri.designsystem.R

/*
 * Kontrol on/off View system (padanan CheckRow di SettingsParts.kt dan Switch di Controls.kt).
 * [T2] mirip: CheckBox / Switch Material 3 (MATERI_MTS.md §3.2) dalam LinearLayout (S4).
 */

/**
 * Baris kotak centang (CheckRow): kotak 20 radius-xs (garis 2 ink-3 / isi brand-800 + check), judul title-s + isi
 * body-s; terpilih = latar brand-50. [bind] `divider` = garis atas 1dp.
 */
class CheckRowView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs), Checkable {
    private var checked = false
    private val box = SigapIconView(context).apply { icon = "check"; weight = 600; setIconSizePx(dpi(14f)) }
    private val title = context.sigapText(R.style.TextAppearance_Sigap_TitleS, R.color.sigap_ink_1)
    private val body = context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_2)
    private var divider = false
    private val linePaint = Paint().apply { color = context.sigapColor(R.color.sigap_line) }
    var onCheckedChange: ((Boolean) -> Unit)? = null

    init {
        orientation = HORIZONTAL
        minimumHeight = dpi(56f)
        setPadding(dpi(12f), dpi(12f), dpi(12f), dpi(12f))
        setWillNotDraw(false)
        isClickable = true
        isFocusable = true
        foreground = context.getDrawable(R.drawable.sigap_ripple_md)
        addView(box, LayoutParams(dpi(20f), dpi(20f)).apply { topMargin = dpi(2f); marginEnd = dpi(12f) })
        val col = LinearLayout(context).apply { orientation = VERTICAL }
        col.addView(title)
        col.addView(body, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(2f) })
        addView(col, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
        setOnClickListener { toggle(); onCheckedChange?.invoke(checked) }
        render()
    }

    fun bind(title: CharSequence, body: CharSequence? = null, divider: Boolean = false) {
        this.title.text = title
        this.body.text = body
        this.body.isVisible = body != null
        this.divider = divider
        invalidate()
    }

    override fun setChecked(checked: Boolean) { this.checked = checked; render() }
    override fun isChecked() = checked
    override fun toggle() { isChecked = !checked }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (divider) canvas.drawRect(0f, 0f, width.toFloat(), dp(1f), linePaint)
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = android.widget.CheckBox::class.java.name
        info.isCheckable = true
        info.isChecked = checked
    }

    private fun render() {
        val brand = context.sigapColor(R.color.sigap_brand_800)
        box.background = context.roundedBg(
            if (checked) brand else Color.TRANSPARENT,
            radiusPx = context.resources.getDimension(R.dimen.sigap_radius_xs),
            stroke = if (checked) brand else context.sigapColor(R.color.sigap_ink_3),
            strokePx = dpi(2f),
        )
        box.setTextColor(if (checked) context.sigapColor(R.color.sigap_on_action) else Color.TRANSPARENT)
        setBackgroundColor(if (checked) context.sigapColor(R.color.sigap_brand_50) else Color.TRANSPARENT)
    }
}

/**
 * Baris sakelar (Switch): label title-s + keterangan body-s ink-3, MaterialSwitch 52×32 (`Widget.Sigap.Switch`).
 * Seluruh baris bisa diketuk; tinggi min 56. Atribut XML `android:text` = label.
 */
class SwitchRowView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val title = context.sigapText(R.style.TextAppearance_Sigap_TitleS, R.color.sigap_ink_1)
    private val desc = context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_3)
    val switch = MaterialSwitch(context).apply {
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }
    var onCheckedChange: ((Boolean) -> Unit)? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dpi(56f)
        setPadding(0, dpi(8f), 0, dpi(8f))
        isClickable = true
        isFocusable = true
        background = context.getDrawable(R.drawable.sigap_ripple_md)
        val col = LinearLayout(context).apply { orientation = VERTICAL }
        col.addView(title)
        col.addView(desc, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(2f) })
        addView(col, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dpi(16f) })
        addView(switch)
        context.withStyledAttributes(attrs, intArrayOf(android.R.attr.text)) { getString(0)?.let { title.text = it } }
        desc.isVisible = false
        setOnClickListener {
            switch.isChecked = !switch.isChecked
            onCheckedChange?.invoke(switch.isChecked)
        }
    }

    var isChecked: Boolean
        get() = switch.isChecked
        set(value) { switch.isChecked = value }

    fun bind(label: CharSequence, description: CharSequence? = null) {
        title.text = label
        desc.text = description
        desc.isVisible = description != null
    }

    override fun setEnabled(enabled: Boolean) {
        super.setEnabled(enabled)
        switch.isEnabled = enabled
        alpha = if (enabled) 1f else 0.5f
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = android.widget.Switch::class.java.name
        info.isCheckable = true
        info.isChecked = switch.isChecked
    }
}
