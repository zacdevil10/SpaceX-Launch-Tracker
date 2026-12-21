package uk.co.zac_h.spacex.feature.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import uk.co.zac_h.spacex.core.model.AlertPreferences
import uk.co.zac_h.spacex.core.notifications.NotificationAccessState

/** When an alert switch shows as on, and when Settings warns that Android is blocking alerts. */
class SettingsUiStateTest {

    private val bothOn = AlertPreferences(reminders = true, changes = true)

    private fun state(
        alerts: AlertPreferences = bothOn,
        access: NotificationAccessState = NotificationAccessState(),
    ) = SettingsUiState(alerts = alerts, notificationAccess = access)

    @Test
    fun `alerts that are on and allowed show as on`() {
        val state = state()

        assertTrue(state.remindersShown)
        assertTrue(state.changesShown)
        assertFalse(state.alertsBlocked)
    }

    @Test
    fun `alerts that are off show as off and nothing is blocked`() {
        val state = state(alerts = AlertPreferences())

        assertFalse(state.remindersShown)
        assertFalse(state.changesShown)
        assertFalse(state.alertsBlocked)
    }

    @Test
    fun `alerts that are off are not blocked even when Android allows nothing`() {
        val state = state(
            alerts = AlertPreferences(),
            access = NotificationAccessState(
                appAllowed = false,
                remindersChannelOn = false,
                changesChannelOn = false,
            ),
        )

        assertFalse(state.alertsBlocked)
    }

    @Test
    fun `notifications turned off for the app block both alerts`() {
        val state = state(access = NotificationAccessState(appAllowed = false))

        assertFalse(state.remindersShown)
        assertFalse(state.changesShown)
        assertTrue(state.alertsBlocked)
    }

    @Test
    fun `a reminders channel turned off blocks only reminders`() {
        val state = state(access = NotificationAccessState(remindersChannelOn = false))

        assertFalse(state.remindersShown)
        assertTrue(state.changesShown)
        assertTrue(state.alertsBlocked)
    }

    @Test
    fun `a changes channel turned off blocks only changes`() {
        val state = state(access = NotificationAccessState(changesChannelOn = false))

        assertTrue(state.remindersShown)
        assertFalse(state.changesShown)
        assertTrue(state.alertsBlocked)
    }

    @Test
    fun `a channel turned off for an alert the user does not want blocks nothing`() {
        val state = state(
            alerts = AlertPreferences(reminders = true, changes = false),
            access = NotificationAccessState(changesChannelOn = false),
        )

        assertTrue(state.remindersShown)
        assertFalse(state.alertsBlocked)
    }
}
