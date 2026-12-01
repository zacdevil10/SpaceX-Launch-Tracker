package uk.co.zac_h.spacex.feature.widget

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver

/** Tells the system about [NextLaunchWidget] and passes its update requests on. */
class NextLaunchWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = NextLaunchWidget()
}
