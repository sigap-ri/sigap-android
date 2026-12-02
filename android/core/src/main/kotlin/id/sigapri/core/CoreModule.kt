package id.sigapri.core

import android.content.Context
import androidx.work.WorkManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import id.sigapri.core.data.local.IncidentCacheDao
import id.sigapri.core.data.local.OutboxDao
import id.sigapri.core.data.local.SigapDatabase
import id.sigapri.core.data.local.SyncMetaDao
import id.sigapri.core.data.remote.IncidentBackend
import id.sigapri.core.data.remote.ReportBackend
import id.sigapri.core.data.repository.IncidentRepository
import id.sigapri.core.data.repository.ReportRepository
import id.sigapri.core.media.PhotoStaging
import id.sigapri.core.platform.ConnectivityStatus
import id.sigapri.core.platform.IdGenerator
import id.sigapri.core.platform.SigapClock
import id.sigapri.core.settings.AppPreferences
import id.sigapri.core.settings.FeatureFlags
import id.sigapri.core.settings.ReportDefaults
import id.sigapri.core.work.OutboxScheduler
import id.sigapri.core.work.OutboxWorkerDeps
import id.sigapri.core.work.SigapWorkerFactory
import javax.inject.Provider
import javax.inject.Singleton

/**
 * DI lapisan data. Backend ([IncidentBackend], [ReportBackend], UserBackend), [ConnectivityStatus], dan
 * `LocationProvider` diikat oleh modul flavor di :app (mock = FakeBackend + simulator + lokasi fixture;
 * prod = klien REST backend NestJS + ConnectivityManager + LocationManager).
 */
@Module
@InstallIn(SingletonComponent::class)
object CoreModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): SigapDatabase = SigapDatabase.create(context)

    @Provides fun outboxDao(db: SigapDatabase): OutboxDao = db.outbox()
    @Provides fun incidentCacheDao(db: SigapDatabase): IncidentCacheDao = db.incidentCache()
    @Provides fun syncMetaDao(db: SigapDatabase): SyncMetaDao = db.syncMeta()

    @Provides @Singleton fun clock(): SigapClock = SigapClock.System
    @Provides @Singleton fun ids(): IdGenerator = IdGenerator.Random

    @Provides @Singleton
    fun scheduler(@ApplicationContext context: Context): OutboxScheduler = OutboxScheduler { WorkManager.getInstance(context) }

    @Provides @Singleton
    fun workerDeps(dao: OutboxDao, backend: ReportBackend, scheduler: OutboxScheduler): OutboxWorkerDeps =
        OutboxWorkerDeps(dao, backend, scheduler)

    @Provides @Singleton
    fun workerFactory(deps: Provider<OutboxWorkerDeps>): SigapWorkerFactory = SigapWorkerFactory { deps.get() }

    @Provides @Singleton
    fun reportRepository(
        dao: OutboxDao,
        scheduler: OutboxScheduler,
        clock: SigapClock,
        ids: IdGenerator,
        reportBackend: ReportBackend,
    ): ReportRepository = ReportRepository(dao, scheduler, clock, ids, reportBackend)

    @Provides @Singleton
    fun incidentRepository(backend: IncidentBackend, cache: IncidentCacheDao, meta: SyncMetaDao, clock: SigapClock): IncidentRepository =
        IncidentRepository(backend, cache, meta, clock)

    @Provides @Singleton fun featureFlags(): FeatureFlags = FeatureFlags()

    /** Foto draf & outbox di penyimpanan privat (tidak ikut backup, tidak terlihat aplikasi lain). */
    @Provides @Singleton
    fun photoStaging(@ApplicationContext context: Context, ids: IdGenerator, clock: SigapClock): PhotoStaging =
        PhotoStaging(java.io.File(context.filesDir, "outbox-photos"), ids, clock)

    @Provides @Singleton
    fun preferences(@ApplicationContext context: Context): AppPreferences = AppPreferences(context)

    @Provides fun reportDefaults(p: AppPreferences): ReportDefaults = p
}
