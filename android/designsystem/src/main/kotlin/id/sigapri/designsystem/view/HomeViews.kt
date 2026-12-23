package id.sigapri.designsystem.view

import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.util.AttributeSet
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.OptIn
import androidx.core.view.isVisible
import com.google.android.material.badge.BadgeDrawable
import com.google.android.material.badge.BadgeUtils
import com.google.android.material.badge.ExperimentalBadgeUtils
import com.google.android.material.snackbar.Snackbar
import id.sigapri.designsystem.R
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey

/*
 * Komponen Beranda & umpan (padanan component/screen/ScreenParts.kt, feedback/, incident/IncidentCard.kt).
 * Tata letak ada di res/layout/sigap_view_*.xml; kelas di sini hanya mengikat data.
 * [T2] mirip: compound view = LinearLayout/FrameLayout + layout XML (MATERI_MTS.md S4).
 */

/** Bilah cari (SearchBar): ketuk bidang → Pencarian; lonceng + badge jumlah belum dibaca. */
class SearchBarView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val field: View
    private val bell: SigapButton
    private var badge: BadgeDrawable? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = resources.getDimensionPixelSize(R.dimen.sigap_layout_search_bar_height)
        background = context.getDrawable(R.drawable.sigap_bg_glass_pill)
        setPaddingRelative(dpi(4f), 0, dpi(4f), 0)
        LayoutInflater.from(context).inflate(R.layout.sigap_view_search_bar, this, true)
        field = findViewById(R.id.sigap_search_field)
        bell = findViewById(R.id.sigap_search_bell)
        setUnread(0)
    }

    /** [floating] = di atas peta (bayangan elev-2); di Feed tanpa bayangan (Keputusan #11). */
    fun setFloating(floating: Boolean) { elevation = if (floating) dp(4f) else 0f }

    fun setOnSearch(onSearch: () -> Unit) = field.setOnClickListener { onSearch() }
    fun setOnBell(onBell: () -> Unit) = bell.setOnClickListener { onBell() }

    @OptIn(ExperimentalBadgeUtils::class)
    fun setUnread(unread: Int) {
        bell.contentDescription = if (unread > 0) context.getString(R.string.sigap_notifications_unread, unread)
        else context.getString(R.string.sigap_notifications)
        val frame = findViewById<FrameLayout>(R.id.sigap_search_bell_frame)
        badge?.let { BadgeUtils.detachBadgeDrawable(it, bell) }
        badge = null
        if (unread > 0) {
            // Badge 16dp brand-800 + cincin 1,5dp putih, angka 12sp tebal (IconButton.kt; 10px sumber dinaikkan ke 12sp).
            val b = BadgeDrawable.create(context).apply {
                number = unread
                backgroundColor = context.sigapColor(R.color.sigap_brand_800)
                badgeTextColor = context.sigapColor(R.color.sigap_on_action)
                horizontalOffset = dpi(10f)
                verticalOffset = dpi(10f)
            }
            bell.post { BadgeUtils.attachBadgeDrawable(b, bell, frame) }
            badge = b
        }
    }
}

/** Pengalih Peta/Feed (HomeToggle): lensa transparan meluncur + ikon terisi berwarna aksi pada opsi aktif. */
class HomeToggleView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {
    enum class Mode { Map, Feed }

    private val lens: View
    private var mode = Mode.Map
    private var listener: ((Mode) -> Unit)? = null

    init {
        background = context.getDrawable(R.drawable.sigap_bg_glass_pill)
        setPaddingRelative(dpi(2f), 0, dpi(2f), 0)
        contentDescription = context.getString(R.string.sigap_home_toggle)
        LayoutInflater.from(context).inflate(R.layout.sigap_view_home_toggle, this, true)
        lens = findViewById(R.id.sigap_toggle_lens)
        findViewById<View>(R.id.sigap_toggle_map).setOnClickListener { select(Mode.Map, true) }
        findViewById<View>(R.id.sigap_toggle_feed).setOnClickListener { select(Mode.Feed, true) }
        render(animate = false)
    }

    fun setFloating(floating: Boolean) { elevation = if (floating) dp(2f) else 0f }
    fun setOnModeChange(l: (Mode) -> Unit) { listener = l }

    fun setMode(m: Mode) { if (m != mode) { mode = m; render(animate = isLaidOut) } }

    /**
     * Ganti ikon + label kedua opsi (dipakai pengalih Informasi | Komentar di Detail, Keputusan #32). [Mode.Map] =
     * opsi pertama, [Mode.Feed] = opsi kedua.
     */
    fun setOptions(firstSymbol: String, firstLabel: CharSequence, secondSymbol: String, secondLabel: CharSequence, description: CharSequence) {
        findViewById<SigapIconView>(R.id.sigap_toggle_map_icon).icon = firstSymbol
        findViewById<TextView>(R.id.sigap_toggle_map_label).text = firstLabel
        findViewById<SigapIconView>(R.id.sigap_toggle_feed_icon).icon = secondSymbol
        findViewById<TextView>(R.id.sigap_toggle_feed_label).text = secondLabel
        contentDescription = description
    }

    private fun select(m: Mode, user: Boolean) {
        if (m == mode) return
        mode = m
        render(animate = true)
        if (user) listener?.invoke(m)
    }

    /**
     * Tinggi = baris opsi. Tanpa ini FrameLayout wrap_content ikut setinggi lensa match_parent, yang diukur dengan
     * sisa layar (AT_MOST), sehingga kapsul memanjang sampai bawah layar.
     */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val row = getChildAt(1)
        measureChildWithMargins(row, widthMeasureSpec, 0, heightMeasureSpec, 0)
        val h = row.measuredHeight + paddingTop + paddingBottom
        super.onMeasure(widthMeasureSpec, View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        super.onLayout(changed, l, t, r, b)
        val w = (width - paddingStart - paddingEnd) / 2
        if (lens.layoutParams.width != w - dpi(4f)) {
            lens.layoutParams = (lens.layoutParams as LayoutParams).apply { width = w - dpi(4f); marginStart = dpi(2f) }
            post { render(animate = false) }
        }
    }

    private fun render(animate: Boolean) {
        val w = (width - paddingStart - paddingEnd) / 2f
        val target = if (mode == Mode.Feed) w else 0f
        if (animate) {
            ObjectAnimator.ofFloat(lens, View.TRANSLATION_X, target).apply {
                duration = resources.getInteger(R.integer.sigap_dur_medium).toLong()
                interpolator = android.view.animation.AnimationUtils.loadInterpolator(context, R.interpolator.sigap_ease_standard)
            }.start()
        } else {
            lens.translationX = target
        }
        option(R.id.sigap_toggle_map_icon, R.id.sigap_toggle_map_label, R.id.sigap_toggle_map, mode == Mode.Map)
        option(R.id.sigap_toggle_feed_icon, R.id.sigap_toggle_feed_label, R.id.sigap_toggle_feed, mode == Mode.Feed)
    }

    private fun option(iconId: Int, labelId: Int, rowId: Int, on: Boolean) {
        findViewById<SigapIconView>(iconId).apply {
            filled = on
            setTextColor(context.sigapColor(if (on) R.color.sigap_brand_800 else R.color.sigap_ink_2))
        }
        findViewById<TextView>(labelId).apply {
            setTextAppearance(if (on) R.style.TextAppearance_Sigap_LabelL else R.style.TextAppearance_Sigap_BodyM)
            setTextColor(context.sigapColor(if (on) R.color.sigap_ink_1 else R.color.sigap_ink_2))
        }
        findViewById<View>(rowId).isSelected = on
    }
}

/** Banner offline (OfflineBanner.jsx): "Offline · data terakhir HH.MM", detail opsional, "Coba lagi". */
class OfflineBannerView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dpi(48f)
        setBackgroundColor(context.sigapColor(R.color.sigap_surface_inverse))
        setPaddingRelative(dpi(16f), dpi(6f), dpi(4f), dpi(6f))
        accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        LayoutInflater.from(context).inflate(R.layout.sigap_view_offline_banner, this, true)
    }

    fun bind(lastSync: String, detail: String? = null, onRetry: (() -> Unit)? = null) {
        findViewById<TextView>(R.id.sigap_offline_title).text = context.getString(R.string.sigap_offline_last_sync, lastSync)
        findViewById<TextView>(R.id.sigap_offline_detail).apply { text = detail; isVisible = detail != null }
        findViewById<View>(R.id.sigap_offline_retry).apply {
            isVisible = onRetry != null
            setOnClickListener { onRetry?.invoke() }
        }
        setPaddingRelative(dpi(16f), dpi(6f), dpi(if (onRetry != null) 4f else 16f), dpi(6f))
    }
}

/**
 * Pesan kosong/error (EmptyState.jsx). [inline] = baris berikon di kotak paper-2 / error-soft. Selalu sebutkan apa yang
 * terjadi dan apa yang masih bisa dilakukan. Kosong tidak pernah berarti "aman".
 */
class EmptyStateView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPaddingRelative(dpi(24f), dpi(16f), dpi(24f), dpi(16f))
        LayoutInflater.from(context).inflate(R.layout.sigap_view_empty_state, this, true)
    }

    fun bind(
        title: String,
        error: Boolean = false,
        icon: String? = null,
        body: String? = null,
        primaryLabel: String? = null,
        onPrimary: (() -> Unit)? = null,
        secondaryLabel: String? = null,
        onSecondary: (() -> Unit)? = null,
    ) {
        accessibilityLiveRegion = if (error) ACCESSIBILITY_LIVE_REGION_ASSERTIVE else ACCESSIBILITY_LIVE_REGION_NONE
        findViewById<View>(R.id.sigap_empty_icon_bg).setBackgroundResource(
            if (error) R.drawable.sigap_bg_circle_error_soft else R.drawable.sigap_bg_circle_paper_2,
        )
        findViewById<SigapIconView>(R.id.sigap_empty_icon).apply {
            this.icon = icon ?: if (error) "cloud_alert" else "check_circle"
            setTextColor(context.sigapColor(if (error) R.color.sigap_error else R.color.sigap_ink_2))
        }
        findViewById<TextView>(R.id.sigap_empty_title).text = title
        findViewById<TextView>(R.id.sigap_empty_body).apply { text = body; isVisible = body != null }
        findViewById<SigapButton>(R.id.sigap_empty_primary).apply {
            text = primaryLabel
            isVisible = primaryLabel != null
            setSymbol(if (error) "refresh" else null)
            setOnClickListener { onPrimary?.invoke() }
        }
        findViewById<SigapButton>(R.id.sigap_empty_secondary).apply {
            text = secondaryLabel
            isVisible = secondaryLabel != null
            setOnClickListener { onSecondary?.invoke() }
        }
    }
}

/** Nada [InfoNoteView]: latar paper / paper-2 / brand-50 + garis brand-100; inline error-soft untuk EmptyState inline. */
enum class NoteTone { Paper, Paper2, Brand, ErrorSoft }

/** Catatan berikon (InfoNote): radius 12, ikon 18 brand-800, teks body-s ink-2 (ink-1 pada Brand). */
class InfoNoteView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    init {
        orientation = HORIZONTAL
        setPaddingRelative(dpi(12f), dpi(10f), dpi(12f), dpi(10f))
        LayoutInflater.from(context).inflate(R.layout.sigap_view_info_note, this, true)
        bind("info", "", NoteTone.Paper2)
    }

    fun bind(icon: String, text: CharSequence, tone: NoteTone = NoteTone.Paper2) {
        setBackgroundResource(
            when (tone) {
                NoteTone.Paper -> R.drawable.sigap_bg_note_paper
                NoteTone.Paper2 -> R.drawable.sigap_bg_note_paper_2
                NoteTone.Brand -> R.drawable.sigap_bg_note_brand
                NoteTone.ErrorSoft -> R.drawable.sigap_bg_note_error_soft
            },
        )
        findViewById<SigapIconView>(R.id.sigap_note_icon).icon = icon
        findViewById<TextView>(R.id.sigap_note_text).apply {
            this.text = text
            setTextColor(context.sigapColor(if (tone == NoteTone.Brand) R.color.sigap_ink_1 else R.color.sigap_ink_2))
        }
    }
}

/** Data satu baris kejadian (IncidentCard varian Row). */
data class IncidentRowData(
    val category: CategoryKey,
    val status: StatusKey,
    val title: String,
    val subtitle: String?,
    val statusMeta: String? = null,
    val reports: Int? = null,
    val official: String? = null,
)

/** Ikat `sigap_item_incident_row.xml` (dipakai Adapter RecyclerView — S5). */
fun View.bindIncidentRow(d: IncidentRowData, onClick: (() -> Unit)?) {
    findViewById<CategoryGlyphView>(R.id.incident_glyph).bind(d.category, d.status)
    findViewById<TextView>(R.id.incident_title).text = d.title
    findViewById<TextView>(R.id.incident_subtitle).apply { text = d.subtitle; isVisible = d.subtitle != null }
    findViewById<StatusChipView>(R.id.incident_status).bind(d.status, d.statusMeta)
    findViewById<TextView>(R.id.incident_reports).apply {
        isVisible = d.reports != null
        text = d.reports?.let { context.getString(R.string.sigap_reports_count, it) }
    }
    findViewById<SigapIconView>(R.id.incident_official).apply {
        isVisible = d.official != null
        contentDescription = d.official?.let { context.getString(R.string.sigap_official_info_from, it) }
    }
    if (onClick != null) setOnClickListener { onClick() } else { setOnClickListener(null); isClickable = false }
}

/** Denyut skeleton (Skeleton.jsx): opasitas 1 → 0,45 → 1 selama 1400 ms; mati bila animasi sistem dimatikan. */
fun View.startSkeletonPulse() {
    val scale = android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    if (scale == 0f) return
    ObjectAnimator.ofFloat(this, View.ALPHA, 1f, 0.45f, 1f).apply {
        duration = 1400
        repeatCount = ValueAnimator.INFINITE
    }.start()
}

/** Snackbar SIGAP (Snackbar.jsx): snackbar-bg, radius 8, aksi opsional. [T2] Material Snackbar (MATERI §3.2 Communication). */
fun View.sigapSnackbar(message: CharSequence, actionLabel: String? = null, onAction: (() -> Unit)? = null, bottomMarginPx: Int = 0): Snackbar =
    Snackbar.make(this, message, if (actionLabel != null) 4_000 else 2_800).apply {
        view.background = context.roundedBg(context.sigapColor(R.color.sigap_snackbar_bg), dp(8f))
        view.elevation = dp(6f)
        view.findViewById<TextView>(com.google.android.material.R.id.snackbar_text)?.apply {
            setTextAppearance(R.style.TextAppearance_Sigap_BodyM)
            setTextColor(context.sigapColor(R.color.sigap_snackbar_fg))
            maxLines = 4
        }
        if (actionLabel != null && onAction != null) {
            setAction(actionLabel) { onAction() }
            setActionTextColor(context.sigapColor(R.color.sigap_snackbar_action))
        }
        (view.layoutParams as? android.view.ViewGroup.MarginLayoutParams)?.let { lp ->
            lp.setMargins(dpi(12f), lp.topMargin, dpi(12f), bottomMarginPx)
            view.layoutParams = lp
        }
        show()
    }

/**
 * "Darurat jiwa? Hubungi 112" (ReportParts.kt `EmergencyCallout`): ikon call 16 terisi, teks 13/18 ink-2 dengan tautan
 * tebal bergaris bawah warna aksi. Membuka dialer (tanpa izin CALL_PHONE).
 */
class EmergencyCalloutView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
        minimumHeight = dpi(48f)
        setPaddingRelative(dpi(8f), 0, dpi(8f), 0)
        isClickable = true
        isFocusable = true
        setBackgroundResource(context.obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackground)).run { val r = getResourceId(0, 0); recycle(); r })
        addView(SigapIconView(context).apply {
            icon = "call"; filled = true; setIconSizePx(dpi(16f)); setTextColor(context.sigapColor(R.color.sigap_brand_800))
        }, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = dpi(6f) })
        val question = context.getString(R.string.sigap_emergency_question)
        val call = context.getString(R.string.sigap_emergency_call, "112")
        val text = android.text.SpannableStringBuilder("$question ").apply {
            val start = length
            append(call)
            setSpan(android.text.style.ForegroundColorSpan(context.sigapColor(R.color.sigap_brand_800)), start, length, 0)
            setSpan(android.text.style.StyleSpan(android.graphics.Typeface.BOLD), start, length, 0)
            setSpan(android.text.style.UnderlineSpan(), start, length, 0)
        }
        addView(context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_2).apply { this.text = text })
        setOnClickListener {
            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_DIAL, android.net.Uri.parse("tel:112"))) }
        }
    }
}

/** EmptyState varian Inline (EmptyState.jsx): kotak paper-2 / error-soft radius 12, ikon 20, judul title-s + isi body-s. */
class EmptyInlineView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {
    private val icon = SigapIconView(context).apply { setIconSizePx(dpi(20f)) }
    private val title: TextView = context.sigapText(R.style.TextAppearance_Sigap_TitleS, R.color.sigap_ink_1)
    private val body: TextView = context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_2)

    init {
        orientation = HORIZONTAL
        setPaddingRelative(dpi(14f), dpi(12f), dpi(14f), dpi(12f))
        addView(icon, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { marginEnd = dpi(10f) })
        addView(LinearLayout(context).apply {
            orientation = VERTICAL
            addView(title)
            addView(body, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(2f) })
        }, LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f))
    }

    fun bind(icon: String?, title: String, body: String?, error: Boolean = false) {
        setBackgroundResource(if (error) R.drawable.sigap_bg_note_error_soft else R.drawable.sigap_bg_note_paper_2)
        this.icon.icon = icon ?: if (error) "cloud_alert" else "check_circle"
        this.icon.setTextColor(context.sigapColor(if (error) R.color.sigap_error else R.color.sigap_ink_2))
        this.title.text = title
        this.body.text = body
        this.body.isVisible = body != null
    }
}
