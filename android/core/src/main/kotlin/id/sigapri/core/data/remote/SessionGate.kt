package id.sigapri.core.data.remote

import id.sigapri.core.model.AgencyApplication
import id.sigapri.core.model.AgencyApplicationStatus
import id.sigapri.core.model.AppNotification
import id.sigapri.core.model.GeoPoint
import id.sigapri.core.model.NotificationSettings
import id.sigapri.core.model.SafetyContact
import id.sigapri.core.model.SearchResult
import id.sigapri.core.model.UserProfile
import id.sigapri.core.model.WatchArea

/**
 * Data akun hanya untuk pengguna yang sudah masuk (onboarding.jsx: "Peta dan info kejadian bisa dilihat tanpa masuk").
 * Tamu tetap bisa mencari tempat dan memakai kontak "Saya aman" (data perangkat), tetapi tidak punya Area Pantau,
 * notifikasi, maupun pengajuan instansi: baca mengembalikan kosong, profil & tulis ditolak [BackendException]
 * [UNAUTHENTICATED]. Dipasang di kedua varian sehingga perilaku tamu mock = prod.
 */
class SessionGatedUserBackend(private val users: UserBackend, private val auth: AuthBackend) : UserBackend {
    private val signedIn: Boolean get() = auth.session.value != null

    private fun requireSession() {
        if (!signedIn) throw BackendException(UNAUTHENTICATED, "Masuk dulu dengan nomor HP")
    }

    override suspend fun profile(): UserProfile = requireSession().let { users.profile() }
    override suspend fun watchAreas(): List<WatchArea> = if (signedIn) users.watchAreas() else emptyList()
    override suspend fun notifications(): List<AppNotification> = if (signedIn) users.notifications() else emptyList()
    override suspend fun notificationSettings(): NotificationSettings = requireSession().let { users.notificationSettings() }
    override suspend fun recentSearches(): List<String> = users.recentSearches()
    override suspend fun searchPlaces(query: String, near: GeoPoint): List<SearchResult> = users.searchPlaces(query, near)
    override suspend fun safetyContacts(): List<SafetyContact> = users.safetyContacts()
    override suspend fun agencyApplication(): AgencyApplicationStatus? = if (signedIn) users.agencyApplication() else null

    override suspend fun saveWatchArea(area: WatchArea): WatchArea = requireSession().let { users.saveWatchArea(area) }
    override suspend fun deleteWatchArea(id: String) = requireSession().let { users.deleteWatchArea(id) }
    override suspend fun setWatchAreaEnabled(id: String, enabled: Boolean) = requireSession().let { users.setWatchAreaEnabled(id, enabled) }
    override suspend fun markNotificationsRead(ids: List<String>) = requireSession().let { users.markNotificationsRead(ids) }
    override suspend fun saveNotificationSettings(settings: NotificationSettings) = requireSession().let { users.saveNotificationSettings(settings) }
    override suspend fun saveDisplayName(name: String) = requireSession().let { users.saveDisplayName(name) }
    override suspend fun submitAgencyApplication(application: AgencyApplication, document: ByteArray?): AgencyApplicationStatus =
        requireSession().let { users.submitAgencyApplication(application, document) }

    companion object {
        const val UNAUTHENTICATED = "unauthenticated"
    }
}
