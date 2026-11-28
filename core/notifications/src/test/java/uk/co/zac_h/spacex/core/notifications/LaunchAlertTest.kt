package uk.co.zac_h.spacex.core.notifications

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

/** Parses the Worker repo's sample payloads, copied into test resources. */
class LaunchAlertTest {

    private fun sample(name: String): Map<String, String> {
        val json = javaClass.getResource("/payloads/$name.json")!!.readText()
        // The samples are flat objects of strings, so a regex is enough and keeps JSON out of
        // the module's dependencies.
        return Regex("\"([a-z_]+)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")
            .findAll(json)
            .associate { it.groupValues[1] to it.groupValues[2].replace("\\\"", "\"") }
    }

    @Test
    fun `parses the reminder sample`() {
        val alert = LaunchAlert.parse(sample("reminder"))!!
        assertEquals(AlertType.REMINDER, alert.type)
        assertEquals("b0d27def-0a88-44c3-a947-1fd5b8503e2c", alert.launchId)
        assertEquals("USSF-380", alert.mission)
        assertEquals("Falcon 9 Block 5", alert.rocket)
        assertEquals(Instant.parse("2026-11-29T04:39:00Z"), alert.net)
        assertNull(alert.oldNet)
    }

    @Test
    fun `parses the scrub and new date samples`() {
        val scrub = LaunchAlert.parse(sample("scrub"))!!
        assertEquals(AlertType.SCRUB, scrub.type)
        assertEquals(Instant.parse("2026-11-29T04:39:00Z"), scrub.oldNet)

        val newDate = LaunchAlert.parse(sample("new_date"))!!
        assertEquals(AlertType.NEW_DATE, newDate.type)
        assertEquals(true, newDate.oldNet != null)
    }

    @Test
    fun `drops another version, an unknown type and missing fields`() {
        val reminder = sample("reminder")
        assertNull(LaunchAlert.parse(reminder + ("v" to "2")))
        assertNull(LaunchAlert.parse(reminder + ("type" to "landing")))
        assertNull(LaunchAlert.parse(reminder - "launch_id"))
        assertNull(LaunchAlert.parse(reminder + ("net" to "tomorrow")))
        assertNull(LaunchAlert.parse(sample("scrub") - "old_net"))
    }

    @Test
    fun `ignores fields it doesn't know`() {
        assertEquals(
            LaunchAlert.parse(sample("reminder")),
            LaunchAlert.parse(sample("reminder") + ("webcast" to "https://example.com"))
        )
    }

    @Test
    fun `uses the whole name as the mission when there is no rocket`() {
        val alert = LaunchAlert.parse(sample("reminder") + ("name" to "Starship Flight 12"))!!
        assertEquals("Starship Flight 12", alert.mission)
        assertNull(alert.rocket)
    }

    @Test
    fun `a new time gives a new key, so a rescheduled reminder is shown again`() {
        val first = LaunchAlert.parse(sample("reminder"))!!
        val second = LaunchAlert.parse(sample("reminder") + ("net" to "2026-11-30T04:15:00Z"))!!
        assertEquals(false, first.key == second.key)
    }

    @Test
    fun `the dismissal id is the same for a launch and type, whatever the time`() {
        val first = LaunchAlert.parse(sample("reminder"))!!
        val second = LaunchAlert.parse(sample("reminder") + ("net" to "2026-11-30T04:15:00Z"))!!
        assertEquals(first.dismissalId, second.dismissalId)
        assertEquals("${first.launchId}|reminder", first.dismissalId)
    }

    @Test
    fun `a scrub and a reminder for one launch have different dismissal ids`() {
        val reminder = LaunchAlert.parse(sample("reminder"))!!
        val scrub = LaunchAlert.parse(sample("scrub") + ("launch_id" to reminder.launchId))!!
        assertEquals(false, reminder.dismissalId == scrub.dismissalId)
    }
}
