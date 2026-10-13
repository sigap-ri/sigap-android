package id.sigapri.designsystem.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import id.sigapri.designsystem.component.alerts.NotificationItem
import id.sigapri.designsystem.component.alerts.WatchAreaItem
import id.sigapri.designsystem.component.alerts.WatchAreaKind
import id.sigapri.designsystem.component.brand.Logo
import id.sigapri.designsystem.component.brand.LogoVariant
import id.sigapri.designsystem.component.core.Button
import id.sigapri.designsystem.component.core.ButtonRow
import id.sigapri.designsystem.component.core.ButtonSize
import id.sigapri.designsystem.component.core.ButtonVariant
import id.sigapri.designsystem.component.core.IconBadge
import id.sigapri.designsystem.component.core.IconButton
import id.sigapri.designsystem.component.core.IconButtonVariant
import id.sigapri.designsystem.component.feedback.EmptyState
import id.sigapri.designsystem.component.feedback.EmptyStateLayout
import id.sigapri.designsystem.component.feedback.EmptyStateVariant
import id.sigapri.designsystem.component.feedback.OfflineBanner
import id.sigapri.designsystem.component.feedback.OfflineBannerVariant
import id.sigapri.designsystem.component.feedback.Skeleton
import id.sigapri.designsystem.component.feedback.Snackbar
import id.sigapri.designsystem.component.feedback.SystemNote
import id.sigapri.designsystem.component.feedback.SystemNoteKind
import id.sigapri.designsystem.component.forms.OtpInput
import id.sigapri.designsystem.component.forms.PhoneField
import id.sigapri.designsystem.component.forms.RadioOption
import id.sigapri.designsystem.component.forms.Slider
import id.sigapri.designsystem.component.forms.SliderMark
import id.sigapri.designsystem.component.forms.Switch
import id.sigapri.designsystem.component.forms.TextArea
import id.sigapri.designsystem.component.forms.TextField
import id.sigapri.designsystem.component.incident.AILabel
import id.sigapri.designsystem.component.incident.AISummaryCard
import id.sigapri.designsystem.component.incident.CategoryChip
import id.sigapri.designsystem.component.incident.CategoryGlyph
import id.sigapri.designsystem.component.incident.ClusterPin
import id.sigapri.designsystem.component.incident.CommentItem
import id.sigapri.designsystem.component.incident.FeedMedia
import id.sigapri.designsystem.component.incident.GuidanceBar
import id.sigapri.designsystem.component.incident.GuidanceTone
import id.sigapri.designsystem.component.incident.IncidentCard
import id.sigapri.designsystem.component.incident.IncidentCardVariant
import id.sigapri.designsystem.component.incident.IncidentFeedCard
import id.sigapri.designsystem.component.incident.MapPin
import id.sigapri.designsystem.component.incident.MediaKind
import id.sigapri.designsystem.component.incident.MediaTile
import id.sigapri.designsystem.component.incident.OfficialBadge
import id.sigapri.designsystem.component.incident.OfficialBadgeSize
import id.sigapri.designsystem.component.incident.OfficialNotice
import id.sigapri.designsystem.component.incident.ReportItem
import id.sigapri.designsystem.component.incident.StatusChip
import id.sigapri.designsystem.component.navigation.BottomNav
import id.sigapri.designsystem.component.navigation.BottomSheet
import id.sigapri.designsystem.component.navigation.Fab
import id.sigapri.designsystem.component.navigation.ModalBottomSheetHost
import id.sigapri.designsystem.component.navigation.PageDots
import id.sigapri.designsystem.component.navigation.TopAppBar
import id.sigapri.designsystem.component.navigation.TopAppBarAction
import id.sigapri.designsystem.component.official.AuditItem
import id.sigapri.designsystem.component.official.AuditKind
import id.sigapri.designsystem.component.official.OfficerModeBar
import id.sigapri.designsystem.component.report.AccuracyChip
import id.sigapri.designsystem.component.report.CategoryAdjustment
import id.sigapri.designsystem.component.report.EmergencyCallout
import id.sigapri.designsystem.component.report.MediaAddTile
import id.sigapri.designsystem.component.report.MyReportCard
import id.sigapri.designsystem.component.report.ReportModeration
import id.sigapri.designsystem.component.report.ReportOutcome
import id.sigapri.designsystem.component.report.ReportStatusTrack
import id.sigapri.designsystem.component.report.UploadItem
import id.sigapri.designsystem.component.report.UploadProgress
import id.sigapri.designsystem.component.report.UploadState
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import id.sigapri.designsystem.preview.SigapPreviewSurface
import id.sigapri.designsystem.preview.SigapPreviews
import id.sigapri.designsystem.theme.SigapDimens
import id.sigapri.designsystem.theme.SigapTheme
import kotlin.math.roundToInt

// Contoh isi memakai copy & data dari design/ui_kits/android (data*.js, layar), bukan teks karangan.

/** Satu seksi katalog: judul + isi. */
@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(SigapDimens.space3)) {
        Text(title, style = SigapTheme.typography.titleM, color = SigapTheme.colors.textPrimary)
        content()
    }
}

/** Seksi katalog komponen, urut sesuai grup design/components. Dipakai katalog, screenshot test, dan uji semantics. */
val ComponentCatalogSections: List<Pair<String, @Composable () -> Unit>> = listOf(
    "core" to { CatalogCore() },
    "incident_chips" to { CatalogIncidentChips() },
    "map_markers" to { CatalogMapMarkers() },
    "incident_cards" to { CatalogIncidentCards() },
    "detail_blocks" to { CatalogDetailBlocks() },
    "feed_card" to { CatalogFeedCard() },
    "feedback" to { CatalogFeedback() },
    "navigation" to { CatalogNavigation() },
    "forms" to { CatalogForms() },
    "report" to { CatalogReport() },
    "my_report" to { CatalogMyReport() },
    "my_report_moderation" to { CatalogMyReportModeration() },
    "alerts_official_brand" to { CatalogAlertsOfficialBrand() },
)

/** Layar katalog komponen (Tahap 2): semua seksi dalam satu daftar gulir. */
@Composable
fun ComponentCatalog(modifier: Modifier = Modifier) {
    Column(
        modifier.background(SigapTheme.colors.surfaceApp).verticalScroll(rememberScrollState()).padding(SigapDimens.screenMargin),
        verticalArrangement = Arrangement.spacedBy(SigapDimens.space8),
    ) { ComponentCatalogSections.forEach { (_, section) -> section() } }
}

@Composable
fun CatalogCore() = Section("core · Button, ButtonRow, IconButton") {
    Button("Saya melihat ini", {}, icon = "visibility", fullWidth = true)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button("Ikuti", {}, variant = ButtonVariant.Secondary, icon = "notifications")
        Button("Lihat semua 23 laporan", {}, variant = ButtonVariant.Tonal)
        Button("Lewati", {}, variant = ButtonVariant.Text)
        Button("Kirim Laporan", {}, enabled = false)
    }
    Button("Masih terjadi", {}, size = ButtonSize.Lg, fullWidth = true)
    Button("Sudah selesai", {}, size = ButtonSize.Lg, variant = ButtonVariant.Secondary, fullWidth = true)
    // Berdampingan bila muat, menumpuk bila tidak (kasus label terpotong di design/uploads).
    ButtonRow(
        secondary = { Button("Ikuti", {}, variant = ButtonVariant.Secondary, icon = "notifications") },
        primary = { Button("Saya melihat ini", {}, icon = "visibility") },
    )
    ButtonRow(
        secondary = { Button("Ikuti", {}, variant = ButtonVariant.Secondary, icon = "notifications") },
        primary = { Button("Kamu sudah mengonfirmasi", {}, variant = ButtonVariant.Tonal, icon = "check") },
    )
    ButtonRow(
        secondary = { Button("Ubah status", {}, variant = ButtonVariant.Secondary, icon = "swap_vert") },
        primary = { Button("Tulis Update Resmi", {}, icon = "edit_note") },
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        IconButton("arrow_back", "Kembali", {})
        IconButton("notifications", "Notifikasi", {}, variant = IconButtonVariant.Surface, badge = IconBadge.Count(3))
        IconButton("my_location", "Lokasi saya", {}, variant = IconButtonVariant.Surface)
        IconButton("add", "Tambah", {}, variant = IconButtonVariant.Filled)
        IconButton("close", "Tutup", {}, variant = IconButtonVariant.Tonal, badge = IconBadge.Dot)
        IconButton("share", "Bagikan", {}, variant = IconButtonVariant.Outlined, enabled = false)
    }
}

@Composable
fun CatalogIncidentChips() = Section("incident · CategoryGlyph, CategoryChip, StatusChip, OfficialBadge, AILabel") {
    StatusKey.entries.forEach { s ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { CategoryKey.entries.forEach { CategoryGlyph(it, status = s, size = 40.dp) } }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CategoryChip(selected = true, onClick = {}, category = CategoryKey.Flood, onMap = true)
        CategoryKey.entries.drop(1).forEach { CategoryChip(selected = false, onClick = {}, category = it) }
        CategoryChip(selected = false, onClick = {}, label = "Riwayat", icon = "history", onMap = true)
        CategoryChip(selected = true, onClick = {}, label = "Laporan saya", icon = "person", count = 2)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StatusChip(status = StatusKey.SingleReport)
        StatusChip(status = StatusKey.Active)
        StatusChip(status = StatusKey.Monitoring, meta = "diperbarui 3 jam lalu")
        StatusChip(status = StatusKey.Resolved)
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OfficialBadge("BPBD DKI Jakarta")
        OfficialBadge("Damkar", size = OfficialBadgeSize.Sm)
        AILabel()
    }
}

@Composable
fun CatalogMapMarkers() = Section("incident · MapPin, ClusterPin") {
    // Satu pin bercaption per baris: di peta nyata caption pin yang berdekatan disembunyikan (map-density.html, Tahap 4).
    @Composable
    fun MapRow(content: @Composable () -> Unit) = Row(
        Modifier.fillMaxWidth().background(SigapTheme.colors.mapLand).padding(top = 20.dp, bottom = 36.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Top,
    ) { content() }
    MapRow {
        MapPin(CategoryKey.Flood, count = 23, onClick = {})
        MapPin(CategoryKey.Road, status = StatusKey.SingleReport, onClick = {})
    }
    MapRow {
        MapPin(CategoryKey.Landslide, status = StatusKey.Monitoring, label = "Mereda · 3 jam lalu", onClick = {})
        MapPin(CategoryKey.Fire, selected = true, onClick = {})
    }
    MapRow {
        MapPin(CategoryKey.Other, status = StatusKey.Resolved, onClick = {})
        ClusterPin(4, categories = listOf(CategoryKey.Flood, CategoryKey.Road, CategoryKey.Fire), onClick = {})
    }
}

@Composable
fun CatalogIncidentCards() = Section("incident · IncidentCard") {
    Column(Modifier.background(SigapTheme.colors.white)) {
        IncidentCard(CategoryKey.Flood, "Banjir · Jl. Jatinegara Barat", subtitle = "Kampung Melayu · 350 m", reports = 23, official = "BPBD DKI Jakarta", onClick = {})
        IncidentCard(CategoryKey.Road, "Jalan tertutup · Jl. Otista Raya", status = StatusKey.SingleReport, subtitle = "Bidara Cina · 1,4 km", reports = 1, onClick = {})
        IncidentCard(CategoryKey.Landslide, "Longsor · Bantaran Ciliwung", status = StatusKey.Monitoring, statusMeta = "3 jam lalu", subtitle = "Kampung Pulo · 900 m", reports = 6, onClick = {})
    }
    IncidentCard(
        CategoryKey.Fire, "Kebakaran rumah tinggal", variant = IncidentCardVariant.Card, subtitle = "Jl. Tegalan, Palmeriam",
        confirmations = 8, reports = 9, official = "Damkar", onClick = {},
    )
}

@Composable
fun CatalogDetailBlocks() = Section("incident · GuidanceBar, OfficialNotice, AISummaryCard, ReportItem, CommentItem, MediaTile") {
    GuidanceBar("Hindari Jl. Jatinegara Barat · genangan 50–70 cm", source = "Imbauan BPBD DKI Jakarta · 15.20")
    GuidanceBar("Beri jalan untuk unit Damkar dari arah Jl. Matraman Raya", source = "Imbauan Damkar Jakarta Timur · 16.40", tone = GuidanceTone.Neutral, icon = "info")
    OfficialNotice("BPBD DKI Jakarta", "Tim sudah di lokasi. Posko pengungsian dibuka di GOR Jatinegara.", time = "15.20", onSource = {})
    AISummaryCard(
        "Genangan 50–70 cm di Jl. Jatinegara Barat sejak 13.40. Warga melaporkan arus deras di dekat Kampung Melayu.",
        updatedText = "6 menit lalu", basis = "23 laporan warga",
    )
    ReportItem(
        name = "Rina S.", distance = "250 m dari lokasi", text = "Air masuk rumah RT 04, setinggi lutut.",
        reportedAt = "14.05", sentAt = "16.40", media = "2 foto", onReport = {},
    )
    CommentItem(agency = "BPBD DKI Jakarta", text = "Posko GOR Jatinegara buka 24 jam.", time = "16.40")
    CommentItem(
        name = "Sari W.", distance = "600 m dari lokasi", text = "Jalur alternatif lewat Jl. Otista masih bisa dilewati motor.",
        time = "17.02", helpfulCount = 12, helpful = true, onHelpful = {}, onReport = {},
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        MediaTile(caption = "16.10", width = 100.dp, height = 100.dp, onOpen = {})
        MediaTile(sensitive = true, width = 100.dp, height = 100.dp)
        MediaTile(kind = MediaKind.Video, duration = "0:15", width = 100.dp, height = 100.dp, onOpen = {})
    }
}

@Composable
fun CatalogFeedCard() = Section("incident · IncidentFeedCard") {
    IncidentFeedCard(
        category = CategoryKey.Flood, title = "Banjir di Jl. Jatinegara Barat", area = "Kampung Melayu",
        distance = "350 m", age = "25 mnt lalu", reports = 23, confirmations = 18, comments = 7,
        official = "BPBD DKI Jakarta", inconsistent = true,
        summary = "Genangan 50–70 cm di Jl. Jatinegara Barat sejak 13.40. Warga melaporkan arus deras di dekat Kampung Melayu dan air masuk ke rumah RT 04.",
        summaryUpdated = "diperbarui 6 menit lalu",
        media = listOf(FeedMedia(), FeedMedia(MediaKind.Video), FeedMedia(sensitive = true), FeedMedia()),
        onOpen = {}, onConfirm = {}, onComment = {},
    )
    IncidentFeedCard(
        category = CategoryKey.Road, status = StatusKey.SingleReport, title = "Jalan tertutup di Jl. Otista Raya",
        area = "Bidara Cina", distance = "1,4 km", age = "kemarin", reports = 1, confirmations = 0,
        confirmed = true, onOpen = {}, onConfirm = {}, onComment = {},
    )
}

@Composable
fun CatalogFeedback() = Section("feedback · OfflineBanner, Snackbar, SystemNote, EmptyState, Skeleton") {
    OfflineBanner("10.32")
    OfflineBanner("10.32", detail = "Kamu tetap bisa melapor.", onRetry = {})
    OfflineBanner("10.32", variant = OfflineBannerVariant.Floating)
    Snackbar("Konfirmasi dicatat. Ini sinyal, bukan verifikasi resmi.")
    Snackbar("Terima kasih. Jawaban \"Masih terjadi\" dicatat.", actionLabel = "Ulangi", onAction = {})
    SystemNote(
        "Kategori disesuaikan menjadi Banjir",
        body = "Kamu memilih Lainnya. Lokasi dan isi laporan lebih cocok dengan kejadian banjir di sekitarnya.",
        time = "17.14", actionLabel = "Kategori ini keliru", onAction = {},
    )
    SystemNote("Laporan belum sejalan soal lokasi", kind = SystemNoteKind.Inconsistency)
    SystemNote("23 laporan digabung jadi satu kejadian", kind = SystemNoteKind.Merge)
    SystemNote("Disembunyikan sementara dari warga lain", kind = SystemNoteKind.Moderation)
    EmptyState("Tidak ada kejadian di sekitarmu", body = "Dalam 2 km dari Kampung Melayu belum ada laporan aktif.", secondaryLabel = "Lihat Riwayat", onSecondary = {})
    EmptyState("Gagal memuat kejadian", variant = EmptyStateVariant.Error, primaryLabel = "Coba lagi", onPrimary = {})
    EmptyState("Belum ada informasi resmi", layout = EmptyStateLayout.Inline, icon = "account_balance")
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Skeleton(circle = true, height = 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Skeleton(height = 14.dp)
            Skeleton(width = 120.dp, height = 12.dp)
        }
    }
}

@Composable
fun CatalogNavigation() = Section("navigation · TopAppBar, BottomNav, Fab, PageDots, BottomSheet") {
    TopAppBar("Laporan Saya")
    TopAppBar(
        "Banjir di Jl. Jatinegara Barat", onBack = {}, divider = true,
        actions = listOf(TopAppBarAction("share", "Bagikan") {}, TopAppBarAction("more_vert", "Lainnya") {}),
    )
    BottomNav(active = "home", onChange = {})
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Fab(onClick = {})
        Fab(onClick = {}, extended = false)
        PageDots(index = 1)
    }
    // Sheet standar (non-modal), mis. daftar kejadian di atas peta.
    Box(Modifier.fillMaxWidth().background(SigapTheme.colors.mapLand).padding(top = 24.dp)) {
        BottomSheet {
            IncidentCard(CategoryKey.Flood, "Banjir · Jl. Jatinegara Barat", subtitle = "Kampung Melayu · 350 m", reports = 23, onClick = {})
        }
    }
    Box(Modifier.fillMaxWidth().height(200.dp)) {
        ModalBottomSheetHost(title = "Masih terjadi?", onDismiss = {}) {
            Text(
                "Banjir di Jl. Bidara Raya masih terjadi?",
                Modifier.padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                style = SigapTheme.typography.headlineL,
                color = SigapTheme.colors.ink1,
            )
        }
    }
}

@Composable
fun CatalogForms() = Section("forms · TextField, TextArea, PhoneField, OtpInput, Switch, Slider, RadioOption") {
    TextField("", {}, label = "Nama area", placeholder = "Contoh: Sekolah anak", leadingIcon = "home")
    TextField("andi@bpbd", {}, label = "Email dinas", error = "Gunakan email dinas resmi, misalnya nama@bpbd.jakarta.go.id")
    TextArea("", {}, placeholder = "Contoh: Air setinggi lutut di depan pasar, motor tidak bisa lewat.", helper = "Tulis yang kamu lihat langsung.")
    PhoneField("8123456789", {}, helper = "Kami kirim kode 6 digit lewat SMS.")
    OtpInput("123", {})
    OtpInput("000000", {}, error = true)
    Switch(true, {}, label = "Unggah hanya via Wi-Fi", description = "Foto di bawah 1 MB tetap dikirim lewat data seluler.")
    Switch(false, {}, label = "Tampilkan sebagai Anonim")
    Row { Switch(true, {}); Switch(false, {}); Switch(true, {}, enabled = false) }
    Slider(
        1000f, {}, label = "Radius", min = 500f, max = 3000f, step = 500f,
        marks = listOf(SliderMark(500f, "500 m"), SliderMark(1000f, "1 km"), SliderMark(2000f, "2 km"), SliderMark(3000f, "3 km")),
        format = { v -> if (v < 1000f) "${v.roundToInt()} m" else (v / 1000f).toString().removeSuffix(".0").replace('.', ',') + " km" },
    )
    RadioOption("Berlangsung", selected = true, onSelect = {}, trailing = { StatusChip(status = StatusKey.Active) })
    RadioOption("Mereda", selected = false, onSelect = {})
    RadioOption("Selesai", selected = false, onSelect = {}, enabled = false)
}

@Composable
fun CatalogReport() = Section("report · AccuracyChip, EmergencyCallout, MediaAddTile, UploadProgress, ReportStatusTrack") {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AccuracyChip(15)
        AccuracyChip(40)
    }
    EmergencyCallout(onCall = {})
    MediaAddTile(onClick = {})
    UploadProgress("Foto 1", state = UploadState.Waiting)
    UploadProgress("Foto 2", state = UploadState.Uploading, progress = 0.64f, sizeText = "410 dari 640 KB")
    UploadProgress("Foto 3", state = UploadState.Retrying, progress = 0.3f)
    UploadProgress("Foto 4", state = UploadState.Done)
    (0..3).forEach { ReportStatusTrack(step = it) }
    ReportStatusTrack(step = 3, outcome = ReportOutcome.New)
}

@Composable
fun CatalogMyReport() = Section("report · MyReportCard") {
    MyReportCard(
        CategoryKey.Flood, "Jl. Kemanggisan Raya", "17.12", step = 0,
        text = "Air setinggi lutut di depan pasar, motor tidak bisa lewat.",
        media = listOf(UploadItem("Foto 1"), UploadItem("Foto 2", state = UploadState.Uploading, progress = 0.64f, sizeText = "410 dari 640 KB")),
        highlight = true,
    )
    MyReportCard(
        CategoryKey.Other, "Jl. Kemanggisan Ilir", "14.05", sentAt = "14.20", step = 3,
        incidentTitle = "Banjir Jalan Kemanggisan Raya", outcomeDetail = "Bersama 14 laporan warga lain",
        adjustment = CategoryAdjustment(
            "Kategori disesuaikan menjadi Banjir",
            "Kamu memilih Lainnya. Lokasi dan isi laporan lebih cocok dengan kejadian banjir di sekitarnya.", "17.14",
        ),
        onDisputeCategory = {}, onOpenIncident = {},
    )
}

@Composable
fun CatalogMyReportModeration() = Section("report · MyReportCard (moderasi)") {
    MyReportCard(
        CategoryKey.Road, "Jl. Palmerah Utara", "Kemarin, 08.10", sentAt = "08.10", step = 3, outcome = ReportOutcome.New,
        text = "Ada galian kabel, satu lajur ditutup. Kendaraan antre sampai depan pasar.",
        incidentTitle = "Jalan tertutup Jl. Palmerah Utara", outcomeDetail = "Laporan pertama untuk kejadian ini.",
        moderation = ReportModeration(time = "Kemarin, 19.50", removed = true, reason = "tidak ada konfirmasi warga sekitar"),
        onAppeal = {}, onOpenIncident = {},
    )
}

@Composable
fun CatalogAlertsOfficialBrand() = Section("alerts · official · brand") {
    NotificationItem(
        "Banjir 400 m dari Rumah", body = "11 laporan warga di Jl. Bidara Raya.", time = "17.02",
        context = "Area Pantau · Rumah", category = CategoryKey.Flood, unread = true, onClick = {},
    )
    NotificationItem("Update resmi", body = "Posko pengungsian dibuka di GOR Jatinegara.", time = "16.40", icon = "account_balance", agency = "BPBD DKI Jakarta", onClick = {})
    WatchAreaItem(
        "Rumah", enabled = true, onToggle = {}, address = "Jl. Bidara Raya, Bidara Cina", radiusText = "1 km",
        activeCount = 2, note = "Diperbarui 16.52 saat aplikasi dibuka", onEdit = {},
    )
    WatchAreaItem("Kantor", kind = WatchAreaKind.Work, enabled = false, onToggle = {}, radiusText = "500 m", note = "Notifikasi mati", onEdit = {})
    OfficerModeBar("BPBD DKI Jakarta", officer = "Andi P.")
    Column {
        AuditItem(
            "BPBD DKI Jakarta · Andi P.", "Status diubah Belum terkonfirmasi → Berlangsung", official = true,
            kind = AuditKind.Status, reason = "Tim sudah di lokasi", time = "13.58",
        )
        AuditItem("Sistem SIGAP · aturan otomatis", "23 laporan digabung", kind = AuditKind.Merge, time = "13.52", last = true)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Logo(height = 28.dp, tagline = true)
        Logo(variant = LogoVariant.AppIcon, height = 48.dp)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Logo(variant = LogoVariant.Mark)
        Logo(variant = LogoVariant.Wordmark, height = 24.dp)
        Box(Modifier.background(SigapTheme.colors.navy900).padding(8.dp)) { Logo(onDark = true, height = 24.dp) }
    }
}

@SigapPreviews
@Composable
private fun ComponentCatalogPreview() = SigapPreviewSurface { ComponentCatalog() }
