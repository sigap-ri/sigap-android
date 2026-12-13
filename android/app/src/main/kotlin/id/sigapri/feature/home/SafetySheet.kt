package id.sigapri.feature.home

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.setFragmentResult
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.ContactChannel
import id.sigapri.core.model.Incident
import id.sigapri.core.model.SafetyContact
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.view.CategoryGlyphView
import id.sigapri.designsystem.view.InfoNoteView
import id.sigapri.designsystem.view.NoteTone
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.SigapSheetFragment
import id.sigapri.designsystem.view.SigapTextArea
import id.sigapri.designsystem.view.SwitchRowView
import id.sigapri.ui.incidentCategoryText
import id.sigapri.ui.key
import id.sigapri.designsystem.R as DsR

/**
 * "Kabari orang terdekat" (safety.jsx): "Saya aman" dikirim lewat aplikasi pesan milik pengguna (share intent), BUKAN
 * lewat server SIGAP (CLAUDE.md » Aturan produk). Fitur dibekukan (Keputusan #23, flag `safetyCheck` OFF).
 * Hasil lewat Fragment Result [REQUEST]: [KEY_COUNT] kontak terpilih (pesan dibagikan langsung dari sheet).
 */
class SafetySheet : SigapSheetFragment() {
    override val contentLayout = R.layout.sheet_safety
    override val sheetTitle get() = getString(R.string.safety_title)
    private val picked = linkedSetOf<String>()

    override fun onSheetCreated(view: View, savedInstanceState: Bundle?) {
        val a = requireArguments()
        val names = a.getStringArrayList(ARG_NAMES).orEmpty()
        val descs = a.getStringArrayList(ARG_DESCS).orEmpty()
        val selected = a.getBooleanArray(ARG_SELECTED) ?: BooleanArray(0)
        picked += savedInstanceState?.getStringArrayList(STATE_PICKED) ?: names.filterIndexed { i, _ -> selected.getOrElse(i) { false } }

        view.findViewById<View>(R.id.safety_incident).isVisible = a.containsKey(ARG_CATEGORY)
        if (a.containsKey(ARG_CATEGORY)) {
            view.findViewById<CategoryGlyphView>(R.id.safety_glyph).bind(CategoryKey.entries[a.getInt(ARG_CATEGORY)], StatusKey.entries[a.getInt(ARG_STATUS)])
            view.findViewById<TextView>(R.id.safety_incident_title).text = a.getString(ARG_TITLE)
        }
        val send = view.findViewById<SigapButton>(R.id.safety_send)
        fun refresh() {
            send.text = if (picked.isNotEmpty()) getString(R.string.safety_send, picked.size) else getString(R.string.safety_pick_first)
            send.isEnabled = picked.isNotEmpty()
        }
        val box = view.findViewById<LinearLayout>(R.id.safety_contacts)
        box.isVisible = names.isNotEmpty()
        names.forEachIndexed { i, n ->
            box.addView(SwitchRowView(requireContext()).apply {
                bind(n, descs.getOrNull(i))
                isChecked = n in picked
                onCheckedChange = { on -> if (on) picked += n else picked -= n; refresh() }
            })
        }
        val message = view.findViewById<SigapTextArea>(R.id.safety_message)
        if (savedInstanceState == null) message.text = getString(R.string.safety_message_default)
        view.findViewById<InfoNoteView>(R.id.safety_note).bind("info", getString(R.string.safety_not_officers), NoteTone.Paper2)
        send.setOnClickListener {
            shareSafeMessage(requireContext(), message.text)
            setFragmentResult(REQUEST, bundleOf(KEY_COUNT to picked.size))
            dismiss()
        }
        refresh()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putStringArrayList(STATE_PICKED, ArrayList(picked))
    }

    companion object {
        const val TAG = "safety"
        const val REQUEST = "safety"
        const val KEY_COUNT = "count"
        private const val ARG_NAMES = "names"
        private const val ARG_DESCS = "descs"
        private const val ARG_SELECTED = "selected"
        private const val ARG_CATEGORY = "category"
        private const val ARG_STATUS = "status"
        private const val ARG_TITLE = "title"
        private const val STATE_PICKED = "picked"

        fun of(context: Context, incident: Incident?, distanceM: Double?, contacts: List<SafetyContact>) = SafetySheet().apply {
            val b = bundleOf(
                ARG_NAMES to ArrayList(contacts.map { it.name }),
                ARG_DESCS to ArrayList(contacts.map { c ->
                    val channel = context.getString(if (c.channel == ContactChannel.WHATSAPP) R.string.safety_channel_whatsapp else R.string.safety_channel_sms)
                    if (c.emergency) context.getString(R.string.safety_contact_emergency, channel) else channel
                }),
                ARG_SELECTED to contacts.map { it.selected }.toBooleanArray(),
            )
            if (incident != null) {
                val dist = distanceM?.let(SigapFormat::distance)
                b.putInt(ARG_CATEGORY, incident.canonicalCategory.key.ordinal)
                b.putInt(ARG_STATUS, incident.status.key.ordinal)
                b.putString(
                    ARG_TITLE,
                    if (dist != null) context.getString(R.string.safety_incident, context.incidentCategoryText(incident), incident.street, dist)
                    else context.incidentCategoryText(incident) + context.getString(DsR.string.sigap_meta_separator) + incident.street,
                )
            }
            arguments = b
        }
    }
}

/** "Saya aman" lewat aplikasi pesan milik pengguna — share sheet sistem, tidak lewat server SIGAP (S3 [T1] Intent implisit). */
fun shareSafeMessage(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    runCatching { context.startActivity(Intent.createChooser(send, null)) }
}
