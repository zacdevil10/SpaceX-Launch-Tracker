package uk.co.zac_h.spacex.core.notifications

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import java.time.Instant
import javax.inject.Inject

/**
 * Receives the Worker's data-only messages. FCM calls [onMessageReceived] on a background thread
 * and keeps the process alive until it returns, so blocking here is what keeps the work alive.
 */
@AndroidEntryPoint
class LaunchAlertService : FirebaseMessagingService() {

    @Inject
    lateinit var handler: LaunchAlertHandler

    override fun onMessageReceived(message: RemoteMessage) {
        runBlocking { handler.handle(message.data, Instant.now()) }
    }

    override fun onNewToken(token: String) {
        // Alerts go to topics, which follow the new token by themselves; no server keeps tokens.
    }
}
