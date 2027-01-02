package id.sigapri.designsystem.view

import android.graphics.Typeface
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import com.google.android.material.progressindicator.LinearProgressIndicator
import id.sigapri.designsystem.R
import id.sigapri.designsystem.model.CategoryAdjustment
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.MediaKind
import id.sigapri.designsystem.model.ReportModeration
import id.sigapri.designsystem.model.ReportOutcome
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.model.SystemNoteKind
import id.sigapri.designsystem.model.UploadItem
import id.sigapri.designsystem.model.UploadState
import kotlin.math.roundToInt

/** Data kartu laporan sendiri (props MyReportCard). Kategori = pilihan PELAPOR; penyesuaian sistem = [adjustment]. */
data class MyReportCardData(
    val category: CategoryKey,
    val place: String,
    val reportedAt: String,
    val text: String? = null,
    val sentAt: String? = null,
    val step: Int = 0,
    val outcome: ReportOutcome = ReportOutcome.Merged,
    val incidentTitle: String? = null,
    val outcomeDetail: String? = null,
    val media: List<UploadItem> = emptyList(),
    val adjustment: CategoryAdjustment? = null,
    val moderation: ReportModeration? = null,
    val highlight: Boolean = false,
    val canOpenIncident: Boolean = false,
    val canDispute: Boolean = false,
)

/**
 * Isi `sigap_item_my_report` (padanan `MyReportCard`): pelacak status ringkas, catatan moderasi/penyesuaian, hasil
 * penggabungan, baris unggah per file (status foto terpisah dari status teks).
 */
fun View.bindMyReportCard(
    d: MyReportCardData,
    onOpenIncident: () -> Unit,
    onDisputeCategory: () -> Unit,
    onModerationInfo: () -> Unit,
    onAppeal: () -> Unit,
    onDeletePhoto: ((String) -> Unit)? = null,
) {
    val ctx = context
    val sep = ctx.getString(R.string.sigap_meta_separator)
    background = ctx.roundedBg(
        ctx.sigapColor(R.color.sigap_white), ctx.resources.getDimension(R.dimen.sigap_radius_lg),
        ctx.sigapColor(if (d.highlight) R.color.sigap_brand_200 else R.color.sigap_card_border),
    )
    findViewById<CategoryGlyphView>(R.id.sigap_my_glyph).bind(d.category, StatusKey.Active)
    findViewById<TextView>(R.id.sigap_my_title).text = ctx.getString(d.category.labelRes) + sep + d.place
    findViewById<TextView>(R.id.sigap_my_meta).text =
        if (d.sentAt != null) ctx.getString(R.string.sigap_reported_sent, d.reportedAt, d.sentAt) else ctx.getString(R.string.sigap_reported_at, d.reportedAt)
    findViewById<TextView>(R.id.sigap_my_text).apply { text = d.text; isVisible = d.text != null }

    // Bilah status (langkah < 3): "Label · langkah N dari 4" + 4 segmen.
    val labels = listOf(
        ctx.getString(R.string.sigap_track_waiting),
        ctx.getString(R.string.sigap_track_sent),
        ctx.getString(R.string.sigap_track_matching),
        ctx.getString(if (d.outcome == ReportOutcome.New) R.string.sigap_track_new else R.string.sigap_track_merged),
    )
    val s = d.step.coerceIn(0, labels.lastIndex)
    findViewById<View>(R.id.sigap_my_status).apply {
        isVisible = d.step < 3
        contentDescription = ctx.getString(R.string.sigap_track_description, labels[s])
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
    }
    findViewById<TextView>(R.id.sigap_my_status_text).apply {
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        text = SpannableStringBuilder().apply {
            append(labels[s], StyleSpan(Typeface.BOLD), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            setSpan(ForegroundColorSpan(ctx.sigapColor(R.color.sigap_ink_1)), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            val start = length
            append(sep + ctx.getString(R.string.sigap_track_step, s + 1, labels.size))
            setSpan(ForegroundColorSpan(ctx.sigapColor(R.color.sigap_ink_3)), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }
    val bar = findViewById<LinearLayout>(R.id.sigap_my_status_bar)
    for (i in 0 until bar.childCount) {
        bar.getChildAt(i).background = ctx.roundedBg(ctx.sigapColor(if (i <= s) R.color.sigap_brand_800 else R.color.sigap_line))
    }

    // Moderasi.
    findViewById<View>(R.id.sigap_my_moderation).apply {
        val m = d.moderation
        isVisible = m != null
        if (m != null) {
            if (m.removed) {
                val reason = m.reason?.let { ctx.getString(R.string.sigap_mod_reason, it) }.orEmpty()
                bindSystemNote(
                    ctx.getString(if (m.appealed) R.string.sigap_mod_removed_appealed else R.string.sigap_mod_removed),
                    SystemNoteKind.Moderation,
                    reason + ctx.getString(if (m.appealed) R.string.sigap_mod_appeal_review else R.string.sigap_mod_appeal_hint),
                    m.time,
                    if (m.appealed) null else ctx.getString(R.string.sigap_mod_appeal_action),
                    onAppeal,
                )
            } else {
                bindSystemNote(
                    ctx.getString(R.string.sigap_mod_hidden_title),
                    SystemNoteKind.Moderation,
                    ctx.getString(R.string.sigap_mod_hidden_body, m.due ?: ctx.getString(R.string.sigap_mod_default_due)),
                    m.time,
                    ctx.getString(R.string.sigap_mod_why),
                    onModerationInfo,
                )
            }
        }
    }
    findViewById<View>(R.id.sigap_my_adjustment).apply {
        val a = d.adjustment
        isVisible = a != null
        if (a != null) bindSystemNote(a.title, SystemNoteKind.Adjustment, a.body, a.time, ctx.getString(R.string.sigap_adjust_dispute), if (d.canDispute) onDisputeCategory else null)
    }

    // Hasil.
    findViewById<View>(R.id.sigap_my_outcome).isVisible = d.step == 3
    if (d.step == 3) {
        findViewById<SigapIconView>(R.id.sigap_my_outcome_icon).icon = if (d.outcome == ReportOutcome.New) "add_location" else "call_merge"
        findViewById<TextView>(R.id.sigap_my_outcome_text).text = SpannableStringBuilder().apply {
            append(ctx.getString(if (d.outcome == ReportOutcome.New) R.string.sigap_outcome_new else R.string.sigap_outcome_merged) + " ")
            append("“" + d.incidentTitle.orEmpty() + "”", StyleSpan(Typeface.BOLD), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
        findViewById<TextView>(R.id.sigap_my_outcome_detail).apply { text = d.outcomeDetail; isVisible = d.outcomeDetail != null }
        findViewById<View>(R.id.sigap_my_open).apply {
            isVisible = d.canOpenIncident
            setOnClickListener { onOpenIncident() }
        }
    }

    // Unggah.
    val media = findViewById<LinearLayout>(R.id.sigap_my_media)
    media.isVisible = d.media.isNotEmpty()
    media.removeAllViews()
    d.media.forEach { item ->
        val row = LayoutInflater.from(ctx).inflate(R.layout.sigap_item_upload, media, false)
        row.bindUpload(item, onDeletePhoto)
        media.addView(row)
    }
}

/** Isi `sigap_item_upload` (UploadProgress). */
fun View.bindUpload(item: UploadItem, onDelete: ((String) -> Unit)? = null) {
    val ctx = context
    val pct = (item.progress.coerceIn(0f, 1f) * 100).roundToInt()
    val (icon, color, text) = when (item.state) {
        UploadState.Waiting -> Triple("cloud_off", R.color.sigap_ink_3, ctx.getString(R.string.sigap_upload_waiting))
        UploadState.Uploading -> Triple("cloud_upload", R.color.sigap_brand_800, ctx.getString(R.string.sigap_upload_uploading, pct))
        UploadState.Retrying -> Triple("sync_problem", R.color.sigap_ink_2, ctx.getString(R.string.sigap_upload_retrying))
        UploadState.Done -> Triple("check_circle", R.color.sigap_success, ctx.getString(R.string.sigap_upload_done))
    }
    findViewById<View>(R.id.sigap_upload_thumb).apply {
        background = ctx.roundedBg(ctx.sigapColor(R.color.sigap_paper_2), dp(8f))
        clipToOutline = true
        outlineProvider = RoundedOutline(dp(8f))
    }
    findViewById<SigapIconView>(R.id.sigap_upload_kind).icon = if (item.kind == MediaKind.Video) "videocam" else "image"
    findViewById<TextView>(R.id.sigap_upload_name).text = item.name
    findViewById<SigapIconView>(R.id.sigap_upload_icon).apply {
        this.icon = icon
        filled = item.state == UploadState.Done
        setTextColor(ctx.sigapColor(color))
    }
    findViewById<TextView>(R.id.sigap_upload_state).apply { this.text = text; setTextColor(ctx.sigapColor(color)) }
    findViewById<LinearProgressIndicator>(R.id.sigap_upload_progress).apply {
        isVisible = item.state != UploadState.Done
        setIndicatorColor(ctx.sigapColor(if (item.state == UploadState.Retrying) R.color.sigap_ink_3 else R.color.sigap_brand_800))
        setProgressCompat(pct, true)
    }
    findViewById<TextView>(R.id.sigap_upload_size).apply { this.text = item.sizeText; isVisible = item.sizeText != null }
    findViewById<View>(R.id.sigap_upload_delete).apply {
        val id = item.id
        isVisible = id != null && onDelete != null
        contentDescription = ctx.getString(R.string.sigap_photo_delete, item.name)
        setOnClickListener { if (id != null) onDelete?.invoke(id) }
    }
}
