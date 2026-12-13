package id.sigapri.feature.profile

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.fragment.app.setFragmentResult
import id.sigapri.R
import id.sigapri.core.data.remote.ProfileRules
import id.sigapri.core.model.ThemeMode
import id.sigapri.designsystem.view.OfficialBadgeView
import id.sigapri.designsystem.view.RadioOptionView
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.SigapSheetFragment
import id.sigapri.designsystem.view.SigapTextField
import id.sigapri.designsystem.view.SymbolDrawable
import id.sigapri.designsystem.view.asRadioGroup
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.designsystem.R as DsR

/*
 * Sheet Profil (profile.jsx `sheet`): ubah nama, ajukan akun instansi, keluar, tampilan. Hasil lewat Fragment Result
 * API ke Fragment Profil (MATERI_MTS.md S8 [T2]).
 */

/** Ubah nama tampilan. Hasil [REQUEST] → [KEY_NAME]. */
class NameSheet : SigapSheetFragment() {
    override val contentLayout = R.layout.sheet_profile_name
    override val sheetTitle get() = getString(R.string.profile_name)

    override fun onSheetCreated(view: View, savedInstanceState: Bundle?) {
        val field = view.findViewById<SigapTextField>(R.id.name_field)
        val confirm = view.findViewById<SigapButton>(R.id.sheet_confirm)
        if (savedInstanceState == null) field.text = requireArguments().getString(KEY_NAME).orEmpty()
        fun refresh(v: String) { confirm.isEnabled = v.trim().length >= ProfileRules.NAME_MIN }
        field.doAfterTextChanged { v -> if (v.length > ProfileRules.NAME_MAX) field.text = v.take(ProfileRules.NAME_MAX); refresh(v) }
        refresh(field.text)
        view.findViewById<View>(R.id.sheet_cancel).setOnClickListener { dismiss() }
        confirm.setOnClickListener {
            setFragmentResult(REQUEST, bundleOf(KEY_NAME to field.text.trim()))
            dismiss()
        }
    }

    companion object {
        const val TAG = "name"
        const val REQUEST = "profile_name"
        const val KEY_NAME = "name"
        fun of(current: String) = NameSheet().apply { arguments = bundleOf(KEY_NAME to current) }
    }
}

/** "Ajukan akun instansi". Hasil [REQUEST] = mulai pengajuan. */
class AgencySheet : SigapSheetFragment() {
    override val contentLayout = R.layout.sheet_profile_agency
    override val sheetTitle get() = getString(R.string.profile_agency)

    override fun onSheetCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<OfficialBadgeView>(R.id.agency_badge).bind(getString(R.string.profile_agency_badge))
        val tint = requireContext().sigapColor(DsR.color.sigap_brand_800)
        mapOf(R.id.agency_req1 to "work", R.id.agency_req2 to "mail", R.id.agency_req3 to "schedule").forEach { (id, icon) ->
            view.findViewById<TextView>(id).setCompoundDrawablesRelativeWithIntrinsicBounds(SymbolDrawable(requireContext(), icon, 18f).apply { setTint(tint) }, null, null, null)
        }
        view.findViewById<View>(R.id.sheet_confirm).setOnClickListener {
            setFragmentResult(REQUEST, Bundle())
            dismiss()
        }
    }

    companion object {
        const val TAG = "agency"
        const val REQUEST = "profile_agency"
    }
}

/** "Keluar dari SIGAP RI?". Hasil [REQUEST] = konfirmasi keluar. */
class LogoutSheet : SigapSheetFragment() {
    override val contentLayout = R.layout.sheet_profile_logout
    override val sheetTitle get() = getString(R.string.profile_logout_title)

    override fun onSheetCreated(view: View, savedInstanceState: Bundle?) {
        view.findViewById<View>(R.id.sheet_cancel).setOnClickListener { dismiss() }
        view.findViewById<View>(R.id.sheet_confirm).setOnClickListener {
            setFragmentResult(REQUEST, Bundle())
            dismiss()
        }
    }

    companion object {
        const val TAG = "logout"
        const val REQUEST = "profile_logout"
    }
}

/** Tampilan terang/gelap/sistem. Hasil [REQUEST] → [KEY_MODE]. */
class ThemeSheet : SigapSheetFragment() {
    override val contentLayout = R.layout.sheet_profile_theme
    override val sheetTitle get() = getString(R.string.profile_theme)

    override fun onSheetCreated(view: View, savedInstanceState: Bundle?) {
        val current = ThemeMode.valueOf(requireArguments().getString(KEY_MODE)!!)
        val options = listOf(
            view.findViewById<RadioOptionView>(R.id.theme_system).apply { bind(getString(R.string.profile_theme_system), getString(R.string.profile_theme_system_desc)) },
            view.findViewById<RadioOptionView>(R.id.theme_light).apply { bind(getString(R.string.profile_theme_light)) },
            view.findViewById<RadioOptionView>(R.id.theme_dark).apply { bind(getString(R.string.profile_theme_dark)) },
        )
        options.asRadioGroup(ThemeMode.entries.indexOf(current)) { i ->
            setFragmentResult(REQUEST, bundleOf(KEY_MODE to ThemeMode.entries[i].name))
            dismiss()
        }
    }

    companion object {
        const val TAG = "theme"
        const val REQUEST = "profile_theme"
        const val KEY_MODE = "mode"
        fun of(current: ThemeMode) = ThemeSheet().apply { arguments = bundleOf(KEY_MODE to current.name) }
    }
}
