package id.sigapri.feature.detail

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.core.widget.NestedScrollView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.appbar.MaterialToolbar
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.data.CommentRules
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.AbuseReason
import id.sigapri.core.model.AuthorType
import id.sigapri.core.model.Category
import id.sigapri.core.model.Comment
import id.sigapri.core.model.ContentTarget
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentDetail
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.MediaKind
import id.sigapri.core.model.MergeFeedbackReason
import id.sigapri.core.model.SensitiveMediaMode
import id.sigapri.core.settings.AppPreferences
import id.sigapri.designsystem.model.SystemNoteKind
import id.sigapri.designsystem.view.CategoryGlyphView
import id.sigapri.designsystem.view.EmptyInlineView
import id.sigapri.designsystem.view.EmptyStateView
import id.sigapri.designsystem.view.IncidentRowData
import id.sigapri.designsystem.view.MediaTileView
import id.sigapri.designsystem.view.OfflineBannerView
import id.sigapri.designsystem.view.ReasonSheetFragment
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.SigapIconView
import id.sigapri.designsystem.view.SigapTextArea
import id.sigapri.designsystem.view.SignalRowView
import id.sigapri.designsystem.view.StatusChipView
import id.sigapri.designsystem.view.SymbolDrawable
import id.sigapri.designsystem.view.applySymbols
import id.sigapri.designsystem.view.bindAiSummary
import id.sigapri.designsystem.view.bindAudit
import id.sigapri.designsystem.view.bindComment
import id.sigapri.designsystem.view.bindGuidance
import id.sigapri.designsystem.view.bindIncidentRow
import id.sigapri.designsystem.view.bindOfficerBar
import id.sigapri.designsystem.view.bindOfficialNotice
import id.sigapri.designsystem.view.bindReportItem
import id.sigapri.designsystem.view.bindSectionHead
import id.sigapri.designsystem.view.bindSystemNote
import id.sigapri.designsystem.view.boldLead
import id.sigapri.designsystem.view.colorRes
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.designsystem.view.sigapSnackbar
import id.sigapri.designsystem.view.startSkeletonPulse
import id.sigapri.feature.officer.SplitSheet
import id.sigapri.feature.officer.StatusSheet
import id.sigapri.ui.categoryText
import id.sigapri.ui.incidentCategoryText
import id.sigapri.ui.key
import id.sigapri.ui.main.Screens
import kotlinx.coroutines.launch
import java.time.Duration
import javax.inject.Inject
import id.sigapri.designsystem.R as DsR

/**
 * Detail kejadian (detail-screen.jsx + states.jsx; padanan `DetailScreen` Compose). Activity yang dibuka dengan Intent
 * berisi id kejadian (MATERI_MTS.md S3 [T1] `putExtra`); data dari [DetailViewModel] (StateFlow, `repeatOnLifecycle`).
 * - Top bar = MaterialToolbar + option menu "Bagikan" (S6 [T1] + errata NoActionBar).
 * - Sheet (gabungan keliru, kategori keliru, penyalahgunaan, ubah status, pisahkan) = BottomSheetDialogFragment;
 *   hasil lewat Fragment Result API (S8 [T2]).
 * - "Tulis Update Resmi" dibuka dengan Activity Result API (S3 [T2] `registerForActivityResult`).
 */
@AndroidEntryPoint
class DetailActivity : AppCompatActivity() {
    @Inject lateinit var prefs: AppPreferences

    private val vm: DetailViewModel by viewModels()
    private var state: DetailUiState? = null
    private var byHelpful = true
    private var anonymous: Boolean? = null
    private var allChanges = false
    private var focusPending = false
    private var revealSensitive = false
    private var navInset = 0
    private lateinit var scroll: NestedScrollView
    private lateinit var composer: SigapTextArea

    private val officialUpdate = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val message = r.data?.getStringExtra(Screens.EXTRA_MESSAGE)
        if (r.resultCode == Activity.RESULT_OK && message != null) {
            toast(message)
            vm.reloadAfterOfficerAction()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detail)
        savedInstanceState?.let {
            byHelpful = it.getBoolean(KEY_SORT, true)
            allChanges = it.getBoolean(KEY_ALL_CHANGES)
            if (it.containsKey(KEY_ANON)) anonymous = it.getBoolean(KEY_ANON)
        }
        focusPending = savedInstanceState == null && intent.getBooleanExtra(EXTRA_FOCUS_COMMENTS, false)
        scroll = findViewById(R.id.detail_scroll)
        composer = findViewById(R.id.detail_comment_input)

        setupBars()
        setupSheets()
        setupComments()
        findViewById<View>(R.id.detail_tip_close).setOnClickListener { vm.dismissTip() }
        findViewById<View>(R.id.detail_not_same).setOnClickListener { openMergeSheet() }
        findViewById<View>(R.id.detail_mismatch).setOnClickListener { openMergeSheet() }
        findViewById<View>(R.id.detail_split).setOnClickListener { openSplitSheet() }
        findViewById<View>(R.id.detail_changes_toggle).setOnClickListener { allChanges = !allChanges; state?.let(::render) }
        findViewById<LinearLayout>(R.id.detail_skeleton).let { l -> (0 until l.childCount).forEach { l.getChildAt(it).startSkeletonPulse() } }

        // Dibuka dari catatan penyesuaian kategori di Laporan Saya: sheet kategori sekali saja.
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_CATEGORY_SHEET, false)) openCategorySheet()

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { prefs.sensitiveMedia.collect { revealSensitive = it == SensitiveMediaMode.SHOW; state?.let(::render) } }
                launch { vm.state.collect { render(it) } }
                launch { vm.messages.collect { m -> toast(m.format(resources)) } }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(KEY_SORT, byHelpful)
        outState.putBoolean(KEY_ALL_CHANGES, allChanges)
        anonymous?.let { outState.putBoolean(KEY_ANON, it) }
    }

    // ---------------- Kerangka: top bar, bilah aksi, inset ----------------

    private fun setupBars() {
        val toolbar = findViewById<MaterialToolbar>(R.id.detail_toolbar)
        toolbar.setSigapNavigation { finish() }
        toolbar.inflateMenu(R.menu.menu_detail)
        toolbar.menu.applySymbols(this, mapOf(R.id.action_share to "share"))
        toolbar.setOnMenuItemClickListener { item ->
            if (item.itemId == R.id.action_share) share()
            true
        }
        val top = findViewById<View>(R.id.detail_top)
        val bar = findViewById<View>(R.id.detail_action_bar)
        val barBottom = bar.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.detail_root)) { _, insets ->
            val sys = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            navInset = maxOf(sys.bottom, ime)
            top.updatePadding(top = sys.top, left = sys.left, right = sys.right)
            bar.updatePadding(bottom = barBottom + sys.bottom)
            bar.isVisible = bar.isVisible && ime == 0
            updateContentPadding()
            insets
        }
        // Isi bergulir di belakang top bar & bilah aksi: padding isi mengikuti tinggi keduanya.
        top.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateContentPadding() }
        bar.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateContentPadding() }
        scroll.setOnScrollChangeListener { _: NestedScrollView, _, y, _, _ ->
            findViewById<View>(R.id.detail_top_divider).visibility = if (y > SCROLLED_PX) View.VISIBLE else View.INVISIBLE
        }
    }

    private fun updateContentPadding() {
        val top = findViewById<View>(R.id.detail_top).height
        val bar = findViewById<View>(R.id.detail_action_bar)
        val bottom = if (bar.isVisible) bar.height else navInset
        scroll.updatePadding(top = top, bottom = bottom)
        findViewById<View>(R.id.detail_error).updatePadding(top = top, bottom = navInset)
        findViewById<View>(R.id.detail_loading).updatePadding(top = top, bottom = navInset)
        findViewById<View>(R.id.detail_split).updateLayoutParams<android.widget.FrameLayout.LayoutParams> {
            bottomMargin = navInset + resources.getDimensionPixelSize(DsR.dimen.sigap_layout_split_button_bottom)
        }
    }

    private fun share() {
        val i = state?.incident ?: return
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${i.title} · ${i.areaShort}")
        runCatching { startActivity(Intent.createChooser(send, null)) }
    }

    private fun toast(text: String) {
        val bar = findViewById<View>(R.id.detail_action_bar)
        findViewById<View>(R.id.detail_root).sigapSnackbar(text, bottomMarginPx = if (bar.isVisible) bar.height else navInset)
    }

    private fun requireLogin() = startActivity(Screens.login(this, Screens.LOGIN_NEXT_BACK))

    // ---------------- Sheet ----------------

    private fun setupSheets() {
        val fm = supportFragmentManager
        fm.setFragmentResultListener(REQ_MERGE, this) { _, r ->
            vm.sendMergeFeedback(MergeFeedbackReason.entries[r.getInt(ReasonSheetFragment.KEY_OPTION)], r.getString(ReasonSheetFragment.KEY_NOTE)?.ifBlank { null })
        }
        fm.setFragmentResultListener(REQ_CATEGORY, this) { _, r ->
            vm.disputeCategory(CATEGORY_ORDER[r.getInt(ReasonSheetFragment.KEY_OPTION)], r.getString(ReasonSheetFragment.KEY_NOTE)?.ifBlank { null })
        }
        fm.setFragmentResultListener(REQ_ABUSE, this) { _, r ->
            val (target, id) = r.getString(ReasonSheetFragment.KEY_TAG).orEmpty().split('|', limit = 2).let { ContentTarget.valueOf(it[0]) to it[1] }
            vm.flag(target, id, ABUSE_ORDER[r.getInt(ReasonSheetFragment.KEY_OPTION)], r.getString(ReasonSheetFragment.KEY_NOTE)?.ifBlank { null })
        }
        fm.setFragmentResultListener(StatusSheet.REQUEST, this) { _, r ->
            vm.changeStatus(IncidentStatus.valueOf(r.getString(StatusSheet.KEY_STATUS)!!), r.getString(StatusSheet.KEY_REASON).orEmpty())
        }
        fm.setFragmentResultListener(SplitSheet.REQUEST, this) { _, r ->
            vm.split(r.getStringArrayList(SplitSheet.KEY_IDS).orEmpty(), r.getString(SplitSheet.KEY_REASON).orEmpty())
        }
    }

    private fun showOnce(tag: String, sheet: androidx.fragment.app.DialogFragment) {
        if (supportFragmentManager.findFragmentByTag(tag) == null) sheet.show(supportFragmentManager, tag)
    }

    private fun openMergeSheet() = showOnce(
        REQ_MERGE,
        ReasonSheetFragment.of(
            REQ_MERGE,
            getString(R.string.sheet_merge_title),
            getString(R.string.sheet_merge_body),
            listOf(R.string.sheet_merge_opt_different, R.string.sheet_merge_opt_far, R.string.sheet_merge_opt_category, R.string.sheet_merge_opt_irrelevant).map(::getString),
            getString(R.string.sheet_merge_placeholder),
            getString(R.string.sheet_feedback_confirm),
        ),
    )

    private fun openCategorySheet() = showOnce(
        REQ_CATEGORY,
        ReasonSheetFragment.of(
            REQ_CATEGORY,
            getString(R.string.sheet_category_title),
            getString(R.string.sheet_category_body),
            CATEGORY_ORDER.map { categoryText(it) },
            getString(R.string.sheet_category_placeholder),
            getString(R.string.sheet_feedback_confirm),
        ),
    )

    private fun openAbuseSheet(target: ContentTarget, id: String) = showOnce(
        REQ_ABUSE,
        ReasonSheetFragment.of(
            REQ_ABUSE,
            getString(R.string.sheet_abuse_title),
            getString(R.string.sheet_abuse_body),
            listOf(R.string.sheet_abuse_opt_misleading, R.string.sheet_abuse_opt_spam, R.string.sheet_abuse_opt_victim, R.string.sheet_abuse_opt_abusive).map(::getString),
            getString(R.string.sheet_abuse_placeholder),
            getString(R.string.sheet_abuse_confirm),
            tag = "${target.name}|$id",
        ),
    )

    private fun openStatusSheet() {
        val i = state?.incident ?: return
        showOnce(StatusSheet.TAG, StatusSheet.of(i.status, i.canonicalCategory.key, i.title))
    }

    private fun openSplitSheet() = showOnce(SplitSheet.TAG, SplitSheet.of(this, state?.detail?.reports.orEmpty()))

    // ---------------- Komentar ----------------

    private fun setupComments() {
        findViewById<View>(R.id.detail_sort_helpful).setOnClickListener { byHelpful = true; state?.let(::render) }
        findViewById<View>(R.id.detail_sort_newest).setOnClickListener { byHelpful = false; state?.let(::render) }
        findViewById<View>(R.id.detail_comment_anon).setOnClickListener {
            val s = state ?: return@setOnClickListener
            if (s.myName == null) return@setOnClickListener
            anonymous = !(anonymous ?: s.anonDefault)
            render(s)
        }
        composer.doAfterTextChanged { state?.let(::renderComposer) }
        findViewById<View>(R.id.detail_comment_send).setOnClickListener {
            val s = state ?: return@setOnClickListener
            if (!s.signedIn) { requireLogin(); return@setOnClickListener }
            val body = composer.text.trim()
            lifecycleScope.launch { if (vm.postComment(body, anonymous ?: s.anonDefault)) composer.text = "" }
        }
    }

    private fun renderComposer(s: DetailUiState) {
        val draft = composer.text
        val issue = CommentRules.issueOf(draft)
        val problem = when {
            issue == CommentRules.Issue.LINK -> getString(R.string.detail_comment_link)
            issue == CommentRules.Issue.PHONE -> getString(R.string.detail_comment_phone)
            s.myRecentComments >= CommentRules.MAX_PER_HOUR -> getString(R.string.detail_comment_rate)
            else -> null
        }
        findViewById<View>(R.id.detail_comment_problem).isVisible = problem != null
        findViewById<TextView>(R.id.detail_comment_problem_text).text = problem
        val anon = anonymous ?: s.anonDefault
        findViewById<SigapIconView>(R.id.detail_comment_anon_icon).icon = if (anon) "visibility_off" else "person"
        findViewById<TextView>(R.id.detail_comment_anon_text).text =
            if (anon || s.myName == null) getString(R.string.detail_comment_as_anon) else getString(R.string.detail_comment_as, s.myName)
        findViewById<View>(R.id.detail_comment_anon).apply {
            isEnabled = s.myName != null
            // ViewCompat: View.stateDescription baru ada di API 30 (minSdk 29 — crash di Android 10).
            ViewCompat.setStateDescription(this, getString(if (anon) R.string.detail_comment_as_anon else R.string.detail_comment_send))
        }
        composer.isEnabled = s.online
        findViewById<View>(R.id.detail_comment_send).isEnabled = s.online && CommentRules.canPost(draft, s.myRecentComments)
    }

    // ---------------- Render ----------------

    private fun render(s: DetailUiState) {
        state = s
        val ready = s.phase == DetailPhase.Ready
        scroll.isVisible = ready
        findViewById<View>(R.id.detail_loading).isVisible = s.phase == DetailPhase.Loading
        findViewById<View>(R.id.detail_error).isVisible = s.phase == DetailPhase.Error
        findViewById<MaterialToolbar>(R.id.detail_toolbar).menu.findItem(R.id.action_share)?.isVisible = ready
        findViewById<View>(R.id.detail_officer_bar).apply {
            isVisible = s.officer != null
            s.officer?.let { bindOfficerBar(it.agency, SigapFormat.shortName(it.officerName)) }
        }
        findViewById<OfflineBannerView>(R.id.detail_offline).apply {
            isVisible = !s.online && ready
            if (isVisible) bind(s.lastSync?.let(SigapFormat::clock) ?: "–")
        }
        when (s.phase) {
            DetailPhase.Error -> renderError(s)
            DetailPhase.Ready -> renderContent(s, s.incident!!, s.detail!!)
            DetailPhase.Loading -> Unit
        }
        renderActionBar(s)
        findViewById<View>(R.id.detail_split).isVisible = s.canChangeStatus && ready && s.detail?.reports?.isNotEmpty() == true
    }

    private fun renderError(s: DetailUiState) {
        val sep = getString(DsR.string.sigap_meta_separator)
        findViewById<EmptyStateView>(R.id.detail_error_state).bind(
            title = getString(R.string.detail_error_title),
            error = true,
            body = getString(R.string.detail_error_body),
            primaryLabel = getString(if (s.loading) R.string.retry_running else DsR.string.sigap_retry),
            onPrimary = vm::retry,
            secondaryLabel = getString(R.string.detail_error_back),
            onSecondary = { finish() },
        )
        val i = s.incident
        findViewById<View>(R.id.detail_error_saved).isVisible = i != null
        findViewById<View>(R.id.detail_error_card).isVisible = i != null
        if (i != null) {
            findViewById<TextView>(R.id.detail_error_saved).text = getString(R.string.detail_error_saved, s.lastSync?.let(SigapFormat::clock) ?: "–")
            val card = findViewById<android.widget.FrameLayout>(R.id.detail_error_card)
            val row = card.getChildAt(0) ?: LayoutInflater.from(this).inflate(DsR.layout.sigap_item_incident_row, card, true).let { card.getChildAt(0) }
            row.bindIncidentRow(
                IncidentRowData(
                    category = i.canonicalCategory.key,
                    status = i.status.key,
                    statusMeta = null,
                    title = categoryText(i.canonicalCategory) + sep + i.street,
                    subtitle = listOfNotNull(i.areaShort, s.distanceM?.let(SigapFormat::distance)).joinToString(sep),
                    reports = i.reportCount,
                    official = i.primaryAgency,
                ),
                null,
            )
        }
    }

    private fun renderContent(s: DetailUiState, incident: Incident, detail: IncidentDetail) {
        val now = s.now
        val sep = getString(DsR.string.sigap_meta_separator)

        // Digabung & penyesuaian kategori.
        findViewById<View>(R.id.detail_merged).isVisible = detail.mergedFrom != null
        detail.mergedFrom?.let { from ->
            findViewById<TextView>(R.id.detail_merged_text).text = boldLead(getString(R.string.detail_merged_into, from.title), getString(R.string.detail_merged_rest))
        }
        findViewById<View>(R.id.detail_adjustment).apply {
            isVisible = s.adjustment != null
            s.adjustment?.let { a ->
                bindSystemNote(a.title, SystemNoteKind.Adjustment, a.body, a.at?.let(SigapFormat::clock), getString(R.string.adjust_dispute)) { openCategorySheet() }
            }
        }

        // Kepala.
        val cat = incident.canonicalCategory.key
        findViewById<CategoryGlyphView>(R.id.detail_glyph).bind(cat, incident.status.key)
        findViewById<TextView>(R.id.detail_category).apply {
            text = incidentCategoryText(incident)
            setTextColor(sigapColor(cat.colorRes.ink))
        }
        findViewById<StatusChipView>(R.id.detail_status).bind(incident.status.key)
        findViewById<TextView>(R.id.detail_headline).text = incident.title
        findViewById<TextView>(R.id.detail_area).text = incident.areaLong ?: incident.areaShort
        findViewById<TextView>(R.id.detail_time).text = SigapFormat.incidentTime(incident.startedAt, incident.lastReportAt, incident.reportCount, now)

        // Imbauan instansi (tidak pernah dari AI).
        findViewById<View>(R.id.detail_guidance).apply {
            isVisible = detail.guidance != null
            detail.guidance?.let { g -> bindGuidance(g.text, "Imbauan ${g.agency}$sep${SigapFormat.clock(g.issuedAt)}") }
        }

        // Sinyal warga.
        findViewById<SignalRowView>(R.id.detail_signal_reports).bind(
            "description", getString(R.string.detail_reports_strong, incident.reportCount), getString(R.string.detail_reports_rest),
        )
        findViewById<SignalRowView>(R.id.detail_signal_confirm).apply {
            if (incident.corroborationCount > 0) {
                bind("groups", getString(R.string.detail_confirm_strong, incident.corroborationCount), getString(R.string.detail_confirm_rest))
            } else {
                bind("groups", getString(R.string.detail_confirm_none_strong), getString(R.string.detail_confirm_none_rest))
            }
        }
        findViewById<View>(R.id.detail_inconsistency).apply {
            isVisible = incident.inconsistency != null
            incident.inconsistency?.let { inc ->
                bindSystemNote(
                    inc.title, SystemNoteKind.Inconsistency, inc.body, SigapFormat.clock(inc.detectedAt),
                    actionLabel = if (s.officer != null) getString(R.string.officer_review) else null,
                    onAction = if (s.officer != null) ({ openSplitSheet() }) else null,
                )
            }
        }
        findViewById<View>(R.id.detail_tip).isVisible = s.tipVisible
        findViewById<TextView>(R.id.detail_tip_text).text = boldLead(getString(R.string.detail_tip_strong), getString(R.string.detail_tip_rest))

        // Informasi resmi.
        val official = findViewById<LinearLayout>(R.id.detail_official)
        findViewById<View>(R.id.detail_official_head).bindSectionHead(getString(R.string.detail_official))
        while (official.childCount > 2) official.removeViewAt(2)
        findViewById<EmptyInlineView>(R.id.detail_official_empty).apply {
            isVisible = detail.officialUpdates.isEmpty()
            bind("account_balance", getString(R.string.detail_official_empty_title), getString(R.string.detail_official_empty_body))
        }
        detail.officialUpdates.forEach { o ->
            val v = LayoutInflater.from(this).inflate(DsR.layout.sigap_view_official_notice, official, false)
            v.bindOfficialNotice(o.agency, o.body, SigapFormat.clock(o.publishedAt), o.title, o.sourceUrl?.let { url -> { openUrl(url) } })
            official.addView(v)
        }

        // Ringkasan AI (selalu berlabel + "bisa keliru").
        val ai = detail.aiSummary ?: incident.aiSummary
        findViewById<View>(R.id.detail_ai).apply {
            isVisible = ai != null
            ai?.let { bindAiSummary(it.summary, SigapFormat.ageLong(it.generatedAt, now), getString(R.string.detail_ai_basis, it.basisReportCount)) }
        }
        findViewById<EmptyInlineView>(R.id.detail_ai_empty).apply {
            isVisible = ai == null
            bind("auto_awesome", getString(R.string.detail_ai_empty_title), getString(R.string.detail_ai_empty_body))
        }

        // Media.
        findViewById<View>(R.id.detail_media_head).bindSectionHead(
            getString(R.string.detail_media),
            incident.mediaCount.takeIf { it > 0 }?.let { getString(R.string.detail_media_aside, it) },
        )
        findViewById<View>(R.id.detail_media_scroll).isVisible = detail.media.isNotEmpty()
        findViewById<EmptyInlineView>(R.id.detail_media_empty).apply {
            isVisible = detail.media.isEmpty()
            bind("image", getString(R.string.detail_media_empty), null)
        }
        val mediaList = findViewById<LinearLayout>(R.id.detail_media_list)
        mediaList.removeAllViews()
        val tile = (120 * resources.displayMetrics.density).toInt()
        detail.media.forEachIndexed { i, m ->
            mediaList.addView(
                MediaTileView(this).apply {
                    bind(m.kind == MediaKind.VIDEO, m.sensitive, m.capturedAt?.let(SigapFormat::clock), revealSensitive) {
                        startActivity(Screens.viewer(this@DetailActivity, incident.id, i))
                    }
                },
                LinearLayout.LayoutParams(tile, tile),
            )
        }

        // Laporan warga.
        findViewById<View>(R.id.detail_reports_head).bindSectionHead(getString(R.string.detail_reports), getString(R.string.detail_reports_aside, incident.reportCount))
        val reports = findViewById<LinearLayout>(R.id.detail_reports)
        reports.removeAllViews()
        detail.reports.forEachIndexed { i, r ->
            if (i > 0) reports.addView(hairline(DsR.dimen.sigap_layout_report_divider_inset))
            val late = Duration.between(r.reportedAt, r.receivedAt) >= LATE_SEND
            val v = LayoutInflater.from(this).inflate(DsR.layout.sigap_item_report, reports, false)
            v.bindReportItem(
                name = r.displayName,
                text = r.text,
                reportedAt = SigapFormat.clock(r.reportedAt),
                distance = r.distanceM?.let { getString(R.string.detail_distance_from, SigapFormat.distance(it.toDouble())) },
                sentAt = if (late) SigapFormat.clock(r.receivedAt) else null,
                media = r.photoCount.takeIf { it > 0 }?.let { getString(R.string.detail_photos_count, it) },
                onReport = { openAbuseSheet(ContentTarget.REPORT, r.id) },
            )
            reports.addView(v)
        }

        // Komentar.
        findViewById<View>(R.id.detail_comments).isVisible = s.commentsEnabled
        if (s.commentsEnabled) renderComments(s, incident, detail)

        // Riwayat perubahan.
        findViewById<View>(R.id.detail_changes).isVisible = detail.changes.isNotEmpty()
        if (detail.changes.isNotEmpty()) {
            findViewById<View>(R.id.detail_changes_head).bindSectionHead(getString(R.string.detail_changes), getString(R.string.detail_changes_aside, detail.changes.size))
            val list = if (allChanges) detail.changes else detail.changes.take(2)
            val box = findViewById<LinearLayout>(R.id.detail_change_list)
            box.removeAllViews()
            list.forEachIndexed { i, ch ->
                val v = LayoutInflater.from(this).inflate(DsR.layout.sigap_item_audit, box, false)
                v.bindAudit(ch.actorDisplay, ch.action, ch.kind.key, ch.official, ch.reason, SigapFormat.clock(ch.occurredAt), i == list.lastIndex)
                box.addView(v)
            }
            findViewById<SigapButton>(R.id.detail_changes_toggle).apply {
                isVisible = detail.changes.size > 2
                text = if (allChanges) getString(R.string.detail_changes_hide) else getString(R.string.detail_changes_all, detail.changes.size)
                setSymbol(if (allChanges) "expand_less" else "expand_more", trailing = true)
            }
        }
        findViewById<View>(R.id.detail_mismatch).isVisible = detail.mergedFrom == null && s.officer == null

        // Dibuka dari tombol Komentar (Feed): gulir ke Komentar, 12dp di bawah tepi atas.
        if (focusPending && s.commentsEnabled) {
            focusPending = false
            val target = findViewById<View>(R.id.detail_comments)
            scroll.post { scroll.scrollTo(0, (target.top - resources.getDimensionPixelSize(DsR.dimen.sigap_space_3)).coerceAtLeast(0)) }
        }
    }

    private fun renderComments(s: DetailUiState, incident: Incident, detail: IncidentDetail) {
        findViewById<View>(R.id.detail_comments_head).bindSectionHead(getString(R.string.detail_comments), getString(R.string.detail_comments_aside, detail.comments.size))
        findViewById<View>(R.id.detail_sort_helpful).isSelected = byHelpful
        findViewById<View>(R.id.detail_sort_newest).isSelected = !byHelpful
        val helpfulOf = { cm: Comment -> cm.helpfulCount + (if (s.pending.helpful[cm.id] == true && cm.id !in detail.viewer.helpfulComments) 1 else 0) }
        val ordered = if (byHelpful) detail.comments.sortedByDescending(helpfulOf) else detail.comments.sortedByDescending { it.createdAt }
        // Komentar instansi selalu di atas.
        val sorted = ordered.filter { it.authorType == AuthorType.AGENCY } + ordered.filter { it.authorType != AuthorType.AGENCY }
        val box = findViewById<LinearLayout>(R.id.detail_comment_list)
        box.removeAllViews()
        sorted.forEachIndexed { i, cm ->
            if (i > 0) box.addView(hairline(DsR.dimen.sigap_layout_comment_divider_inset))
            val helpful = s.helpful(cm.id)
            val v = LayoutInflater.from(this).inflate(DsR.layout.sigap_item_comment, box, false)
            v.bindComment(
                text = cm.text,
                time = SigapFormat.clock(cm.createdAt),
                name = cm.displayName,
                agency = cm.agency,
                distance = cm.authorDistanceM?.let { getString(R.string.detail_distance_from, SigapFormat.distance(it.toDouble())) },
                helpfulCount = helpfulOf(cm),
                helpful = helpful,
                onHelpful = if (s.online) ({ vm.setHelpful(cm.id, !helpful) }) else null,
                onReport = { openAbuseSheet(ContentTarget.COMMENT, cm.id) },
            )
            box.addView(v)
        }
        findViewById<View>(R.id.detail_comments_closed).apply {
            isVisible = !incident.commentsOpen
            if (!incident.commentsOpen) bindSystemNote(getString(R.string.detail_comments_closed_title), SystemNoteKind.Moderation, getString(R.string.detail_comments_closed_body))
        }
        findViewById<View>(R.id.detail_composer).isVisible = incident.commentsOpen
        renderComposer(s)
    }

    private fun hairline(insetRes: Int): View = View(this).apply {
        setBackgroundColor(sigapColor(DsR.color.sigap_line))
        layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, resources.getDimensionPixelSize(DsR.dimen.sigap_layout_hairline)).apply {
            marginStart = resources.getDimensionPixelSize(insetRes)
        }
    }

    private fun openUrl(url: String) = runCatching { startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }

    /** Bilah aksi: "Saya melihat ini" hanya dalam radius 500 m; di luar radius berganti "Ikuti". Petugas: status + update. */
    private fun renderActionBar(s: DetailUiState) {
        val bar = findViewById<View>(R.id.detail_action_bar)
        val ready = s.phase == DetailPhase.Ready
        bar.isVisible = ready
        if (!ready) return
        val note = findViewById<TextView>(R.id.detail_action_note)
        val full = findViewById<SigapButton>(R.id.detail_follow_full)
        val row = findViewById<View>(R.id.detail_action_row)
        val secondary = findViewById<SigapButton>(R.id.detail_action_secondary)
        val primary = findViewById<SigapButton>(R.id.detail_action_primary)
        val officer = s.officer
        val incident = s.incident ?: return
        if (officer != null) {
            note.isVisible = true
            note.text = when {
                s.canChangeStatus -> getString(R.string.officer_note_scope, officer.agency)
                !officer.inScope(incident) -> getString(R.string.officer_note_out, incidentCategoryText(incident), officer.agency)
                else -> getString(R.string.officer_note_out_region, incident.areaLong?.substringAfterLast(',')?.trim() ?: incident.areaShort, officer.agency)
            }
            note.setNoteIcon("shield_person")
            full.isVisible = false
            row.isVisible = true
            secondary.apply {
                text = getString(R.string.officer_change_status)
                setSymbol(null)
                setVariant(SigapButton.Variant.Secondary)
                isEnabled = s.online && s.canChangeStatus
                setOnClickListener { openStatusSheet() }
            }
            primary.apply {
                text = getString(R.string.officer_write_update)
                setSymbol("edit_note")
                setVariant(SigapButton.Variant.Primary)
                isEnabled = s.online
                setOnClickListener { officialUpdate.launch(Screens.officialUpdate(this@DetailActivity, incident.id)) }
            }
            return
        }
        val dist = s.distanceM?.let(SigapFormat::distance)
        note.isVisible = dist != null
        if (dist != null) {
            note.text = getString(if (s.inside) R.string.detail_distance_inside else R.string.detail_distance_outside, dist)
            note.setNoteIcon("near_me")
        }
        val following = s.following
        val onFollow = { vm.setFollowing(!following) }
        if (!s.inside) {
            full.isVisible = true
            row.isVisible = false
            full.apply {
                text = getString(if (following) R.string.detail_following_outside else R.string.detail_follow)
                setSymbol(if (following) "notifications_active" else "notifications")
                setVariant(if (following) SigapButton.Variant.Tonal else SigapButton.Variant.Primary)
                isEnabled = s.online
                setOnClickListener { onFollow() }
            }
        } else {
            full.isVisible = false
            row.isVisible = true
            val confirmed = s.corroborated
            secondary.apply {
                text = getString(if (following) R.string.detail_following else R.string.detail_follow)
                setSymbol(if (following) "notifications_active" else "notifications")
                setVariant(if (following) SigapButton.Variant.Tonal else SigapButton.Variant.Secondary)
                isEnabled = s.online
                setOnClickListener { onFollow() }
            }
            primary.apply {
                text = getString(if (confirmed) R.string.detail_confirmed else R.string.detail_confirm)
                setSymbol(if (confirmed) "check" else "visibility")
                setVariant(if (confirmed) SigapButton.Variant.Tonal else SigapButton.Variant.Primary)
                isEnabled = s.online
                setOnClickListener { if (s.signedIn) vm.setCorroborated(!confirmed) else requireLogin() }
            }
        }
    }

    private fun TextView.setNoteIcon(symbol: String) = setCompoundDrawablesRelativeWithIntrinsicBounds(
        SymbolDrawable(context, symbol, 16f).apply { setTint(sigapColor(DsR.color.sigap_ink_3)) }, null, null, null,
    )

    companion object {
        const val EXTRA_FOCUS_COMMENTS = "focus_comments"
        const val EXTRA_CATEGORY_SHEET = "category_sheet"
        private const val KEY_SORT = "sort"
        private const val KEY_ALL_CHANGES = "all_changes"
        private const val KEY_ANON = "anon"
        private const val REQ_MERGE = "merge"
        private const val REQ_CATEGORY = "category"
        private const val REQ_ABUSE = "abuse"
        private const val SCROLLED_PX = 4

        /** Urutan pilihan sheet kategori (detail-screen.jsx): Banjir, Kebakaran, Jalan tertutup, Longsor, Lainnya. */
        private val CATEGORY_ORDER = listOf(Category.FLOOD, Category.FIRE, Category.ROAD, Category.LANDSLIDE, Category.OTHER)
        private val ABUSE_ORDER = listOf(AbuseReason.MISLEADING, AbuseReason.SPAM, AbuseReason.VICTIM_FACE_OR_CHILD, AbuseReason.ABUSIVE)

        /** Laporan dianggap "terlambat terkirim" bila diterima server ≥ 5 menit setelah dilaporkan → tampil dua waktu. */
        private val LATE_SEND: Duration = Duration.ofMinutes(5)

        fun intent(context: Context, id: String, focusComments: Boolean = false, categorySheet: Boolean = false): Intent =
            Intent(context, DetailActivity::class.java)
                .putExtra(DetailViewModel.ARG_ID, id)
                .putExtra(EXTRA_FOCUS_COMMENTS, focusComments)
                .putExtra(EXTRA_CATEGORY_SHEET, categorySheet)
    }
}
