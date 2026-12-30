package id.sigapri.core.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import id.sigapri.core.model.Category
import id.sigapri.core.model.PhotoUploadState
import id.sigapri.core.model.ReportSyncState
import kotlinx.coroutines.flow.Flow

@Dao
interface OutboxDao {
    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertReport(report: OutboxReportEntity)

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertPhotos(photos: List<OutboxPhotoEntity>)

    /** Satu transaksi: laporan + fotonya tersimpan bersama atau tidak sama sekali. */
    @Transaction
    suspend fun insertReportWithPhotos(report: OutboxReportEntity, photos: List<OutboxPhotoEntity>) {
        require(photos.size <= MAX_PHOTOS) { "Maksimal $MAX_PHOTOS foto per laporan" }
        insertReport(report)
        if (photos.isNotEmpty()) insertPhotos(photos)
    }

    @Transaction
    @Query("SELECT * FROM outbox_report ORDER BY reportedAt DESC")
    fun observeAll(): Flow<List<OutboxReportWithPhotos>>

    @Transaction
    @Query("SELECT * FROM outbox_report WHERE id = :id")
    suspend fun get(id: String): OutboxReportWithPhotos?

    @Transaction
    @Query("SELECT * FROM outbox_report WHERE id = :id")
    fun observe(id: String): Flow<OutboxReportWithPhotos?>

    /** Alamat dari server hanya mengisi yang masih kosong (alamat hasil geocode HP tidak ditimpa). */
    @Query(
        "UPDATE outbox_report SET placeStreet = COALESCE(placeStreet, :street), placeArea = COALESCE(placeArea, :area) " +
            "WHERE id = :id",
    )
    suspend fun fillPlace(id: String, street: String?, area: String?)

    @Query("UPDATE outbox_report SET moderationJson = :moderationJson WHERE id = :id")
    suspend fun setModeration(id: String, moderationJson: String?)

    @Query("UPDATE outbox_report SET adjustmentJson = :adjustmentJson WHERE id = :id")
    suspend fun setAdjustment(id: String, adjustmentJson: String?)

    @Query("DELETE FROM outbox_report")
    suspend fun deleteAllReports()

    @Query("DELETE FROM outbox_photo")
    suspend fun deleteAllPhotos()

    /** Menu debug (mock): mengosongkan "Laporan Saya". */
    @Transaction
    suspend fun deleteAll() {
        deleteAllPhotos()
        deleteAllReports()
    }

    @Query("SELECT * FROM outbox_report WHERE syncState IN ('QUEUED', 'SENT', 'MATCHING')")
    suspend fun unfinished(): List<OutboxReportEntity>

    @Query("SELECT COUNT(*) FROM outbox_report")
    suspend fun count(): Int

    /** Laporan yang belum diterima server ("1 laporan menunggu dikirim" di banner offline Beranda); yang ditolak tidak dihitung. */
    @Query("SELECT COUNT(*) FROM outbox_report WHERE receivedAt IS NULL AND adjustmentJson IS NULL")
    fun observePendingCount(): Flow<Int>

    /** Tandai terkirim — hanya sekali (receivedAt pertama dari server dipertahankan). */
    @Query(
        "UPDATE outbox_report SET receivedAt = :receivedAt, syncState = :state, attemptCount = attemptCount + 1, " +
            "lastError = NULL, adjustmentJson = NULL WHERE id = :id AND receivedAt IS NULL",
    )
    suspend fun markSent(id: String, receivedAt: Long, state: ReportSyncState): Int

    @Query("UPDATE outbox_report SET attemptCount = attemptCount + 1, lastError = :error WHERE id = :id")
    suspend fun markAttemptFailed(id: String, error: String?)

    @Query(
        "UPDATE outbox_report SET syncState = :state, incidentId = :incidentId, incidentTitle = :incidentTitle, " +
            "canonicalCategory = :canonicalCategory, outcomeDetail = :outcomeDetail, moderationJson = :moderationJson, " +
            "adjustmentJson = :adjustmentJson WHERE id = :id",
    )
    suspend fun updateStatus(
        id: String,
        state: ReportSyncState,
        incidentId: String?,
        incidentTitle: String?,
        canonicalCategory: Category?,
        outcomeDetail: String?,
        moderationJson: String?,
        adjustmentJson: String?,
    )

    @Query("SELECT * FROM outbox_photo WHERE id = :id")
    suspend fun photo(id: String): OutboxPhotoEntity?

    @Query("SELECT * FROM outbox_photo WHERE reportId = :reportId ORDER BY position")
    suspend fun photosOf(reportId: String): List<OutboxPhotoEntity>

    @Query("SELECT * FROM outbox_photo WHERE state != 'DONE'")
    suspend fun unfinishedPhotos(): List<OutboxPhotoEntity>

    @Query("UPDATE outbox_photo SET state = :state, progress = :progress, bytesUploaded = :bytesUploaded WHERE id = :id")
    suspend fun updatePhoto(id: String, state: PhotoUploadState, progress: Float, bytesUploaded: Long)

    @Query("UPDATE outbox_photo SET state = 'RETRYING', attemptCount = attemptCount + 1 WHERE id = :id")
    suspend fun markPhotoRetrying(id: String)

    @Query("DELETE FROM outbox_photo WHERE id = :id")
    suspend fun deletePhoto(id: String)

    companion object {
        const val MAX_PHOTOS = 3
    }
}

@Dao
interface IncidentCacheDao {
    @Upsert
    suspend fun upsertAll(items: List<CachedIncidentEntity>)

    @Query("SELECT * FROM cached_incident")
    fun observeAll(): Flow<List<CachedIncidentEntity>>

    @Query("SELECT * FROM cached_incident")
    suspend fun all(): List<CachedIncidentEntity>

    @Query("SELECT * FROM cached_incident WHERE id = :id")
    suspend fun get(id: String): CachedIncidentEntity?

    @Query("SELECT * FROM cached_incident WHERE id = :id")
    fun observe(id: String): Flow<CachedIncidentEntity?>

    @Query("UPDATE cached_incident SET detailJson = :detailJson, updatedAt = :updatedAt WHERE id = :id")
    suspend fun putDetail(id: String, detailJson: String, updatedAt: Long): Int

    @Query("DELETE FROM cached_incident WHERE id IN (:ids)")
    suspend fun delete(ids: List<String>)

    @Query("DELETE FROM cached_incident")
    suspend fun deleteAll()
}

@Dao
interface SyncMetaDao {
    @Upsert
    suspend fun put(meta: SyncMetaEntity)

    @Query("SELECT value FROM sync_meta WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Query("SELECT value FROM sync_meta WHERE `key` = :key")
    fun observe(key: String): Flow<String?>

    @Query("DELETE FROM sync_meta WHERE `key` = :key")
    suspend fun delete(key: String)
}
