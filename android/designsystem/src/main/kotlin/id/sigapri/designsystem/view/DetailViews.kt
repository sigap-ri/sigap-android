package id.sigapri.designsystem.view

import android.content.Context
import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.AbsoluteSizeSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.isVisible
import id.sigapri.designsystem.R
import id.sigapri.designsystem.model.AuditKind
import id.sigapri.designsystem.model.SystemNoteKind

/*
 * Blok Detail kejadian versi View (padanan component/incident/DetailBlocks.kt, ReportItem.kt, official/Official.kt,
 * feedback/SystemNote.kt, screen/ScreenParts.kt SectionHead/SignalRow/boldLead). Layout di `res/layout/sigap_*`,
 * diisi lewat fungsi bind. [T2] mirip: layout XML + findViewById (MATERI_MTS.md S4).
 */

/** Teks dengan awalan tebal 700 (`<b>`), padanan `boldLead`. */
fun boldLead(strong: CharSequence, rest: CharSequence): CharSequence = SpannableStringBuilder().apply {
    append(strong, StyleSpan(Typeface.BOLD), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    append(rest)
}

/** Inisial dari nama tampilan: huruf pertama tiap kata, maks 2, fallback "W". */
fun initialsOf(name: String?): String =
    (name ?: "W").replace(Regex("[^A-Za-z ]"), "").split(' ').filter { it.isNotEmpty() }
        .joinToString("") { it.first().toString() }.take(2).uppercase().ifEmpty { "W" }

/** Ukuran teks metadata (TextAppearance.Sigap.Meta). */
private const val META_SP = 14

/** Nama tebal ink-1 + " · jarak · waktu" ink-2 14sp (ReportItem/CommentItem; Keputusan #36: sebelumnya ink-3 12sp). */
/** "a · b" lewat string resource (bukan penggabungan `+`, lint SetTextI18n); [second] null = [first] saja. */
private fun Context.metaJoin(first: CharSequence, second: String?): String =
    if (second == null) first.toString() else getString(R.string.sigap_meta_pair, first, second)

private fun Context.nameWithDistance(name: String, distance: String?): CharSequence = SpannableStringBuilder().apply {
    append(name, StyleSpan(Typeface.BOLD), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    if (distance != null) {
        val start = length
        append(getString(R.string.sigap_meta_separator) + distance)
        setSpan(ForegroundColorSpan(sigapColor(R.color.sigap_ink_2)), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        setSpan(AbsoluteSizeSpan(META_SP, true), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
    }
}

/** Isi `sigap_view_ai_summary`: ringkasan + waktu pembaruan + penafian (dengan dasar laporan bila ada). */
fun View.bindAiSummary(summary: String, updatedText: String?, basis: String?) {
    findViewById<TextView>(R.id.sigap_ai_updated).apply {
        isVisible = updatedText != null
        text = updatedText?.let { context.getString(R.string.sigap_ai_updated, it) }
    }
    findViewById<TextView>(R.id.sigap_ai_summary).text = summary
    findViewById<TextView>(R.id.sigap_ai_disclaimer).text =
        if (basis != null) context.getString(R.string.sigap_ai_disclaimer_basis, basis) else context.getString(R.string.sigap_ai_disclaimer)
}

/** Isi `sigap_view_official_notice`. [onSource] null = tanpa tautan sumber. */
fun View.bindOfficialNotice(agency: String, body: String, time: String?, title: String?, onSource: (() -> Unit)?) {
    findViewById<OfficialBadgeView>(R.id.sigap_official_badge).bind(agency)
    findViewById<TextView>(R.id.sigap_official_time).apply { text = time; isVisible = time != null }
    findViewById<TextView>(R.id.sigap_official_title).apply { text = title; isVisible = title != null }
    findViewById<TextView>(R.id.sigap_official_body).text = body
    findViewById<View>(R.id.sigap_official_source).apply {
        isVisible = onSource != null
        setOnClickListener { onSource?.invoke() }
    }
    setPaddingRelative(paddingStart, paddingTop, paddingEnd, dpi(if (onSource != null) 4f else 14f))
}

/** Isi `sigap_view_guidance` (imbauan instansi). */
fun View.bindGuidance(text: String, source: String?) {
    findViewById<TextView>(R.id.sigap_guidance_text).text = text
    findViewById<TextView>(R.id.sigap_guidance_source).apply { this.text = source; isVisible = source != null }
}

/** Isi `sigap_view_system_note`. */
fun View.bindSystemNote(
    title: String,
    kind: SystemNoteKind,
    body: String? = null,
    time: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    findViewById<SigapIconView>(R.id.sigap_note_kind_icon).icon = kind.icon
    findViewById<TextView>(R.id.sigap_note_header).text =
        context.metaJoin(context.getString(R.string.sigap_system_note_header, context.getString(kind.labelRes)), time)
    findViewById<TextView>(R.id.sigap_note_title).text = title
    findViewById<TextView>(R.id.sigap_note_body).apply { text = body; isVisible = body != null }
    findViewById<SigapButton>(R.id.sigap_note_action).apply {
        isVisible = actionLabel != null && onAction != null
        text = actionLabel
        setOnClickListener { onAction?.invoke() }
    }
}

/** Isi `sigap_view_officer_bar`. */
fun View.bindOfficerBar(agency: String, officer: String?) {
    findViewById<TextView>(R.id.sigap_officer_title).text = context.getString(R.string.sigap_officer_mode, agency)
    findViewById<TextView>(R.id.sigap_officer_sub).apply {
        isVisible = officer != null
        text = officer?.let { context.getString(R.string.sigap_officer_signed_in, it) }
    }
}

/** Isi `sigap_view_section_head`. */
fun View.bindSectionHead(title: String, aside: String? = null) {
    findViewById<TextView>(R.id.sigap_section_title).text = title
    findViewById<TextView>(R.id.sigap_section_aside).apply { text = aside; isVisible = aside != null }
}

/** Isi `sigap_item_report`. [sentAt] berbeda dari [reportedAt] = terlambat terkirim (dua waktu). */
fun View.bindReportItem(
    name: String,
    text: String,
    reportedAt: String,
    distance: String? = null,
    sentAt: String? = null,
    media: String? = null,
    onReport: (() -> Unit)? = null,
    anonymous: Boolean = false,
) {
    val delayed = sentAt != null && sentAt != reportedAt
    findViewById<TextView>(R.id.sigap_report_avatar).apply {
        // Anonim = ikon orang, bukan inisial "WA" (Keputusan #34).
        this.text = if (anonymous) "" else initialsOf(name)
        foreground = if (anonymous) SymbolDrawable(context, "person", 18f).apply { setTint(context.sigapColor(R.color.sigap_ink_2)) } else null
    }
    findViewById<TextView>(R.id.sigap_report_name).text = context.nameWithDistance(name, distance)
    findViewById<TextView>(R.id.sigap_report_text).text = text
    findViewById<TextView>(R.id.sigap_report_time).apply {
        val t = if (delayed) context.getString(R.string.sigap_reported_sent, reportedAt, sentAt) else context.getString(R.string.sigap_reported_at, reportedAt)
        this.text = context.metaJoin(t, media)
        setCompoundDrawablesRelativeWithIntrinsicBounds(
            if (delayed) SymbolDrawable(context, "schedule_send", 14f).apply { setTint(context.sigapColor(R.color.sigap_ink_3)) } else null,
            null, null, null,
        )
    }
    findViewById<SigapButton>(R.id.sigap_report_flag).apply {
        isVisible = onReport != null
        contentDescription = context.getString(R.string.sigap_report_abuse_on_report, name)
        setOnClickListener { onReport?.invoke() }
    }
}

/**
 * Isi `sigap_item_comment`. Komentar instansi: avatar brand-800 + badge Resmi + waktu. Warga: "Nama · jarak · waktu",
 * [anonymous] = avatar ikon orang (bukan inisial "WA"), [nearby] = penanda "Di sekitar lokasi" (≤ radius konfirmasi
 * 500 m — sinyal yang sama dengan konfirmasi, bukan bukti). Keputusan #34.
 */
fun View.bindComment(
    text: String,
    time: String,
    name: String?,
    agency: String?,
    distance: String?,
    helpfulCount: Int,
    helpful: Boolean,
    onHelpful: (() -> Unit)?,
    onReport: (() -> Unit)?,
    anonymous: Boolean = false,
    nearby: Boolean = false,
) {
    val ctx = context
    val citizen = agency == null
    findViewById<View>(R.id.sigap_comment_avatar).setBackgroundResource(
        if (!citizen) R.drawable.sigap_bg_circle_inverse else R.drawable.sigap_bg_circle_paper_2,
    )
    findViewById<TextView>(R.id.sigap_comment_initials).apply { isVisible = citizen && !anonymous; this.text = initialsOf(name) }
    findViewById<View>(R.id.sigap_comment_anon_icon).isVisible = citizen && anonymous
    findViewById<View>(R.id.sigap_comment_agency_icon).isVisible = !citizen
    findViewById<View>(R.id.sigap_comment_agency_row).isVisible = !citizen
    findViewById<OfficialBadgeView>(R.id.sigap_comment_badge).apply { if (agency != null) bind(agency, small = true) }
    findViewById<TextView>(R.id.sigap_comment_time).text = time
    findViewById<TextView>(R.id.sigap_comment_name).apply {
        isVisible = citizen
        this.text = ctx.nameWithDistance(name.orEmpty(), listOfNotNull(distance, time).joinToString(ctx.getString(R.string.sigap_meta_separator)))
    }
    findViewById<TextView>(R.id.sigap_comment_near).apply {
        isVisible = citizen && nearby
        setCompoundDrawablesRelativeWithIntrinsicBounds(
            SymbolDrawable(ctx, "near_me", 14f).apply { setTint(ctx.sigapColor(R.color.sigap_ink_2)) }, null, null, null,
        )
    }
    findViewById<TextView>(R.id.sigap_comment_text).text = text
    val fg = ctx.sigapColor(if (helpful) R.color.sigap_brand_800 else R.color.sigap_ink_3)
    findViewById<SigapIconView>(R.id.sigap_comment_helpful_icon).apply { filled = helpful; setTextColor(fg) }
    findViewById<TextView>(R.id.sigap_comment_helpful_text).apply {
        this.text = if (helpfulCount > 0) ctx.getString(R.string.sigap_helpful_count, helpfulCount) else ctx.getString(R.string.sigap_helpful)
        setTextAppearance(if (helpful) R.style.TextAppearance_Sigap_LabelM_Bold else R.style.TextAppearance_Sigap_LabelM)
        setTextColor(fg)
    }
    findViewById<View>(R.id.sigap_comment_helpful).apply {
        isEnabled = onHelpful != null
        isSelected = helpful
        accessibilityDelegate = CheckableDelegate(helpful)
        setOnClickListener { onHelpful?.invoke() }
    }
    findViewById<SigapButton>(R.id.sigap_comment_flag).apply {
        isVisible = onReport != null
        contentDescription = ctx.getString(R.string.sigap_report_abuse_on_comment, agency ?: name.orEmpty())
        setOnClickListener { onReport?.invoke() }
    }
}

/** TalkBack membacakan tombol sebagai kotak centang (padanan `toggleable(role = Checkbox)`). */
internal class CheckableDelegate(private val checked: Boolean) : View.AccessibilityDelegate() {
    override fun onInitializeAccessibilityNodeInfo(host: View, info: android.view.accessibility.AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(host, info)
        info.className = android.widget.CheckBox::class.java.name
        info.isCheckable = true
        AccessibilityNodeInfoCompat.wrap(info).setChecked(
            if (checked) AccessibilityNodeInfoCompat.CHECKED_STATE_TRUE else AccessibilityNodeInfoCompat.CHECKED_STATE_FALSE,
        )
    }
}

/** Isi `sigap_item_audit`. [last] = tanpa garis waktu & jarak bawah. */
fun View.bindAudit(actor: String, action: String, kind: AuditKind?, official: Boolean, reason: String?, time: String?, last: Boolean) {
    val ctx = context
    findViewById<SigapIconView>(R.id.sigap_audit_icon).apply {
        icon = kind?.icon ?: "history"
        background = ctx.roundedBg(ctx.sigapColor(if (official) R.color.sigap_brand_800 else R.color.sigap_paper_2))
        setTextColor(ctx.sigapColor(if (official) R.color.sigap_on_action else R.color.sigap_ink_2))
    }
    findViewById<View>(R.id.sigap_audit_line).isVisible = !last
    findViewById<View>(R.id.sigap_audit_body).apply { setPaddingRelative(0, 0, 0, if (last) 0 else dpi(16f)) }
    findViewById<TextView>(R.id.sigap_audit_action).text = action
    findViewById<TextView>(R.id.sigap_audit_reason).apply {
        isVisible = reason != null
        text = reason?.let { ctx.getString(R.string.sigap_audit_reason, it) }
    }
    findViewById<TextView>(R.id.sigap_audit_actor).text = ctx.metaJoin(actor, time)
}

/**
 * Ubin media (MediaTile.jsx): placeholder bergaris paper-2/paper-3 + ikon image 28, keterangan waktu kiri atas;
 * konten sensitif TERTUTUP pola garis gelap (bukan blur) sampai diketuk. Ukuran default 120×120, radius-md.
 */
class MediaTileView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : FrameLayout(context, attrs) {
    private val icon = SigapIconView(context).apply { setIconSizePx(dpi(28f)) }
    private val caption = context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_3)
    private val sensitiveBox = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER }
    /** Gambar foto (diisi pemanggil, mis. Coil); GONE = placeholder bergaris. */
    val image = android.widget.ImageView(context).apply { scaleType = android.widget.ImageView.ScaleType.CENTER_CROP; visibility = GONE }
    private var revealed = false
    private var onOpen: (() -> Unit)? = null

    init {
        clipToOutline = true
        outlineProvider = RoundedOutline(dp(12f))
        foreground = AppCompatResources.getDrawable(context, R.drawable.sigap_ripple_md)
        addView(image, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(icon, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        addView(caption, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT, Gravity.TOP).apply {
            setMargins(dpi(8f), dpi(6f), dpi(8f), 0)
        })
        val eye = SigapIconView(context).apply { icon = "visibility_off"; setIconSizePx(dpi(22f)); setTextColor(context.sigapColor(R.color.sigap_on_sensitive)) }
        val note = context.sigapText(R.style.TextAppearance_Sigap_LabelM, R.color.sigap_on_sensitive).apply {
            setText(R.string.sigap_media_sensitive)
            gravity = Gravity.CENTER
            ellipsize = android.text.TextUtils.TruncateAt.END
            maxLines = 3
        }
        sensitiveBox.addView(eye)
        sensitiveBox.addView(note, LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(6f) })
        sensitiveBox.setPadding(dpi(10f), dpi(10f), dpi(10f), dpi(10f))
        sensitiveBox.background = StripeDrawable(context.sigapColor(R.color.sigap_sensitive_bg_a), context.sigapColor(R.color.sigap_sensitive_bg_b), dp(10f))
        addView(sensitiveBox, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        background = context.roundedBg(context.sigapColor(R.color.sigap_paper_3), context.resources.getDimension(R.dimen.sigap_radius_md))
        icon.setTextColor(context.sigapColor(R.color.sigap_ink_3))
        setOnClickListener {
            if (sensitiveBox.isVisible) { revealed = true; render(true) } else onOpen?.invoke()
        }
    }

    private var sensitive = false
    private var video = false

    /** [revealByDefault] = pengaturan "Selalu tampilkan" foto sensitif. */
    fun bind(video: Boolean, sensitive: Boolean, caption: String?, revealByDefault: Boolean, onOpen: (() -> Unit)?) {
        this.video = video
        this.sensitive = sensitive
        this.onOpen = onOpen
        if (revealByDefault) revealed = true
        this.caption.text = caption
        this.caption.isVisible = caption != null
        icon.icon = if (video) "videocam" else "image"
        contentDescription = caption ?: context.getString(if (video) R.string.sigap_media_video else R.string.sigap_media_photo)
        render(revealed)
    }

    /** Tampilkan [image] (sudah diisi) menggantikan placeholder; keterangan disembunyikan seperti sumber. */
    fun setImageShown(shown: Boolean) {
        image.isVisible = shown
        imageShown = shown
        render(revealed)
    }

    private var imageShown = false

    /** Tombol silang di pojok (foto draf di form Lapor): area sentuh 48, lingkaran gelap 28. */
    fun setOnRemove(description: String, onRemove: () -> Unit) {
        addView(
            SigapIconView(context).apply {
                icon = "close"
                setIconSizePx(dpi(18f))
                gravity = Gravity.CENTER
                setTextColor(context.sigapColor(R.color.sigap_on_overlay))
                background = android.graphics.drawable.InsetDrawable(context.roundedBg(context.sigapColor(R.color.sigap_overlay_strong)), dpi(14f), dpi(6f), dpi(6f), dpi(14f))
                contentDescription = description
                importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_YES
                setOnClickListener { onRemove() }
            },
            LayoutParams(dpi(48f), dpi(48f), Gravity.TOP or Gravity.END),
        )
    }

    private fun render(show: Boolean) {
        val hidden = sensitive && !show
        sensitiveBox.isVisible = hidden
        icon.isVisible = !hidden && !imageShown
        caption.isVisible = !hidden && !imageShown && !caption.text.isNullOrEmpty()
        if (hidden) contentDescription = context.getString(R.string.sigap_media_sensitive_cd)
    }
}

/** Sudut membulat untuk `clipToOutline`. */
class RoundedOutline(private val radius: Float) : android.view.ViewOutlineProvider() {
    override fun getOutline(view: View, outline: android.graphics.Outline) = outline.setRoundRect(0, 0, view.width, view.height, radius)
}

