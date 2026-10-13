package id.sigapri.core.notifications

import id.sigapri.core.model.AppNotification
import id.sigapri.core.model.IncidentStatus
import id.sigapri.core.model.NotificationType

/** Tujuan saat notifikasi sistem diketuk. */
sealed interface PushTarget {
    data class Incident(val id: String) : PushTarget
    data object WatchAreas : PushTarget
    data object Notifications : PushTarget

    /** Sheet "Masih terjadi?" versi pelapor di Beranda. */
    data class StillHappening(val incidentId: String) : PushTarget
}

/**
 * Isi notifikasi sistem (notifications.jsx `PushShade`). Hanya dari [AppNotification] buatan server: fakta mekanis
 * (jenis, jarak, jumlah laporan, perubahan status) atau kutipan resmi instansi. Ringkasan SIGAP AI TIDAK PERNAH masuk
 * isi push (CLAUDE.md » Aturan produk) — builder ini sengaja tidak menerima data kejadian/ringkasan apa pun.
 */
data class PushContent(
    val notificationId: String,
    /** Baris konteks kecil di atas judul ("Area Pantau: Rumah", "Update resmi", "Kejadian yang kamu ikuti"). */
    val subText: String?,
    val title: String,
    val text: String?,
    val target: PushTarget,
    /** Notifikasi area kejadian baru punya aksi "Lihat di peta" & "Atur area" (PushShade). */
    val withAreaActions: Boolean = false,
)

object PushContentBuilder {
    private const val AREA_PREFIX = "Area Pantau · "
    private const val OFFICIAL_PREFIX = "Update resmi: "

    fun build(n: AppNotification): PushContent {
        val target = n.incidentId?.takeIf { n.status != IncidentStatus.RESOLVED }?.let { PushTarget.Incident(it) } ?: PushTarget.Notifications
        return when (n.type) {
            NotificationType.OFFICIAL_UPDATE -> PushContent(
                notificationId = n.id,
                subText = "Update resmi",
                // "Resmi · BPBD DKI Jakarta" + kutipan resmi didahului nama kejadian (PushShade).
                title = "Resmi · ${n.agency.orEmpty()}".trimEnd(' ', '·'),
                text = listOfNotNull(n.title.removePrefix(OFFICIAL_PREFIX).takeIf { it != n.title }, n.body).joinToString(": "),
                target = target,
            )
            NotificationType.AREA_NEW_INCIDENT, NotificationType.AREA_STATUS_CHANGE -> PushContent(
                notificationId = n.id,
                subText = n.context?.replace(AREA_PREFIX, "Area Pantau: "),
                title = n.title,
                text = n.body,
                target = target,
                withAreaActions = n.type == NotificationType.AREA_NEW_INCIDENT,
            )
            NotificationType.MY_REPORT_STILL_HAPPENING -> PushContent(
                n.id, n.context, n.title, n.body,
                n.incidentId?.takeIf { n.status != IncidentStatus.RESOLVED }?.let { PushTarget.StillHappening(it) } ?: PushTarget.Notifications,
            )
            else -> PushContent(n.id, n.context, n.title, n.body, target)
        }
    }
}
