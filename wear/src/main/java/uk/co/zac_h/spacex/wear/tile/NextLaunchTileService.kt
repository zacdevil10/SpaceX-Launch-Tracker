package uk.co.zac_h.spacex.wear.tile

import android.content.Context
import androidx.concurrent.futures.SuspendToFutureAdapter
import androidx.wear.protolayout.ActionBuilders
import androidx.wear.protolayout.ColorBuilders.argb
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.DimensionBuilders.expand
import androidx.wear.protolayout.LayoutElementBuilders
import androidx.wear.protolayout.ModifiersBuilders
import androidx.wear.protolayout.ResourceBuilders
import androidx.wear.protolayout.TimelineBuilders
import androidx.wear.protolayout.material.Colors
import androidx.wear.protolayout.material.Text
import androidx.wear.protolayout.material.Typography
import androidx.wear.protolayout.material.layouts.PrimaryLayout
import androidx.wear.tiles.RequestBuilders
import androidx.wear.tiles.TileBuilders
import androidx.wear.tiles.TileService
import com.google.common.util.concurrent.ListenableFuture
import uk.co.zac_h.spacex.core.wearsync.WearLaunch
import uk.co.zac_h.spacex.wear.MainActivity
import uk.co.zac_h.spacex.wear.PhoneLaunchSource
import uk.co.zac_h.spacex.wear.R
import uk.co.zac_h.spacex.wear.formatLaunchClock
import uk.co.zac_h.spacex.wear.formatLaunchDay
import uk.co.zac_h.spacex.wear.nextLaunch
import uk.co.zac_h.spacex.wear.tileFreshnessMillis

/** The most lines the "waiting for phone" message may wrap onto. */
private const val WAITING_FOR_PHONE_MAX_LINES = 3

/**
 * The next launch at a glance: its name, local time and day. Tapping it opens the app.
 * It shows the time rather than a countdown so it doesn't need refreshing every minute: it
 * refreshes once the launch time passes, to move on to the next launch, and
 * [uk.co.zac_h.spacex.wear.LaunchDataListenerService] asks for an update when new data arrives.
 */
class NextLaunchTileService : TileService() {

    override fun onTileRequest(
        requestParams: RequestBuilders.TileRequest,
    ): ListenableFuture<TileBuilders.Tile> = SuspendToFutureAdapter.launchFuture {
        val context = this@NextLaunchTileService
        val now = System.currentTimeMillis()
        val launch = PhoneLaunchSource(context).latest()?.let { nextLaunch(it.launches, now) }
        val layout = tileLayout(context, requestParams.deviceConfiguration, launch)

        TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            .setFreshnessIntervalMillis(tileFreshnessMillis(launch, now))
            .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(layout))
            .build()
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest,
    ): ListenableFuture<ResourceBuilders.Resources> = SuspendToFutureAdapter.launchFuture {
        ResourceBuilders.Resources.Builder().setVersion(RESOURCES_VERSION).build()
    }

    private companion object {
        const val RESOURCES_VERSION = "1"
    }
}

internal fun tileLayout(
    context: Context,
    deviceParameters: DeviceParameters,
    launch: WearLaunch?,
): LayoutElementBuilders.LayoutElement {
    val colors = Colors.DEFAULT
    val label = Text.Builder(context, context.getString(R.string.next_launch_label))
        .setTypography(Typography.TYPOGRAPHY_CAPTION1)
        .setColor(argb(colors.primary))
        .build()

    val layout = PrimaryLayout.Builder(deviceParameters)
        .setResponsiveContentInsetEnabled(true)
        .setPrimaryLabelTextContent(label)

    if (launch == null) {
        layout.setContent(waitingForPhoneText(context, colors))
    } else {
        layout.setContent(launchContent(context, colors, launch))
        launch.netEpochMillis?.let {
            layout.setSecondaryLabelTextContent(
                Text.Builder(context, formatLaunchDay(it))
                    .setTypography(Typography.TYPOGRAPHY_CAPTION1)
                    .setColor(argb(colors.onSurface))
                    .build(),
            )
        }
    }

    // PrimaryLayout expands to fill its parent, so the Box must expand too.
    // A wrap-sized Box can't be measured and the renderer drops the tile.
    return LayoutElementBuilders.Box.Builder()
        .setWidth(expand())
        .setHeight(expand())
        .setModifiers(
            ModifiersBuilders.Modifiers.Builder().setClickable(opensApp(context)).build(),
        )
        .addContent(layout.build())
        .build()
}

/** The message shown until the phone has sent any launches. */
private fun waitingForPhoneText(
    context: Context,
    colors: Colors,
): Text = Text.Builder(context, context.getString(R.string.waiting_for_phone))
    .setTypography(Typography.TYPOGRAPHY_BODY1)
    .setColor(argb(colors.onSurface))
    .setMaxLines(WAITING_FOR_PHONE_MAX_LINES)
    .build()

/** The name of [launch] above its local time of day, or a note that it has none yet. */
private fun launchContent(
    context: Context,
    colors: Colors,
    launch: WearLaunch,
): LayoutElementBuilders.LayoutElement = LayoutElementBuilders.Column.Builder()
    .addContent(
        Text.Builder(context, launch.name)
            .setTypography(Typography.TYPOGRAPHY_TITLE3)
            .setColor(argb(colors.onSurface))
            .setMaxLines(2)
            .build(),
    )
    .addContent(
        Text.Builder(
            context,
            launch.netEpochMillis?.let { formatLaunchClock(it) }
                ?: context.getString(R.string.time_tbd),
        )
            .setTypography(Typography.TYPOGRAPHY_DISPLAY3)
            .setColor(argb(colors.primary))
            .build(),
    )
    .build()

/** A tap anywhere on the tile opens the app. */
private fun opensApp(context: Context): ModifiersBuilders.Clickable =
    ModifiersBuilders.Clickable.Builder()
        .setId("open_app")
        .setOnClick(
            ActionBuilders.LaunchAction.Builder()
                .setAndroidActivity(
                    ActionBuilders.AndroidActivity.Builder()
                        .setPackageName(context.packageName)
                        .setClassName(MainActivity::class.java.name)
                        .build(),
                )
                .build(),
        )
        .build()
