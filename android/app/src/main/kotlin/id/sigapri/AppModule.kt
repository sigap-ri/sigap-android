package id.sigapri

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import id.sigapri.content.AppContent
import id.sigapri.platform.PushNotifier
import javax.inject.Singleton

/** DI lapisan aplikasi yang sama untuk kedua flavor. */
@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun content(@ApplicationContext context: Context): AppContent = AppContent.fromAssets(context)

    @Provides @Singleton
    fun push(@ApplicationContext context: Context): PushNotifier = PushNotifier(context)
}
