package id.sigapri.designsystem.view

import android.graphics.drawable.Drawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import id.sigapri.designsystem.R

/*
 * Bagian dokumen versi View (padanan component/screen/DocParts.kt): DocSection, DocPoint, DocNote, Accordion,
 * SourceCard, kartu baris. Dipakai layar Bantuan, Aturan, Kebijakan privasi, izin. [T2] mirip: inflate layout (S4/S5).
 */

private fun LinearLayout.add(v: View, topDp: Float = 0f): View {
    addView(v, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(topDp) })
    return v
}

/** Butir berikon (DocPoint). [gapDp] = jarak ikon–teks (izin: 14). */
fun LinearLayout.docPoint(icon: String, title: String, body: String? = null, tint: Int = R.color.sigap_brand_800, gapDp: Float = 12f, topDp: Float = 0f): View {
    val v = LayoutInflater.from(context).inflate(R.layout.sigap_item_doc_point, this, false)
    v.findViewById<SigapIconView>(R.id.sigap_doc_icon).apply {
        this.icon = icon
        setTextColor(context.sigapColor(tint))
        (layoutParams as LinearLayout.LayoutParams).marginEnd = dpi(gapDp)
    }
    v.findViewById<TextView>(R.id.sigap_doc_title).text = title
    v.findViewById<TextView>(R.id.sigap_doc_body).apply { text = body; isVisible = body != null }
    return add(v, topDp)
}

/** Catatan dokumen (DocNote): ikon 18 brand + body-s ink-1 di atas paper-2, radius 12, padding 12/14. */
fun LinearLayout.docNote(text: CharSequence, icon: String = "info"): View {
    val row = LinearLayout(context).apply {
        orientation = LinearLayout.HORIZONTAL
        setPaddingRelative(dpi(14f), dpi(12f), dpi(14f), dpi(12f))
        setBackgroundResource(R.drawable.sigap_bg_note_paper_2)
        addView(SigapIconView(context).apply { this.icon = icon; setIconSizePx(dpi(18f)); setTextColor(context.sigapColor(R.color.sigap_brand_800)) },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { marginEnd = dpi(10f) })
        addView(context.sigapText(R.style.TextAppearance_Sigap_BodyS, R.color.sigap_ink_1).apply { this.text = text }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
    }
    return add(row)
}

/**
 * Akordeon tanya-jawab (Accordion): isi kartu yang ditulis di layout XML (putih radius-lg berpemisah) dengan baris
 * `sigap_item_faq.xml`; satu terbuka (default pertama). TalkBack mengumumkan keadaan lewat aksi expand/collapse.
 */
fun LinearLayout.fillAccordion(items: List<Pair<String, String>>) {
    var open = 0
    val rows = items.map { (q, a) ->
        LayoutInflater.from(context).inflate(R.layout.sigap_item_faq, this, false).also { r ->
            r.findViewById<TextView>(R.id.sigap_faq_q).text = q
            r.findViewById<TextView>(R.id.sigap_faq_a).text = a
            addView(r)
        }
    }
    fun render() = rows.forEachIndexed { i, r ->
        val expanded = i == open
        r.findViewById<View>(R.id.sigap_faq_a).isVisible = expanded
        r.findViewById<SigapIconView>(R.id.sigap_faq_icon).icon = if (expanded) "expand_less" else "expand_more"
        r.findViewById<View>(R.id.sigap_faq_head).accessibilityDelegate = object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.addAction(if (expanded) AccessibilityNodeInfo.AccessibilityAction.ACTION_COLLAPSE else AccessibilityNodeInfo.AccessibilityAction.ACTION_EXPAND)
            }
        }
    }
    rows.forEachIndexed { i, r -> r.findViewById<View>(R.id.sigap_faq_head).setOnClickListener { open = if (open == i) -1 else i; render() } }
    render()
}

