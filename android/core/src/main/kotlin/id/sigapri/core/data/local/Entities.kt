package id.sigapri.core.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import id.sigapri.core.model.Category
import id.sigapri.core.model.OtherSubtype
import id.sigapri.core.model.PhotoUploadState
import id.sigapri.core.model.ReportSyncState

/**
 * Outbox laporan (CLAUDE.md » Offline-first). Baris ditulis SEBELUM apa pun ditampilkan/ditanyakan.
 * - [id] UUID klien = kunci idempotensi setiap percobaan kirim.
 * - [reportedAt] jam HP (epoch ms UTC), tidak pernah berubah; [receivedAt] diisi dari respons server.
 * - [reporterCategory] pilihan pelapor, tidak pernah ditimpa; [canonicalCategory] dari server, terpisah.
 */
@Entity(tableName = "outbox_report")
data class OutboxReportEntity(
    @PrimaryKey val id: String,
    val reporterCategory: Category,
    val reporterSubtype: OtherSubtype?,
    val text: String,
    val lat: Double,
    val lng: Double,
    val accuracyM: Int?,
    val pinShiftM: Int,
    val anonymous: Boolean,
    val wifiOnlyMedia: Boolean,
    val reportedAt: Long,
    val receivedAt: Long? = null,
    val syncState: ReportSyncState = ReportSyncState.QUEUED,
    val attemptCount: Int = 0,
    val lastError: String? = null,
    val incidentId: String? = null,
    val incidentTitle: String? = null,
    val canonicalCategory: Category? = null,
    val outcomeDetail: String? = null,
    val placeStreet: String? = null,
    val placeArea: String? = null,
    val moderationJson: String? = null,
    val adjustmentJson: String? = null,
)

/** Foto per laporan, status unggah per file (terpisah dari status teks). Maks 3 per laporan (posisi 0–2). */
@Entity(
    tableName = "outbox_photo",
    foreignKeys = [
        ForeignKey(entity = OutboxReportEntity::class, parentColumns = ["id"], childColumns = ["reportId"], onDelete = ForeignKey.CASCADE),
    ],
    indices = [Index("reportId"), Index(value = ["reportId", "position"], unique = true)],
)
data class OutboxPhotoEntity(
    @PrimaryKey val id: String,
    val reportId: String,
    val position: Int,
    val localPath: String,
    val bytesTotal: Long?,
    val bytesUploaded: Long = 0,
    val state: PhotoUploadState = PhotoUploadState.WAITING,
    val progress: Float = 0f,
    val attemptCount: Int = 0,
)

data class OutboxReportWithPhotos(
    @Embedded val report: OutboxReportEntity,
    @Relation(parentColumn = "id", entityColumn = "reportId") val photos: List<OutboxPhotoEntity>,
)

/** Cache kejadian terdekat untuk mode offline ("Offline · data terakhir HH.MM"). JSON = model domain. */
@Entity(tableName = "cached_incident")
data class CachedIncidentEntity(
    @PrimaryKey val id: String,
    val json: String,
    val detailJson: String? = null,
    val updatedAt: Long,
)

/** Metadata sinkron: waktu sukses terakhir, lokasi terakhir, dll. */
@Entity(tableName = "sync_meta")
data class SyncMetaEntity(@PrimaryKey val key: String, val value: String)
