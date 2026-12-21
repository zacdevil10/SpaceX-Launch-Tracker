package uk.co.zac_h.spacex.wear

import android.content.ComponentName
import androidx.wear.tiles.TileService
import androidx.wear.watchface.complications.datasource.ComplicationDataSourceUpdateRequester
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.WearableListenerService
import uk.co.zac_h.spacex.wear.complication.CountdownComplicationService
import uk.co.zac_h.spacex.wear.tile.NextLaunchTileService

/**
 * Woken by Google Play services when the phone sends new launches, even while the app isn't
 * running, so the tile and complication pick them up straight away.
 */
class LaunchDataListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        TileService.getUpdater(this).requestUpdate(NextLaunchTileService::class.java)
        ComplicationDataSourceUpdateRequester.create(
            this,
            ComponentName(this, CountdownComplicationService::class.java),
        ).requestUpdateAll()
    }
}
