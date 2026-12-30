package id.sigapri.feature.detail

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.net.toUri
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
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
import id.sigapri.core.settings.FeatureFlags
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.model.SystemNoteKind
import id.sigapri.designsystem.view.sigapHapticConfirm
import id.sigapri.designsystem.view.CategoryGlyphView
import id.sigapri.designsystem.view.EmptyInlineView
import id.sigapri.designsystem.view.EmptyStateView
import id.sigapri.designsystem.view.HomeToggleView
import id.sigapri.designsystem.view.IncidentRowData
import id.sigapri.designsystem.view.MediaTileView
import id.sigapri.designsystem.view.OfflineBannerView
import id.sigapri.designsystem.view.ProfileRowView
import id.sigapri.designsystem.view.ReasonSheetFragment
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.SigapIconView
import id.sigapri.designsystem.view.SigapTextArea
import id.sigapri.designsystem.view.StatCardView
import id.sigapri.designsystem.view.StatusChipView
import id.sigapri.designsystem.view.SymbolDrawable
import id.sigapri.designsystem.view.applySymbols
import id.sigapri.designsystem.view.bindAiSummary
import id.sigapri.designsystem.view.bindComment
import id.sigapri.designsystem.view.bindGuidance
import id.sigapri.designsystem.view.bindIncidentRow
import id.sigapri.designsystem.view.bindOfficerBar
import id.sigapri.designsystem.view.bindOfficialNotice
import id.sigapri.designsystem.view.bindSectionHead
import id.sigapri.designsystem.view.bindSystemNote
import id.sigapri.designsystem.view.boldLead
import id.sigapri.designsystem.view.colorRes
import id.sigapri.designsystem.view.setSigapNavigation
import id.sigapri.designsystem.view.roundedBg
import id.sigapri.designsystem.view.sigapColor
import id.sigapri.designsystem.view.sigapSnackbar
import id.sigapri.designsystem.view.startSkeletonPulse
import id.sigapri.feature.officer.SplitSheet
import id.sigapri.feature.officer.StatusSheet
import id.sigapri.ui.showImage
import id.sigapri.ui.categoryText
import id.sigapri.ui.incidentCategoryText
import id.sigapri.ui.key
import id.sigapri.ui.main.Screens
import kotlinx.coroutines.launch
import javax.inject.Inject
import id.sigapri.designsystem.R as DsR

/**
 * Detail kejadian (detail-screen.jsx + states.jsx), versi ringkas Keputusan #32. Activity yang dibuka dengan Intent
 * berisi id kejadian (MATERI_MTS.md S3 [T1] `putExtra`); data dari [DetailViewModel] (StateFlow, `repeatOnLifecycle`).
 * - Kepala (kategori, status, judul, lokasi · jarak · waktu, imbauan) lalu pengalih Informasi | Komentar. Saat digulir,
 *   pengalih menempel di bawah top bar dan top bar menampilkan judul + status · jarak.
 * - Top bar = MaterialToolbar + option menu: Bagikan, "Ada laporan yang tidak cocok?", "Cara SIGAP RI bekerja"
 *   (S6 [T1] + errata NoActionBar).
 * - Sheet (gabungan keliru, kategori keliru, penyalahgunaan, ubah status, pisahkan, daftar laporan/riwayat)
 *   = BottomSheetDialogFragment; hasil lewat Fragment Result API (S8 [T2]).
 * - "Tulis Update Resmi" dibuka dengan Activity Result API (S3 [T2] `registerForActivityResult`).
 */
@AndroidEntryPoint
class DetailActivity : AppCompatActivity() {
    @Inject lateinit var prefs: AppPreferences
    @Inject lateinit var flags: FeatureFlags

    private enum class Tab { Info, Comments }

    private val vm: DetailViewModel by viewModels()
    private var state: DetailUiState? = null
    private var tab = Tab.Info
    private var byHelpful = true
    private var anonymous: Boolean? = null
    private var officialExpanded = false
    private var aiExpanded = false
    private var revealSensitive = false
    private var compactTitle = false
    private var navInset = 0
    private lateinit var scroll: NestedScrollView
    private lateinit var composer: SigapTextArea
    private lateinit var tabs: HomeToggleView
    private lateinit var stickyTabs: HomeToggleView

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
            officialExpanded = it.getBoolean(KEY_OFFICIAL)
            aiExpanded = it.getBoolean(KEY_AI)
            tab = Tab.entries[it.getInt(KEY_TAB, Tab.Info.ordinal)]
            if (it.containsKey(KEY_ANON)) anonymous = it.getBoolean(KEY_ANON)
        }
        // Dibuka dari tombol Komentar (Feed / tautan): langsung di tab Komentar.
        if (savedInstanceState == null && intent.getBooleanExtra(EXTRA_FOCUS_COMMENTS, false)) tab = Tab.Comments
        scroll = findViewById(R.id.detail_scroll)
        composer = findViewById(R.id.detail_comment_input)
        tabs = findViewById(R.id.detail_tabs)
        stickyTabs = findViewById(R.id.detail_tabs_sticky)
        // Penulis menempel di bawah: tumbuh sampai 4 baris lalu bergulir di dalam field.
        composer.editText.maxLines = COMPOSER_MAX_LINES
        composer.maxLength = CommentRules.MAX_LENGTH
        composer.counterThreshold = COUNTER_FROM

        setupBars()
        setupTabs()
        setupSheets()
        setupComments()
        findViewById<View>(R.id.detail_not_same).apply { isVisible = flags.fullBackend; setOnClickListener { openMergeSheet() } }
        findViewById<View>(R.id.detail_official_more).setOnClickListener { officialExpanded = !officialExpanded; state?.let(::render) }
        findViewById<View>(R.id.detail_ai).setOnClickListener { v ->
            if (v.findViewById<View>(DsR.id.sigap_ai_more).isVisible) { aiExpanded = !aiExpanded; state?.let(::render) }
        }
        findViewById<View>(R.id.detail_row_reports).setOnClickListener { openList(DetailListSheet.Kind.Reports) }
        findViewById<View>(R.id.detail_row_changes).setOnClickListener { openList(DetailListSheet.Kind.Changes) }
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
        outState.putBoolean(KEY_OFFICIAL, officialExpanded)
        outState.putBoolean(KEY_AI, aiExpanded)
        outState.putInt(KEY_TAB, tab.ordinal)
        anonymous?.let { outState.putBoolean(KEY_ANON, it) }
    }

    // ---------------- Kerangka: top bar, pengalih, bilah bawah, inset ----------------

    private fun setupBars() {
        val toolbar = findViewById<MaterialToolbar>(R.id.detail_toolbar)
        toolbar.setSigapNavigation { finish() }
        toolbar.inflateMenu(R.menu.menu_detail)
        toolbar.menu.applySymbols(this, mapOf(R.id.action_share to "share"))
        toolbar.overflowIcon = SymbolDrawable(this, "more_vert")
        toolbar.setSubtitleTextAppearance(this, DsR.style.TextAppearance_Sigap_BodyS)
        toolbar.setSubtitleTextColor(sigapColor(DsR.color.sigap_ink_2))
        toolbar.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                R.id.action_share -> share()
                R.id.action_mismatch -> openMergeSheet()
                R.id.action_split -> openSplitSheet()
                R.id.action_guide -> startActivity(Screens.help(this))
            }
            true
        }
        val top = findViewById<View>(R.id.detail_top)
        val bar = findViewById<View>(R.id.detail_action_bar)
        val composerBar = findViewById<View>(R.id.detail_composer_bar)
        val barBottom = bar.paddingBottom
        val composerBottom = composerBar.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.detail_root)) { _, insets ->
            val sys = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            val ime = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            navInset = maxOf(sys.bottom, ime)
            top.updatePadding(top = sys.top, left = sys.left, right = sys.right)
            bar.updatePadding(bottom = barBottom + sys.bottom)
            // Penulis komentar naik di atas keyboard (adjustResize + edge-to-edge: lewat inset IME).
            composerBar.updatePadding(bottom = composerBottom + navInset)
            updateContentPadding()
            insets
        }
        // Isi bergulir di belakang top bar & bilah bawah: padding isi mengikuti tinggi keduanya.
        val relayout = View.OnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> updateContentPadding() }
        top.addOnLayoutChangeListener(relayout)
        bar.addOnLayoutChangeListener(relayout)
        composerBar.addOnLayoutChangeListener(relayout)
        scroll.setOnScrollChangeListener { _: NestedScrollView, _, y, _, _ -> onScrolled(y) }
    }

    private fun setupTabs() {
        listOf(tabs, stickyTabs).forEach { t ->
            t.setOptions("info", getString(R.string.detail_tab_info), "forum", getString(R.string.detail_tab_comments), getString(R.string.detail_tabs))
            t.setFloating(false)
            t.setMode(modeOf(tab))
            t.setOnModeChange { m -> selectTab(if (m == HomeToggleView.Mode.Map) Tab.Info else Tab.Comments) }
        }
    }

    private fun modeOf(t: Tab) = if (t == Tab.Info) HomeToggleView.Mode.Map else HomeToggleView.Mode.Feed

    private fun selectTab(t: Tab) {
        if (t == tab) return
        // Bila pengalih sedang menempel, tab baru dibuka dari posisi pengalih (kepala tetap tergulir keluar).
        val anchor = tabs.top
        val pinned = scroll.scrollY > anchor
        tab = t
        tabs.setMode(modeOf(t))
        stickyTabs.setMode(modeOf(t))
        if (t == Tab.Info) {
            composer.editText.clearFocus()
            WindowCompat.getInsetsController(window, composer).hide(WindowInsetsCompat.Type.ime())
        }
        state?.let(::render)
        if (pinned) scroll.post { scroll.scrollTo(0, anchor) }
    }

    /** Pengalih menempel + judul ringkas di top bar sesuai posisi gulir. */
    private fun onScrolled(y: Int) {
        val ready = state?.phase == DetailPhase.Ready
        val pinned = ready && tabs.isVisible && y > tabs.top
        val sticky = findViewById<View>(R.id.detail_sticky_tabs)
        if (sticky.isVisible != pinned) sticky.isVisible = pinned
        findViewById<View>(R.id.detail_top_divider).visibility = if (y > SCROLLED_PX && !pinned) View.VISIBLE else View.INVISIBLE
        val headlineBottom = findViewById<View>(R.id.detail_header).top + findViewById<View>(R.id.detail_headline).bottom
        val compact = ready && y > headlineBottom
        if (compact != compactTitle) {
            compactTitle = compact
            applyToolbarTitle()
        }
    }

    /** Judul top bar: "Detail", atau judul kejadian + "status · jarak" setelah judul besar tergulir keluar. */
    private fun applyToolbarTitle() {
        val toolbar = findViewById<MaterialToolbar>(R.id.detail_toolbar)
        val s = state
        val i = s?.incident
        if (compactTitle && s != null && i != null) {
            toolbar.title = i.title
            toolbar.subtitle = listOfNotNull(getString(i.status.key.labelRes), s.distanceM?.let(SigapFormat::distance))
                .joinToString(getString(DsR.string.sigap_meta_separator))
        } else {
            toolbar.title = getString(R.string.detail_title)
            toolbar.subtitle = null
        }
    }

    private fun updateContentPadding() {
        val top = findViewById<View>(R.id.detail_top).height
        val bar = findViewById<View>(R.id.detail_action_bar)
        val composerBar = findViewById<View>(R.id.detail_composer_bar)
        val bottom = when {
            bar.isVisible -> bar.height
            composerBar.isVisible -> composerBar.height
            else -> navInset
        }
        scroll.updatePadding(top = top, bottom = bottom)
        val sticky = findViewById<View>(R.id.detail_sticky_tabs)
        if ((sticky.layoutParams as FrameLayout.LayoutParams).topMargin != top) {
            sticky.updateLayoutParams<FrameLayout.LayoutParams> { topMargin = top }
        }
        findViewById<View>(R.id.detail_error).updatePadding(top = top, bottom = navInset)
        findViewById<View>(R.id.detail_loading).updatePadding(top = top, bottom = navInset)
    }

    private fun share() {
        val i = state?.incident ?: return
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "${i.title} · ${i.areaShort}")
        runCatching { startActivity(Intent.createChooser(send, null)) }
    }

    private fun toast(text: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        val bar = findViewById<View>(R.id.detail_action_bar)
        val composerBar = findViewById<View>(R.id.detail_composer_bar)
        val bottom = when {
            bar.isVisible -> bar.height
            composerBar.isVisible -> composerBar.height
            else -> navInset
        }
        findViewById<View>(R.id.detail_root).sigapSnackbar(text, actionLabel, onAction, bottomMarginPx = bottom)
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

    private fun openList(kind: DetailListSheet.Kind) = showOnce(DetailListSheet.TAG, DetailListSheet.of(kind))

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

    /** Juga dipanggil dari [DetailListSheet] ("Laporkan" pada laporan warga). */
    internal fun openAbuseSheet(target: ContentTarget, id: String) = showOnce(
        REQ_ABUSE,
        ReasonSheetFragment.of(
            REQ_ABUSE,
            getString(R.string.sheet_abuse_title),
            getString(R.string.sheet_abuse_body),
            listOf(R.string.sheet_abuse_opt_misleading, R.string.sheet_abuse_opt_spam, R.string.sheet_abuse_opt_victim, R.string.sheet_abuse_opt_abusive, R.string.sheet_abuse_opt_other).map(::getString),
            getString(R.string.sheet_abuse_placeholder),
            getString(R.string.sheet_abuse_confirm),
            tag = "${target.name}|$id",
            // Keputusan #34: cuplikan isi yang dilaporkan + "Lainnya" wajib keterangan.
            quote = state?.detail?.let { d ->
                when (target) {
                    ContentTarget.REPORT -> d.reports.firstOrNull { it.id == id }?.text
                    ContentTarget.COMMENT -> d.comments.firstOrNull { it.id == id }?.text
                    else -> null
                }
            },
            noteRequiredAt = ABUSE_ORDER.indexOf(AbuseReason.OTHER),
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
            // Komentar tidak masuk antrean offline seperti laporan — katakan alasannya (Keputusan #34).
            !s.online -> getString(R.string.detail_comment_offline)
            else -> null
        }
        findViewById<View>(R.id.detail_comment_problem).isVisible = problem != null
        findViewById<TextView>(R.id.detail_comment_problem_text).text = problem
        val anon = anonymous ?: s.anonDefault
        // Ikon netral (ink-2): merah brand di sini terbaca sebagai peringatan (Keputusan #34).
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
        if (!s.commentsEnabled && tab == Tab.Comments) {
            tab = Tab.Info
            tabs.setMode(modeOf(tab))
            stickyTabs.setMode(modeOf(tab))
        }
        scroll.isVisible = ready
        findViewById<View>(R.id.detail_loading).isVisible = s.phase == DetailPhase.Loading
        findViewById<View>(R.id.detail_error).isVisible = s.phase == DetailPhase.Error
        findViewById<MaterialToolbar>(R.id.detail_toolbar).menu.apply {
            findItem(R.id.action_share)?.isVisible = ready
            // Koreksi penggabungan (dulu tautan di akhir halaman): bukan untuk kejadian hasil gabungan atau petugas.
            findItem(R.id.action_mismatch)?.isVisible = flags.fullBackend && ready && s.detail?.mergedFrom == null && s.officer == null
            // Petugas: "Pisahkan laporan" (dulu tombol melayang yang menutupi isi) — aksi jarang & berisiko → menu ⋮.
            findItem(R.id.action_split)?.isVisible = ready && s.canChangeStatus && s.detail?.reports?.isNotEmpty() == true
        }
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
        renderBottom(s)
        applyToolbarTitle()
        onScrolled(scroll.scrollY)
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
            val card = findViewById<FrameLayout>(R.id.detail_error_card)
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

        // Kepala: satu baris meta "Kampung Melayu · 350 m · terakhir 11.36" (jarak pindah dari bilah bawah).
        val cat = incident.canonicalCategory.key
        val resolved = incident.status.key == StatusKey.Resolved
        val onBlock = sigapColor(if (resolved) DsR.color.sigap_on_block else cat.colorRes.on)
        findViewById<View>(R.id.detail_header).background =
            roundedBg(sigapColor(if (resolved) DsR.color.sigap_cat_resolved else cat.colorRes.color), resources.getDimension(DsR.dimen.sigap_radius_xl))
        findViewById<CategoryGlyphView>(R.id.detail_glyph).apply { this.onBlock = true; bind(cat, StatusKey.Active) }
        findViewById<TextView>(R.id.detail_category).apply {
            text = incidentCategoryText(incident)
            setTextColor(onBlock)
        }
        findViewById<TextView>(R.id.detail_headline).setTextColor(onBlock)
        findViewById<TextView>(R.id.detail_meta).setTextColor(onBlock)
        findViewById<TextView>(R.id.detail_meta_icon).setTextColor(onBlock)
        findViewById<StatusChipView>(R.id.detail_status).bind(incident.status.key)
        findViewById<TextView>(R.id.detail_headline).text = incident.title
        findViewById<TextView>(R.id.detail_meta).text = listOfNotNull(
            incident.areaShort,
            s.distanceM?.let(SigapFormat::distance),
            SigapFormat.incidentTimeShort(incident.startedAt, incident.lastReportAt, incident.reportCount, s.now),
        ).joinToString(sep)

        // Imbauan instansi (tidak pernah dari AI).
        findViewById<View>(R.id.detail_guidance).apply {
            isVisible = detail.guidance != null
            detail.guidance?.let { g -> bindGuidance(g.text, "Imbauan ${g.agency}$sep${SigapFormat.clock(g.issuedAt)}") }
        }

        // Pengalih Informasi | Komentar (hanya bila komentar warga aktif).
        tabs.isVisible = s.commentsEnabled
        val commentsLabel = getString(R.string.detail_tab_comments_count, detail.comments.size)
        listOf(tabs, stickyTabs).forEach {
            it.setOptions("info", getString(R.string.detail_tab_info), "forum", commentsLabel, getString(R.string.detail_tabs))
        }
        findViewById<View>(R.id.detail_info_pane).isVisible = tab == Tab.Info
        findViewById<View>(R.id.detail_comments_pane).isVisible = tab == Tab.Comments
        renderInfo(s, incident, detail)
        if (s.commentsEnabled) renderComments(s, incident, detail)
    }

    private fun renderInfo(s: DetailUiState, incident: Incident, detail: IncidentDetail) {
        // Sinyal warga: dua angka + penafian (sinyal, bukan bukti).
        findViewById<StatCardView>(R.id.detail_stat_reports).bind("description", incident.reportCount.toString(), getString(R.string.detail_stat_reports))
        // Angka langsung ikut berubah saat "Saya lihat" diketuk, sebelum server menjawab (Keputusan #34).
        val optimistic = (if (s.corroborated) 1 else 0) - (if (detail.viewer.corroborated) 1 else 0)
        findViewById<StatCardView>(R.id.detail_stat_confirm).bind("groups", (incident.corroborationCount + optimistic).coerceAtLeast(0).toString(), getString(R.string.detail_stat_confirm))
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

        // Informasi Resmi: update terbaru dulu, dilipat 3 baris; sisanya lewat "Lihat semua".
        val updates = detail.officialUpdates.sortedByDescending { it.publishedAt }
        findViewById<View>(R.id.detail_official).isVisible = updates.isNotEmpty()
        if (updates.isNotEmpty()) {
            findViewById<View>(R.id.detail_official_head).bindSectionHead(
                getString(R.string.detail_official),
                updates.size.takeIf { it > 1 }?.let { getString(R.string.detail_official_count, it) },
            )
            val list = findViewById<LinearLayout>(R.id.detail_official_list)
            list.removeAllViews()
            var firstBody: TextView? = null
            (if (officialExpanded) updates else updates.take(1)).forEach { o ->
                val v = LayoutInflater.from(this).inflate(DsR.layout.sigap_view_official_notice, list, false)
                v.bindOfficialNotice(o.agency, o.body, SigapFormat.clock(o.publishedAt), o.title, o.sourceUrl?.let { url -> { openUrl(url) } })
                if (!officialExpanded) {
                    firstBody = v.findViewById<TextView>(DsR.id.sigap_official_body).apply {
                        maxLines = OFFICIAL_LINES
                        ellipsize = TextUtils.TruncateAt.END
                    }
                }
                list.addView(v)
            }
            val more = findViewById<SigapButton>(R.id.detail_official_more)
            if (officialExpanded) {
                more.isVisible = true
                more.text = getString(R.string.detail_less)
                more.setSymbol("expand_less", trailing = true)
            } else {
                more.text = if (updates.size > 1) getString(R.string.detail_official_all, updates.size) else getString(R.string.detail_official_more)
                more.setSymbol("expand_more", trailing = true)
                more.isVisible = updates.size > 1
                val body = firstBody
                if (updates.size == 1 && body != null) body.post { more.isVisible = body.isEllipsized() }
            }
        }

        // Ringkasan AI (selalu berlabel + "bisa keliru"), dilipat 2 baris; seluruh kartu diketuk untuk membuka.
        val ai = detail.aiSummary ?: incident.aiSummary
        val aiView = findViewById<View>(R.id.detail_ai)
        aiView.isVisible = ai != null
        if (ai != null) {
            aiView.bindAiSummary(ai.summary, SigapFormat.ageLong(ai.generatedAt, s.now), getString(R.string.detail_ai_basis, ai.basisReportCount))
            val text = aiView.findViewById<TextView>(DsR.id.sigap_ai_summary)
            val more = aiView.findViewById<TextView>(DsR.id.sigap_ai_more)
            if (aiExpanded) {
                text.maxLines = Int.MAX_VALUE
                text.ellipsize = null
                more.text = getString(R.string.detail_less)
                more.isVisible = true
            } else {
                text.maxLines = AI_LINES
                text.ellipsize = TextUtils.TruncateAt.END
                more.text = getString(R.string.detail_ai_more)
                text.post { more.isVisible = text.isEllipsized() }
            }
        }

        // Foto: hanya bila ada.
        findViewById<View>(R.id.detail_media).isVisible = detail.media.isNotEmpty()
        findViewById<View>(R.id.detail_media_head).bindSectionHead(
            getString(R.string.detail_media),
            incident.mediaCount.takeIf { it > 0 }?.let { getString(R.string.detail_media_aside, it) },
        )
        val mediaList = findViewById<LinearLayout>(R.id.detail_media_list)
        mediaList.removeAllViews()
        val tile = (120 * resources.displayMetrics.density).toInt()
        detail.media.forEachIndexed { i, m ->
            mediaList.addView(
                MediaTileView(this).apply {
                    bind(m.kind == MediaKind.VIDEO, m.sensitive, m.capturedAt?.let(SigapFormat::clock), revealSensitive) {
                        startActivity(Screens.viewer(this@DetailActivity, incident.id, i))
                    }
                    m.thumbUrl?.let(::showImage)
                },
                LinearLayout.LayoutParams(tile, tile),
            )
        }

        // Satu baris untuk semua yang belum ada, bukan tiga kotak kosong berturut-turut.
        val missing = buildList {
            if (updates.isEmpty()) add(getString(R.string.detail_missing_official))
            if (detail.media.isEmpty()) add(getString(R.string.detail_missing_media))
            if (ai == null) add(getString(R.string.detail_missing_ai))
        }
        findViewById<EmptyInlineView>(R.id.detail_missing).apply {
            isVisible = missing.isNotEmpty()
            if (missing.isNotEmpty()) {
                val body = if (ai == null && incident.reportCount < AI_MIN_REPORTS) getString(R.string.detail_missing_ai_body) else null
                bind("schedule", getString(R.string.detail_missing, joinOr(missing)), body)
            }
        }

        // Laporan warga: langsung tampil bila ≤ 2; selebihnya baris navigasi ke sheet. Riwayat selalu lewat sheet.
        val inline = incident.reportCount <= INLINE_REPORTS && detail.reports.isNotEmpty()
        findViewById<View>(R.id.detail_reports_inline).isVisible = inline
        if (inline) {
            findViewById<View>(R.id.detail_reports_head).bindSectionHead(getString(R.string.detail_reports), getString(R.string.detail_reports_aside, incident.reportCount))
            findViewById<LinearLayout>(R.id.detail_reports).renderReports(detail.reports, onReport = if (flags.fullBackend) ({ r -> openAbuseSheet(ContentTarget.REPORT, r.id) }) else null)
        }
        val rowReports = findViewById<ProfileRowView>(R.id.detail_row_reports).apply {
            isVisible = !inline && detail.reports.isNotEmpty()
            setValue(getString(R.string.detail_reports_aside, incident.reportCount))
        }
        val rowChanges = findViewById<ProfileRowView>(R.id.detail_row_changes).apply {
            isVisible = detail.changes.isNotEmpty()
            setValue(getString(R.string.detail_changes_aside, detail.changes.size))
        }
        findViewById<View>(R.id.detail_links_divider).isVisible = rowReports.isVisible && rowChanges.isVisible
        findViewById<View>(R.id.detail_links).isVisible = rowReports.isVisible || rowChanges.isVisible
    }

    private fun renderComments(s: DetailUiState, incident: Incident, detail: IncidentDetail) {
        findViewById<TextView>(R.id.detail_comments_rules).text =
            getString(R.string.detail_comments_note) + if (flags.fullBackend) " " + getString(R.string.detail_comment_rules) else ""
        findViewById<View>(R.id.detail_sort).isVisible = flags.fullBackend && detail.comments.size > 1
        findViewById<View>(R.id.detail_sort_helpful).isSelected = byHelpful
        findViewById<View>(R.id.detail_sort_newest).isSelected = !byHelpful
        val helpfulOf = { cm: Comment -> cm.helpfulCount + (if (s.pending.helpful[cm.id] == true && cm.id !in detail.viewer.helpfulComments) 1 else 0) }
        val ordered = if (byHelpful) detail.comments.sortedByDescending(helpfulOf) else detail.comments.sortedByDescending { it.createdAt }
        // Komentar instansi selalu di atas.
        val sorted = ordered.filter { it.authorType == AuthorType.AGENCY } + ordered.filter { it.authorType != AuthorType.AGENCY }
        val box = findViewById<LinearLayout>(R.id.detail_comment_list)
        box.removeAllViews()
        sorted.forEachIndexed { i, cm ->
            // Komentar langsung di atas kertas: pembatas line-strong agar tiap komentar jelas terpisah (Keputusan #35).
            if (i > 0) box.addView(box.hairline(DsR.dimen.sigap_layout_comment_divider_inset, DsR.color.sigap_divider_on_paper))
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
                onReport = if (flags.fullBackend) ({ openAbuseSheet(ContentTarget.COMMENT, cm.id) }) else null,
                anonymous = cm.agency == null && isAnonymousName(cm.displayName),
                nearby = cm.agency == null && cm.authorDistanceM?.let { it <= NEARBY_RADIUS_M } == true,
            )
            v.findViewById<View>(DsR.id.sigap_comment_helpful).isVisible = flags.fullBackend
            box.addView(v)
        }
        findViewById<EmptyInlineView>(R.id.detail_comments_empty).apply {
            isVisible = detail.comments.isEmpty()
            if (isVisible) bind("forum", getString(R.string.detail_comments_empty), null)
        }
        findViewById<View>(R.id.detail_comments_closed).apply {
            isVisible = !incident.commentsOpen
            if (!incident.commentsOpen) bindSystemNote(getString(R.string.detail_comments_closed_title), SystemNoteKind.Moderation, getString(R.string.detail_comments_closed_body))
        }
        renderComposer(s)
    }

    private fun openUrl(url: String) = runCatching { startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) }

    /** "a", "a atau b", "a, b, atau c". */
    private fun joinOr(parts: List<String>): String {
        val or = getString(R.string.detail_missing_or)
        return when (parts.size) {
            1 -> parts[0]
            2 -> "${parts[0]} $or ${parts[1]}"
            else -> parts.dropLast(1).joinToString(", ") + ", $or " + parts.last()
        }
    }

    private fun TextView.isEllipsized(): Boolean = layout?.let { l -> l.lineCount > 0 && l.getEllipsisCount(l.lineCount - 1) > 0 } ?: false

    /**
     * Bilah bawah: tab Informasi = Ikuti / Saya lihat (petugas: status + update); tab Komentar = penulis komentar
     * yang menempel. Bila komentar ditutup, tab Komentar tetap memakai bilah aksi.
     */
    private fun renderBottom(s: DetailUiState) {
        val ready = s.phase == DetailPhase.Ready
        val bar = findViewById<View>(R.id.detail_action_bar)
        val composerBar = findViewById<View>(R.id.detail_composer_bar)
        val showComposer = ready && tab == Tab.Comments && s.commentsEnabled && s.incident?.commentsOpen == true
        // Tanpa "Ikuti", bilah di luar radius hanya berisi catatan jarak; tanpa jarak tidak ada isinya.
        val showBar = ready && !showComposer && (flags.fullBackend || s.officer != null || s.distanceM != null)
        val changed = bar.isVisible != showBar || composerBar.isVisible != showComposer
        bar.isVisible = showBar
        composerBar.isVisible = showComposer
        if (showBar) renderActionBar(s)
        if (changed) updateContentPadding()
    }

    /** Bilah aksi: "Saya melihat ini" hanya dalam radius 500 m; di luar radius berganti "Ikuti". Petugas: status + update. */
    private fun renderActionBar(s: DetailUiState) {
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
        val following = s.following
        val onFollow = { vm.setFollowing(!following) }
        if (!s.inside) {
            // Di luar radius: catatan tetap ada karena menjelaskan kenapa "Saya lihat" tidak tersedia.
            val dist = s.distanceM?.let(SigapFormat::distance)
            note.isVisible = dist != null
            if (dist != null) {
                note.text = getString(R.string.detail_distance_outside, dist)
                note.setNoteIcon("near_me")
            }
            full.isVisible = flags.fullBackend
            row.isVisible = false
            full.apply {
                text = getString(if (following) R.string.detail_following_outside else R.string.detail_follow)
                setSymbol(if (following) "notifications_active" else "notifications")
                setVariant(if (following) SigapButton.Variant.Tonal else SigapButton.Variant.Primary)
                isEnabled = s.online
                setOnClickListener { onFollow() }
            }
        } else {
            // Dalam radius: jarak sudah di baris meta kepala, tidak diulang di sini.
            note.isVisible = false
            full.isVisible = false
            row.isVisible = true
            val confirmed = s.corroborated
            secondary.apply {
                isVisible = flags.fullBackend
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
                isEnabled = s.online && incident.status != IncidentStatus.RESOLVED
                setOnClickListener {
                    if (!s.signedIn) { requireLogin(); return@setOnClickListener }
                    if (!confirmed) it.sigapHapticConfirm()
                    vm.setCorroborated(!confirmed)
                    // Salah ketuk saat panik wajar; 3 konfirmasi bisa menaikkan status → beri jalan kembali (Keputusan #34).
                    if (!confirmed) toast(getString(R.string.detail_confirm_sent), getString(R.string.detail_confirm_undo)) { vm.setCorroborated(false) }
                }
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
        private const val KEY_OFFICIAL = "official_expanded"
        private const val KEY_AI = "ai_expanded"
        private const val KEY_TAB = "tab"
        private const val KEY_ANON = "anon"
        private const val REQ_MERGE = "merge"
        private const val REQ_CATEGORY = "category"
        private const val REQ_ABUSE = "abuse"
        private const val SCROLLED_PX = 4

        /** Keputusan #32: isi Informasi Resmi dilipat 3 baris, Ringkasan AI 2 baris, laporan tampil langsung bila ≤ 2. */
        private const val OFFICIAL_LINES = 3
        private const val AI_LINES = 2
        private const val INLINE_REPORTS = 2
        private const val COMPOSER_MAX_LINES = 4

        /** Ringkasan SIGAP AI muncul setelah 3 laporan (copy `detail_missing_ai_body`). */
        private const val AI_MIN_REPORTS = 3

        /** Urutan pilihan sheet kategori (detail-screen.jsx): Banjir, Kebakaran, Jalan tertutup, Longsor, Lainnya. */
        private val CATEGORY_ORDER = listOf(Category.FLOOD, Category.FIRE, Category.ROAD, Category.LANDSLIDE, Category.OTHER)
        /** Penghitung karakter komentar tampil setelah 80% batas (Keputusan #34). */
        private const val COUNTER_FROM = 0.8f
        /** Radius konfirmasi 500 m (daftar kesepakatan) — penanda "Di sekitar lokasi" di komentar. */
        private const val NEARBY_RADIUS_M = 500
        private val ABUSE_ORDER = listOf(AbuseReason.MISLEADING, AbuseReason.SPAM, AbuseReason.VICTIM_FACE_OR_CHILD, AbuseReason.ABUSIVE, AbuseReason.OTHER)

        fun intent(context: Context, id: String, focusComments: Boolean = false, categorySheet: Boolean = false): Intent =
            Intent(context, DetailActivity::class.java)
                .putExtra(DetailViewModel.ARG_ID, id)
                .putExtra(EXTRA_FOCUS_COMMENTS, focusComments)
                .putExtra(EXTRA_CATEGORY_SHEET, categorySheet)
    }
}
