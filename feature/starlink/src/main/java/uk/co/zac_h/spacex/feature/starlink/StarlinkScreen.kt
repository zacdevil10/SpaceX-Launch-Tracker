package uk.co.zac_h.spacex.feature.starlink

import android.opengl.GLSurfaceView
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.flow.StateFlow
import uk.co.zac_h.spacex.feature.starlink.globe.GlobeCamera
import uk.co.zac_h.spacex.feature.starlink.globe.GlobeRenderer
import uk.co.zac_h.spacex.feature.starlink.globe.SatelliteFrame
import uk.co.zac_h.spacex.feature.starlink.list.SatelliteFilter
import uk.co.zac_h.spacex.feature.starlink.list.SatelliteListScreen

/**
 * An interactive globe with every Starlink satellite where it is right now.
 *
 * @param action shown beside the mode toggle or header, such as a button to switch to 3D.
 */
@Composable
fun StarlinkScreen(
    modifier: Modifier = Modifier,
    viewModel: StarlinkViewModel = hiltViewModel(),
    layout: StarlinkLayout = StarlinkLayout.Standard,
    action: (@Composable () -> Unit)? = null,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val mode by viewModel.mode.collectAsStateWithLifecycle()

    Box(modifier = modifier.fillMaxSize()) {
        when {
            layout == StarlinkLayout.ListOnly -> ListOnlyMode(
                viewModel = viewModel,
                uiState = uiState,
                action = action,
            )

            mode == StarlinkMode.Globe -> GlobeMode(
                viewModel = viewModel,
                uiState = uiState,
                action = action,
            )

            uiState.satelliteCount > 0 -> ListMode(viewModel = viewModel, action = action)
        }

        if (uiState.satelliteCount == 0) {
            EmptyState(
                refreshError = uiState.refreshError,
                onRetry = { viewModel.refresh(force = true) },
                modifier = Modifier.align(Alignment.Center),
            )
        }
    }
}

@Composable
private fun GlobeMode(
    viewModel: StarlinkViewModel,
    uiState: StarlinkUiState,
    action: (@Composable () -> Unit)?,
) {
    val tapRadius = with(LocalDensity.current) { 24.dp.toPx() }

    Box(modifier = Modifier.fillMaxSize()) {
        Globe(
            camera = viewModel.camera,
            frames = viewModel.frames,
            onTap = { offset, width, height -> viewModel.onTap(offset, width, height, tapRadius) },
            modifier = Modifier.fillMaxSize(),
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ModeToggle(mode = StarlinkMode.Globe, onMode = viewModel::setMode)
                action?.invoke()
            }
            StarlinkHeader(
                uiState = uiState,
                frames = viewModel.frames,
                onRetry = { viewModel.refresh(force = true) },
                modifier = Modifier,
            )
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(12.dp)
                .widthIn(max = 480.dp),
        ) {
            SelectedSatellite(frames = viewModel.frames, onClose = viewModel::clearSelection)
            SpeedControls(
                speed = uiState.speed,
                isLive = uiState.isLive,
                onSpeed = viewModel::setSpeed,
                onLive = viewModel::goLive,
            )
        }
    }
}

@Composable
private fun ListMode(
    viewModel: StarlinkViewModel,
    action: (@Composable () -> Unit)?,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
        ) {
            ModeToggle(mode = StarlinkMode.List, onMode = viewModel::setMode)
            action?.invoke()
        }
        SatelliteList(viewModel = viewModel, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ListOnlyMode(
    viewModel: StarlinkViewModel,
    uiState: StarlinkUiState,
    action: (@Composable () -> Unit)?,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StarlinkHeader(
                    uiState = uiState,
                    frames = viewModel.frames,
                    onRetry = { viewModel.refresh(force = true) },
                    modifier = Modifier.weight(1f),
                )
                action?.invoke()
            }
            SpeedControls(
                speed = uiState.speed,
                isLive = uiState.isLive,
                onSpeed = viewModel::setSpeed,
                onLive = viewModel::goLive,
            )
            SelectedSatellite(frames = viewModel.frames, onClose = viewModel::clearSelection)
        }
        if (uiState.satelliteCount > 0) {
            SatelliteList(viewModel = viewModel, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun SatelliteList(
    viewModel: StarlinkViewModel,
    modifier: Modifier,
) {
    val listState by viewModel.listState.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val expandedId by viewModel.expandedId.collectAsStateWithLifecycle()
    val details by viewModel.expandedDetails.collectAsStateWithLifecycle()

    SatelliteListScreen(
        state = listState,
        filter = filter,
        expandedId = expandedId,
        details = details,
        onQuery = { query -> viewModel.updateFilter { it.copy(query = query) } },
        onToggleShell = { shell -> viewModel.updateFilter { it.withShellToggled(shell) } },
        onCountry = { code -> viewModel.updateFilter { it.copy(countryCode = code) } },
        onClearFilters = { viewModel.updateFilter { SatelliteFilter() } },
        onToggleExpanded = viewModel::toggleExpanded,
        onShowOnGlobe = viewModel::showOnGlobe,
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModeToggle(
    mode: StarlinkMode,
    onMode: (StarlinkMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val labels = mapOf(
        StarlinkMode.Globe to stringResource(R.string.starlink_mode_globe),
        StarlinkMode.List to stringResource(R.string.starlink_mode_list),
    )
    SingleChoiceSegmentedButtonRow(modifier = modifier.widthIn(max = 280.dp)) {
        StarlinkMode.entries.forEachIndexed { index, option ->
            SegmentedButton(
                selected = mode == option,
                onClick = { onMode(option) },
                shape = SegmentedButtonDefaults.itemShape(index, StarlinkMode.entries.size),
                colors = SegmentedButtonDefaults.colors(
                    inactiveContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(
                        alpha = 0.85f,
                    ),
                ),
            ) {
                Text(labels.getValue(option))
            }
        }
    }
}

@Composable
private fun Globe(
    modifier: Modifier,
    camera: GlobeCamera,
    frames: StateFlow<SatelliteFrame?>,
    onTap: (Offset, Int, Int) -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember { GlobeRenderer(context.resources, R.drawable.starlink_earth, camera) }
    val view = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            setEGLConfigChooser(8, 8, 8, 8, 16, 0)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            // Drawn only when the satellites move or the camera turns, not 60 times a second.
            renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
        }
    }

    DisposableEffect(lifecycleOwner, view) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> view.onResume()
                Lifecycle.Event.ON_PAUSE -> view.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            view.onPause()
        }
    }

    LaunchedEffect(frames, view) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            frames.collect { frame ->
                renderer.frame = frame
                view.requestRender()
            }
        }
    }

    Box(modifier = modifier) {
        AndroidView(factory = { view }, modifier = Modifier.fillMaxSize())
        // Gestures are read here, over the view, so the GLSurfaceView never has to handle touch.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(camera) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        camera.drag(pan.x, pan.y, size.height)
                        camera.zoom(zoom)
                        view.requestRender()
                    }
                }
                .pointerInput(camera) {
                    detectTapGestures { offset -> onTap(offset, size.width, size.height) }
                },
        )
    }
}
