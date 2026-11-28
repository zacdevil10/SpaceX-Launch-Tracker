package uk.co.zac_h.spacex.core.xr

import androidx.compose.runtime.Composable
import androidx.xr.compose.platform.LocalSpatialCapabilities
import androidx.xr.compose.platform.LocalSpatialConfiguration

/**
 * Whether the app can show spatial UI: it's on an Android XR headset and in Full Space. In Home
 * Space, and on every other device, this is false and the app keeps its ordinary layout. It can
 * change while the app is running.
 */
@Composable
fun isSpatialUiEnabled(): Boolean = LocalSpatialCapabilities.current.isSpatialUiEnabled

/** Whether this is an Android XR device, where the app can move between Home and Full Space. */
@Composable
fun isXrDevice(): Boolean = LocalSpatialConfiguration.current.hasXrSpatialFeature
