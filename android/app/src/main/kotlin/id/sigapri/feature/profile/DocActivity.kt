package id.sigapri.feature.profile

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.widget.NestedScrollView
import com.google.android.material.appbar.MaterialToolbar
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.content.AppContent
import id.sigapri.content.DocItem
import id.sigapri.core.model.IncidentStatus
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.view.MapPinView
import id.sigapri.designsystem.view.OfficialBadgeView
import id.sigapri.designsystem.view.SigapIconView
import id.sigapri.designsystem.view.SymbolDrawable
import id.sigapri.designsystem.view.StatusChipView
import id.sigapri.designsystem.view.bindGuidance
import id.sigapri.designsystem.view.fillAccordion
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.ui.key
import id.sigapri.ui.main.Screens
import id.sigapri.ui.padSystemBars
import javax.inject.Inject
import id.sigapri.designsystem.R as DsR

/**
 * Dokumen statis (docs.jsx `HelpScreen`, rules.jsx `RulesScreen` & `PrivacyScreen`; padanan DocScreens.kt Compose).
 * Satu Activity, jenis dokumen dari Intent extra [EXTRA_KIND] (S3 [T1]); isi dari `assets/content/` (JSON) ([AppContent]).
 */
@AndroidEntryPoint
class DocActivity : AppCompatActivity() {
    @Inject lateinit var content: AppContent

    enum class Kind { Help, Rules, Privacy }

    private lateinit var box: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_doc)
        findViewById<View>(R.id.doc_root).padSystemBars()
        val kind = Kind.valueOf(intent.getStringExtra(EXTRA_KIND) ?: Kind.Help.name)
        val toolbar = findViewById<MaterialToolbar>(R.id.doc_toolbar)
        toolbar.setSigapNavigation { finish() }
        toolbar.setTitle(
            when (kind) {
                Kind.Help -> R.string.help_title
                Kind.Rules -> R.string.rules_title
                Kind.Privacy -> R.string.privacy_policy_title
            },
        )
        findViewById<NestedScrollView>(R.id.doc_scroll).setOnScrollChangeListener { _: NestedScrollView, _, y, _, _ ->
            findViewById<View>(R.id.doc_divider).visibility = if (y > 0) View.VISIBLE else View.INVISIBLE
        }
        box = findViewById(R.id.doc_content)
        // Kerangka tiap dokumen = layout XML (doc_help / doc_rules / doc_privacy); butir berulang = item_*.xml.
        when (kind) {
            Kind.Help -> { layoutInflater.inflate(R.layout.doc_help, box, true); help() }
            Kind.Rules -> { layoutInflater.inflate(R.layout.doc_rules, box, true); rules() }
            Kind.Privacy -> { layoutInflater.inflate(R.layout.doc_privacy, box, true); privacy() }
        }
    }

    /** Tambah satu baris dari layout [layout] ke [parent] lalu isi lewat [bind]. */
    private inline fun row(parent: Int, layout: Int, bind: View.() -> Unit) {
        val list = findViewById<LinearLayout>(parent)
        list.addView(layoutInflater.inflate(layout, list, false).apply(bind))
    }

    /** Butir berikon (`sigap_item_doc_point.xml`). */
    private fun points(parent: Int, items: List<DocItem>) = items.forEach { p ->
        row(parent, DsR.layout.sigap_item_doc_point) {
            findViewById<SigapIconView>(DsR.id.sigap_doc_icon).icon = p.icon
            findViewById<TextView>(DsR.id.sigap_doc_title).text = p.title
            findViewById<TextView>(DsR.id.sigap_doc_body).text = p.body
        }
    }

    private fun note(id: Int, text: CharSequence, icon: String) = findViewById<View>(id).apply {
        findViewById<SigapIconView>(R.id.note_icon).icon = icon
        findViewById<TextView>(R.id.note_text).text = text
    }

    private fun help() {
        val c = content.help
        findViewById<TextView>(R.id.help_intro).text = c.intro
        points(R.id.help_flow, c.flow)
        c.statuses.forEach { s ->
            row(R.id.help_statuses, R.layout.item_doc_status) {
                findViewById<MapPinView>(R.id.status_pin).bind(CategoryKey.Flood, s.key.key, if (s.key == IncidentStatus.ACTIVE) HELP_PIN_COUNT else null, null)
                findViewById<StatusChipView>(R.id.status_chip).bind(s.key.key)
                findViewById<TextView>(R.id.status_body).text = s.body
            }
        }
        findViewById<OfficialBadgeView>(R.id.help_source_official_badge).bind(getString(R.string.onboarding_v2_agency))
        c.sources.forEach { s ->
            val (title, body) = when (s.kind) {
                "official" -> R.id.help_source_official_title to R.id.help_source_official_body
                "ai" -> R.id.help_source_ai_title to R.id.help_source_ai_body
                else -> R.id.help_source_citizen_title to R.id.help_source_citizen_body
            }
            findViewById<TextView>(title).text = s.title
            findViewById<TextView>(body).text = s.body
        }
        findViewById<View>(R.id.help_guidance_example).bindGuidance(getString(R.string.help_guidance_example), getString(R.string.help_guidance_source))
        findViewById<LinearLayout>(R.id.help_faq).fillAccordion(c.faq.map { it.q to it.a })
        note(R.id.help_note, getString(R.string.help_112), "call")
        findViewById<View>(R.id.help_next).setOnClickListener { startActivity(Screens.rules(this)) }
    }

    private fun rules() {
        val c = content.rules
        findViewById<TextView>(R.id.rules_intro).text = c.intro
        points(R.id.rules_dos, c.dos)
        c.donts.forEach { d ->
            row(R.id.rules_donts, R.layout.item_doc_dont) {
                findViewById<TextView>(R.id.dont_title).text = d.title
                findViewById<TextView>(R.id.dont_body).text = d.body
            }
        }
        points(R.id.rules_enforcement, c.enforcement)
        note(R.id.rules_note, getString(R.string.rules_honest), "balance")
        findViewById<View>(R.id.rules_next).setOnClickListener { startActivity(Screens.privacyPolicy(this)) }
    }

    private fun privacy() {
        val c = content.privacy
        findViewById<TextView>(R.id.privacy_updated).text = c.updated
        points(R.id.privacy_summary, c.summary)
        val eye = SymbolDrawable(this, "visibility", 16f).apply { setTint(sigapColor(DsR.color.sigap_ink_3)) }
        c.collected.forEach { item ->
            row(R.id.privacy_collected, R.layout.item_doc_collected) {
                findViewById<TextView>(R.id.collected_title).text = item.title
                findViewById<TextView>(R.id.collected_why).text = item.why
                findViewById<TextView>(R.id.collected_shown).apply {
                    text = item.shown
                    setCompoundDrawablesRelativeWithIntrinsicBounds(eye, null, null, null)
                }
            }
        }
        c.retention.forEach { r ->
            row(R.id.privacy_retention, R.layout.item_doc_retention) {
                findViewById<TextView>(R.id.retention_label).text = r.label
                findViewById<TextView>(R.id.retention_value).text = r.value
            }
        }
        c.rights.forEach { r ->
            row(R.id.privacy_rights, R.layout.item_doc_right) {
                findViewById<SigapIconView>(R.id.right_icon).icon = r.icon
                findViewById<TextView>(R.id.right_label).text = r.label
                setOnClickListener { sendPrivacyRequest(this@DocActivity, r.label) }
            }
        }
        note(R.id.privacy_note, c.note, "gavel")
        findViewById<View>(R.id.privacy_next).setOnClickListener { startActivity(Screens.help(this)) }
    }

    companion object {
        const val EXTRA_KIND = "kind"
        private const val HELP_PIN_COUNT = 23

        fun intent(context: Context, kind: Kind): Intent = Intent(context, DocActivity::class.java).putExtra(EXTRA_KIND, kind.name)
    }
}
