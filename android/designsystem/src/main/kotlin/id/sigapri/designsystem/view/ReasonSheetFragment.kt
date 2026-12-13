package id.sigapri.designsystem.view

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.setFragmentResult
import id.sigapri.designsystem.R

/**
 * Sheet pilihan alasan (padanan `ReasonSheet`): dipakai untuk koreksi penggabungan, kategori keliru, dan laporan
 * penyalahgunaan. Hasil lewat Fragment Result API: request = [ARG_REQUEST] yang diberikan pemanggil, isi
 * [KEY_OPTION] (indeks) + [KEY_NOTE] + [KEY_TAG] (penanda bebas milik pemanggil, mis. id sasaran).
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
        val confirm = view.findViewById<SigapButton>(R.id.sigap_reason_confirm)
        confirm.text = a.getString(ARG_CONFIRM)
        val note = view.findViewById<SigapTextArea>(R.id.sigap_reason_note)
        note.setHint(a.getString(ARG_PLACEHOLDER))
        val box = view.findViewById<LinearLayout>(R.id.sigap_reason_options)
        val options = a.getStringArrayList(ARG_OPTIONS).orEmpty().map { label ->
            RadioOptionView(requireContext()).also {
                it.bind(label)
                box.addView(it, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                    topMargin = resources.getDimensionPixelSize(R.dimen.sigap_space_3)
                })
            }
        }
        confirm.isEnabled = selected >= 0
        options.asRadioGroup(selected) { selected = it; confirm.isEnabled = true }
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
        private const val STATE_SELECTED = "selected"

        fun of(request: String, title: String, body: String, options: List<String>, placeholder: String, confirmLabel: String, tag: String? = null) =
            ReasonSheetFragment().apply {
                arguments = bundleOf(
                    ARG_REQUEST to request, ARG_TITLE to title, ARG_BODY to body, ARG_OPTIONS to ArrayList(options),
                    ARG_PLACEHOLDER to placeholder, ARG_CONFIRM to confirmLabel, ARG_TAG to tag,
                )
            }
    }
}
