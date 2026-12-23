package id.sigapri.ui.main

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.core.os.bundleOf
import id.sigapri.designsystem.view.SigapNav
import id.sigapri.feature.home.HomeFragment
import id.sigapri.feature.detail.DetailActivity
import id.sigapri.feature.profile.AgencyPendingActivity
import id.sigapri.feature.profile.AgencyApplyActivity
import id.sigapri.feature.profile.HistoryActivity
import id.sigapri.feature.profile.PrivacySettingsActivity
import id.sigapri.feature.notifications.NotifSettingsActivity
import id.sigapri.feature.notifications.NotificationsActivity
import id.sigapri.feature.watch.WatchAreaEditActivity
import id.sigapri.feature.profile.DocActivity
import id.sigapri.feature.report.ReportFormActivity
import id.sigapri.feature.report.ReportSavedActivity
import id.sigapri.feature.search.SearchActivity
import id.sigapri.feature.viewer.PhotoViewerActivity
import id.sigapri.navigation.DeepLinks

/**
 * Satu tempat untuk semua perpindahan layar (MATERI_MTS.md S3 [T1]: Intent eksplisit + `putExtra`).
 */
object Screens {
    /** Onboarding pertama kali (→ masuk → izin lokasi & kamera → Beranda). */
    fun onboarding(context: Context): Intent = id.sigapri.feature.onboarding.OnboardingActivity.intent(context)

    /** Penjelasan izin ([step] 0 = di luar onboarding). */
    fun permission(context: Context, kind: id.sigapri.feature.onboarding.PermissionKind, step: Int = 0, onboarding: Boolean = false): Intent =
        id.sigapri.feature.onboarding.PermissionActivity.intent(context, kind, step, onboarding)

    /** Tujuan setelah masuk (extra Intent layar Masuk). */
    const val LOGIN_NEXT_REPORT = "report"
    const val LOGIN_NEXT_BACK = "back"
    const val LOGIN_NEXT_ONBOARDING = "onboarding"

    /** Extra hasil Activity (pesan Snackbar) untuk `registerForActivityResult` (S3 [T2]). */
    const val EXTRA_MESSAGE = "message"

    /**
     * Detail kejadian; [focusComments] membuka tab Komentar (Keputusan #32); [categorySheet] membuka sheet "Kategori ini keliru"
     * (dari catatan penyesuaian kategori di Laporan Saya).
     */
    fun incident(context: Context, id: String, focusComments: Boolean = false, categorySheet: Boolean = false): Intent =
        DetailActivity.intent(context, id, focusComments, categorySheet)

    /** Penampil foto kejadian [incidentId], mulai dari foto ke-[index]. */
    fun viewer(context: Context, incidentId: String, index: Int): Intent = PhotoViewerActivity.intent(context, incidentId, index)

    /** "Tulis Update Resmi" (mode petugas). */
    fun officialUpdate(context: Context, incidentId: String): Intent = id.sigapri.feature.officer.OfficialUpdateActivity.intent(context, incidentId)

    /** Notifikasi. */
    fun notifications(context: Context): Intent = NotificationsActivity.intent(context)

    /** Pengaturan notifikasi (Preference). */
    fun notifSettings(context: Context): Intent = NotifSettingsActivity.intent(context)

    /** Pencarian (Activity XML). */
    fun search(context: Context): Intent = Intent(context, SearchActivity::class.java)

    /** Tab utama [key] (Beranda, Laporan Saya, Area Pantau, Profil). */
    fun tab(context: Context, key: String): Intent = MainActivity.tab(context, key)

    /** Beranda dengan peta dipusatkan ke titik (hasil Pencarian). */
    fun focusMap(context: Context, lat: Double, lng: Double): Intent = home(context, bundleOf(HomeFragment.ARG_FOCUS_LAT to lat, HomeFragment.ARG_FOCUS_LNG to lng))

    /** Beranda dipusatkan ke kejadian ("Lihat di peta" notifikasi sistem). */
    fun focusIncident(context: Context, id: String): Intent = home(context, bundleOf(HomeFragment.ARG_FOCUS_INCIDENT to id))

    /** Beranda + sheet "Masih terjadi?" untuk kejadian [id]; [reporter] = versi pengingat pelapor. */
    fun stillHappening(context: Context, id: String, reporter: Boolean): Intent =
        home(context, bundleOf(HomeFragment.ARG_STILL to id, HomeFragment.ARG_STILL_REPORTER to reporter))

    private fun home(context: Context, args: Bundle): Intent = MainActivity.tab(context, SigapNav.HOME).putExtra(MainActivity.EXTRA_HOME_ARGS, args)

    /** Form Lapor (Activity XML). */
    fun report(context: Context): Intent = ReportFormActivity.intent(context)

    /** "Laporan tersimpan" untuk laporan [reportId] yang baru masuk outbox. SEMENTARA: tab Laporan Saya. */
    fun reportSaved(context: Context, reportId: String): Intent = ReportSavedActivity.intent(context, reportId)

    /** Tambah ([id] null) / ubah Area Pantau. */
    fun watchAreaEdit(context: Context, id: String?): Intent = WatchAreaEditActivity.intent(context, id)

    /** Aturan komunitas. */
    fun rules(context: Context): Intent = DocActivity.intent(context, DocActivity.Kind.Rules)

    /** Bantuan "Cara SIGAP RI bekerja". */
    fun help(context: Context): Intent = DocActivity.intent(context, DocActivity.Kind.Help)

    /** Kebijakan privasi. */
    fun privacyPolicy(context: Context): Intent = DocActivity.intent(context, DocActivity.Kind.Privacy)

    /** Privasi & konten (Preference). */
    fun privacySettings(context: Context): Intent = PrivacySettingsActivity.intent(context)

    /** Riwayat kejadian selesai. */
    fun history(context: Context): Intent = HistoryActivity.intent(context)

    /** Pengajuan akun instansi. */
    fun agencyApply(context: Context): Intent = AgencyApplyActivity.intent(context)

    /** Status pengajuan akun instansi. */
    fun agencyPending(context: Context): Intent = AgencyPendingActivity.intent(context)

    /** Masuk (nomor HP); [next] = tujuan setelah masuk. */
    fun login(context: Context, next: String): Intent = id.sigapri.feature.onboarding.LoginActivity.intent(context, next)

    /**
     * Deep link aplikasi (notifikasi sistem, berbagi): `sigapri://map`, `sigapri://areas`, `sigapri://incident/{id}`,
     * `sigapri://notifications`, `sigapri://debug` (mock).
     */
    fun handleDeepLink(activity: Activity, intent: Intent) {
        val uri = intent.data ?: return
        if (uri.scheme != DeepLinks.SCHEME) return
        when (uri.host) {
            "map" -> {
                // "Lihat di peta" & pengingat pelapor dari notifikasi sistem (PushNotifier.deepLink).
                val still = uri.getQueryParameter("stillHappening")
                val focus = uri.getQueryParameter("focusIncident")
                when {
                    still != null -> activity.startActivity(stillHappening(activity, still, uri.getBooleanQueryParameter("stillReporter", false)))
                    focus != null -> activity.startActivity(focusIncident(activity, focus))
                    uri.getBooleanQueryParameter("safety", false) ->
                        activity.startActivity(home(activity, bundleOf(HomeFragment.ARG_SAFETY to true)))
                    else -> (activity as? MainActivity)?.selectTab(SigapNav.HOME)
                }
            }
            "areas" -> (activity as? MainActivity)?.selectTab(SigapNav.WATCH)
            "notifications" -> activity.startActivity(notifications(activity))
            "incident" -> uri.lastPathSegment?.let { id ->
                activity.startActivity(incident(activity, id, focusComments = uri.getBooleanQueryParameter("focusComments", false)))
            }
            else -> (activity as? MainActivity)?.selectTab(SigapNav.HOME)
        }
        intent.data = null
    }
}
