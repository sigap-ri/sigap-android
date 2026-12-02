package id.sigapri.prod.push

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import id.sigapri.core.notifications.PushContentBuilder
import id.sigapri.platform.PushNotifier
import javax.inject.Inject

/** Penerima FCM: data dari backend → [PushContentBuilder] → notifikasi sistem ([PushNotifier]). */
@AndroidEntryPoint
class SigapMessagingService : FirebaseMessagingService() {
    @Inject lateinit var notifier: PushNotifier
    @Inject lateinit var tokenSync: PushTokenSync

    override fun onMessageReceived(message: RemoteMessage) {
        val notification = PushPayload.parse(message.data) ?: return
        notifier.post(PushContentBuilder.build(notification))
    }

    override fun onRegistered(token: String) = tokenSync.onRegistered(token)
}
