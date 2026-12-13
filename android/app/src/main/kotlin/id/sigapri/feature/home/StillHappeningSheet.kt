package id.sigapri.feature.home

import android.content.DialogInterface
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.setFragmentResult
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.Incident
import id.sigapri.core.model.StillHappeningAnswer
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.view.CategoryGlyphView
import id.sigapri.designsystem.view.SigapSheetFragment
import id.sigapri.designsystem.view.StatusChipView
import id.sigapri.ui.incidentCategoryText
import id.sigapri.ui.key
import java.time.Instant
import id.sigapri.designsystem.R as DsR

/**
 * Sheet "Masih terjadi?" (still-happening.jsx) untuk kejadian berstatus Mereda di dekat pengguna, atau — pelapor —
 * pengingat 3 jam (Keputusan tambahan #22). Jawaban dikirim tanpa nama; "Tidak tahu" dan tutup tidak mengirim apa pun.
 * Hasil dikembalikan lewat Fragment Result API ([REQUEST], [KEY_ID], [KEY_ANSWER]) — [T2] mirip: S8 Fragment.
 */
class StillHappeningSheet : SigapSheetFragment() {
    override val contentLayout = R.layout.sheet_still_happening
    override val sheetTitle get() = getString(R.string.still_title)
    private var answered = false

    override fun onSheetCreated(view: View, savedInstanceState: Bundle?) {
        val a = requireArguments()
        val reporter = a.getBoolean(ARG_REPORTER)
        view.findViewById<CategoryGlyphView>(R.id.still_glyph).bind(CategoryKey.entries[a.getInt(ARG_CATEGORY)], StatusKey.entries[a.getInt(ARG_STATUS)])
        view.findViewById<TextView>(R.id.still_incident).text = a.getString(ARG_TITLE)
        view.findViewById<TextView>(R.id.still_incident_sub).text = a.getString(ARG_SUB)
        view.findViewById<StatusChipView>(R.id.still_status).bind(StatusKey.entries[a.getInt(ARG_STATUS)], a.getString(ARG_META))
        view.findViewById<TextView>(R.id.still_body).setText(if (reporter) R.string.still_body_reporter else R.string.still_body)
        view.findViewById<TextView>(R.id.still_footer).setText(if (reporter) R.string.still_footer_reporter else R.string.still_footer)
        view.findViewById<View>(R.id.still_yes).setOnClickListener { answer(StillHappeningAnswer.YES) }
        view.findViewById<View>(R.id.still_no).setOnClickListener { answer(StillHappeningAnswer.NO) }
        view.findViewById<View>(R.id.still_unknown).setOnClickListener { answer(null) }
    }

    private fun answer(a: StillHappeningAnswer?) {
        answered = true
        setFragmentResult(REQUEST, bundleOf(KEY_ID to requireArguments().getString(ARG_ID), KEY_ANSWER to a?.name))
        dismiss()
    }

    override fun onDismiss(dialog: DialogInterface) {
        // Tutup lewat scrim/kembali = "Tidak tahu" (tanpa kiriman).
        if (!answered && isAdded) setFragmentResult(REQUEST, bundleOf(KEY_ID to requireArguments().getString(ARG_ID), KEY_ANSWER to null))
        super.onDismiss(dialog)
    }

    companion object {
        const val TAG = "still"
        const val REQUEST = "still_happening"
        const val KEY_ID = "id"
        const val KEY_ANSWER = "answer"
        private const val ARG_ID = "id"
        private const val ARG_CATEGORY = "category"
        private const val ARG_STATUS = "status"
        private const val ARG_TITLE = "title"
        private const val ARG_SUB = "sub"
        private const val ARG_META = "meta"
        private const val ARG_REPORTER = "reporter"

        fun of(context: android.content.Context, incident: Incident, distanceM: Double?, now: Instant, asReporter: Boolean) =
            StillHappeningSheet().apply {
                val sep = context.getString(DsR.string.sigap_meta_separator)
                val sub = listOfNotNull(
                    incident.areaLong?.substringBefore(", Jakarta") ?: incident.areaShort,
                    distanceM?.let { context.getString(R.string.from_you, SigapFormat.distance(it)) },
                )
                arguments = bundleOf(
                    ARG_ID to incident.id,
                    ARG_CATEGORY to incident.canonicalCategory.key.ordinal,
                    ARG_STATUS to incident.status.key.ordinal,
                    ARG_TITLE to context.incidentCategoryText(incident) + sep + incident.street,
                    ARG_SUB to sub.joinToString(sep),
                    ARG_META to context.getString(R.string.still_updated, SigapFormat.ageShort(incident.statusChangedAt, now)),
                    ARG_REPORTER to asReporter,
                )
            }
    }
}
