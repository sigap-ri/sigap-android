package id.sigapri.designsystem.view

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.LayoutRes
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import id.sigapri.designsystem.R

/**
 * Sheet modal SIGAP (padanan `ModalBottomSheetHost`): kaca tebal, sudut atas 28, pegangan, scrim; kembali / ketuk scrim
 * = tutup. Subkelas memberi [contentLayout] dan mengisi view di [onSheetCreated]; judul sheet dibacakan TalkBack
 * sebagai `paneTitle` lewat [sheetTitle].
 * [T2] mirip: Fragment (MATERI_MTS.md S8) — BottomSheetDialogFragment adalah turunan DialogFragment.
 */
abstract class SigapSheetFragment : BottomSheetDialogFragment() {
    @get:LayoutRes protected abstract val contentLayout: Int
    protected open val sheetTitle: CharSequence? get() = null

    final override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        val root = inflater.inflate(R.layout.sigap_sheet_modal, container, false)
        inflater.inflate(contentLayout, root.findViewById<FrameLayout>(R.id.sigap_sheet_content), true)
        return root
    }

    final override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        sheetTitle?.let { ViewCompat.setAccessibilityPaneTitle(view, it) }
        // Isi tidak tertutup bilah navigasi (edge-to-edge).
        val scroll = view.findViewById<View>(R.id.sigap_sheet_scroll)
        val base = scroll.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(scroll) { v, insets ->
            val bottom = insets.getInsets(WindowInsetsCompat.Type.navigationBars() or WindowInsetsCompat.Type.ime()).bottom
            v.updatePadding(bottom = base + bottom)
            insets
        }
        (dialog as? BottomSheetDialog)?.behavior?.apply {
            state = BottomSheetBehavior.STATE_EXPANDED
            skipCollapsed = true
        }
        onSheetCreated(view, savedInstanceState)
    }

    protected abstract fun onSheetCreated(view: View, savedInstanceState: Bundle?)
}
