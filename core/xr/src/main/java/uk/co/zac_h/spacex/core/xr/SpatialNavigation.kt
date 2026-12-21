package uk.co.zac_h.spacex.core.xr

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.xr.compose.material3.DefaultSpatialNavigationRailOrbiterProperties
import androidx.xr.compose.material3.ExperimentalMaterial3XrApi
import androidx.xr.compose.material3.LocalSpatialNavigationRailOrbiterProperties
import androidx.xr.compose.material3.SpaceToggleButton
import androidx.xr.compose.material3.SpatialNavigationRail
import androidx.xr.compose.spatial.OrbiterDefaults
import androidx.xr.compose.spatial.OrbiterPosition
import androidx.xr.compose.unit.DpVolumeOffset

/**
 * A button that moves the app between Home Space and Full Space on a headset. Show it only when
 * [isXrDevice] is true.
 */
@Composable
fun SpaceToggle(
    modifier: Modifier = Modifier,
) {
    SpaceToggleButton(modifier = modifier)
}

/**
 * A navigation rail for Full Space. It floats in an orbiter beside the app's panel rather than
 * taking width from it. [content] is the rail's items, as in a NavigationRail. The button above
 * them returns the app to Home Space. Compose it only while [isSpatialUiEnabled] is true.
 */
@OptIn(ExperimentalMaterial3XrApi::class)
@Composable
fun FloatingNavigationRail(content: @Composable ColumnScope.() -> Unit) {
    // The library's default slides the rail 24dp over the panel's edge, where it covers the start
    // of the content in a narrow panel. This puts the rail wholly outside, with a gap.
    val orbiterProperties = DefaultSpatialNavigationRailOrbiterProperties.copy(
        position = OrbiterPosition.CenterStart(
            horizontalEdgeAlignment = OrbiterPosition.EdgeAlignment.Outside,
            offset = DpVolumeOffset(x = -RailGap, y = 0.dp, z = OrbiterDefaults.Elevation),
        ),
    )
    CompositionLocalProvider(
        LocalSpatialNavigationRailOrbiterProperties provides orbiterProperties,
    ) {
        FloatingNavigationRailContent(content)
    }
}

/** The space between the floating rail and the panel's edge. */
private val RailGap = 16.dp

@OptIn(ExperimentalMaterial3XrApi::class)
@Composable
private fun FloatingNavigationRailContent(content: @Composable ColumnScope.() -> Unit) {
    SpatialNavigationRail(
        header = {
            // The header sits outside the rail's own surface, so the button brings its own.
            Surface(
                shape = CircleShape,
                color = NavigationRailDefaults.ContainerColor,
            ) {
                SpaceToggle()
            }
        },
        content = content,
    )
}
