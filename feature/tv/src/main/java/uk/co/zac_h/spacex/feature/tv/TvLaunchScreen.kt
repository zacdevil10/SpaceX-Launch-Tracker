package uk.co.zac_h.spacex.feature.tv

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.tv.material3.Button
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uk.co.zac_h.spacex.core.model.Launch
import uk.co.zac_h.spacex.core.model.LaunchStatus
import uk.co.zac_h.spacex.core.model.Mission
import uk.co.zac_h.spacex.core.model.Pad
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds

/** The TV app's one screen. Back leaves the app, as on any single-screen TV app. */
@Composable
fun TvLaunchScreen(
    viewModel: TvLaunchViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle(TvLaunchUiState.Loading)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.keepNextLaunchFresh() }
    }
    TvLaunchContent(state = state, onRefresh = viewModel::refreshNow)
}

@Composable
internal fun TvLaunchContent(
    state: TvLaunchUiState,
    onRefresh: () -> Unit,
    now: Instant = rememberSecondTicker(),
) {
    // Text without its own colour reads LocalContentColor, which is black unless set here.
    CompositionLocalProvider(LocalContentColor provides MaterialTheme.colorScheme.onBackground) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            when (state) {
                is TvLaunchUiState.Loaded ->
                    LaunchDetails(state.launch, state.isRefreshing, now, onRefresh)

                TvLaunchUiState.Loading -> Message(stringResource(R.string.tv_loading))

                TvLaunchUiState.NoLaunches ->
                    Message(stringResource(R.string.tv_no_launches), onRefresh)

                TvLaunchUiState.Error -> Message(stringResource(R.string.tv_error), onRefresh)
            }
        }
    }
}

@Composable
private fun LaunchDetails(
    launch: Launch,
    isRefreshing: Boolean,
    now: Instant,
    onRefresh: () -> Unit,
) {
    val background = MaterialTheme.colorScheme.background
    Box(Modifier.fillMaxSize()) {
        launch.imageUrl?.let { url ->
            AsyncImage(
                model = url,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.Center,
                modifier = Modifier.fillMaxSize(),
            )
        }
        // Dims the image so the text over it stays readable.
        Box(
            Modifier
                .fillMaxSize()
                .background(background.copy(alpha = 0.8f)),
        )

        // Both halves stay inside the TV safe area: 5% of the width and height on each side.
        Row(modifier = Modifier.fillMaxSize()) {
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction = 0.5f)
                    .padding(start = 48.dp, top = 27.dp, bottom = 27.dp),
            ) {
                Text(
                    text = stringResource(R.string.tv_next_launch_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = launch.name,
                    style = MaterialTheme.typography.displaySmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                listOfNotNull(launch.rocket, launch.pad?.name)
                    .joinToString(" · ")
                    .takeIf { it.isNotEmpty() }
                    ?.let {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = it,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                Spacer(Modifier.height(24.dp))
                val net = launch.net
                if (net != null && launch.hasExactNet) {
                    Text(
                        text = countdown(net, now),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontWeight = FontWeight.Medium,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = net?.let { launchTime(it, launch.netPrecision) }
                        ?: stringResource(R.string.tv_date_tbc),
                    style = MaterialTheme.typography.headlineSmall,
                )

                Spacer(Modifier.height(16.dp))
                val facts = listOfNotNull(
                    launch.status.name,
                    launch.weatherProbability?.let { stringResource(R.string.tv_weather_go, it) },
                    stringResource(R.string.tv_webcast_live).takeIf { launch.webcastLive },
                )
                if (facts.isNotEmpty()) {
                    Text(
                        text = facts.joinToString("  ·  "),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(Modifier.height(24.dp))
                RefreshButton(isRefreshing = isRefreshing, onRefresh = onRefresh)
            }
            Column(
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .fillMaxHeight()
                    .padding(start = 32.dp, end = 32.dp, top = 27.dp, bottom = 27.dp),
            ) {
                launch.mission?.description?.let { Description(it) }
            }
        }
    }
}

/**
 * The mission description. One too long to fit takes focus, so up and down on the remote scroll
 * it. At either end those keys are left alone and move focus as usual, and left always goes back
 * to the refresh button. One that fits is plain text and never takes focus.
 */
@Composable
private fun Description(
    text: String,
    modifier: Modifier = Modifier,
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var focused by remember { mutableStateOf(false) }
    // maxValue is Int.MAX_VALUE until the text has been measured.
    val scrollable = scrollState.maxValue in 1 until Int.MAX_VALUE
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier
            .onFocusChanged { focused = it.isFocused }
            .onKeyEvent { event ->
                val direction = when (event.key) {
                    Key.DirectionDown if scrollState.canScrollForward -> 1
                    Key.DirectionUp if scrollState.canScrollBackward -> -1
                    else -> return@onKeyEvent false
                }
                if (event.type == KeyEventType.KeyDown) {
                    val step = scrollState.viewportSize * DESCRIPTION_SCROLL_FRACTION
                    scope.launch { scrollState.animateScrollBy(direction * step) }
                }
                true
            }
            .focusable(enabled = scrollable)
            .border(
                width = 2.dp,
                color = if (focused) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                shape = MaterialTheme.shapes.medium,
            )
            .verticalScroll(scrollState)
            .padding(16.dp),
    )
}

/** How much of the visible description one press of up or down scrolls past. */
private const val DESCRIPTION_SCROLL_FRACTION = 0.5f

@Composable
private fun Message(
    text: String,
    onRefresh: (() -> Unit)? = null,
) {
    Column(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxSize(),
    ) {
        Text(text = text, style = MaterialTheme.typography.headlineSmall)
        onRefresh?.let {
            Spacer(Modifier.height(24.dp))
            RefreshButton(
                isRefreshing = false,
                onRefresh = it,
                label = stringResource(R.string.tv_try_again),
            )
        }
    }
}

/** The screen's one focusable control, focused on open so the D-pad's centre button works. */
@Composable
private fun RefreshButton(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    label: String = stringResource(R.string.tv_refresh),
) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Button(onClick = onRefresh, modifier = Modifier.focusRequester(focus)) {
            Text(label)
        }
        if (isRefreshing) {
            Text(
                text = stringResource(R.string.tv_updating),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 16.dp),
            )
        }
    }
}

/** The current time, updated on each whole second. */
@Composable
private fun rememberSecondTicker(): Instant {
    val now by produceState(Instant.now()) {
        while (true) {
            delay((1000 - System.currentTimeMillis() % 1000).milliseconds)
            value = Instant.now()
        }
    }
    return now
}

/** Every state the TV screen can show, for previews and screenshot tests. */
private class TvLaunchUiStateProvider : PreviewParameterProvider<TvLaunchUiState> {
    override val values = sequenceOf(
        TvLaunchUiState.Loaded(previewLaunch, isRefreshing = false),
        TvLaunchUiState.Loaded(previewLaunch, isRefreshing = true),
        TvLaunchUiState.Loaded(previewLongDescriptionLaunch, isRefreshing = false),
        TvLaunchUiState.Loading,
        TvLaunchUiState.NoLaunches,
        TvLaunchUiState.Error,
    )
}

@Preview(device = "id:tv_1080p")
@Composable
private fun TvLaunchPreview(
    @PreviewParameter(TvLaunchUiStateProvider::class) state: TvLaunchUiState,
) {
    TvTheme {
        TvLaunchContent(
            state = state,
            onRefresh = {},
            now = Instant.parse("2026-11-28T14:58:48Z"),
        )
    }
}

private val previewLaunch = Launch(
    id = "preview",
    name = "Starlink Group 10-12",
    net = Instant.parse("2026-11-29T04:39:00Z"),
    netPrecision = null,
    windowStart = null,
    windowEnd = null,
    weatherProbability = 90,
    weatherConcerns = null,
    status = LaunchStatus(1, "Go for Launch", "Go", null),
    rocket = "Falcon 9",
    missionPatchUrl = null,
    imageUrl = null,
    pad = Pad("Space Launch Complex 40", null, null),
    mission = Mission(
        name = "Starlink Group 10-12",
        description = "A batch of Starlink satellites for the low Earth orbit constellation.",
        type = "Communications",
        orbit = "LEO",
    ),
    failReason = null,
    webcasts = emptyList(),
    webcastLive = false,
    firstStages = emptyList(),
    crew = emptyList(),
    timeline = emptyList(),
    lastUpdated = null,
)

/** A description too long to fit, so the screenshot shows it cut off where it scrolls. */
private val previewLongDescriptionLaunch = previewLaunch.copy(
    mission = previewLaunch.mission?.copy(
        description = List(30) {
            "A batch of Starlink satellites for the low Earth orbit constellation, launched " +
                "from Florida and deployed about an hour after liftoff."
        }.joinToString(" "),
    ),
)
