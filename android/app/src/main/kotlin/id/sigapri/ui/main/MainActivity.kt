package id.sigapri.ui.main

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomnavigation.BottomNavigationView
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.settings.AppPreferences
import id.sigapri.core.settings.FeatureFlags
import id.sigapri.designsystem.view.SigapNav
import id.sigapri.designsystem.view.installSigapIcons
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Activity utama: empat tab (Beranda, Laporan Saya, Area Pantau, Profil) sebagai Fragment dalam satu
 * `FragmentContainerView`, dipilih lewat `BottomNavigationView` (MATERI_MTS.md S8 [T1] FragmentManager +
 * FragmentTransaction). Layar lain = Activity tersendiri yang dibuka dengan Intent (S3).
 * - Tab memakai add/show/hide (bukan replace) agar peta & posisi gulir tiap tab tetap saat berpindah. [T2] mirip: S8.
 * - Onboarding pertama kali → [Screens.onboarding] (kemudian kembali ke sini).
 * - Intent extra [EXTRA_TAB] memilih tab (dari "Laporan tersimpan", notifikasi, dll.).
 */
@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject lateinit var prefs: AppPreferences
    @Inject lateinit var auth: AuthBackend
    @Inject lateinit var flags: FeatureFlags

    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        // Layar pembuka (Theme.Sigap.Launch, logo di tengah) selesai begitu layar pertama siap: kembali ke tema biasa.
        setTheme(R.style.Theme_Sigap)
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val capsule = findViewById<android.view.View>(R.id.bottom_nav_capsule)
        val baseBottom = resources.getDimensionPixelSize(id.sigapri.designsystem.R.dimen.sigap_space_3)
        ViewCompat.setOnApplyWindowInsetsListener(capsule) { v, insets ->
            val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars())
            v.updateLayoutParams<android.widget.FrameLayout.LayoutParams> { bottomMargin = baseBottom + nav.bottom }
            // Dikonsumsi: inset sudah jadi margin kapsul; bila diteruskan, BottomNavigationView menambah padding bawah lagi.
            WindowInsetsCompat.CONSUMED
        }

        bottomNav = findViewById(R.id.bottom_nav)
        bottomNav.installSigapIcons()
        bottomNav.setOnItemSelectedListener { item ->
            showTab(SigapNav.keyOf(item.itemId))
            true
        }
        bottomNav.setOnItemReselectedListener { item -> (currentTab() as? TabFragment)?.onReselected() }

        if (savedInstanceState == null) {
            selectTab(intent.getStringExtra(EXTRA_TAB) ?: SigapNav.HOME)
            forwardHomeArgs(intent)
            lifecycleScope.launch {
                when {
                    !prefs.onboardingDone.first() -> startActivity(Screens.onboarding(this@MainActivity))
                    // sigap-be mewajibkan akun untuk semua data, jadi tanpa sesi langsung ke layar Masuk.
                    !flags.fullBackend && auth.session.value == null -> startActivity(Screens.login(this@MainActivity, Screens.LOGIN_NEXT_BACK))
                }
            }
            Screens.handleDeepLink(this, intent)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_TAB)?.let { selectTab(it) }
        forwardHomeArgs(intent)
        Screens.handleDeepLink(this, intent)
    }

    /** Extra untuk Beranda (fokus peta, "Masih terjadi?") diteruskan ke [id.sigapri.feature.home.HomeFragment]. */
    private fun forwardHomeArgs(intent: Intent) {
        val args = intent.getBundleExtra(EXTRA_HOME_ARGS) ?: return
        intent.removeExtra(EXTRA_HOME_ARGS)
        selectTab(SigapNav.HOME)
        (supportFragmentManager.findFragmentByTag(SigapNav.HOME) as? id.sigapri.feature.home.HomeFragment)?.handleArgs(args)
    }

    /** Pilih tab (memicu listener bottom navigation). */
    fun selectTab(key: String) {
        bottomNav.selectedItemId = SigapNav.idOf(key)
        showTab(key)
    }

    private fun currentTab(): Fragment? = supportFragmentManager.fragments.firstOrNull { it.isVisible }

    private fun showTab(key: String) {
        val fm = supportFragmentManager
        val tx = fm.beginTransaction().setReorderingAllowed(true)
        fm.fragments.filter { it.tag in TABS && it.tag != key }.forEach { tx.hide(it) }
        val existing = fm.findFragmentByTag(key)
        if (existing == null) tx.add(R.id.tab_container, newTab(key), key) else tx.show(existing)
        tx.commitNowAllowingStateLoss()
    }

    private fun newTab(key: String): Fragment = when (key) {
        SigapNav.REPORTS -> id.sigapri.feature.reports.MyReportsFragment()
        SigapNav.WATCH -> id.sigapri.feature.watch.WatchAreasFragment()
        SigapNav.PROFILE -> id.sigapri.feature.profile.ProfileFragment()
        else -> id.sigapri.feature.home.HomeFragment()
    }

    companion object {
        const val EXTRA_TAB = "tab"
        const val EXTRA_HOME_ARGS = "home_args"
        private val TABS = setOf(SigapNav.HOME, SigapNav.REPORTS, SigapNav.WATCH, SigapNav.PROFILE)

        /** Intent ke tab [key] (membersihkan layar di atas MainActivity). */
        fun tab(context: Context, key: String): Intent = Intent(context, MainActivity::class.java)
            .putExtra(EXTRA_TAB, key)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}

/** Tab yang bisa bereaksi saat tab aktif diketuk lagi (gulir ke atas). */
interface TabFragment {
    fun onReselected() {}
}
