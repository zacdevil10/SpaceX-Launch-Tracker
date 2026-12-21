package uk.co.zac_h.spacex.wear.complication

import android.app.PendingIntent
import android.content.Intent
import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationText
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.data.CountDownTimeReference
import androidx.wear.watchface.complications.data.LongTextComplicationData
import androidx.wear.watchface.complications.data.NoDataComplicationData
import androidx.wear.watchface.complications.data.PlainComplicationText
import androidx.wear.watchface.complications.data.ShortTextComplicationData
import androidx.wear.watchface.complications.data.TimeDifferenceComplicationText
import androidx.wear.watchface.complications.data.TimeDifferenceStyle
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import uk.co.zac_h.spacex.core.wearsync.WearLaunch
import uk.co.zac_h.spacex.wear.MainActivity
import uk.co.zac_h.spacex.wear.PhoneLaunchSource
import uk.co.zac_h.spacex.wear.R
import uk.co.zac_h.spacex.wear.nextLaunch
import java.time.Instant

/**
 * A countdown to the next launch for watch faces. The watch face counts down by itself from the
 * launch time, so this needs an update when the phone sends new launches, which
 * [uk.co.zac_h.spacex.wear.LaunchDataListenerService] requests, and otherwise only every 30
 * minutes (set in the manifest) to fill in after a missed update or move on from a past launch.
 */
class CountdownComplicationService : SuspendingComplicationDataSourceService() {

    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? {
        val launch = PhoneLaunchSource(this).latest()
            ?.let { nextLaunch(it.launches, System.currentTimeMillis()) }
        return complicationData(request.complicationType, launch)
    }

    override fun getPreviewData(type: ComplicationType): ComplicationData? = complicationData(
        type,
        WearLaunch(
            id = "preview",
            name = "Starlink",
            netEpochMillis = System.currentTimeMillis() + PREVIEW_COUNTDOWN_MILLIS,
        ),
    )

    private fun complicationData(
        type: ComplicationType,
        launch: WearLaunch?,
    ): ComplicationData? {
        if (launch == null) return NoDataComplicationData()

        val countdown: ComplicationText = launch.netEpochMillis?.let {
            TimeDifferenceComplicationText.Builder(
                TimeDifferenceStyle.SHORT_DUAL_UNIT,
                CountDownTimeReference(Instant.ofEpochMilli(it)),
            ).build()
        } ?: plain(getString(R.string.complication_tbd))
        val description = plain(getString(R.string.complication_description, launch.name))

        return when (type) {
            ComplicationType.SHORT_TEXT -> ShortTextComplicationData.Builder(countdown, description)
                .setTitle(plain(getString(R.string.complication_title)))
                .setTapAction(openApp())
                .build()

            ComplicationType.LONG_TEXT -> LongTextComplicationData.Builder(
                plain(launch.name),
                description,
            )
                .setTitle(countdown)
                .setTapAction(openApp())
                .build()

            else -> null
        }
    }

    private fun plain(text: String) = PlainComplicationText.Builder(text).build()

    private fun openApp(): PendingIntent = PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE,
    )

    private companion object {
        const val PREVIEW_COUNTDOWN_MILLIS = (2 * 60 + 15) * 60_000L
    }
}
