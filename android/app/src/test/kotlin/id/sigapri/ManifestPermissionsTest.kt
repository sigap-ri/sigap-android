package id.sigapri

import android.Manifest
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/**
 * Batas produk (CLAUDE.md, keputusan-produk §9.3): tidak ada pelacakan lokasi di latar belakang.
 * Diperiksa pada manifest HASIL MERGE (termasuk izin yang dibawa library), untuk kedua flavor.
 */
@RunWith(AndroidJUnit4::class)
@Config(application = Application::class)
class ManifestPermissionsTest {

    private fun requestedPermissions(): List<String> {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        return info.requestedPermissions?.toList().orEmpty()
    }

    @Test
    fun tidakMemintaIzinLokasiLatarBelakang() {
        assertFalse(
            "ACCESS_BACKGROUND_LOCATION dilarang (tanpa pelacakan latar belakang)",
            Manifest.permission.ACCESS_BACKGROUND_LOCATION in requestedPermissions(),
        )
    }

    @Test
    fun fotoSaja_tanpaMikrofonDanTanpaIzinPenyimpanan() {
        // Foto saja, maks 3 (Keputusan tambahan #2): tidak merekam suara. Galeri lewat Photo Picker sistem.
        val requested = requestedPermissions()
        listOf(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.READ_EXTERNAL_STORAGE,
            Manifest.permission.WRITE_EXTERNAL_STORAGE,
            Manifest.permission.READ_MEDIA_IMAGES,
            Manifest.permission.READ_MEDIA_VIDEO,
        ).forEach { assertFalse("$it tidak boleh diminta", it in requested) }
    }

    @Test
    fun izinNotifikasiKameraLokasiAdaTanpaSmsDanKontak() {
        val requested = requestedPermissions()
        // Notifikasi Area Pantau (Android 13+ diminta saat pengguna menyalakannya, tidak saat aplikasi dibuka).
        listOf(Manifest.permission.POST_NOTIFICATIONS, Manifest.permission.CAMERA, Manifest.permission.ACCESS_FINE_LOCATION)
            .forEach { assertTrue("$it harus dideklarasikan", it in requested) }
        // "Saya aman" lewat aplikasi pesan milik pengguna (share intent), bukan SMS/kontak dari SIGAP.
        listOf(Manifest.permission.SEND_SMS, Manifest.permission.READ_CONTACTS, Manifest.permission.READ_PHONE_STATE)
            .forEach { assertFalse("$it tidak boleh diminta", it in requested) }
    }

    @Test
    fun workManagerMemakaiKonfigurasiAplikasi_initializerBawaanDihapus() {
        // SigapApp (Configuration.Provider) memasang SigapWorkerFactory; kalau initializer bawaan WorkManager ikut jalan,
        // worker dibuat tanpa dependensi dan pengiriman outbox gagal.
        val context = ApplicationProvider.getApplicationContext<Context>()
        val provider = context.packageManager.getProviderInfo(
            ComponentName(context, "androidx.startup.InitializationProvider"),
            PackageManager.GET_META_DATA,
        )
        val initializers = provider.metaData?.keySet().orEmpty()
        assertFalse("WorkManagerInitializer harus dihapus: $initializers", "androidx.work.WorkManagerInitializer" in initializers)
    }

    @Test
    fun tidakMemintaIzinTeleponLangsung() {
        // "Darurat jiwa? Hubungi 112" memakai intent dialer (ACTION_DIAL), bukan panggilan langsung.
        assertFalse(Manifest.permission.CALL_PHONE in requestedPermissions())
    }
}
