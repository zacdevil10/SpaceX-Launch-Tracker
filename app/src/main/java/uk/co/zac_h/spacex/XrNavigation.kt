package uk.co.zac_h.spacex

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import uk.co.zac_h.spacex.core.xr.FloatingNavigationRail

/**
 * The navigation rail for Full Space on a headset. It floats beside the app's panel and lists
 * every destination, as [SpaceXNavigationRail] does.
 */
@Composable
fun SpaceXSpatialNavigationRail(
    selectedDestination: TopLevelNavigation,
    navigateToTopLevelDestination: (TopLevelNavigation) -> Unit,
) {
    FloatingNavigationRail {
        TopLevelNavigation.primaryDestinations.forEach { destination ->
            SpaceXNavigationRailItem(
                destination,
                selectedDestination,
                navigateToTopLevelDestination,
            )
        }
        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp).width(48.dp))
        TopLevelNavigation.moreDestinations.forEach { destination ->
            SpaceXNavigationRailItem(
                destination,
                selectedDestination,
                navigateToTopLevelDestination,
            )
        }
    }
}
