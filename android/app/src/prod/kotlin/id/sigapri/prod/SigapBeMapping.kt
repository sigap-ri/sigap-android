package id.sigapri.prod

import id.sigapri.core.model.ActorType
import id.sigapri.core.model.AiSummary
import id.sigapri.core.model.AppNotification
import id.sigapri.core.model.AuditEntry
import id.sigapri.core.model.AuthorType
import id.sigapri.core.model.Category
import id.sigapri.core.model.ChangeKind
import id.sigapri.core.model.Comment
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.MediaItem
import id.sigapri.core.model.MediaPreview
import id.sigapri.core.model.NotificationType
import id.sigapri.core.model.OtherSubtype
import id.sigapri.core.model.ProcessingState
import id.sigapri.core.model.PublicReport
import java.time.Instant

/*
 * Pemetaan sigap-be → model domain.
 * Kategori sigap-be lebih kasar (bencana, infrastruktur, …) dari kategori aplikasi, jadi jenis persisnya ditulis di
 * awal deskripsi laporan ("Banjir: …") dan dikenali kembali dari judul/deskripsi.
 */

private data class Kind(
    val category: Category,
    val subtype: OtherSubtype?,
    val label: String,
    val kategori: String,
    val urgensi: String,
    val pattern: Regex,
)

private fun kind(c: Category, s: OtherSubtype?, label: String, kategori: String, urgensi: String, pattern: String) =
    Kind(c, s, label, kategori, urgensi, Regex("""\b(?:$pattern)\b""", RegexOption.IGNORE_CASE))

private val KINDS = listOf(
    kind(Category.FIRE, null, "Kebakaran", "bencana", "darurat", "kebakaran|terbakar|api"),
    kind(Category.FLOOD, null, "Banjir", "bencana", "tinggi", "banjir|genangan|tergenang"),
    kind(Category.LANDSLIDE, null, "Longsor", "bencana", "darurat", "longsor"),
    kind(Category.ROAD, null, "Jalan rusak/tertutup", "infrastruktur", "sedang", "jalan (?:rusak|berlubang|tertutup|ditutup|ambles|putus)"),
    kind(Category.OTHER, OtherSubtype.POHON_TUMBANG, "Pohon tumbang", "bencana", "sedang", "pohon tumbang"),
    kind(Category.OTHER, OtherSubtype.LISTRIK_PADAM, "Listrik padam", "infrastruktur", "sedang", "listrik padam|mati listrik|padam"),
    kind(Category.OTHER, OtherSubtype.GEMPA, "Gempa", "bencana", "darurat", "gempa"),
    kind(Category.OTHER, OtherSubtype.ANGIN_KENCANG, "Angin kencang", "bencana", "sedang", "angin kencang|puting beliung"),
    kind(Category.OTHER, OtherSubtype.KECELAKAAN, "Kecelakaan", "kecelakaan", "tinggi", "kecelakaan|tabrakan"),
)
private val LAIN = kind(Category.OTHER, OtherSubtype.LAIN_LAIN, "Lain-lain", "lainnya", "sedang", "lain-lain")

private fun kindOf(category: Category, subtype: OtherSubtype?): Kind = KINDS.firstOrNull { it.category == category && it.subtype == subtype } ?: LAIN

/** Jenis yang paling dulu disebut di [text]; tanpa petunjuk → tebakan dari [kategori]. */
private fun inferKind(kategori: String, text: String?): Kind =
    KINDS.mapNotNull { k -> k.pattern.find(text.orEmpty())?.let { it.range.first to k } }.minByOrNull { it.first }?.second ?: when (kategori) {
        "infrastruktur" -> kindOf(Category.ROAD, null)
        "kecelakaan" -> kindOf(Category.OTHER, OtherSubtype.KECELAKAAN)
        else -> LAIN
    }

internal fun kategoriOf(c: Category, s: OtherSubtype?): String = kindOf(c, s).kategori
internal fun urgensiOf(c: Category, s: OtherSubtype?): String = kindOf(c, s).urgensi

/** Deskripsi wajib terisi di sigap-be; laporan tanpa teks memakai nama jenisnya. */
internal fun deskripsiOf(c: Category, s: OtherSubtype?, text: String): String =
    kindOf(c, s).label.let { if (text.isBlank()) it else "$it: ${text.trim()}" }

/** Teks asli pelapor tanpa awalan jenis dari [deskripsiOf]. */
private fun stripLabel(deskripsi: String): String =
    (KINDS + LAIN).firstOrNull { deskripsi.startsWith(it.label + ": ") }?.let { deskripsi.removePrefix(it.label + ": ") } ?: deskripsi

internal fun MyReportDto.kind(): Pair<Category, OtherSubtype?> = inferKind(kategori, deskripsi).let { it.category to it.subtype }
internal fun MyReportDto.text(): String = stripLabel(deskripsi)
internal val MyReportDto.processingState: ProcessingState
    get() = when {
        kejadian == null -> ProcessingState.MATCHING
        kejadian.jumlahLaporan > 1 -> ProcessingState.MERGED
        else -> ProcessingState.NEW_INCIDENT
    }

/** Id kejadian semu untuk laporan yang belum dikelompokkan sigap-ai: tetap tampil sebagai "Belum terkonfirmasi". */
internal const val REPORT_PREFIX = "report:"

private fun instant(iso: String): Instant = Instant.parse(iso)

internal fun KejadianDto.toIncident(): Incident {
    val k = inferKind(kategori, judul)
    val resolved = status != "aktif"
    val ended = instant(selesaiAt ?: berakhirAt)
    return Incident(
        id = kejadianId,
        title = judul ?: "${k.label} di ${alamat ?: wilayah.nama}",
        canonicalCategory = k.category,
        subtype = k.subtype,
        status = if (resolved) IncidentStatus.RESOLVED else if (isMarker) IncidentStatus.ACTIVE else IncidentStatus.SINGLE_REPORT,
        statusChangedAt = if (resolved) ended else instant(createdAt),
        center = GeoPoint(lat, lng),
        street = alamat ?: wilayah.nama,
        areaShort = wilayah.nama,
        areaLong = wilayah.nama,
        startedAt = instant(createdAt),
        lastReportAt = instant(laporanTerakhirAt),
        lastActivityAt = instant(updatedAt),
        resolvedAt = ended.takeIf { resolved },
        reportCount = jumlahLaporan,
        corroborationCount = konfirmasiCount,
        commentCount = commentCount,
        mediaCount = mediaCount,
        mediaPreview = listOfNotNull(thumbUrl?.let { MediaPreview(thumbUrl = it) }),
        commentsOpen = !resolved,
        viewerParticipated = myVote != 0,
    )
}

internal fun ReportDto.toIncident(): Incident {
    val k = inferKind(kategori, deskripsi)
    val at = instant(createdAt)
    return Incident(
        id = REPORT_PREFIX + reportId,
        title = "${k.label} di ${alamat ?: wilayah.nama}",
        canonicalCategory = k.category,
        subtype = k.subtype,
        status = IncidentStatus.SINGLE_REPORT,
        statusChangedAt = at,
        center = GeoPoint(lat, lng),
        street = alamat ?: wilayah.nama,
        areaShort = wilayah.nama,
        areaLong = wilayah.nama,
        startedAt = at,
        lastReportAt = at,
        lastActivityAt = at,
        reportCount = 1,
        corroborationCount = benarCount,
        commentCount = commentCount,
        mediaCount = mediaCount,
        mediaPreview = listOfNotNull(thumbUrl?.let { MediaPreview(thumbUrl = it) }),
        viewerParticipated = myVote != 0,
    )
}

/** Nama anonim sesuai yang dikenali Detail (`isAnonymousName`). */
private val UserDto.displayName: String get() = if (nama == "Anonim") "Warga (anonim)" else nama

internal fun publicReport(id: String, deskripsi: String, user: UserDto, createdAt: String, photos: Int) =
    PublicReport(id = id, displayName = user.displayName, text = stripLabel(deskripsi), reportedAt = instant(createdAt), receivedAt = instant(createdAt), photoCount = photos)

internal fun MediaDto.toMedia(user: UserDto, createdAt: String) =
    MediaItem(id = mediaId, capturedAt = instant(createdAt), reporterName = user.displayName, url = url, thumbUrl = thumbUrl ?: url)

internal fun CommentDto.toComment() =
    Comment(id = commentId, authorType = AuthorType.CITIZEN, displayName = user.displayName, text = body, createdAt = instant(createdAt))

/** Kronologi buatan sigap-ai → kartu "Ringkasan AI" (selalu berlabel di UI). */
internal fun KejadianDto.aiSummary(): AiSummary? {
    val items = kronologi.orEmpty()
    if (items.isEmpty()) return null
    return AiSummary(
        summary = items.joinToString("\n") { "${it.waktu.replace(':', '.')} · ${it.ringkasan}" },
        generatedAt = instant(updatedAt),
        basisReportCount = items.flatMapTo(HashSet()) { it.reportIds.orEmpty() }.size,
    )
}

internal fun KejadianDto.changes(): List<AuditEntry> = buildList {
    if (status != "aktif") {
        val action = if (status == "selesai") "Ditandai selesai oleh warga" else "Ditutup karena tidak ada kabar baru"
        add(AuditEntry("$kejadianId-akhir", instant(selesaiAt ?: berakhirAt), ActorType.SYSTEM, "Sistem SIGAP", kind = ChangeKind.STATUS, action = action))
    }
    add(AuditEntry("$kejadianId-awal", instant(createdAt), ActorType.SYSTEM, "Sistem SIGAP", kind = ChangeKind.CREATE, action = "Kejadian dibuat dari laporan warga"))
}

internal fun NotificationDto.toNotification(): AppNotification {
    val (type, icon, context) = when (tipe) {
        "ringkasan_kota" -> Triple(NotificationType.AREA_NEW_INCIDENT, "radar", "Area Pantau")
        "komentar" -> Triple(NotificationType.MY_REPORT_MERGED, "forum", "Laporan Saya")
        "jadi_marker" -> Triple(NotificationType.MY_REPORT_NEW_INCIDENT, "add_location", "Laporan Saya")
        else -> Triple(NotificationType.FOLLOWING_STATUS, "swap_vert", "Laporan Saya")
    }
    return AppNotification(
        id = notifId, type = type, incidentId = kejadianId ?: reportId?.let { REPORT_PREFIX + it }, icon = icon, context = context,
        title = judul, createdAt = instant(createdAt), read = isRead,
    )
}
