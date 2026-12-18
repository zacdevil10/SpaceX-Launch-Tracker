package uk.co.zac_h.spacex.core.notifications

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** What Android currently lets the app post, read fresh each time. */
data class NotificationAccessState(
    /** Notifications are on for the app, and on Android 13+ the permission is granted. */
    val appAllowed: Boolean = true,
    val remindersChannelOn: Boolean = true,
    val changesChannelOn: Boolean = true,
)

/** What Android lets the app post. An interface so ViewModel tests can use a fake. */
interface NotificationAccess {

    fun state(): NotificationAccessState

    fun canPost(): Boolean

    /** True on Android 13+ until the notification permission is granted. */
    fun needsPermission(): Boolean

    /** Opens the app's notification settings, where the user can allow notifications again. */
    fun settingsIntent(): Intent

    /** True when the app was installed before its last update, rather than freshly installed. */
    fun isUpdatedInstall(): Boolean
}

/** [NotificationAccess] read from Android, fresh each time. */
@Singleton
class SystemNotificationAccess @Inject constructor(
    @ApplicationContext private val context: Context,
) : NotificationAccess {

    private val manager = NotificationManagerCompat.from(context)

    override fun state(): NotificationAccessState = NotificationAccessState(
        appAllowed = canPost(),
        remindersChannelOn = isChannelOn(AlertNotifier.CHANNEL_REMINDERS),
        changesChannelOn = isChannelOn(AlertNotifier.CHANNEL_CHANGES),
    )

    override fun canPost(): Boolean = manager.areNotificationsEnabled() && !needsPermission()

    override fun needsPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        val permission = Manifest.permission.POST_NOTIFICATIONS
        val result = ContextCompat.checkSelfPermission(context, permission)
        return result != PackageManager.PERMISSION_GRANTED
    }

    /** A channel that doesn't exist yet counts as on: it's created with the first alert. */
    private fun isChannelOn(id: String): Boolean {
        val importance = manager.getNotificationChannelCompat(id)?.importance
        return importance != NotificationManagerCompat.IMPORTANCE_NONE
    }

    override fun settingsIntent(): Intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    override fun isUpdatedInstall(): Boolean = try {
        val info = context.packageManager.getPackageInfo(context.packageName, 0)
        info.firstInstallTime != info.lastUpdateTime
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}
