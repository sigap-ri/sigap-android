package id.sigapri

import android.app.Application
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import id.sigapri.core.data.local.OutboxDao
import id.sigapri.core.work.OutboxScheduler
import id.sigapri.core.work.SigapWorkerFactory
import id.sigapri.platform.AppStartup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class SigapApp : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: SigapWorkerFactory
    @Inject lateinit var scheduler: OutboxScheduler
    @Inject lateinit var outboxDao: OutboxDao
    @Inject lateinit var startup: AppStartup

    /** Scope aplikasi untuk pekerjaan start (rekonsiliasi outbox). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        appScope.launch {
            startup.onStart(appScope)
            // Menjadwalkan ulang laporan yang belum selesai (mis. proses mati sebelum job terjadwal).
            scheduler.reconcile(outboxDao)
        }
    }
}
