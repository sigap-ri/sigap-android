package id.sigapri.designsystem.view

import android.graphics.Color
import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import id.sigapri.designsystem.R
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey

/**
 * Isi `sigap_item_notification` (design: `NotificationItem`). Isi hanya fakta mekanis atau kutipan resmi — tidak
 * pernah ringkasan AI. Belum dibaca = latar putih, judul tebal, titik brand.
 */
fun View.bindNotification(
    title: String,
    category: CategoryKey?,
    status: StatusKey,
    icon: String,
    body: String?,
    time: String?,
    context: String?,
    agency: String?,
    unread: Boolean,
    onClick: () -> Unit,
) {
    val ctx = this.context
    // Keputusan #34: gading (#FFFCF2) di atas kertas (#F8F4E3) nyaris tak terlihat; rona brand-50 + titik + tebal.
    setBackgroundColor(if (unread) ctx.sigapColor(R.color.sigap_brand_50) else Color.TRANSPARENT)
    findViewById<CategoryGlyphView>(R.id.sigap_notif_glyph).apply {
        isVisible = category != null
        if (category != null) bind(category, status)
    }
    findViewById<SigapIconView>(R.id.sigap_notif_icon).apply {
        isVisible = category == null
        this.icon = icon
        filled = icon == "account_balance"
    }
    findViewById<TextView>(R.id.sigap_notif_context).apply { text = context; isVisible = context != null }
    findViewById<OfficialBadgeView>(R.id.sigap_notif_badge).apply { isVisible = agency != null; if (agency != null) bind(agency, small = true) }
    findViewById<TextView>(R.id.sigap_notif_title).apply {
        text = title
        interWeight(if (unread) 700 else 600)
    }
    findViewById<TextView>(R.id.sigap_notif_body).apply { text = body; isVisible = body != null }
    findViewById<TextView>(R.id.sigap_notif_time).apply { text = time; isVisible = time != null }
    findViewById<View>(R.id.sigap_notif_dot).isVisible = unread
    setOnClickListener { onClick() }
}
