package id.sigapri.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import id.sigapri.core.format.SigapFormat
import id.sigapri.core.model.Category
import id.sigapri.core.model.ChangeKind
import id.sigapri.core.model.Incident
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.MediaKind
import id.sigapri.core.model.MediaPreview
import id.sigapri.core.model.OtherSubtype
import id.sigapri.designsystem.component.incident.FeedMedia
import id.sigapri.designsystem.component.official.AuditKind
import id.sigapri.designsystem.model.CategoryKey
import id.sigapri.designsystem.model.StatusKey
import java.time.Instant
import id.sigapri.designsystem.component.incident.MediaKind as DsMediaKind
import id.sigapri.designsystem.model.OtherSubtype as DsSubtype

/* Pemetaan model domain (:core) → kunci visual design system (:designsystem). */

val Category.key: CategoryKey
    get() = when (this) {
        Category.FIRE -> CategoryKey.Fire
        Category.FLOOD -> CategoryKey.Flood
        Category.ROAD -> CategoryKey.Road
        Category.LANDSLIDE -> CategoryKey.Landslide
        Category.OTHER -> CategoryKey.Other
    }

val IncidentStatus.key: StatusKey
    get() = when (this) {
        IncidentStatus.SINGLE_REPORT -> StatusKey.SingleReport
        IncidentStatus.ACTIVE -> StatusKey.Active
        IncidentStatus.MONITORING -> StatusKey.Monitoring
        IncidentStatus.RESOLVED -> StatusKey.Resolved
    }

val OtherSubtype.key: DsSubtype
    get() = when (this) {
        OtherSubtype.POHON_TUMBANG -> DsSubtype.FallenTree
        OtherSubtype.LISTRIK_PADAM -> DsSubtype.PowerOutage
        OtherSubtype.GEMPA -> DsSubtype.Earthquake
        OtherSubtype.ANGIN_KENCANG -> DsSubtype.StrongWind
        OtherSubtype.KECELAKAAN -> DsSubtype.Accident
        OtherSubtype.LAIN_LAIN -> DsSubtype.Other
    }

val MediaKind.key: DsMediaKind get() = if (this == MediaKind.VIDEO) DsMediaKind.Video else DsMediaKind.Photo

fun MediaPreview.toFeedMedia() = FeedMedia(kind.key, sensitive)

val ChangeKind.key: AuditKind
    get() = when (this) {
        ChangeKind.STATUS -> AuditKind.Status
        ChangeKind.UPDATE -> AuditKind.Update
        ChangeKind.MERGE -> AuditKind.Merge
        ChangeKind.SPLIT -> AuditKind.Split
        ChangeKind.CREATE -> AuditKind.Create
    }

@Composable @ReadOnlyComposable
fun categoryLabel(c: Category): String = stringResource(c.key.labelRes)

/** Label kategori kejadian: subtipe untuk Lainnya ("Pohon tumbang"), selain itu kategori. */
@Composable @ReadOnlyComposable
fun incidentCategoryLabel(i: Incident): String =
    i.subtype?.takeIf { i.canonicalCategory == Category.OTHER }?.let { stringResource(it.key.labelRes) } ?: categoryLabel(i.canonicalCategory)

/** Keterangan status kejadian (data.js `statusMeta`): umur sejak status berubah untuk Mereda/Selesai. */
fun statusMeta(i: Incident, now: Instant): String? = when (i.status) {
    IncidentStatus.MONITORING -> SigapFormat.ageShort(i.statusChangedAt, now)
    IncidentStatus.RESOLVED -> SigapFormat.ageShort(i.resolvedAt ?: i.statusChangedAt, now)
    else -> null
}

/** Label pin (data.js `pinLabel`): "Belum terkonfirmasi", "Mereda · 3 jam lalu", "Selesai · kemarin"; Berlangsung tanpa label. */
@Composable @ReadOnlyComposable
fun pinLabel(i: Incident, now: Instant): String? {
    val status = stringResource(i.status.key.labelRes)
    val sep = stringResource(id.sigapri.designsystem.R.string.sigap_meta_separator)
    return when (i.status) {
        IncidentStatus.ACTIVE -> null
        IncidentStatus.SINGLE_REPORT -> status
        else -> statusMeta(i, now)?.let { status + sep + it } ?: status
    }
}
