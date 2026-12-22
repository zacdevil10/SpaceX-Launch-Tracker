package uk.co.zac_h.spacex.feature.starlink.xr

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.xr.compose.platform.LocalSession
import androidx.xr.compose.subspace.SceneCoreEntity
import androidx.xr.compose.subspace.SceneCoreEntitySizeAdapter
import androidx.xr.compose.subspace.SubspaceComposable
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.unit.IntVolumeSize
import androidx.xr.scenecore.Entity
import androidx.xr.scenecore.scene
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.withContext
import uk.co.zac_h.spacex.feature.starlink.StarlinkViewModel
import uk.co.zac_h.spacex.feature.starlink.globe.SatelliteFrame
import uk.co.zac_h.spacex.feature.starlink.list.Shell
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs
import kotlin.math.min

/**
 * The Starlink globe as real 3D content: a textured Earth with every satellite on it, coloured by
 * shell, and the selected satellite's orbit. Drag to turn it; tap a satellite to select it.
 *
 * Compose lays it out like any other subspace element, and the Earth and its satellites fill the
 * smallest side of the space it's given.
 */
@Composable
@SubspaceComposable
internal fun SpatialGlobe(
    viewModel: StarlinkViewModel,
    modifier: SubspaceModifier = SubspaceModifier,
) {
    val session = checkNotNull(LocalSession.current) { "The 3D globe needs an XR session" }
    val globe = remember(session) { GlobeScene(session) }
    var loaded by remember(globe) { mutableStateOf(false) }
    val shells by viewModel.shells.collectAsStateWithLifecycle()

    DisposableEffect(globe) {
        globe.onPick = viewModel::selectIndex
        onDispose { globe.close() }
    }

    LaunchedEffect(globe) {
        loaded = globe.loadOrLog()
    }

    if (loaded) {
        LaunchedEffect(globe, shells) {
            var lastEarthMillis = Long.MIN_VALUE
            var lastSelected = Int.MIN_VALUE
            var lastOrbitMillis = Long.MIN_VALUE
            viewModel.frames.filterNotNull().conflate().collect { frame ->
                val earthDue = abs(frame.timeMillis - lastEarthMillis) >= EARTH_REFRESH_MILLIS
                val orbitDue = frame.selected != lastSelected ||
                    abs(frame.timeMillis - lastOrbitMillis) >= ORBIT_REFRESH_MILLIS
                val meshes = withContext(Dispatchers.Default) {
                    build(frame, shells, earthDue, orbitDue)
                }
                if (earthDue) {
                    meshes.earth?.let(globe::showEarth)
                    lastEarthMillis = frame.timeMillis
                }
                globe.showMarkers(meshes.markers, frame.positions)
                if (orbitDue) {
                    globe.showOrbit(meshes.orbit)
                    lastSelected = frame.selected
                    lastOrbitMillis = frame.timeMillis
                }
                // Rebuilding every satellite's marker costs more than a GL frame, so cap the rate.
                delay(MIN_REBUILD_MILLIS)
            }
        }
    }

    LaunchedEffect(globe) {
        viewModel.globeFocus.collect(globe::face)
    }

    val density = session.scene.virtualPixelDensity
    val factory = remember(globe) { { globe.root } }
    SceneCoreEntity(
        factory = factory,
        sizeAdapter = remember(globe, density) {
            object : SceneCoreEntitySizeAdapter<Entity> {
                override fun onLayoutSizeChanged(
                    entity: Entity,
                    size: IntVolumeSize,
                ) {
                    val smallest = min(size.width, min(size.height, size.depth)).toFloat()
                    globe.setEarthRadius(
                        density.convertPixelsToMeters(smallest / 2) / GlobeGeometry.EXTENT,
                    )
                }
            }
        },
        modifier = modifier,
    )
}

private class GlobeMeshes(
    val earth: MeshData?,
    val markers: MeshData,
    val orbit: MeshData?,
)

private fun build(
    frame: SatelliteFrame,
    shells: List<Shell>?,
    earth: Boolean,
    orbit: Boolean,
) = GlobeMeshes(
    earth = if (earth) GlobeGeometry.earth(frame.sun) else null,
    markers = GlobeGeometry.markers(frame.positions, shells, frame.selected),
    orbit = if (orbit) frame.orbit?.let { GlobeGeometry.orbit(it) } else null,
)

/** Loads the globe's materials and texture, and returns whether that worked. */
// Whatever loading throws should leave the globe empty rather than take the screen down, since
// the list still works without it. Cancellation is rethrown, so leaving the screen still stops it.
@Suppress("TooGenericExceptionCaught")
private suspend fun GlobeScene.loadOrLog(): Boolean =
    try {
        load()
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w(TAG, "Couldn't load the 3D globe", e)
        false
    }

private const val TAG = "SpatialGlobe"

/** The terminator moves a quarter of a degree a minute, so the Earth's shading can wait. */
private const val EARTH_REFRESH_MILLIS = 60_000L

/** The orbit drifts slowly against the Earth, so redraw it now and then, and on a new selection. */
private const val ORBIT_REFRESH_MILLIS = 60_000L
private const val MIN_REBUILD_MILLIS = 250L
