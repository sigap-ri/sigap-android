package id.sigapri.designsystem.view

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.setFragmentResult
import id.sigapri.designsystem.R

/**
 * Sheet pilihan alasan (padanan `ReasonSheet`): dipakai untuk koreksi penggabungan, kategori keliru, dan laporan
 * penyalahgunaan. Hasil lewat Fragment Result API: request = [ARG_REQUEST] yang diberikan pemanggil, isi
 * [KEY_OPTION] (indeks) + [KEY_NOTE] + [KEY_TAG] (penanda bebas milik pemanggil, mis. id sasaran).
 * Keputusan #34: cuplikan isi yang dilaporkan, pilihan yang wajib diberi keterangan, alasan bila tombol nonaktif.
 * [T2] mirip: Fragment + argumen Bundle (MATERI_MTS.md S8).
 */
class ReasonSheetFragment : SigapSheetFragment() {
    override val contentLayout = R.layout.sigap_sheet_reason
    override val sheetTitle get() = requireArguments().getString(ARG_TITLE)
    private var selected = -1

    override fun onSheetCreated(view: View, savedInstanceState: Bundle?) {
        val a = requireArguments()
        selected = savedInstanceState?.getInt(STATE_SELECTED, -1) ?: -1
        view.findViewById<TextView>(R.id.sigap_reason_title).text = a.getString(ARG_TITLE)
        view.findViewById<TextView>(R.id.sigap_reason_body).text = a.getString(ARG_BODY)
        view.findViewById<TextView>(R.id.sigap_reason_quote).apply {
            val q = a.getString(ARG_QUOTE)
            isVisible = q != null
            text = q?.let { getString(R.string.sigap_reason_quote, it) }
        }
        val confirm = view.findViewById<SigapButton>(R.id.sigap_reason_confirm)
        confirm.text = a.getString(ARG_CONFIRM)
        val hint = view.findViewById<TextView>(R.id.sigap_reason_hint)
        val note = view.findViewById<SigapTextArea>(R.id.sigap_reason_note)
        note.setHint(a.getString(ARG_PLACEHOLDER))
        val noteRequiredAt = a.getInt(ARG_NOTE_REQUIRED, -1)
        val box = view.findViewById<LinearLayout>(R.id.sigap_reason_options)
        val options = a.getStringArrayList(ARG_OPTIONS).orEmpty().map { label ->
            RadioOptionView(requireContext()).also {
                it.bind(label)
                box.addView(it, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = resources.getDimensionPixelSize(R.dimen.sigap_space_3)
                })
            }
        }
        // Tombol nonaktif selalu disertai alasan; "Lainnya" wajib diberi keterangan.
        fun refresh() {
            val needNote = selected >= 0 && selected == noteRequiredAt && note.text.isBlank()
            confirm.isEnabled = selected >= 0 && !needNote
            note.setHelper(getString(if (selected == noteRequiredAt && noteRequiredAt >= 0) R.string.sigap_reason_helper_required else R.string.sigap_reason_helper))
            hint.isVisible = !confirm.isEnabled
            hint.text = getString(if (selected < 0) R.string.sigap_reason_pick_first else R.string.sigap_reason_note_first)
        }
        refresh()
        options.asRadioGroup(selected) { selected = it; refresh() }
        note.editText.doAfterTextChanged { refresh() }
        view.findViewById<View>(R.id.sigap_reason_cancel).setOnClickListener { dismiss() }
        confirm.setOnClickListener {
            setFragmentResult(
                a.getString(ARG_REQUEST).orEmpty(),
                bundleOf(KEY_OPTION to selected, KEY_NOTE to note.text.trim(), KEY_TAG to a.getString(ARG_TAG)),
            )
            dismiss()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(STATE_SELECTED, selected)
    }

    companion object {
        const val KEY_OPTION = "option"
        const val KEY_NOTE = "note"
        const val KEY_TAG = "tag"
        private const val ARG_REQUEST = "request"
        private const val ARG_TITLE = "title"
        private const val ARG_BODY = "body"
        private const val ARG_OPTIONS = "options"
        private const val ARG_PLACEHOLDER = "placeholder"
        private const val ARG_CONFIRM = "confirm"
        private const val ARG_TAG = "tag"
        private const val ARG_QUOTE = "quote"
        private const val ARG_NOTE_REQUIRED = "note_required"
        private const val STATE_SELECTED = "selected"

        /**
         * [quote] = cuplikan isi yang dilaporkan (tampil 2 baris di atas pilihan); [noteRequiredAt] = indeks pilihan
         * yang wajib diberi keterangan (mis. "Lainnya"), -1 bila tidak ada.
         */
        fun of(
            request: String, title: String, body: String, options: List<String>, placeholder: String, confirmLabel: String,
            tag: String? = null, quote: String? = null, noteRequiredAt: Int = -1,
        ) = ReasonSheetFragment().apply {
            arguments = bundleOf(
                ARG_REQUEST to request, ARG_TITLE to title, ARG_BODY to body, ARG_OPTIONS to ArrayList(options),
                ARG_PLACEHOLDER to placeholder, ARG_CONFIRM to confirmLabel, ARG_TAG to tag,
                ARG_QUOTE to quote, ARG_NOTE_REQUIRED to noteRequiredAt,
            )
        }
    }
}
