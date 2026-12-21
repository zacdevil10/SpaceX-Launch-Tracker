package uk.co.zac_h.spacex.core.notifications

import org.junit.Assert.assertEquals
import org.junit.Test
import uk.co.zac_h.spacex.core.notifications.AlertsPrompt.Decision

class AlertsPromptTest {

    @Test
    fun `a new install is asked`() {
        assertEquals(
            Decision.ASK,
            AlertsPrompt.decide(answeredVersion = null, isUpdatedInstall = false),
        )
    }

    @Test
    fun `an updated install is not asked, but recorded`() {
        assertEquals(
            Decision.SKIP_AND_RECORD,
            AlertsPrompt.decide(answeredVersion = null, isUpdatedInstall = true),
        )
    }

    @Test
    fun `an answer to the current version is final`() {
        assertEquals(
            Decision.NONE,
            AlertsPrompt.decide(answeredVersion = 1, isUpdatedInstall = true, currentVersion = 1),
        )
    }

    @Test
    fun `raising the version asks everyone again`() {
        assertEquals(
            Decision.ASK,
            AlertsPrompt.decide(answeredVersion = 1, isUpdatedInstall = true, currentVersion = 2),
        )
        assertEquals(
            Decision.ASK,
            AlertsPrompt.decide(answeredVersion = 1, isUpdatedInstall = false, currentVersion = 2),
        )
    }
}
