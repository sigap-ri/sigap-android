package id.sigapri.designsystem.view

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.withStyledAttributes
import id.sigapri.designsystem.R
import id.sigapri.designsystem.model.StatusKey

/*
 * Chip & badge kecil (padanan component/incident/StatusChip.kt, OfficialBadge.kt, AILabel.kt).
 * [T2] mirip: LinearLayout + TextView (MATERI_MTS.md S4) — komponen gabungan agar dipakai ulang di banyak layout XML.
 */

/**
 * Label status kejadian dengan glyph yang mencerminkan gaya pin: Belum terkonfirmasi (garis putus, titik outline) ·
 * Berlangsung (merah bata, glyph live) · Mereda (kertas, titik pudar) · Selesai (hijau, centang).
 * Tinggi minimum 24dp — boleh membungkus pada skala font besar (Keputusan #13). XML: `app:status="active"`.
 */
class StatusChipView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val glyphFrame = android.widget.FrameLayout(context)
    private val label: TextView = context.sigapText(R.style.TextAppearance_Sigap_LabelM, R.color.sigap_ink_2)
    private var status: StatusKey = StatusKey.Active
    private var meta: String? = null
    private var customLabel: String? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dpi(24f)
        setPaddingRelative(dpi(10f), dpi(2f), dpi(10f), dpi(2f))
        addView(glyphFrame, LayoutParams(dpi(14f), dpi(14f)).apply { marginEnd = dpi(6f) })
        addView(label, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
        context.withStyledAttributes(attrs, R.styleable.StatusChipView, defStyleAttr, 0) {
            status = statusFromAttr(getInt(R.styleable.StatusChipView_status, StatusKey.Active.ordinal))
        }
        render()
    }

    /** [label] menggantikan label status; [meta] ditambahkan setelah pemisah " · ". */
    fun bind(status: StatusKey, meta: String? = null, label: String? = null) {
        this.status = status
        this.meta = meta
        this.customLabel = label
        render()
    }

    private fun render() {
        val c = context
        val (bg, fg) = when (status) {
            StatusKey.SingleReport -> R.color.sigap_white to R.color.sigap_ink_2
            StatusKey.Active -> R.color.sigap_brand_800 to R.color.sigap_on_action
            StatusKey.Monitoring -> R.color.sigap_paper_2 to R.color.sigap_ink_2
            StatusKey.Resolved -> R.color.sigap_success_soft to R.color.sigap_success
        }
        background = when (status) {
            StatusKey.SingleReport -> c.roundedBg(c.sigapColor(bg), dp(12f), c.sigapColor(R.color.sigap_line_strong), dash = 3f)
            StatusKey.Active -> c.roundedBg(c.sigapColor(bg), stroke = c.sigapColor(R.color.sigap_brand_800))
            StatusKey.Monitoring -> c.roundedBg(c.sigapColor(bg), stroke = c.sigapColor(R.color.sigap_paper_3))
            StatusKey.Resolved -> c.roundedBg(c.sigapColor(bg), stroke = c.sigapColor(R.color.sigap_success_soft))
        }
        val fgColor = c.sigapColor(fg)
        label.setTextColor(fgColor)
        val sep = c.getString(R.string.sigap_meta_separator)
        label.text = (customLabel ?: c.getString(status.labelRes)) + (meta?.let { sep + it } ?: "")

        glyphFrame.removeAllViews()
        val glyph: View = when (status) {
            StatusKey.Resolved -> SigapIconView(c).apply {
                icon = "check"; weight = 600; setIconSizePx(dpi(14f)); setTextColor(fgColor)
            }
            StatusKey.Active -> ImageView(c).apply {
                setImageResource(R.drawable.ic_live); setColorFilter(fgColor)
            }
            StatusKey.SingleReport -> View(c).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setStroke(dpi(1.5f), fgColor) }
            }
            StatusKey.Monitoring -> View(c).apply {
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(fgColor) }
                alpha = 0.5f
            }
        }
        val dot = status == StatusKey.SingleReport || status == StatusKey.Monitoring
        val s = if (dot) dpi(8f) else dpi(14f)
        glyphFrame.addView(glyph, android.widget.FrameLayout.LayoutParams(s, s, Gravity.CENTER))
    }
}

/**
 * Badge "Resmi · [Instansi]" (OfficialBadge.jsx) — hanya untuk informasi instansi. Ikon `account_balance`
 * (Keputusan resolusi #3). XML: `app:agency="BPBD DKI"`, `app:badgeSmall="true"`.
 */
class OfficialBadgeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    private val icon = SigapIconView(context).apply { icon = "account_balance"; filled = true }
    private val label: TextView = context.sigapText(R.style.TextAppearance_Sigap_LabelM_Bold, R.color.sigap_on_action)

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        background = context.roundedBg(context.sigapColor(R.color.sigap_brand_800))
        icon.setTextColor(context.sigapColor(R.color.sigap_on_action))
        addView(icon, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = dpi(4f) })
        addView(label)
        var agency = ""
        var small = false
        context.withStyledAttributes(attrs, R.styleable.OfficialBadgeView, defStyleAttr, 0) {
            agency = getString(R.styleable.OfficialBadgeView_agency).orEmpty()
            small = getBoolean(R.styleable.OfficialBadgeView_badgeSmall, false)
        }
        bind(agency, small)
    }

    fun bind(agency: String, small: Boolean = false) {
        minimumHeight = dpi(if (small) 22f else 26f)
        setPaddingRelative(dpi(if (small) 6f else 7f), dpi(2f), dpi(if (small) 8f else 10f), dpi(2f))
        icon.setIconSizePx(dpi(if (small) 14f else 16f))
        label.text = context.getString(R.string.sigap_official_badge, agency)
    }
}

/** Label "Ringkasan SIGAP AI" (AILabel.jsx). Ringkasan AI selalu berlabel, tidak pernah imbauan. */
class AILabelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : LinearLayout(context, attrs, defStyleAttr) {

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dpi(26f)
        setPaddingRelative(dpi(8f), dpi(2f), dpi(10f), dpi(2f))
        background = context.roundedBg(context.sigapColor(R.color.sigap_paper), stroke = context.sigapColor(R.color.sigap_line_strong))
        val icon = SigapIconView(context).apply {
            icon = "auto_awesome"; setIconSizePx(dpi(16f)); setTextColor(context.sigapColor(R.color.sigap_brand_700))
        }
        addView(icon, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = dpi(5f) })
        addView(context.sigapText(R.style.TextAppearance_Sigap_LabelM_Bold, R.color.sigap_ink_1).apply { setText(R.string.sigap_ai_label) })
    }
}
