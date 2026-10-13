package id.sigapri.platform

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import id.sigapri.MainActivity
import id.sigapri.R
import id.sigapri.core.notifications.PushContent
import id.sigapri.core.notifications.PushTarget
import id.sigapri.navigation.DeepLinks

/**
 * Notifikasi sistem Android (bukan ilustrasi `PushShade`). Isinya hanya dari [PushContent] — fakta mekanis atau kutipan
 * resmi, tidak pernah ringkasan AI. Prod menerima dari penyedia push (FCM, api-gaps G4); mock dikirim dari menu debug.
 */
class PushNotifier(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    fun ensureChannel() {
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_HIGH)
                .setName(context.getString(R.string.push_channel))
                .build(),
        )
    }

    /** Izin POST_NOTIFICATIONS (Android 13+) dan notifikasi aplikasi tidak dimatikan pengguna. */
    fun allowed(): Boolean {
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return permitted && manager.areNotificationsEnabled()
    }

    private fun open(uri: String, requestCode: Int): PendingIntent = PendingIntent.getActivity(
        context,
        requestCode,
        Intent(Intent.ACTION_VIEW, uri.toUri(), context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    /** Tujuan ketuk: kejadian (Detail), Area Pantau, atau daftar notifikasi. */
    fun deepLink(target: PushTarget): String = when (target) {
        is PushTarget.Incident -> "${DeepLinks.SCHEME}://incident/${target.id}"
        PushTarget.WatchAreas -> DeepLinks.AREAS
        PushTarget.Notifications -> DeepLinks.NOTIFICATIONS
        is PushTarget.StillHappening -> "${DeepLinks.MAP}?stillHappening=${target.incidentId}&stillReporter=true"
    }

    @SuppressLint("MissingPermission")
    fun post(p: PushContent) {
        if (!allowed()) return
        ensureChannel()
        val code = p.notificationId.hashCode()
        val builder = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setColor(ContextCompat.getColor(context, R.color.ic_launcher_background))
            .setContentTitle(p.title)
            .setContentText(p.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(p.text))
            .setSubText(p.subText)
            .setContentIntent(open(deepLink(p.target), code))
            .setAutoCancel(true)
        if (p.withAreaActions) {
            val incident = (p.target as? PushTarget.Incident)?.id
            if (incident != null) builder.addAction(0, context.getString(R.string.push_action_map), open("${DeepLinks.MAP}?focusIncident=$incident", code + 1))
            builder.addAction(0, context.getString(R.string.push_action_areas), open(DeepLinks.AREAS, code + 2))
        }
        manager.notify(code, builder.build())
    }

    companion object {
        const val CHANNEL = "sigap_kejadian"
    }
}

/**
 * Meminta izin notifikasi (Android 13+) sebelum [then]; di Android lama langsung jalan. Dipakai saat pengguna menyalakan
 * sesuatu yang berbuah notifikasi (Area Pantau, jenis notifikasi) — tidak pernah saat aplikasi pertama dibuka.
 */
@Composable
fun rememberNotificationPermission(then: (Boolean) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { then(it) }
    return {
        val needed = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needed) launcher.launch(Manifest.permission.POST_NOTIFICATIONS) else then(true)
    }
}
