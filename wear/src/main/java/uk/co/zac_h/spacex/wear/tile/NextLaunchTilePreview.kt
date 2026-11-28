package uk.co.zac_h.spacex.wear.tile

import android.content.Context
import androidx.wear.tiles.tooling.preview.Preview
import androidx.wear.tiles.tooling.preview.TilePreviewData
import androidx.wear.tiles.tooling.preview.TilePreviewHelper
import androidx.wear.tooling.preview.devices.WearDevices
import uk.co.zac_h.spacex.core.wearsync.WearLaunch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * A made-up launch for previews: Android Studio's tile preview, and the screenshot used as the
 * tile's preview image in the watch's tile picker (res/drawable-nodpi/tile_preview.png).
 */
internal fun sampleLaunch(zone: ZoneId = ZoneId.systemDefault()) = WearLaunch(
    id = "preview",
    name = "Starlink Group 10-12",
    netEpochMillis = LocalDate.of(2026, 11, 29).atTime(LocalTime.of(4, 39))
        .atZone(zone).toInstant().toEpochMilli(),
    rocket = "Falcon 9"
)

@Preview(device = WearDevices.SMALL_ROUND)
@Preview(device = WearDevices.LARGE_ROUND)
internal fun nextLaunchTilePreview(context: Context) = TilePreviewData { request ->
    TilePreviewHelper.singleTimelineEntryTileBuilder(
        tileLayout(context, request.deviceConfiguration, sampleLaunch())
    ).build()
}

@Preview(device = WearDevices.SMALL_ROUND)
internal fun waitingForPhoneTilePreview(context: Context) = TilePreviewData { request ->
    TilePreviewHelper.singleTimelineEntryTileBuilder(
        tileLayout(context, request.deviceConfiguration, launch = null)
    ).build()
}
