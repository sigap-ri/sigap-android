package id.sigapri

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import id.sigapri.core.data.local.OutboxDao
import id.sigapri.core.model.ThemeMode
import id.sigapri.core.settings.AppPreferences
import id.sigapri.core.work.OutboxScheduler
import id.sigapri.core.work.SigapWorkerFactory
import id.sigapri.platform.AppStartup
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@HiltAndroidApp
class SigapApp : Application(), Configuration.Provider {
    @Inject lateinit var workerFactory: SigapWorkerFactory
    @Inject lateinit var scheduler: OutboxScheduler
    @Inject lateinit var outboxDao: OutboxDao
    @Inject lateinit var startup: AppStartup
    @Inject lateinit var prefs: AppPreferences

    /** Scope aplikasi untuk pekerjaan start (rekonsiliasi outbox). */
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        super.onCreate()
        // Tema terang/gelap pilihan pengguna (MATERI_MTS.md S6 [T1]: AppCompatDelegate.setDefaultNightMode).
        MainScope().launch {
            prefs.themeMode.collect { mode ->
                AppCompatDelegate.setDefaultNightMode(
                    when (mode) {
                        ThemeMode.LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                        ThemeMode.DARK -> AppCompatDelegate.MODE_NIGHT_YES
                        ThemeMode.SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                    },
                )
            }
        }
        appScope.launch {
            startup.onStart(appScope)
            // Menjadwalkan ulang laporan yang belum selesai (mis. proses mati sebelum job terjadwal).
            scheduler.reconcile(outboxDao)
        }
    }
}
