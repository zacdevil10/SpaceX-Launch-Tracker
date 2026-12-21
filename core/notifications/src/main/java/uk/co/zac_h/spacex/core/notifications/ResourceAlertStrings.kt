package uk.co.zac_h.spacex.core.notifications

import android.content.Context

/** The alert words from this module's string resources, in the phone's language. */
class ResourceAlertStrings(
    private val context: Context,
) : AlertStrings {
    override fun reminderTitle(mission: String) =
        context.getString(R.string.alert_reminder_title, mission)

    override fun reminderBody(
        rocket: String,
        time: String,
    ) = context.getString(R.string.alert_reminder_body, rocket, time)

    override fun scrubTitle(mission: String) =
        context.getString(R.string.alert_scrub_title, mission)

    override fun scrubBody(next: String) = context.getString(R.string.alert_scrub_body, next)

    override fun newDateTitle(mission: String) =
        context.getString(R.string.alert_new_date_title, mission)

    override fun newDateBody(
        now: String,
        was: String,
    ) = context.getString(R.string.alert_new_date_body, now, was)

    override fun today(time: String) = context.getString(R.string.alert_when_today, time)

    override fun tomorrow(time: String) = context.getString(R.string.alert_when_tomorrow, time)

    override fun onDate(
        date: String,
        time: String,
    ) = context.getString(R.string.alert_when_date, date, time)
}
