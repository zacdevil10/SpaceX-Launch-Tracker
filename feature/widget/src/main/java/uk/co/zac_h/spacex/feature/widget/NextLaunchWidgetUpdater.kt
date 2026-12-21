package uk.co.zac_h.spacex.feature.widget

import android.content.Context
import android.content.pm.PackageManager
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import uk.co.zac_h.spacex.core.data.LaunchRepository
import uk.co.zac_h.spacex.core.model.Launch
import java.util.concurrent.TimeUnit

/**
 * Keeps placed next launch widgets showing what is stored. Nothing here calls Launch Library:
 * redrawing only reads the database.
 */
object NextLaunchWidgetUpdater {

    private const val REDRAW_WORK = "next-launch-widget-redraw"

    /** Whether the user has put at least one next launch widget on a home screen. */
    suspend fun isPlaced(context: Context): Boolean {
        // A TV has no home screen widgets, and no widget service to ask.
        val hasWidgets = context.packageManager.hasSystemFeature(PackageManager.FEATURE_APP_WIDGETS)
        if (!hasWidgets) return false
        val placed = GlanceAppWidgetManager(context).getGlanceIds(NextLaunchWidget::class.java)
        return placed.isNotEmpty()
    }

    /** Redraws every placed widget from the stored launches. */
    suspend fun redraw(context: Context) {
        NextLaunchWidget().updateAll(context)
    }

    /**
     * Redraws the widgets whenever what they show about the next launch changes, for as long as
     * [scope] lives. Started with the app, so a refresh made on any screen reaches the widget.
     */
    fun start(
        context: Context,
        repository: LaunchRepository,
        scope: CoroutineScope,
    ) {
        val appContext = context.applicationContext
        scope.launch {
            repository.upcomingLaunches
                .map { launches -> launches.firstOrNull()?.let(::shownFields) }
                .distinctUntilChanged()
                .collect { if (isPlaced(appContext)) redraw(appContext) }
        }
    }

    /**
     * Books a redraw for when the text shown for [launches] goes out of date: the next change of
     * hour in "T-2d 4h", or T-0. Each redraw books the one after it. Replaces any redraw already
     * booked, and books nothing when the text only changes with new data.
     */
    internal fun scheduleRedraw(
        context: Context,
        launches: List<Launch>,
        nowEpochMillis: Long,
        policy: ExistingWorkPolicy = ExistingWorkPolicy.REPLACE,
    ) {
        val workManager = WorkManager.getInstance(context)
        val delay = nextRedrawDelayMillis(launches, nowEpochMillis)
        if (delay == null) {
            // A running redraw is the one asking, so leave it to finish.
            if (policy == ExistingWorkPolicy.REPLACE) workManager.cancelUniqueWork(REDRAW_WORK)
            return
        }
        val request = OneTimeWorkRequestBuilder<RedrawWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .build()
        workManager.enqueueUniqueWork(REDRAW_WORK, policy, request)
    }

    /** The parts of a launch the widget shows, so a change to anything else doesn't redraw it. */
    private fun shownFields(launch: Launch): List<Any?> = listOf(
        launch.id,
        launch.name,
        launch.rocket,
        launch.pad?.name,
        launch.net,
        launch.netPrecision,
        launch.status.name,
    )

    /** Redraws the widgets at a booked time. It makes no network calls. */
    internal class RedrawWorker(
        context: Context,
        params: WorkerParameters,
    ) : CoroutineWorker(context, params) {

        override suspend fun doWork(): Result {
            if (!isPlaced(applicationContext)) return Result.success()
            redraw(applicationContext)

            // Book the next redraw here as well as when the widget is drawn: a widget that was
            // already awake redraws without starting again, and would otherwise book nothing.
            // Appended, because replacing would cancel this very run.
            val launches = EntryPointAccessors
                .fromApplication(applicationContext, WidgetEntryPoint::class.java)
                .launchRepository()
                .upcomingLaunches
                .first()
            scheduleRedraw(
                applicationContext,
                launches,
                System.currentTimeMillis(),
                ExistingWorkPolicy.APPEND_OR_REPLACE,
            )
            return Result.success()
        }
    }
}
