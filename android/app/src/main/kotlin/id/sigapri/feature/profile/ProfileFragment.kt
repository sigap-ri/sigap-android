package id.sigapri.feature.profile

import id.sigapri.ui.main.tabBottomClearance
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.ThemeMode
import id.sigapri.designsystem.view.ProfileRowView
import id.sigapri.designsystem.view.SigapNav
import id.sigapri.designsystem.view.StatCardView
import id.sigapri.designsystem.view.sigapSnackbar
import id.sigapri.core.settings.FeatureFlags
import id.sigapri.navigation.FlavorNavigation
import id.sigapri.ui.main.MainActivity
import id.sigapri.ui.main.Screens
import id.sigapri.ui.main.TabFragment
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject
import id.sigapri.designsystem.R as DsR

/**
 * Tab Profil (profile.jsx): semua baris punya layar atau aksi. Sheet (nama, instansi,
 * keluar, tampilan) = BottomSheetDialogFragment dengan Fragment Result API (S8 [T2]); layar lain dibuka dengan Intent
 * (S3). [FlavorNavigation.profileExtra] menambahkan menu debug pada varian mock.
 */
@AndroidEntryPoint
class ProfileFragment : Fragment(R.layout.fragment_profile), TabFragment {
    @Inject lateinit var flavor: FlavorNavigation
    @Inject lateinit var flags: FeatureFlags

    private val vm: ProfileViewModel by viewModels()
    private var state: ProfileUiState? = null
    private var navInset = 0

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val ctx = requireContext()
        val top = view.findViewById<View>(R.id.profile_top)
        ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            navInset = bars.bottom
            top.updatePadding(top = bars.top)
            updatePadding()
            insets
        }
        top.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updatePadding() }

        fun open(id: Int, action: () -> Unit) = view.findViewById<View>(id).setOnClickListener { action() }
        open(R.id.profile_sign_in) { startActivity(Screens.login(ctx, Screens.LOGIN_NEXT_BACK)) }
        open(R.id.row_name) { NameSheet.of(state?.profile?.displayName.orEmpty()).show(childFragmentManager, NameSheet.TAG) }
        open(R.id.row_agency) {
            if (state?.hasApplication == true) startActivity(Screens.agencyPending(ctx)) else AgencySheet().show(childFragmentManager, AgencySheet.TAG)
        }
        open(R.id.row_areas) { (activity as? MainActivity)?.selectTab(SigapNav.WATCH) }
        open(R.id.row_notifications) { startActivity(Screens.notifSettings(ctx)) }
        open(R.id.row_theme) { ThemeSheet.of(state?.themeMode ?: ThemeMode.SYSTEM).show(childFragmentManager, ThemeSheet.TAG) }
        open(R.id.row_privacy) { startActivity(Screens.privacySettings(ctx)) }
        open(R.id.profile_anon) { startActivity(Screens.privacySettings(ctx)) }
        open(R.id.row_history) { startActivity(Screens.history(ctx)) }
        open(R.id.row_help) { startActivity(Screens.help(ctx)) }
        open(R.id.row_rules) { startActivity(Screens.rules(ctx)) }
        open(R.id.row_policy) { startActivity(Screens.privacyPolicy(ctx)) }
        open(R.id.row_logout) { LogoutSheet().show(childFragmentManager, LogoutSheet.TAG) }

        val fm = childFragmentManager
        fm.setFragmentResultListener(NameSheet.REQUEST, viewLifecycleOwner) { _, r -> vm.saveName(r.getString(NameSheet.KEY_NAME).orEmpty()) }
        fm.setFragmentResultListener(AgencySheet.REQUEST, viewLifecycleOwner) { _, _ -> startActivity(Screens.agencyApply(ctx)) }
        fm.setFragmentResultListener(LogoutSheet.REQUEST, viewLifecycleOwner) { _, _ -> vm.signOut() }
        fm.setFragmentResultListener(ThemeSheet.REQUEST, viewLifecycleOwner) { _, r -> vm.setThemeMode(ThemeMode.valueOf(r.getString(ThemeSheet.KEY_MODE)!!)) }

        // Email akun tidak bisa diganti: baris info, tanpa tujuan.
        view.findViewById<ProfileRowView>(R.id.row_email).apply { isClickable = false; isFocusable = false; hideChevron() }
        view.findViewById<View>(R.id.row_agency).isVisible = flags.fullBackend
        view.findViewById<View>(R.id.profile_guest_note).isVisible = flags.fullBackend
        flavor.profileExtra(view.findViewById(R.id.profile_extra))

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect { render(it) } }
                launch { vm.messages.collect { m -> view.sigapSnackbar(m.format(resources), bottomMarginPx = resources.getDimensionPixelSize(DsR.dimen.sigap_layout_snackbar_above_nav) + navInset) } }
                // Laporan yang belum terkirim tetap di outbox; tumpukan layar akun dibuang lalu layar Masuk dibuka.
                launch {
                    vm.signedOut.collect {
                        (activity as? MainActivity)?.selectTab(SigapNav.HOME)
                        startActivity(Screens.login(ctx, Screens.LOGIN_NEXT_BACK))
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        vm.refresh()
    }

    override fun onReselected() {
        view?.findViewById<androidx.core.widget.NestedScrollView>(R.id.profile_scroll)?.smoothScrollTo(0, 0)
    }

    private fun updatePadding() {
        val v = view ?: return
        v.findViewById<View>(R.id.profile_scroll).updatePadding(
            top = v.findViewById<View>(R.id.profile_top).height,
            // + space_6 seperti Laporan Saya/Feed: kapsul navigasi punya margin, item terakhir tidak boleh tertutup.
            bottom = resources.tabBottomClearance(navInset),
        )
    }

    private fun render(s: ProfileUiState) {
        val v = view ?: return
        state = s
        val p = s.profile
        v.findViewById<View>(R.id.profile_guest).isVisible = !s.signedIn
        v.findViewById<View>(R.id.profile_identity).isVisible = p != null
        v.findViewById<View>(R.id.profile_anon).isVisible = s.signedIn
        v.findViewById<View>(R.id.profile_contrib).isVisible = p != null
        v.findViewById<View>(R.id.profile_account).isVisible = p != null
        if (p != null) {
            v.findViewById<TextView>(R.id.profile_initials).text = initials(p.displayName)
            v.findViewById<TextView>(R.id.profile_name).text = p.displayName
            v.findViewById<TextView>(R.id.profile_email).text = p.email
            v.findViewById<TextView>(R.id.profile_joined).text = getString(R.string.profile_joined, JOINED.format(p.joinedAt.atZone(SigapFormat.WIB)))
            v.findViewById<StatCardView>(R.id.profile_stat_reports).bind("assignment", p.stats.reportsSent.toString(), getString(R.string.profile_stat_reports))
            v.findViewById<StatCardView>(R.id.profile_stat_merged).bind("call_merge", p.stats.reportsMerged.toString(), getString(R.string.profile_stat_merged))
            v.findViewById<StatCardView>(R.id.profile_stat_confirm).bind("groups", p.stats.confirmationsGiven.toString(), getString(R.string.profile_stat_confirm))
            v.findViewById<ProfileRowView>(R.id.row_name).setValue(p.displayName)
            v.findViewById<ProfileRowView>(R.id.row_email).setValue(getString(R.string.profile_email_value, p.email))
            v.findViewById<ProfileRowView>(R.id.row_agency).setValue(p.officer?.agency ?: getString(R.string.profile_agency_value))
        }
        v.findViewById<TextView>(R.id.profile_anon_title).setText(if (s.anonDefault) R.string.profile_anon_on else R.string.profile_anon_off)
        // Area Pantau & notifikasi milik akun (dihitung server) — tamu masuk dulu.
        v.findViewById<View>(R.id.row_areas).isVisible = s.signedIn
        v.findViewById<View>(R.id.row_notifications).isVisible = s.signedIn && flags.fullBackend
        v.findViewById<View>(R.id.row_logout).isVisible = s.signedIn
        v.findViewById<ProfileRowView>(R.id.row_areas).setValue(
            getString(if (s.areasNotifying) R.string.profile_areas_value_on else R.string.profile_areas_value_off, s.areaCount),
        )
        v.findViewById<ProfileRowView>(R.id.row_theme).setValue(getString(themeLabel(s.themeMode)))
    }

    private fun themeLabel(mode: ThemeMode): Int = when (mode) {
        ThemeMode.SYSTEM -> R.string.profile_theme_system
        ThemeMode.LIGHT -> R.string.profile_theme_light
        ThemeMode.DARK -> R.string.profile_theme_dark
    }

    private companion object {
        val JOINED: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.forLanguageTag("id-ID"))
    }
}
