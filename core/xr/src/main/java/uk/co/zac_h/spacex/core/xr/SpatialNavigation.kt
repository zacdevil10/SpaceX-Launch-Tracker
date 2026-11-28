package uk.co.zac_h.spacex.core.xr

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.NavigationRailDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.xr.compose.material3.ExperimentalMaterial3XrApi
import androidx.xr.compose.material3.SpaceToggleButton
import androidx.xr.compose.material3.SpatialNavigationRail

/**
 * A button that moves the app between Home Space and Full Space on a headset. Show it only when
 * [isXrDevice] is true.
 */
@Composable
fun SpaceToggle(modifier: Modifier = Modifier) {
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
    SpatialNavigationRail(
        header = {
            // The header sits outside the rail's own surface, so the button brings its own.
            Surface(
                shape = CircleShape,
                color = NavigationRailDefaults.ContainerColor
            ) {
                SpaceToggle()
            }
        },
        content = content
    )
}
