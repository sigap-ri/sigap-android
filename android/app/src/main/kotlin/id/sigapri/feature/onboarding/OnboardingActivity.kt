package id.sigapri.feature.onboarding

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.content.AppContent
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.view.IncidentRowData
import id.sigapri.designsystem.view.OfficialBadgeView
import id.sigapri.designsystem.view.PageDotsView
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.bindIncidentRow
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import javax.inject.Inject
import id.sigapri.designsystem.R as DsR

/**
 * Onboarding pertama kali (onboarding.jsx; padanan `OnboardingScreen` Compose): tiga halaman, Lewati → Masuk.
 * Halaman disimpan di `savedInstanceState` (S2 [T1] siklus hidup). Selesai → Masuk (`next = onboarding`).
 */
@AndroidEntryPoint
class OnboardingActivity : AppCompatActivity() {
    @Inject lateinit var content: AppContent
    private var page = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_onboarding)
        findViewById<View>(R.id.onb_root).padSystemBars()
        page = savedInstanceState?.getInt(KEY_PAGE) ?: 0
        findViewById<View>(R.id.onb_skip).setOnClickListener { login() }
        findViewById<View>(R.id.onb_next).setOnClickListener { if (page + 1 < ONBOARDING_PAGES) { page++; render() } else login() }
        onBackPressedDispatcher.addCallback(this, object : androidx.activity.OnBackPressedCallback(true) {
            override fun handleOnBackPressed() { if (page > 0) { page--; render() } else finishAffinity() }
        })
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_PAGE, page)
    }

    private fun login() {
        startActivity(Screens.login(this, Screens.LOGIN_NEXT_ONBOARDING))
        finish()
    }

    private fun render() {
        val last = page == ONBOARDING_PAGES - 1
        val p = content.onboarding[page]
        findViewById<View>(R.id.onb_skip).visibility = if (last) View.INVISIBLE else View.VISIBLE
        findViewById<TextView>(R.id.onb_title).text = p.title
        findViewById<TextView>(R.id.onb_body).text = p.body
        findViewById<PageDotsView>(R.id.onb_dots).bind(ONBOARDING_PAGES, page)
        findViewById<SigapButton>(R.id.onb_next).apply {
            text = getString(if (last) R.string.onboarding_start else R.string.onboarding_next)
            setSymbol(if (last) null else "arrow_forward", trailing = true)
        }
        renderPanel(findViewById(R.id.onb_panel))
    }

    /** Isi teks laporan mini (`item_mini_report.xml`) yang di-include dengan id [id]. */
    private fun mini(panel: View, id: Int, initials: Int, text: Int) = panel.findViewById<View>(id).apply {
        findViewById<TextView>(R.id.mini_initials).setText(initials)
        findViewById<TextView>(R.id.mini_text).setText(text)
    }

    /** Ilustrasi panel (onboarding.jsx `OnboardVisual`) = layout `onboarding_panel_N.xml`; kode hanya mengisi teks. */
    private fun renderPanel(panel: FrameLayout) {
        panel.removeAllViews()
        val layout = when (page) { 0 -> R.layout.onboarding_panel_0; 1 -> R.layout.onboarding_panel_1; else -> R.layout.onboarding_panel_2 }
        val v = layoutInflater.inflate(layout, panel, true)
        when (page) {
            0 -> {
                mini(v, R.id.onb_mini_a, R.string.onboarding_v0_a_initials, R.string.onboarding_v0_a)
                mini(v, R.id.onb_mini_b, R.string.onboarding_v0_b_initials, R.string.onboarding_v0_b)
                mini(v, R.id.onb_mini_c, R.string.onboarding_v0_c_initials, R.string.onboarding_v0_c)
            }
            1 -> {
                mini(v, R.id.onb_mini_a, R.string.onboarding_v0_a_initials, R.string.onboarding_v1_a)
                mini(v, R.id.onb_mini_b, R.string.onboarding_v0_b_initials, R.string.onboarding_v1_b)
                mini(v, R.id.onb_mini_c, R.string.onboarding_v0_c_initials, R.string.onboarding_v0_c)
                v.findViewById<View>(R.id.onb_incident).bindIncidentRow(
                    IncidentRowData(CategoryKey.Flood, StatusKey.Active, title = getString(R.string.onboarding_v1_card), subtitle = getString(R.string.onboarding_v1_card_sub), reports = ONBOARDING_REPORTS),
                    null,
                )
            }
            else -> v.findViewById<OfficialBadgeView>(R.id.onb_official_badge).bind(getString(R.string.onboarding_v2_agency))
        }
    }

    companion object {
        private const val KEY_PAGE = "page"
        private const val ONBOARDING_REPORTS = 23

        fun intent(context: Context): Intent = Intent(context, OnboardingActivity::class.java)
    }
}
