package uk.co.zac_h.spacex.feature.launch.container.details

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import uk.co.zac_h.spacex.core.ui.Countdown
import uk.co.zac_h.spacex.core.ui.DevicePreviews
import uk.co.zac_h.spacex.core.ui.LabelValue
import uk.co.zac_h.spacex.core.ui.LaunchContainer
import uk.co.zac_h.spacex.core.ui.SpaceXTheme
import uk.co.zac_h.spacex.core.ui.component.DynamicAsyncImage
import uk.co.zac_h.spacex.feature.launch.LaunchItem
import uk.co.zac_h.spacex.feature.launch.R
import uk.co.zac_h.spacex.feature.launch.VideoItem
import uk.co.zac_h.spacex.feature.launch.preview.LaunchPreviewParameterProvider
import uk.co.zac_h.spacex.core.ui.R as UiR

@Composable
fun LaunchDetailsScreen(
    modifier: Modifier = Modifier,
    launch: LaunchItem,
    isFullscreen: Boolean = true,
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(bottom = 16.dp),
    ) {
        if (isFullscreen && launch.showsCountdown()) {
            Countdown(
                future = launch.launchDateUnix,
                onFinishLabel = stringResource(R.string.launch_countdown_finished_label),
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp),
            )
        }
        if (isFullscreen) {
            LaunchDetailsSummary(launch = launch)
        }
        if (launch.upcoming && launch.hasWindowDetails()) {
            LaunchDetailsWindow(
                windowStart = launch.windowStart,
                windowEnd = launch.windowEnd,
                weatherProbability = launch.weatherProbability,
                weatherConcerns = launch.weatherConcerns,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp),
            )
        }
        if (launch.hasMissionDetails()) {
            LaunchDetailsMission(
                description = launch.description,
                type = launch.type,
                orbit = launch.orbit,
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .padding(top = 16.dp),
            )
        }

        if (!launch.webcast.isNullOrEmpty()) {
            LaunchDetailsWebcasts(webcasts = launch.webcast)
        }

        // A calendar event needs a real time, not a placeholder for a month or quarter.
        if (launch.upcoming && launch.exactNet && !launch.webcastLive) {
            LaunchDetailsCalendarButton(launch = launch)
        }

        launch.status.type?.let {
            LaunchDetailsStatus(launch = launch)
        }

        launch.launchLocation?.let {
            LaunchDetailsLocation(launch = launch, location = it)
        }
    }
}

/** True while the webcast is live, or until T-0 when the launch has an exact time to count to. */
private fun LaunchItem.showsCountdown(): Boolean {
    val untilLaunch = launchDateUnix?.minus(System.currentTimeMillis()) ?: 0
    return webcastLive || (exactNet && untilLaunch > 0)
}

private fun LaunchItem.hasWindowDetails(): Boolean =
    windowStart != null || weatherProbability != null || weatherConcerns != null

private fun LaunchItem.hasMissionDetails(): Boolean =
    !description.isNullOrEmpty() || !type.isNullOrEmpty() || !orbit.isNullOrEmpty()

@Composable
private fun LaunchDetailsSummary(launch: LaunchItem) {
    LaunchContainer(
        patch = launch.missionPatch,
        missionName = launch.missionName,
        date = launch.launchDate,
        vehicle = launch.rocket,
        reused = launch.rocket == "Falcon 9" &&
            launch.firstStage?.firstOrNull()?.reused ?: false,
        landingPad = launch.firstStage?.firstOrNull()?.landingLocation?.let {
            if (launch.rocket != "Falcon 9" && it == "N/A") null else it
        },
        modifier = Modifier,
    )
}

@Composable
private fun LaunchDetailsWebcasts(webcasts: List<VideoItem>) {
    if (webcasts.size > 1) {
        LazyRow(
            contentPadding = PaddingValues(end = 16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp),
        ) {
            items(
                webcasts,
                key = { it.url },
            ) {
                LaunchDetailsVideo(
                    videoItem = it,
                    modifier = Modifier
                        .fillParentMaxWidth(
                            0.9f,
                        )
                        .padding(start = 16.dp),
                )
            }
        }
    } else {
        LaunchDetailsVideo(
            videoItem = webcasts.first(),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 16.dp),
        )
    }
}

@Composable
private fun LaunchDetailsCalendarButton(launch: LaunchItem) {
    val context = LocalContext.current

    OutlinedButton(
        onClick = {
            createEvent(context, launch)
        },
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp)
            .fillMaxWidth(),
    ) {
        Icon(
            painter = painterResource(id = UiR.drawable.ic_calendar_plus),
            contentDescription = "",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(end = 4.dp),
        )
        Text(
            text = stringResource(id = R.string.launches_event_button_label),
        )
    }
}

@Composable
private fun LaunchDetailsStatus(launch: LaunchItem) {
    OutlinedCard(
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp)
            .fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
        ) {
            launch.status.name?.let { name ->
                Text(
                    text = name,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            val description = if (launch.status.type == STATUS_FAILURE) {
                launch.failReason
            } else {
                launch.status.description
            }
            description?.let {
                Text(
                    text = it,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LaunchDetailsLocation(
    launch: LaunchItem,
    location: String,
) {
    val uriHandler = LocalUriHandler.current

    OutlinedCard(
        onClick = {
            launch.launchLocationMapUrl?.let { it1 -> uriHandler.openUri(it1) }
        },
        modifier = Modifier
            .padding(horizontal = 16.dp)
            .padding(top = 16.dp)
            .fillMaxWidth(),
    ) {
        Column {
            DynamicAsyncImage(
                model = launch.launchLocationMap,
                contentDescription = "",
                contentScale = ContentScale.Crop,
                placeholder = Icons.Outlined.Place,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(CardDefaults.outlinedShape),
            )
            LabelValue(
                label = stringResource(id = R.string.launches_launch_location_label),
                value = location,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}

/** Launch Library's status id for a launch that failed. */
private const val STATUS_FAILURE = 4

internal fun createEvent(
    context: Context,
    launch: LaunchItem,
) {
    val calendarIntent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(
            CalendarContract.EXTRA_EVENT_BEGIN_TIME,
            launch.launchDateUnix,
        )
        putExtra(
            CalendarContract.EXTRA_EVENT_END_TIME,
            launch.launchDateUnix,
        )
        putExtra(
            CalendarContract.Events.TITLE,
            context.getString(R.string.launch_calendar_event_title, launch.missionName),
        )
    }
    try {
        context.startActivity(calendarIntent)
    } catch (ignored: ActivityNotFoundException) {
        Toast.makeText(context, R.string.launch_calendar_no_app, Toast.LENGTH_SHORT).show()
    }
}

@DevicePreviews
@Composable
fun LaunchDetailsScreenPreview(
    @PreviewParameter(LaunchPreviewParameterProvider::class) launches: LaunchItem,
) {
    SpaceXTheme {
        LaunchDetailsScreen(
            launch = launches,
            modifier = Modifier.background(MaterialTheme.colorScheme.background),
        )
    }
}
