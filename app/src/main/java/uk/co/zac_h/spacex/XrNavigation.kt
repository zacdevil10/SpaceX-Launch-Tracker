package uk.co.zac_h.spacex

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.xr.compose.material3.ExperimentalMaterial3XrApi
import androidx.xr.compose.material3.SpaceToggleButton
import androidx.xr.compose.material3.SpatialNavigationRail
import androidx.xr.compose.platform.LocalSpatialCapabilities
import androidx.xr.compose.platform.LocalSpatialConfiguration

/**
 * Whether the app can show spatial UI: it's on an Android XR headset and in Full Space. In Home
 * Space, and on every other device, this is false and the app keeps its ordinary layout.
 */
@Composable
fun isSpatialUiEnabled(): Boolean = LocalSpatialCapabilities.current.isSpatialUiEnabled

/** Whether this is an Android XR device, where the app can move between Home and Full Space. */
@Composable
fun isXrDevice(): Boolean = LocalSpatialConfiguration.current.hasXrSpatialFeature

/**
 * The navigation rail for Full Space on a headset. It floats in an orbiter beside the app's panel
 * rather than taking width from it, and lists every destination, as [SpaceXNavigationRail] does.
 * The button above it returns the app to Home Space.
 */
@OptIn(ExperimentalMaterial3XrApi::class)
@Composable
fun SpaceXSpatialNavigationRail(
    selectedDestination: TopLevelNavigation,
    navigateToTopLevelDestination: (TopLevelNavigation) -> Unit
) {
    SpatialNavigationRail(
        header = {
            // The header sits outside the rail's own surface, so the button brings its own.
            Surface(
                shape = CircleShape,
                color = NavigationRailDefaults.ContainerColor
            ) {
                SpaceToggleButton()
            }
        }
    ) {
        TopLevelNavigation.primaryDestinations.forEach { destination ->
            SpaceXNavigationRailItem(destination, selectedDestination, navigateToTopLevelDestination)
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp).width(48.dp))
        TopLevelNavigation.moreDestinations.forEach { destination ->
            SpaceXNavigationRailItem(destination, selectedDestination, navigateToTopLevelDestination)
        }
    }
}
