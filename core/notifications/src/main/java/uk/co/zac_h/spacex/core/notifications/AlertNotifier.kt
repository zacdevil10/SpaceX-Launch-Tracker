package uk.co.zac_h.spacex.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.text.format.DateFormat
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Posts launch alerts on two channels, so people can mute reminders or changes on their own. */
@Singleton
class AlertNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private val manager = NotificationManagerCompat.from(context)

    /** Creates the channels, so they show in system settings before the first alert. */
    fun createChannels() {
        manager.createNotificationChannelsCompat(
            listOf(
                NotificationChannelCompat.Builder(CHANNEL_REMINDERS, NotificationManagerCompat.IMPORTANCE_HIGH)
                    .setName("Launch reminders")
                    .setDescription("An hour before each launch")
                    .build(),
                NotificationChannelCompat.Builder(CHANNEL_CHANGES, NotificationManagerCompat.IMPORTANCE_HIGH)
                    .setName("Launch changes")
                    .setDescription("When a launch is scrubbed or moves to a new date")
                    .build(),
            )
        )
    }

    /** Shows [alert]. Does nothing when the app may not post notifications. */
    fun show(alert: LaunchAlert, now: Instant) {
        if (!canPost()) return
        createChannels()

        val text = alertText(
            alert = alert,
            zone = ZoneId.systemDefault(),
            is24Hour = DateFormat.is24HourFormat(context),
            locale = Locale.getDefault(),
            now = now,
        )

        val notification = NotificationCompat.Builder(context, channelFor(alert.type))
            .setSmallIcon(R.drawable.ic_notification_rocket)
            .setContentTitle(text.title)
            .setContentText(text.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text.body))
            .setCategory(
                if (alert.type == AlertType.REMINDER) NotificationCompat.CATEGORY_REMINDER
                else NotificationCompat.CATEGORY_EVENT
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setWhen(alert.sentAt.toEpochMilli())
            .setShowWhen(true)
            .setAutoCancel(true)
            .apply { openLaunch(alert)?.let(::setContentIntent) }
            // A reminder disappears once the launch time has passed.
            .apply {
                if (alert.type == AlertType.REMINDER) {
                    setTimeoutAfter((alert.net.toEpochMilli() - now.toEpochMilli()).coerceAtLeast(1))
                }
            }
            .build()

        // One notification per launch and type: a second scrub replaces the first.
        try {
            manager.notify(alert.launchId, alert.type.ordinal, notification)
        } catch (_: SecurityException) {
            // Permission revoked between the check and the post.
        }
    }

    private fun canPost(): Boolean {
        if (!manager.areNotificationsEnabled()) return false
        // Checked here rather than through NotificationAccess so lint sees the permission check.
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    /** Opens the app's launcher activity with the launch id, which it turns into the detail page. */
    private fun openLaunch(alert: LaunchAlert): PendingIntent? {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: return null
        intent.putExtra(EXTRA_LAUNCH_ID, alert.launchId)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(
            context,
            alert.key.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_REMINDERS = "launch_reminders"
        const val CHANNEL_CHANGES = "launch_changes"

        /** The launch to open, on the intent a tapped alert sends to the launcher activity. */
        const val EXTRA_LAUNCH_ID = "uk.co.zac_h.spacex.extra.LAUNCH_ID"

        fun channelFor(type: AlertType): String =
            if (type == AlertType.REMINDER) CHANNEL_REMINDERS else CHANNEL_CHANGES
    }
}
