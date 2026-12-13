package id.sigapri.designsystem.catalog

import id.sigapri.designsystem.theme.CssTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Setiap komponen di design/components punya padanan View system di :designsystem (CLAUDE.md #31): kelas View, fungsi
 * `bind…` untuk layout `sigap_*.xml`, atau style/resource. Peta di bawah = nama design → identifier padanannya.
 */
class ComponentCoverageTest {
    private val repo = CssTokens.repoRoot()
    private val designNames = File(repo, "design/components").walkTopDown()
        .filter { it.name.endsWith(".d.ts") }
        .map { it.name.removeSuffix(".d.ts") }
        .toSortedSet()
    private val sources = File(repo, "android/designsystem/src/main").walkTopDown()
        .filter { it.extension == "kt" || it.extension == "xml" }
        .joinToString("\n") { it.readText() }

    private val padanan = mapOf(
        "AccuracyChip" to "class AccuracyChipView",
        "AILabel" to "class AILabelView",
        "AISummaryCard" to "fun View.bindAiSummary",
        "AuditItem" to "fun View.bindAudit",
        "BottomNav" to "name=\"Widget.Sigap.BottomNav\"",
        "BottomSheet" to "abstract class SigapSheetFragment",
        "Button" to "class SigapButton",
        "CategoryChip" to "class CategoryChipView",
        "CategoryGlyph" to "class CategoryGlyphView",
        "ClusterPin" to "class ClusterPinView",
        "CommentItem" to "fun View.bindComment",
        "EmergencyCallout" to "class EmergencyCalloutView",
        "EmptyState" to "class EmptyStateView",
        "Fab" to "name=\"Widget.Sigap.Fab\"",
        "GuidanceBar" to "fun View.bindGuidance",
        "Icon" to "class SigapIconView",
        "IconButton" to "name=\"Widget.Sigap.IconButton\"",
        "IncidentCard" to "fun View.bindIncidentRow",
        "IncidentFeedCard" to "fun View.bindFeedCard",
        "Logo" to "name=\"sigap_logo_tile\"",
        "MapPin" to "class MapPinView",
        "MediaAddTile" to "class MediaAddTileView",
        "MediaTile" to "class MediaTileView",
        "MyReportCard" to "fun View.bindMyReportCard",
        "NotificationItem" to "fun View.bindNotification",
        "OfficerModeBar" to "fun View.bindOfficerBar",
        "OfficialBadge" to "class OfficialBadgeView",
        "OfficialNotice" to "fun View.bindOfficialNotice",
        "OfflineBanner" to "class OfflineBannerView",
        "OtpInput" to "class OtpInputView",
        "PageDots" to "class PageDotsView",
        "PhoneField" to "class PhoneFieldView",
        "RadioOption" to "class RadioOptionView",
        "ReportItem" to "fun View.bindReportItem",
        "ReportStatusTrack" to "sigap_my_status_bar",
        "Skeleton" to "fun View.startSkeletonPulse",
        "Slider" to "class SigapSliderView",
        "Snackbar" to "fun View.sigapSnackbar",
        "StatusChip" to "class StatusChipView",
        "Switch" to "class SwitchRowView",
        "SystemNote" to "fun View.bindSystemNote",
        "TextArea" to "class SigapTextArea",
        "TextField" to "class SigapTextField",
        "TopAppBar" to "name=\"Widget.Sigap.Toolbar\"",
        "UploadProgress" to "fun View.bindUpload",
        "WatchAreaItem" to "class WatchAreaItemView",
    )

    @Test
    fun setiapKomponenDesignAdaPadananView() {
        assertEquals("jumlah komponen di design/components", 46, designNames.size)
        assertEquals("komponen tanpa entri peta", emptyList<String>(), designNames.filterNot { it in padanan })
        val missing = padanan.filterValues { it !in sources }.keys
        assertTrue("Padanan View tidak ditemukan: $missing", missing.isEmpty())
    }

    @Test
    fun tidakAdaComposeTersisa() {
        assertTrue("Masih ada impor androidx.compose di :designsystem", "import androidx.compose" !in sources)
    }
}
