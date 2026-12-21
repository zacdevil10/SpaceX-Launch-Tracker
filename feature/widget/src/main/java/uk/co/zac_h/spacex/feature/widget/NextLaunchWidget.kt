package uk.co.zac_h.spacex.feature.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.SystemClock
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.AndroidRemoteViews
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import coil3.SingletonImageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.size.Precision
import coil3.toBitmap
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import uk.co.zac_h.spacex.core.data.LaunchRepository
import uk.co.zac_h.spacex.core.model.Launch
import uk.co.zac_h.spacex.core.model.LaunchLinks

/**
 * The home screen widget for the next launch: its name, rocket, launch site, time and a countdown,
 * over the launch's image when it has one. Tapping it opens the launch in the app.
 *
 * It reads the launches stored in the database and never calls Launch Library. The app's
 * background refresh keeps those current, and [NextLaunchWidgetUpdater] redraws the widget when
 * they change or when its countdown text is due to.
 */
class NextLaunchWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM))

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val repository = EntryPointAccessors
            .fromApplication(context.applicationContext, WidgetEntryPoint::class.java)
            .launchRepository()

        // The time is part of the state, so a session that stays alive still moves "T-2d 4h" on.
        val states: Flow<Pair<List<Launch>, Long>> =
            combine(repository.upcomingLaunches, currentTime()) { launches, now -> launches to now }
        val initial = states.first()

        // Book the redraw for when the text shown now goes out of date.
        NextLaunchWidgetUpdater.scheduleRedraw(context, initial.first, initial.second)

        provideContent {
            val (launches, now) = states.collectAsState(initial).value
            val image by rememberLaunchImage(launches.firstOrNull()?.imageUrl)

            GlanceTheme {
                NextLaunchContent(
                    state = nextLaunchWidgetState(launches, now),
                    now = now,
                    image = image,
                )
            }
        }
    }

    private fun currentTime(): Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(TIME_CHECK_MILLIS)
        }
    }

    companion object {
        private val SMALL = DpSize(110.dp, 40.dp)

        /** From this size up there is room for the rocket, launch site and date. */
        private val MEDIUM = DpSize(200.dp, 100.dp)

        private const val TIME_CHECK_MILLIS = 60_000L

        internal fun showsDetails(size: DpSize): Boolean =
            size.width >= MEDIUM.width && size.height >= MEDIUM.height
    }
}

/**
 * The next launch's image, or null while there is none: the launch has no image, it is still
 * loading, or it could not be fetched. Coil keeps it on disk, so a redraw rarely downloads it
 * again, and this is the only request the widget makes: never one to Launch Library.
 */
@Composable
private fun rememberLaunchImage(url: String?): State<Bitmap?> {
    val context = LocalContext.current

    return produceState<Bitmap?>(initialValue = null, url) {
        value = url?.let { loadLaunchImage(context, it) }
    }
}

private suspend fun loadLaunchImage(
    context: Context,
    url: String,
): Bitmap? {
    val request = ImageRequest.Builder(context)
        .data(url)
        // A widget's bitmaps travel to the launcher, which refuses large ones.
        .size(IMAGE_MAX_PX, IMAGE_MAX_PX)
        .precision(Precision.INEXACT)
        .allowHardware(false)
        .build()

    val result = SingletonImageLoader.get(context).execute(request)
    return (result as? SuccessResult)?.image?.toBitmap()
}

/** Text colours for the widget: the theme's on a plain background, white over an image. */
private class WidgetColours(
    val primary: ColorProvider,
    val secondary: ColorProvider,
)

@Composable
private fun NextLaunchContent(
    state: NextLaunchWidgetState,
    now: Long,
    image: Bitmap?,
) {
    val context = LocalContext.current
    val colours = if (image != null) {
        WidgetColours(primary = ColorProvider(Color.White), secondary = ColorProvider(Color.White))
    } else {
        WidgetColours(
            primary = GlanceTheme.colors.onSurface,
            secondary = GlanceTheme.colors.onSurfaceVariant,
        )
    }
    val background = if (image != null) {
        GlanceModifier.background(ImageProvider(image), contentScale = ContentScale.Crop)
    } else {
        GlanceModifier.background(GlanceTheme.colors.widgetBackground)
    }
    val link = when (state) {
        is NextLaunchWidgetState.NextLaunch -> LaunchLinks.launch(state.id)
        NextLaunchWidgetState.NoLaunch -> LaunchLinks.launches
    }

    Box(
        modifier = background
            .fillMaxSize()
            .appWidgetBackground()
            .cornerRadius(20.dp)
            .clickable(actionStartActivity(openInApp(context, link))),
    ) {
        // Darkens the image so white text reads on a bright one.
        if (image != null) {
            Box(modifier = GlanceModifier.fillMaxSize().background(IMAGE_SCRIM)) {}
        }

        Column(
            verticalAlignment = Alignment.CenterVertically,
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(14.dp),
        ) {
            when (state) {
                NextLaunchWidgetState.NoLaunch -> {
                    Label(
                        text = context.getString(R.string.next_launch_widget_title),
                        colours = colours,
                    )
                    Title(
                        text = context.getString(R.string.next_launch_widget_empty),
                        maxLines = 2,
                        colours = colours,
                    )
                }

                is NextLaunchWidgetState.NextLaunch -> {
                    val details = NextLaunchWidget.showsDetails(LocalSize.current)
                    val date = state.date
                        ?: context.getString(R.string.next_launch_widget_date_unknown)
                    if (details) {
                        Label(
                            text = context.getString(R.string.next_launch_widget_title),
                            colours = colours,
                        )
                    }
                    Title(text = state.name, maxLines = 1, colours = colours)
                    if (details) {
                        listOfNotNull(state.rocket, state.site).joinToString(" · ")
                            .takeIf { it.isNotEmpty() }
                            ?.let { Label(text = it, colours = colours) }
                        Label(text = date, colours = colours)
                        Spacer(modifier = GlanceModifier.height(6.dp))
                    }
                    Countdown(
                        countdown = state.countdown,
                        date = date,
                        showsDate = details,
                        now = now,
                        colours = colours,
                    )
                }
            }
        }
    }
}

@Composable
private fun Countdown(
    countdown: WidgetCountdown,
    date: String,
    showsDate: Boolean,
    now: Long,
    colours: WidgetColours,
) {
    val context = LocalContext.current
    when (countdown) {
        // With nothing to count down to, the small size shows the date in the countdown's place.
        WidgetCountdown.None -> if (!showsDate) Label(text = date, colours = colours)

        is WidgetCountdown.Label -> Big(text = countdown.text, colours = colours)

        is WidgetCountdown.Status -> Big(
            text = countdown.name ?: context.getString(R.string.next_launch_widget_liftoff),
            colours = colours,
        )

        is WidgetCountdown.Ticking -> {
            val colour = colours.primary.getColor(context).toArgb()
            val views = RemoteViews(context.packageName, R.layout.next_launch_widget_countdown)
            // A Chronometer counts from a time on the clock that runs since boot.
            val base = SystemClock.elapsedRealtime() + (countdown.netEpochMillis - now)
            views.setChronometer(
                R.id.next_launch_widget_chronometer,
                base,
                context.getString(R.string.next_launch_widget_countdown_format),
                true,
            )
            views.setChronometerCountDown(R.id.next_launch_widget_chronometer, true)
            views.setTextColor(R.id.next_launch_widget_chronometer, colour)
            AndroidRemoteViews(remoteViews = views)
        }
    }
}

@Composable
private fun Title(
    text: String,
    maxLines: Int,
    colours: WidgetColours,
) {
    Text(
        text = text,
        maxLines = maxLines,
        style = TextStyle(
            color = colours.primary,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
        ),
    )
}

@Composable
private fun Label(
    text: String,
    colours: WidgetColours,
) {
    Text(
        text = text,
        maxLines = 1,
        style = TextStyle(color = colours.secondary, fontSize = 13.sp),
    )
}

@Composable
private fun Big(
    text: String,
    colours: WidgetColours,
) {
    Text(
        text = text,
        maxLines = 1,
        style = TextStyle(
            color = colours.primary,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
        ),
    )
}

/** The longest side of the background image, in pixels. */
private const val IMAGE_MAX_PX = 600

private val IMAGE_SCRIM = Color.Black.copy(alpha = 0.45f)

/** Opens one of the app's links in this app, whatever else on the device handles web links. */
private fun openInApp(
    context: Context,
    link: String,
): Intent = Intent(Intent.ACTION_VIEW, Uri.parse(link))
    .setPackage(context.packageName)
    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

/** How the widget, which the system creates, reaches the app's launch data. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface WidgetEntryPoint {
    fun launchRepository(): LaunchRepository
}
