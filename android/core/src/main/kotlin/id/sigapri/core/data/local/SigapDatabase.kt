package id.sigapri.core.data.local

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteColumn
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.AutoMigrationSpec

@Database(
    entities = [OutboxReportEntity::class, OutboxPhotoEntity::class, CachedIncidentEntity::class, SyncMetaEntity::class],
    version = 2,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2, spec = SigapDatabase.DropSimilarColumns::class)],
)
abstract class SigapDatabase : RoomDatabase() {
    abstract fun outbox(): OutboxDao
    abstract fun incidentCache(): IncidentCacheDao
    abstract fun syncMeta(): SyncMetaDao

    /** v2: kolom sheet "Ada laporan serupa" dibuang — penggabungan otomatis (Keputusan tambahan #22). */
    @DeleteColumn(tableName = "outbox_report", columnName = "similarAnswer")
    @DeleteColumn(tableName = "outbox_report", columnName = "similarIncidentId")
    @DeleteColumn(tableName = "outbox_report", columnName = "similarAnswerSent")
    class DropSimilarColumns : AutoMigrationSpec

    companion object {
        fun create(context: Context): SigapDatabase =
            Room.databaseBuilder(context, SigapDatabase::class.java, "sigap.db").build()

        fun inMemory(context: Context): SigapDatabase =
            Room.inMemoryDatabaseBuilder(context, SigapDatabase::class.java).allowMainThreadQueries().build()
    }
}

/** Kunci [SyncMetaEntity]. */
object SyncKeys {
    /** Epoch ms sukses terakhir memuat kejadian — banner "Offline · data terakhir HH.MM". */
    const val INCIDENTS_LAST_SYNC = "incidents_last_sync"
}
