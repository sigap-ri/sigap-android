package id.sigapri.feature.home

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import id.sigapri.ui.CardGroupDecoration
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.floatingactionbutton.ExtendedFloatingActionButton
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.R
import id.sigapri.core.data.remote.AuthBackend
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.StillHappeningAnswer
import id.sigapri.core.data.geo.Geo
import id.sigapri.designsystem.map.MapCamera
import id.sigapri.designsystem.view.EmptyInlineView
import id.sigapri.designsystem.view.EmptyStateView
import id.sigapri.designsystem.view.FeedCardData
import id.sigapri.designsystem.view.HomeToggleView
import id.sigapri.designsystem.view.OfflineBannerView
import id.sigapri.designsystem.view.SearchBarView
import id.sigapri.designsystem.view.SigapButton
import id.sigapri.designsystem.view.SigapNav
import id.sigapri.designsystem.view.installSigapIcon
import id.sigapri.designsystem.view.sigapSnackbar
import id.sigapri.designsystem.view.startSkeletonPulse
import id.sigapri.map.SigapMapView
import id.sigapri.ui.categoryText
import id.sigapri.ui.feedMedia
import id.sigapri.ui.key
import id.sigapri.ui.main.MainActivity
import id.sigapri.ui.main.Screens
import id.sigapri.ui.main.TabFragment
import id.sigapri.ui.pinLabelText
import id.sigapri.ui.statusMeta
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject
import id.sigapri.designsystem.R as DsR

/**
 * Beranda. Data dari [HomeViewModel] (StateFlow, dikumpulkan dengan
 * `repeatOnLifecycle` — MATERI_MTS.md S9 [T2] coroutine, tidak memblok main thread).
 * - Peta: satu pin per kejadian; sheet tiga tinggi (peek / setengah / penuh) lewat `BottomSheetBehavior`. FAB, "Lokasi
 *   saya", tombol 3D, dan atribusi OSM mengikuti tepi atas sheet (home-screen.jsx `sheetTop − 76/140/196`).
 * - Feed: satu kartu per kejadian (RecyclerView). Tidak tersedia saat offline.
 * Fragment tab di dalam [MainActivity] (S8).
 */
@AndroidEntryPoint
class HomeFragment : Fragment(R.layout.fragment_home), TabFragment {
    @Inject lateinit var auth: AuthBackend

    private val vm: HomeViewModel by viewModels()

    private var mode = HomeToggleView.Mode.Map
    private var wide = false
    private var byReports = false
    private var centered = false
    private var lastSheetKey: List<Boolean>? = null
    private var statusTop = 0
    private var navInset = 0
    private var state: HomeUiState? = null
    /** Argumen dari Intent (Pencarian, notifikasi) yang menunggu data: titik fokus, kejadian fokus, "Masih terjadi?". */
    private var pending: Bundle? = null
    private var lastStillId: String? = null

    private lateinit var map: SigapMapView
    private lateinit var sheet: LinearLayout
    private lateinit var behavior: BottomSheetBehavior<LinearLayout>
    private lateinit var fab: ExtendedFloatingActionButton
    private lateinit var locate: SigapButton
    private lateinit var view3d: SigapButton
    private lateinit var attribution: View
    private lateinit var listAdapter: NearbyAdapter
    private lateinit var feedAdapter: FeedAdapter

    private val signedIn get() = auth.session.value != null
    private fun dp(v: Float) = v * resources.displayMetrics.density
    private fun dim(id: Int) = resources.getDimensionPixelSize(id)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        savedInstanceState?.let {
            mode = HomeToggleView.Mode.entries[it.getInt(KEY_MODE)]
            wide = it.getBoolean(KEY_WIDE)
            byReports = it.getBoolean(KEY_SORT)
            centered = it.getBoolean(KEY_CENTERED)
            pending = it.getBundle(KEY_PENDING)
        }
        if (savedInstanceState == null) pending = arguments?.takeIf { !it.isEmpty }
        childFragmentManager.setFragmentResultListener(SafetySheet.REQUEST, viewLifecycleOwner) { _, r ->
            toast(getString(R.string.safety_sent, r.getInt(SafetySheet.KEY_COUNT)))
        }
        childFragmentManager.setFragmentResultListener(StillHappeningSheet.REQUEST, viewLifecycleOwner) { _, r ->
            val id = r.getString(StillHappeningSheet.KEY_ID) ?: return@setFragmentResultListener
            val answer = r.getString(StillHappeningSheet.KEY_ANSWER)?.let { StillHappeningAnswer.valueOf(it) }
            if (answer != null) vm.answerStillHappening(id, answer)
            lastStillId = id
            val text = getString(
                when (answer) {
                    StillHappeningAnswer.YES -> R.string.still_done_yes
                    StillHappeningAnswer.NO -> R.string.still_done_no
                    null -> R.string.still_closed
                },
            )
            view.sigapSnackbar(text, getString(R.string.still_again), { openStill(id, reporter = false) },
                bottomMarginPx = dim(DsR.dimen.sigap_layout_snackbar_above_nav) + navInset)
        }
        map = view.findViewById(R.id.home_map)
        // Kamera dipulihkan setelah Activity dibuat ulang (ganti tema/rotasi); centered ikut dipulihkan sehingga tanpa ini
        // peta kembali ke titik awal Jakarta dan pin di luar layar.
        savedInstanceState?.getDoubleArray(KEY_CAMERA)?.let { (lat, lng, zoom) -> map.setCamera(MapCamera(lat, lng, zoom)) }
        sheet = view.findViewById(R.id.home_sheet)
        behavior = BottomSheetBehavior.from(sheet)
        fab = view.findViewById(R.id.home_fab)
        locate = view.findViewById(R.id.home_locate)
        view3d = view.findViewById(R.id.home_view_3d)
        attribution = view.findViewById(R.id.home_attribution)

        map.bindLifecycle(viewLifecycleOwner)
        map.setAllowTilt(true)
        map.onPinClick = { openIncident(it) }
        map.onClusterClick = { items ->
            map.moveTo(SigapMapView.zoomInto(items, map.camera))
            toast(getString(R.string.home_cluster_toast, items.size))
        }
        map.onCameraMoved = { _, tilt ->
            val tilted = tilt > 1.0
            view3d.setSymbol(if (tilted) "map" else "location_city")
            view3d.contentDescription = getString(if (tilted) R.string.home_view_flat else R.string.home_view_3d)
        }

        setupTop(view)
        setupSheet(view)
        setupFeed(view)
        fab.installSigapIcon()
        fab.setOnClickListener { report() }
        view.findViewById<ExtendedFloatingActionButton>(R.id.home_feed_fab).apply { installSigapIcon(); setOnClickListener { report() } }
        locate.setOnClickListener {
            vm.locate()
            state?.user?.let { map.moveTo(MapCamera(it.point.lat, it.point.lng, MapCamera.DEFAULT_ZOOM)) }
        }
        view3d.setOnClickListener { map.toggle3d() }
        attribution.setOnClickListener {
            runCatching { startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(OSM_COPYRIGHT_URL))) }
        }
        view.findViewById<LinearLayout>(R.id.home_loading).let { l -> (0 until l.childCount).forEach { l.getChildAt(it).startSkeletonPulse() } }

        ViewCompat.setOnApplyWindowInsetsListener(view) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            statusTop = bars.top
            navInset = bars.bottom
            view.findViewById<View>(R.id.home_top).updatePadding(top = bars.top)
            view.findViewById<View>(R.id.home_feed_top).updatePadding(top = bars.top)
            updateSheetAnchors()
            insets
        }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { vm.state.collect { render(it) } }
                launch { vm.messages.collect { m -> toast(m.format(resources)) } }
                launch { vm.stillIncident.collect { inc -> if (inc != null) state?.let { consumePending(it) } } }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Setiap Beranda tampil lagi (setelah masuk/keluar atau membaca notifikasi) jumlah belum dibaca dimuat ulang.
        vm.refreshUnread()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_MODE, mode.ordinal)
        outState.putBoolean(KEY_WIDE, wide)
        outState.putBoolean(KEY_SORT, byReports)
        outState.putBoolean(KEY_CENTERED, centered)
        if (::map.isInitialized) map.camera.let { outState.putDoubleArray(KEY_CAMERA, doubleArrayOf(it.lat, it.lng, it.zoom)) }
        pending?.let { outState.putBundle(KEY_PENDING, it) }
    }

    override fun onReselected() {
        view?.findViewById<RecyclerView>(R.id.home_feed)?.smoothScrollToPosition(0)
        if (::behavior.isInitialized) behavior.state = BottomSheetBehavior.STATE_COLLAPSED
    }

    /** Argumen baru saat Beranda sudah tampil (MainActivity.onNewIntent). */
    fun handleArgs(args: Bundle) {
        pending = args
        state?.let { consumePending(it) }
    }

    private fun openStill(id: String, reporter: Boolean) {
        val s = state ?: return
        val item = s.incidents.firstOrNull { it.incident.id == id }
        val incident = item?.incident ?: vm.stillIncident.value?.takeIf { it.id == id }
        if (incident == null) { vm.loadStill(id); pending = (pending ?: Bundle()).apply { putString(ARG_STILL, id); putBoolean(ARG_STILL_REPORTER, reporter) }; return }
        val dist = item?.distanceM ?: s.user?.let { u -> Geo.distanceM(u.point, incident.center) }
        if (childFragmentManager.findFragmentByTag(StillHappeningSheet.TAG) == null) {
            StillHappeningSheet.of(requireContext(), incident, dist, s.now, reporter).show(childFragmentManager, StillHappeningSheet.TAG)
        }
    }

    /** Jalankan argumen yang menunggu sekali datanya ada (HomeRoute.kt: focus, focusIncident, stillHappening). */
    private fun consumePending(s: HomeUiState) {
        val p = pending ?: return
        if (p.containsKey(ARG_FOCUS_LAT)) {
            map.moveTo(MapCamera(p.getDouble(ARG_FOCUS_LAT), p.getDouble(ARG_FOCUS_LNG), MapCamera.DEFAULT_ZOOM))
            centered = true
            p.remove(ARG_FOCUS_LAT)
            setMode(HomeToggleView.Mode.Map)
        }
        p.getString(ARG_FOCUS_INCIDENT)?.let { id ->
            s.incidents.firstOrNull { it.incident.id == id }?.let {
                map.moveTo(MapCamera(it.incident.center.lat, it.incident.center.lng, MapCamera.DEFAULT_ZOOM))
                centered = true
                p.remove(ARG_FOCUS_INCIDENT)
            }
        }
        p.getString(ARG_STILL)?.let { id ->
            val known = s.incidents.any { it.incident.id == id } || vm.stillIncident.value?.id == id
            if (known || s.phase != HomePhase.Loading) {
                p.remove(ARG_STILL)
                openStill(id, p.getBoolean(ARG_STILL_REPORTER))
            }
        }
        // "Kabari orang terdekat" (dibekukan, Keputusan #23): hanya bila flag safetyCheck menyala.
        if (p.getBoolean(ARG_SAFETY)) {
            p.remove(ARG_SAFETY)
            if (s.safetyEnabled) openSafety(s)
        }
        if (p.keySet().none { it in setOf(ARG_FOCUS_LAT, ARG_FOCUS_INCIDENT, ARG_STILL) }) pending = null
    }

    private fun openSafety(s: HomeUiState) {
        vm.loadContacts()
        viewLifecycleOwner.lifecycleScope.launch {
            val contacts = vm.contacts.first { it.isNotEmpty() }
            val alert = s.incidents.firstOrNull { it.incident.status == IncidentStatus.ACTIVE && (it.distanceM ?: Double.MAX_VALUE) <= LIST_RADIUS_M }
            if (childFragmentManager.findFragmentByTag(SafetySheet.TAG) == null) {
                SafetySheet.of(requireContext(), alert?.incident, alert?.distanceM, contacts).show(childFragmentManager, SafetySheet.TAG)
            }
        }
    }

    // ---------------- Navigasi ----------------

    private fun openIncident(id: String) = startActivity(Screens.incident(requireContext(), id))
    private fun openComments(id: String) = startActivity(Screens.incident(requireContext(), id, focusComments = true))
    private fun report() = startActivity(if (signedIn) Screens.report(requireContext()) else Screens.login(requireContext(), Screens.LOGIN_NEXT_REPORT))
    private fun setCorroborated(id: String, on: Boolean) {
        if (!signedIn) { startActivity(Screens.login(requireContext(), Screens.LOGIN_NEXT_BACK)); return }
        vm.setCorroborated(id, on)
        // Jalan kembali untuk salah ketuk (Keputusan #34), sama dengan Detail.
        if (on) toast(getString(R.string.detail_confirm_sent), getString(R.string.detail_confirm_undo)) { vm.setCorroborated(id, false) }
    }

    private fun toast(text: String, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
        view?.sigapSnackbar(text, actionLabel, onAction, bottomMarginPx = dim(DsR.dimen.sigap_layout_snackbar_above_nav) + navInset)
    }

    // ---------------- Bagian atas ----------------

    private fun setupTop(v: View) {
        listOf(v.findViewById<SearchBarView>(R.id.home_search), v.findViewById(R.id.home_feed_search)).forEachIndexed { i, s ->
            s.setFloating(i == 0)
            s.setOnSearch { startActivity(Screens.search(requireContext())) }
            s.setOnBell { startActivity(Screens.notifications(requireContext())) }
        }
        listOf(v.findViewById<HomeToggleView>(R.id.home_toggle), v.findViewById(R.id.home_feed_toggle)).forEachIndexed { i, t ->
            t.setFloating(i == 0)
            t.setMode(mode)
            t.setOnModeChange { m -> setMode(m) }
        }
    }

    private fun setMode(m: HomeToggleView.Mode) {
        mode = m
        val v = view ?: return
        v.findViewById<HomeToggleView>(R.id.home_toggle).setMode(m)
        v.findViewById<HomeToggleView>(R.id.home_feed_toggle).setMode(m)
        state?.let { render(it) }
    }

    // ---------------- Sheet ----------------

    private fun setupSheet(v: View) {
        val list = v.findViewById<RecyclerView>(R.id.home_list)
        listAdapter = NearbyAdapter(::openIncident)
        list.layoutManager = LinearLayoutManager(requireContext())
        list.adapter = listAdapter
        // Kelompok status = kartu padat bergaris di atas lembar kaca: label peta tidak tembus ke teks (Keputusan #39).
        list.updatePadding(left = dim(DsR.dimen.sigap_space_4), right = dim(DsR.dimen.sigap_space_4))
        list.addItemDecoration(CardGroupDecoration(requireContext(), R.id.nearby_title))

        behavior.isFitToContents = false
        behavior.isHideable = false
        behavior.addBottomSheetCallback(object : BottomSheetBehavior.BottomSheetCallback() {
            override fun onStateChanged(bottomSheet: View, newState: Int) = onSheetMoved()
            override fun onSlide(bottomSheet: View, slideOffset: Float) = onSheetMoved()
        })
        // Ketuk pegangan = ganti tinggi peek → setengah → penuh → peek (SheetGrip).
        v.findViewById<View>(R.id.home_sheet_grip).setOnClickListener {
            behavior.state = when (behavior.state) {
                BottomSheetBehavior.STATE_COLLAPSED -> BottomSheetBehavior.STATE_HALF_EXPANDED
                BottomSheetBehavior.STATE_HALF_EXPANDED -> BottomSheetBehavior.STATE_EXPANDED
                else -> BottomSheetBehavior.STATE_COLLAPSED
            }
        }
        v.findViewById<SigapButton>(R.id.home_empty_expand).setOnClickListener { wide = true; state?.let { render(it) } }
        v.findViewById<SigapButton>(R.id.home_empty_areas).setOnClickListener { (activity as? MainActivity)?.selectTab(SigapNav.WATCH) }
        sheet.post { updateSheetAnchors() }
    }

    /** Tinggi peek/setengah/penuh dari isi & ukuran layar (HomeScreen.kt `tops`). */
    private fun updateSheetAnchors() {
        val root = view ?: return
        val h = root.height.takeIf { it > 0 } ?: return
        val s = state ?: return
        val navArea = dim(DsR.dimen.sigap_layout_bottom_nav_height) + navInset
        val loading = s.phase == HomePhase.Loading
        val showToggle = s.online && s.phase == HomePhase.Ready
        val shift = if (showToggle) dim(DsR.dimen.sigap_layout_sheet_toggle_shift) else 0
        val head = root.findViewById<View>(R.id.home_sheet_head).height
        // Baris pertama = kepala kelompok + kejadian pertama (keduanya harus terlihat utuh saat peek).
        val list = root.findViewById<RecyclerView>(R.id.home_list)
        val firstRow = (0 until minOf(2, list.childCount)).sumOf { list.getChildAt(it).height }
        // Peek menampilkan kepala sheet + baris pertama UTUH di atas kapsul navigasi (V88).
        val firstVisible = if (head > 0 && firstRow > 0) head + firstRow + dim(DsR.dimen.sigap_layout_sheet_handle_zone) else 0
        val peekVisible = if (loading) dim(DsR.dimen.sigap_layout_sheet_state_loading) else maxOf(dim(DsR.dimen.sigap_layout_sheet_peek) - shift, firstVisible)
        behavior.peekHeight = navArea + peekVisible
        val half = navArea + dim(DsR.dimen.sigap_layout_sheet_half) - shift
        behavior.halfExpandedRatio = (half.toFloat() / h).coerceIn(0.05f, 0.95f)
        behavior.expandedOffset = statusTop + dim(DsR.dimen.sigap_layout_sheet_full_top)
        // Isi bergulir sampai di atas kapsul navigasi.
        root.findViewById<RecyclerView>(R.id.home_list).updatePadding(bottom = navArea)
        onSheetMoved()
    }

    /** Kontrol di atas peta mengikuti tepi sheet; saat penuh/offline FAB turun ke atas navigasi. */
    private fun onSheetMoved() {
        val root = view ?: return
        val s = state ?: return
        val top = sheet.top.toFloat()
        val full = behavior.state == BottomSheetBehavior.STATE_EXPANDED
        val offline = !s.online
        val error = s.phase == HomePhase.Error
        // Chip 24 di tengah area sentuh 48; tepi bawah chip 6 di atas sheet.
        attribution.isVisible = !full
        attribution.translationY = top - dp(6f) - dp((48f + 24f) / 2f)
        if (offline || full) {
            val bottom = root.height - dim(DsR.dimen.sigap_layout_fab_bottom_over_nav) - navInset
            fab.translationY = (bottom - fab.height).toFloat()
        } else {
            fab.translationY = top - dim(DsR.dimen.sigap_layout_fab_above_sheet)
        }
        val showMapButtons = !offline && !full && !error
        locate.isVisible = showMapButtons
        view3d.isVisible = showMapButtons
        locate.translationY = top - dim(DsR.dimen.sigap_layout_locate_above_sheet)
        view3d.translationY = top - dim(DsR.dimen.sigap_layout_view_3d_above_sheet)
        root.findViewById<View>(R.id.home_sheet_grip).contentDescription =
            getString(if (full) DsR.string.sigap_sheet_collapse else DsR.string.sigap_sheet_expand)
    }

    // ---------------- Feed ----------------

    private fun setupFeed(v: View) {
        val feed = v.findViewById<RecyclerView>(R.id.home_feed)
        feedAdapter = FeedAdapter(
            onOpen = ::openIncident,
            onConfirm = ::setCorroborated,
            onComment = ::openComments,
            onSort = {
                byReports = !byReports
                toast(getString(if (byReports) R.string.feed_sorted_most else R.string.feed_sorted_nearest))
                state?.let { render(it) }
            },
        )
        feed.layoutManager = LinearLayoutManager(requireContext())
        feed.adapter = feedAdapter
        feed.addItemDecoration(FeedSpacing(dim(DsR.dimen.sigap_space_3)))
        v.findViewById<View>(R.id.home_feed_top).addOnLayoutChangeListener { _, _, t, _, b, _, _, _, _ ->
            val top = (b - t) + dim(DsR.dimen.sigap_space_1)
            if (top == feed.paddingTop) return@addOnLayoutChangeListener
            // LinearLayoutManager menahan item pertama di posisi lamanya saat padding berubah; tanpa scroll ulang,
            // kepala Feed (jumlah + urutan) tertutup bilah cari.
            val atTop = (feed.layoutManager as LinearLayoutManager).findFirstVisibleItemPosition() <= 0
            feed.updatePadding(top = top)
            if (atTop) feed.post { feed.scrollToPosition(0) }
        }
        val fabFeed = v.findViewById<ExtendedFloatingActionButton>(R.id.home_feed_fab)
        // Keputusan #34: tombol Lapor tidak boleh menutupi kartu terakhir & tombol Komentar. Padding bawah daftar =
        // posisi FAB + tingginya; FAB menyusut jadi ikon saat menggulir ke bawah dan melebar lagi saat ke atas.
        fun padFeedBelowFab() {
            val lp = fabFeed.layoutParams as android.widget.FrameLayout.LayoutParams
            val bottom = lp.bottomMargin + fabFeed.height + dim(DsR.dimen.sigap_space_3)
            if (bottom != feed.paddingBottom) feed.updatePadding(bottom = bottom)
        }
        ViewCompat.setOnApplyWindowInsetsListener(fabFeed) { f, insets ->
            val nav = insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom
            f.updateLayoutParams<android.widget.FrameLayout.LayoutParams> { bottomMargin = dim(DsR.dimen.sigap_layout_fab_bottom_over_nav) + nav }
            f.post { padFeedBelowFab() }
            insets
        }
        fabFeed.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> padFeedBelowFab() }
        feed.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                if (dy > FAB_SHRINK_DY && fabFeed.isExtended) fabFeed.shrink()
                else if ((dy < -FAB_SHRINK_DY || !rv.canScrollVertically(-1)) && !fabFeed.isExtended) fabFeed.extend()
            }
        })
    }

    // ---------------- Render ----------------

    private fun render(s: HomeUiState) {
        val v = view ?: return
        val ctx = requireContext()
        state = s
        val offline = !s.online
        val phase = s.phase
        val error = phase == HomePhase.Error
        val loading = phase == HomePhase.Loading
        val radius = if (wide) LIST_RADIUS_WIDE_M else LIST_RADIUS_M
        // Chip kategori & "Riwayat" dihapus (V78): peta & daftar = kejadian aktif.
        val nearby = s.incidents.filter { it.incident.status != IncidentStatus.RESOLVED && (it.distanceM ?: 0.0) <= radius }
        val empty = phase == HomePhase.Ready && !offline && nearby.isEmpty()
        val showToggle = !offline && phase == HomePhase.Ready
        val shown = if (s.online) mode else HomeToggleView.Mode.Map
        val sep = getString(DsR.string.sigap_meta_separator)
        val now = s.now

        // Peta ↔ Feed: crossfade singkat (V87).
        crossfade(v.findViewById(R.id.home_map_mode), shown == HomeToggleView.Mode.Map)
        crossfade(v.findViewById(R.id.home_feed_mode), shown == HomeToggleView.Mode.Feed)

        // Pusatkan ke pengguna sekali saat lokasi pertama kali diketahui.
        s.user?.point?.let { p -> if (!centered) { map.setCamera(MapCamera(p.lat, p.lng, MapCamera.DEFAULT_ZOOM)); centered = true } }

        // Bagian atas: banner offline menggantikan bilah cari; pengalih hanya saat siap.
        v.findViewById<OfflineBannerView>(R.id.home_offline).apply {
            isVisible = offline
            if (offline) bind(
                s.lastSync?.let(SigapFormat::clock) ?: "–",
                s.pendingReports.takeIf { it > 0 }?.let { getString(R.string.home_offline_pending, it) },
                vm::refresh,
            )
        }
        v.findViewById<View>(R.id.home_search).isVisible = !offline
        v.findViewById<SearchBarView>(R.id.home_search).setUnread(s.unread)
        v.findViewById<SearchBarView>(R.id.home_feed_search).setUnread(s.unread)
        v.findViewById<View>(R.id.home_toggle).isVisible = showToggle

        // Peta: prioritas jangkar cluster = Berlangsung, lalu jumlah laporan terbanyak.
        map.setMuted(offline || error)
        map.setUser(s.user?.point)
        map.setPins(
            s.incidents
                .filter { it.incident.status != IncidentStatus.RESOLVED }
                .sortedWith(compareBy({ it.incident.status != IncidentStatus.ACTIVE }, { -it.incident.reportCount }))
                .map {
                    SigapMapView.Pin(
                        it.incident.id, it.incident.center, it.incident.canonicalCategory.key, it.incident.status.key,
                        it.incident.reportCount, ctx.pinLabelText(it.incident, now),
                    )
                },
        )

        // Kepala sheet.
        val title = v.findViewById<TextView>(DsR.id.sigap_sheet_title)
        val sub = v.findViewById<TextView>(DsR.id.sigap_sheet_sub)
        v.findViewById<View>(R.id.home_sheet_head).isVisible = !error
        val dist = SigapFormat.distance(radius)
        when {
            offline -> { title.setText(R.string.home_offline_title); sub.setText(R.string.home_offline_sub) }
            loading -> { title.setText(R.string.home_title); sub.setText(R.string.home_loading_sub) }
            else -> {
                title.setText(R.string.home_title)
                val area = s.user?.areaLabel
                sub.text = if (area != null) getString(R.string.home_sub_area, nearby.size, dist, area) else getString(R.string.home_sub, nearby.size, dist)
            }
        }

        // Isi sheet: memuat / error / kosong / daftar.
        v.findViewById<View>(R.id.home_loading).isVisible = loading
        v.findViewById<View>(R.id.home_error).isVisible = error
        if (error) {
            v.findViewById<EmptyStateView>(R.id.home_error_state).bind(
                title = getString(R.string.home_error_title),
                error = true,
                body = getString(R.string.home_error_body),
                primaryLabel = getString(if (s.loading) R.string.retry_running else DsR.string.sigap_retry),
                onPrimary = vm::refresh,
            )
        }
        v.findViewById<View>(R.id.home_empty).isVisible = empty
        if (empty) {
            v.findViewById<EmptyInlineView>(R.id.home_empty_note).bind("radar", getString(R.string.home_empty_title), getString(R.string.home_empty_body))
        }
        v.findViewById<View>(R.id.home_list).isVisible = (phase == HomePhase.Ready && !empty) || offline
        listAdapter.submitList(
            // Kelompok: Berlangsung → Belum terkonfirmasi → Mereda; urutan di dalam kelompok = urutan jarak dari data.
            listOf(IncidentStatus.ACTIVE, IncidentStatus.SINGLE_REPORT, IncidentStatus.MONITORING).flatMap { status ->
                val group = nearby.filter { it.incident.status == status }
                if (group.isEmpty()) return@flatMap emptyList()
                listOf<NearbyItem>(NearbyItem.Header(status.key, group.size)) + group.map { item ->
                    val i = item.incident
                    val cat = ctx.categoryText(i.canonicalCategory)
                    val d = item.distanceM?.let(SigapFormat::distance)
                    // Offline: arah ikut di jarak ("800 m ke utara"); jumlah dari cache disembunyikan, area ditampilkan.
                    val distance = if (offline) listOfNotNull(d, item.bearingDeg?.let(SigapFormat::direction)).joinToString(" ").ifEmpty { null } else d
                    val age = if (i.status == IncidentStatus.MONITORING) statusMeta(i, now) else SigapFormat.ageShort(i.lastReportAt, now)
                    val meta = if (offline) {
                        i.areaShort
                    } else {
                        listOfNotNull(
                            getString(DsR.string.sigap_reports_count, i.reportCount),
                            i.corroborationCount.takeIf { it > 0 }?.let { getString(DsR.string.sigap_confirmations_short, it) },
                        ).joinToString(sep)
                    }
                    val title = cat + sep + i.street
                    NearbyItem.Row(
                        id = i.id,
                        category = i.canonicalCategory.key,
                        status = i.status.key,
                        title = title,
                        meta = meta,
                        official = if (offline) null else i.primaryAgency,
                        distance = distance,
                        age = age,
                        description = listOfNotNull(
                            title, getString(i.status.key.labelRes), distance, age, meta,
                            i.primaryAgency?.takeIf { !offline }?.let { getString(DsR.string.sigap_official_info_from, it) },
                        ).joinToString(", "),
                    )
                }
            },
        ) { v.post { updateSheetAnchors() } }

        // Tinggi sheet default berganti saat keadaan berubah: error → penuh (112 selalu terlihat, V27),
        // offline/kosong → setengah, lain → peek.
        val key = listOf(offline, error, empty, loading)
        if (key != lastSheetKey) {
            lastSheetKey = key
            updateSheetAnchors()
            behavior.state = when {
                error -> BottomSheetBehavior.STATE_EXPANDED
                offline || empty -> BottomSheetBehavior.STATE_HALF_EXPANDED
                else -> BottomSheetBehavior.STATE_COLLAPSED
            }
        }
        onSheetMoved()
        consumePending(s)

        // Feed.
        val feedList = s.incidents
            .filter { it.incident.status != IncidentStatus.RESOLVED && (it.distanceM ?: 0.0) <= LIST_RADIUS_M }
            .let { l -> if (byReports) l.sortedByDescending { it.incident.reportCount } else l }
        feedAdapter.submitList(
            buildList {
                add(FeedRow.Header(feedList.size, byReports))
                feedList.forEach { item ->
                    val i = item.incident
                    val near = item.distanceM?.let { it <= CORROBORATION_RADIUS_M } == true
                    add(
                        FeedRow.Card(
                            i.id,
                            FeedCardData(
                                category = i.canonicalCategory.key,
                                title = i.title,
                                status = i.status.key,
                                statusMeta = statusMeta(i, now),
                                area = i.areaShort,
                                distance = item.distanceM?.let(SigapFormat::distance),
                                age = SigapFormat.ageShort(i.lastReportAt, now),
                                reports = i.reportCount,
                                confirmations = i.corroborationCount,
                                comments = i.commentCount,
                                official = i.primaryAgency,
                                summary = i.aiSummary?.summary,
                                summaryUpdated = i.aiSummary?.let { getString(R.string.feed_summary_updated, SigapFormat.ageLong(it.generatedAt, now)) },
                                media = i.feedMedia(),
                                inconsistent = i.inconsistency != null,
                                confirmed = item.corroborated,
                                confirmEnabled = s.online && near,
                                showComments = s.commentsEnabled,
                            ),
                            item.corroborated,
                        ),
                    )
                }
                add(FeedRow.Footer)
            },
        )
    }

    private fun crossfade(view: View, show: Boolean) {
        if (show == view.isVisible) return
        val dur = resources.getInteger(DsR.integer.sigap_dur_short).toLong()
        if (show) {
            view.alpha = 0f
            view.isVisible = true
            view.animate().alpha(1f).setDuration(dur).start()
        } else {
            view.animate().alpha(0f).setDuration(dur).withEndAction { view.isVisible = false; view.alpha = 1f }.start()
        }
    }

    companion object {
        private const val KEY_MODE = "mode"
        private const val KEY_WIDE = "wide"
        private const val KEY_SORT = "sort"
        private const val KEY_CENTERED = "centered"
        private const val KEY_CAMERA = "camera"
        private const val KEY_PENDING = "pending"
        /** Daftar & Feed Beranda: kejadian dalam 2 km (home-screen.jsx "kejadian dalam 2 km"). */
        const val LIST_RADIUS_M = 2_000.0
        /** "Perluas ke 5 km" pada keadaan kosong. */
        const val LIST_RADIUS_WIDE_M = 5_000.0
        /** "Saya melihat ini" hanya dalam radius 500 m (CLAUDE.md » Angka ambang). */
        const val CORROBORATION_RADIUS_M = 500.0
        /** Ambang gulir (px) sebelum FAB Feed menyusut/melebar — mencegah berkedip saat jari bergetar. */
        private const val FAB_SHRINK_DY = 8
        const val ARG_FOCUS_LAT = "focus_lat"
        const val ARG_FOCUS_LNG = "focus_lng"
        const val ARG_FOCUS_INCIDENT = "focus_incident"
        const val ARG_STILL = "still"
        const val ARG_STILL_REPORTER = "still_reporter"
        const val ARG_SAFETY = "safety"
        private const val OSM_COPYRIGHT_URL = "https://www.openstreetmap.org/copyright"
    }
}
