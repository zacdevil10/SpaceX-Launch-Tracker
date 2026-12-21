package uk.co.zac_h.spacex.core.notifications

import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * The alert words read straight from this module's `strings.xml`, so the tests check the text the
 * app shows without an Android context. Gradle runs unit tests from the module directory.
 */
object XmlAlertStrings : AlertStrings {

    private val strings: Map<String, String> by lazy {
        val document = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File("src/main/res/values/strings.xml"))
        val nodes = document.getElementsByTagName("string")
        (0 until nodes.length).associate { index ->
            val node = nodes.item(index)
            val name = node.attributes.getNamedItem("name").nodeValue
            name to node.textContent.replace("\\'", "'")
        }
    }

    private fun get(
        name: String,
        vararg args: String,
    ): String = String.format(Locale.ROOT, strings.getValue(name), *args)

    override fun reminderTitle(mission: String) = get("alert_reminder_title", mission)

    override fun reminderBody(
        rocket: String,
        time: String,
    ) = get("alert_reminder_body", rocket, time)

    override fun scrubTitle(mission: String) = get("alert_scrub_title", mission)

    override fun scrubBody(next: String) = get("alert_scrub_body", next)

    override fun newDateTitle(mission: String) = get("alert_new_date_title", mission)

    override fun newDateBody(
        now: String,
        was: String,
    ) = get("alert_new_date_body", now, was)

    override fun today(time: String) = get("alert_when_today", time)

    override fun tomorrow(time: String) = get("alert_when_tomorrow", time)

    override fun onDate(
        date: String,
        time: String,
    ) = get("alert_when_date", date, time)
}
