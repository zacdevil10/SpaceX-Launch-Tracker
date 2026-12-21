package uk.co.zac_h.spacex.core.notifications

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import uk.co.zac_h.spacex.core.model.LaunchLinks
import java.time.Instant
import java.time.ZoneId
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Posts launch alerts on two channels, so people can mute reminders or changes on their own, and
 * on a third silent channel during quiet hours.
 */
@Singleton
class AlertNotifier @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val manager = NotificationManagerCompat.from(context)
    private val strings = ResourceAlertStrings(context)

    /** Creates the channels, so they show in system settings before the first alert. */
    fun createChannels() {
        manager.createNotificationChannelsCompat(
            listOf(
                channel(
                    CHANNEL_REMINDERS,
                    NotificationManagerCompat.IMPORTANCE_HIGH,
                    R.string.alert_channel_reminders_name,
                    R.string.alert_channel_reminders_description,
                ),
                channel(
                    CHANNEL_CHANGES,
                    NotificationManagerCompat.IMPORTANCE_HIGH,
                    R.string.alert_channel_changes_name,
                    R.string.alert_channel_changes_description,
                ),
                // Low importance: shows in the shade with no sound, vibration or heads-up.
                channel(
                    CHANNEL_QUIET,
                    NotificationManagerCompat.IMPORTANCE_LOW,
                    R.string.alert_channel_quiet_name,
                    R.string.alert_channel_quiet_description,
                ),
            ),
        )
    }

    private fun channel(
        id: String,
        importance: Int,
        @StringRes name: Int,
        @StringRes description: Int,
    ): NotificationChannelCompat = NotificationChannelCompat.Builder(id, importance)
        .setName(context.getString(name))
        .setDescription(context.getString(description))
        .build()

    /**
     * Shows [alert], silently when [quiet]. Does nothing when the app may not post notifications.
     */
    fun show(
        alert: LaunchAlert,
        now: Instant,
        quiet: Boolean = false,
    ) {
        if (!canPost()) return
        createChannels()
        // The quiet channel must not bring back a kind of alert the user muted in system settings.
        if (quiet && isChannelOff(channelFor(alert.type))) return

        val text = alertText(
            alert = alert,
            strings = strings,
            zone = ZoneId.systemDefault(),
            is24Hour = DateFormat.is24HourFormat(context),
            locale = Locale.getDefault(),
            now = now,
        )

        val channel = if (quiet) CHANNEL_QUIET else channelFor(alert.type)
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification_rocket)
            .setContentTitle(text.title)
            .setContentText(text.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text.body))
            .setCategory(
                if (alert.type == AlertType.REMINDER) {
                    NotificationCompat.CATEGORY_REMINDER
                } else {
                    NotificationCompat.CATEGORY_EVENT
                },
            )
            .setPriority(
                if (quiet) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH,
            )
            .setSilent(quiet)
            .setWhen(alert.sentAt.toEpochMilli())
            .setShowWhen(true)
            .setAutoCancel(true)
            .setContentIntent(openLaunch(alert))
            // Android bridges the notification to a paired watch by itself. The dismissal id keeps
            // the two copies in step, and the bridge tag lets the watch app tell the kinds apart
            // should it ever filter them.
            .extend(
                NotificationCompat.WearableExtender()
                    .setDismissalId(alert.dismissalId)
                    .setBridgeTag(alert.type.wire),
            )
            // A reminder disappears once the launch time has passed.
            .apply {
                if (alert.type == AlertType.REMINDER) {
                    val untilLaunch = alert.net.toEpochMilli() - now.toEpochMilli()
                    setTimeoutAfter(untilLaunch.coerceAtLeast(1))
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

    private fun isChannelOff(id: String): Boolean {
        val importance = manager.getNotificationChannelCompat(id)?.importance
        return importance == NotificationManagerCompat.IMPORTANCE_NONE
    }

    private fun canPost(): Boolean {
        if (!manager.areNotificationsEnabled()) return false
        // Checked here rather than through NotificationAccess so lint sees the permission check.
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    /**
     * Opens the launch through its deep link, which the app turns into the launch page. A VIEW
     * intent rather than the launcher intent: when the app is already open Android only brings a
     * launcher intent's task forward and never delivers it, so the tap would do nothing.
     */
    private fun openLaunch(alert: LaunchAlert): PendingIntent {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(launchLink(alert.launchId)))
            .setPackage(context.packageName)
            .addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP,
            )
        return PendingIntent.getActivity(
            context,
            alert.key.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    companion object {
        const val CHANNEL_REMINDERS = "launch_reminders"
        const val CHANNEL_CHANGES = "launch_changes"
        const val CHANNEL_QUIET = "launch_quiet"

        /** The app's deep link for a launch. The app's DeepLinks parses it. */
        fun launchLink(launchId: String): String = LaunchLinks.launch(launchId)

        fun channelFor(type: AlertType): String =
            if (type == AlertType.REMINDER) CHANNEL_REMINDERS else CHANNEL_CHANGES
    }
}
