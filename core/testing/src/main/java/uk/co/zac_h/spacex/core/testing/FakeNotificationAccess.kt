package uk.co.zac_h.spacex.core.testing

import android.content.Intent
import uk.co.zac_h.spacex.core.notifications.NotificationAccess
import uk.co.zac_h.spacex.core.notifications.NotificationAccessState

/** A [NotificationAccess] a test sets by hand, standing in for what Android allows. */
class FakeNotificationAccess : NotificationAccess {

    var state = NotificationAccessState()
    var needsPermission = false
    var updatedInstall = false

    override fun state(): NotificationAccessState = state

    override fun canPost(): Boolean = state.appAllowed

    override fun needsPermission(): Boolean = needsPermission

    /** An Intent can't be built in a JVM test, and no ViewModel logic depends on it. */
    override fun settingsIntent(): Intent = error("settingsIntent is not available in JVM tests")

    override fun isUpdatedInstall(): Boolean = updatedInstall
}
