package id.sigapri.core.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import id.sigapri.core.model.SensitiveMediaMode
import id.sigapri.core.model.SigapJson
import id.sigapri.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer

/**
 * Feature flag aplikasi. `citizenComments` default ON (CLAUDE.md » Keputusan tambahan 2026-10-03 #2): komentar warga
 * dirilis; bila OFF, Detail hanya menampilkan laporan dan update resmi. `safetyCheck` default OFF (Keputusan tambahan
 * #23, 2026-10-11): "Kabari orang terdekat" dibekukan — baris "Kabari keluarga" di Beranda disembunyikan, kode tetap ada.
 * `fullBackend` OFF = fitur yang belum punya endpoint di sigap-be (ikuti, "membantu", laporkan konten, koreksi
 * gabungan/kategori, banding, akun instansi, tamu tanpa akun) disembunyikan, bukan tampil lalu selalu gagal (docs/api-gaps.md).
 */
data class FeatureFlags(val citizenComments: Boolean = true, val safetyCheck: Boolean = false, val fullBackend: Boolean = true)

private val Context.sigapPrefs: DataStore<Preferences> by preferencesDataStore(name = "sigap_prefs")

/** Nilai awal form Lapor dari Privasi & konten (dipisah dari [AppPreferences] agar mudah diganti di uji). */
interface ReportDefaults {
    val anonDefault: Flow<Boolean>
    val wifiOnlyMedia: Flow<Boolean>
}

/**
 * Preferensi lokal di perangkat: pencarian terakhir (tidak dikirim ke server), onboarding, dan pengaturan lain.
 */
class AppPreferences(private val context: Context) : ReportDefaults {
    private val recent = stringPreferencesKey("recent_searches")
    private val recentSeeded = booleanPreferencesKey("recent_searches_seeded")
    private val listSerializer = ListSerializer(String.serializer())

    // ---- Onboarding (onboarding.jsx): tampil sekali saat pertama dibuka. ----
    private val onboarding = booleanPreferencesKey("onboarding_done")
    val onboardingDone: Flow<Boolean> = context.sigapPrefs.data.map { it[onboarding] ?: false }
    suspend fun setOnboardingDone(done: Boolean) { context.sigapPrefs.edit { it[onboarding] = done } }

    // ---- Privasi & konten (settings.jsx PrivacySettingsScreen). Disimpan di perangkat; berlaku untuk laporan baru. ----
    private val anon = booleanPreferencesKey("anon_default")
    private val wifi = booleanPreferencesKey("wifi_only_media")
    private val sensitive = stringPreferencesKey("sensitive_media")

    /** "Lapor sebagai Anonim secara default" — default nyala (settings.jsx; privacy.json "Mode Anonim aktif secara default"). */
    override val anonDefault: Flow<Boolean> = context.sigapPrefs.data.map { it[anon] ?: true }
    suspend fun setAnonDefault(on: Boolean) { context.sigapPrefs.edit { it[anon] = on } }

    /** "Unggah foto hanya via Wi-Fi" — default nyala; foto < 1 MB tetap lewat data seluler (Keputusan tambahan #8). */
    override val wifiOnlyMedia: Flow<Boolean> = context.sigapPrefs.data.map { it[wifi] ?: true }
    suspend fun setWifiOnlyMedia(on: Boolean) { context.sigapPrefs.edit { it[wifi] = on } }

    /** Foto sensitif: Selalu sembunyikan (default, settings.jsx) / Tanya setiap kali / Selalu tampilkan. */
    val sensitiveMedia: Flow<SensitiveMediaMode> = context.sigapPrefs.data.map { p ->
        p[sensitive]?.let { runCatching { SensitiveMediaMode.valueOf(it) }.getOrNull() } ?: SensitiveMediaMode.HIDE
    }
    suspend fun setSensitiveMedia(mode: SensitiveMediaMode) { context.sigapPrefs.edit { it[sensitive] = mode.name } }

    // ---- Tampilan: Ikuti sistem (default) / Terang / Gelap. ----
    private val theme = stringPreferencesKey("theme_mode")
    val themeMode: Flow<ThemeMode> = context.sigapPrefs.data.map { p ->
        p[theme]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.SYSTEM
    }
    suspend fun setThemeMode(mode: ThemeMode) { context.sigapPrefs.edit { it[theme] = mode.name } }

    val recentSearches: Flow<List<String>> = context.sigapPrefs.data.map { p ->
        p[recent]?.let { runCatching { SigapJson.decodeFromString(listSerializer, it) }.getOrNull() } ?: emptyList()
    }

    /** Mengisi riwayat sekali dari sumber awal (fixture mock) bila belum pernah diisi. */
    suspend fun seedRecentSearches(initial: List<String>) {
        if (context.sigapPrefs.data.first()[recentSeeded] == true) return
        context.sigapPrefs.edit {
            it[recent] = SigapJson.encodeToString(listSerializer, initial.take(MAX_RECENT))
            it[recentSeeded] = true
        }
    }

    suspend fun addRecentSearch(query: String) {
        val q = query.trim().takeIf { it.isNotEmpty() } ?: return
        context.sigapPrefs.edit { p ->
            val list = p[recent]?.let { SigapJson.decodeFromString(listSerializer, it) } ?: emptyList()
            p[recent] = SigapJson.encodeToString(listSerializer, (listOf(q) + list.filterNot { it.equals(q, ignoreCase = true) }).take(MAX_RECENT))
            p[recentSeeded] = true
        }
    }

    suspend fun removeRecentSearch(query: String) {
        context.sigapPrefs.edit { p ->
            val list = p[recent]?.let { SigapJson.decodeFromString(listSerializer, it) } ?: emptyList()
            p[recent] = SigapJson.encodeToString(listSerializer, list.filterNot { it == query })
        }
    }

    companion object {
        const val MAX_RECENT = 5
    }
}
