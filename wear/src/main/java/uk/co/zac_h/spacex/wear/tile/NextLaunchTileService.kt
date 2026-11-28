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
import uk.co.zac_h.spacex.wear.countdown
import uk.co.zac_h.spacex.wear.formatNet
import uk.co.zac_h.spacex.wear.nextLaunch

/**
 * The next launch at a glance: its name, a countdown and the local time. Tapping it opens the app.
 * It reads what the phone last sent, refreshes every minute for the countdown, and
 * [uk.co.zac_h.spacex.wear.LaunchDataListenerService] asks for an update when new data arrives.
 */
class NextLaunchTileService : TileService() {

    override fun onTileRequest(
        requestParams: RequestBuilders.TileRequest
    ): ListenableFuture<TileBuilders.Tile> = SuspendToFutureAdapter.launchFuture {
        val context = this@NextLaunchTileService
        val now = System.currentTimeMillis()
        val launch = PhoneLaunchSource(context).latest()?.let { nextLaunch(it.launches, now) }
        val layout = tileLayout(context, requestParams.deviceConfiguration, launch, now)

        TileBuilders.Tile.Builder()
            .setResourcesVersion(RESOURCES_VERSION)
            .setFreshnessIntervalMillis(FRESHNESS_MILLIS)
            .setTileTimeline(TimelineBuilders.Timeline.fromLayoutElement(layout))
            .build()
    }

    override fun onTileResourcesRequest(
        requestParams: RequestBuilders.ResourcesRequest
    ): ListenableFuture<ResourceBuilders.Resources> = SuspendToFutureAdapter.launchFuture {
        ResourceBuilders.Resources.Builder().setVersion(RESOURCES_VERSION).build()
    }

    private companion object {
        const val RESOURCES_VERSION = "1"

        // The countdown shows whole minutes.
        const val FRESHNESS_MILLIS = 60_000L
    }
}

internal fun tileLayout(
    context: Context,
    deviceParameters: DeviceParameters,
    launch: WearLaunch?,
    nowEpochMillis: Long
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
        layout.setContent(
            Text.Builder(context, context.getString(R.string.waiting_for_phone))
                .setTypography(Typography.TYPOGRAPHY_BODY1)
                .setColor(argb(colors.onSurface))
                .setMaxLines(3)
                .build()
        )
    } else {
        val net = launch.netEpochMillis
        layout.setContent(
            LayoutElementBuilders.Column.Builder()
                .addContent(
                    Text.Builder(context, launch.name)
                        .setTypography(Typography.TYPOGRAPHY_TITLE3)
                        .setColor(argb(colors.onSurface))
                        .setMaxLines(2)
                        .build()
                )
                .addContent(
                    Text.Builder(
                        context,
                        net?.let { countdown(it, nowEpochMillis) }
                            ?: context.getString(R.string.time_tbd)
                    )
                        .setTypography(Typography.TYPOGRAPHY_DISPLAY3)
                        .setColor(argb(colors.primary))
                        .build()
                )
                .build()
        )
        net?.let {
            layout.setSecondaryLabelTextContent(
                Text.Builder(context, formatNet(it))
                    .setTypography(Typography.TYPOGRAPHY_CAPTION1)
                    .setColor(argb(colors.onSurface))
                    .build()
            )
        }
    }

    // PrimaryLayout expands to fill its parent, so the Box must expand too.
    // A wrap-sized Box can't be measured and the renderer drops the tile.
    return LayoutElementBuilders.Box.Builder()
        .setWidth(expand())
        .setHeight(expand())
        .setModifiers(
            ModifiersBuilders.Modifiers.Builder()
                .setClickable(
                    ModifiersBuilders.Clickable.Builder()
                        .setId("open_app")
                        .setOnClick(
                            ActionBuilders.LaunchAction.Builder()
                                .setAndroidActivity(
                                    ActionBuilders.AndroidActivity.Builder()
                                        .setPackageName(context.packageName)
                                        .setClassName(MainActivity::class.java.name)
                                        .build()
                                )
                                .build()
                        )
                        .build()
                )
                .build()
        )
        .addContent(layout.build())
        .build()
}
