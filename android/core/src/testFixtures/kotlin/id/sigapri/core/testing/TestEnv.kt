package id.sigapri.core.testing

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import androidx.core.graphics.createBitmap
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.workDataOf
import id.sigapri.core.data.fake.FakeBackend
import id.sigapri.core.data.fake.FixtureSource
import id.sigapri.core.data.fake.SessionStore
import id.sigapri.core.data.local.SigapDatabase
import id.sigapri.core.data.remote.AuthSession
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.platform.IdGenerator
import id.sigapri.core.platform.NetworkSimulator
import id.sigapri.core.platform.SigapClock
import id.sigapri.core.work.KEY_PHOTO_ID
import id.sigapri.core.work.KEY_REPORT_ID
import id.sigapri.core.work.OutboxScheduler
import id.sigapri.core.work.OutboxWorkerDeps
import id.sigapri.core.work.SigapWorkerFactory
import java.io.File
import java.time.Duration
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger

/** Fixture dari android/app/src/mock/assets/fixtures (hasil tools/fixtures/normalize.mjs). */
class RepoFixtureSource : FixtureSource {
    private val dir = File(
        System.getProperty("sigap.repoRoot") ?: error("sigap.repoRoot tidak diset"),
        "android/app/src/mock/assets/fixtures",
    )
    override fun read(name: String): String = File(dir, name).readText()
}

class FakeClock(var now: Instant = Instant.parse("2026-10-03T09:00:00Z")) : SigapClock {
    override fun now(): Instant = now
    fun advance(d: Duration) { now = now.plus(d) }
}

class SequentialIds(private val prefix: String = "00000000-0000-4000-8000-") : IdGenerator {
    private val n = AtomicInteger()
    override fun newId(): String = prefix + n.incrementAndGet().toString().padStart(12, '0')
}

/**
 * Lingkungan uji outbox: Room in-memory, FakeBackend + simulator, scheduler yang hanya MENCATAT job (job dijalankan
 * manual lewat [runSend]/[runPhoto]/[runStatus] agar urutan dan pengulangan bisa dikendalikan).
 */
class OutboxEnv(backendConfig: FakeBackend.Config = FakeBackend.Config(uploadSteps = 2)) {
    val context: Context = ApplicationProvider.getApplicationContext()
    val clock = FakeClock()
    val network = NetworkSimulator()
    val backend = FakeBackend(RepoFixtureSource(), clock, network, backendConfig)
    val db: SigapDatabase = Room.inMemoryDatabaseBuilder(context, SigapDatabase::class.java).allowMainThreadQueries().build()
    val dao = db.outbox()
    val enqueued = mutableListOf<String>()
    val scheduler = RecordingScheduler(enqueued)
    val deps = OutboxWorkerDeps(dao, backend, scheduler)
    val factory = SigapWorkerFactory { deps }
    val repository = ReportRepository(dao, scheduler, clock, SequentialIds(), backend)

    suspend fun runSend(id: String): ListenableWorker.Result = build<id.sigapri.core.work.SendReportWorker>(KEY_REPORT_ID, id).doWork()
    suspend fun runPhoto(photoId: String): ListenableWorker.Result = build<id.sigapri.core.work.UploadPhotoWorker>(KEY_PHOTO_ID, photoId).doWork()
    suspend fun runStatus(id: String): ListenableWorker.Result = build<id.sigapri.core.work.ReportStatusWorker>(KEY_REPORT_ID, id).doWork()

    private inline fun <reified W : ListenableWorker> build(key: String, value: String): W =
        TestListenableWorkerBuilder<W>(context).setWorkerFactory(factory).setInputData(workDataOf(key to value)).build()

    /** JPEG uji berukuran [w]×[h]. */
    fun jpeg(name: String, w: Int = 640, h: Int = 480): File {
        val bmp = createBitmap(w, h)
        Canvas(bmp).drawColor(Color.rgb(19, 41, 75))
        val f = File(context.cacheDir, name)
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        return f
    }

    fun close() = db.close()
}

/** Scheduler uji: mencatat nama job unik tanpa WorkManager. */
class RecordingScheduler(private val log: MutableList<String>) : OutboxScheduler({ error("WorkManager tidak dipakai di uji ini") }) {
    override fun enqueueSend(reportId: String) { log += "report-text-$reportId" }
    override fun enqueuePhoto(photoId: String, wifiOnly: Boolean, bytes: Long) { log += "report-photo-$photoId" }
    override fun enqueueStatus(reportId: String) { log += "report-status-$reportId" }
}

/** Penyimpan sesi di memori untuk uji (pengganti DataStore). */
class MemorySessionStore(private var value: AuthSession? = null) : SessionStore {
    override fun load(): AuthSession? = value
    override fun save(session: AuthSession?) { value = session }
}
