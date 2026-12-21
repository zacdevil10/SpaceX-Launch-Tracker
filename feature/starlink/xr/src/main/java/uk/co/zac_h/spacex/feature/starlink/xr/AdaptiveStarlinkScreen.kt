package uk.co.zac_h.spacex.feature.starlink.xr

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.xr.compose.platform.LocalSession
import androidx.xr.compose.platform.LocalSpatialCapabilities
import androidx.xr.compose.spatial.Subspace
import androidx.xr.compose.subspace.SpatialPanel
import androidx.xr.compose.subspace.SpatialRow
import androidx.xr.compose.subspace.layout.SpatialArrangement
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.height
import androidx.xr.compose.subspace.layout.size
import androidx.xr.compose.subspace.layout.width
import androidx.xr.scenecore.scene
import uk.co.zac_h.spacex.feature.starlink.StarlinkLayout
import uk.co.zac_h.spacex.feature.starlink.StarlinkScreen
import uk.co.zac_h.spacex.feature.starlink.StarlinkViewModel

/**
 * The Starlink screen on every form factor. Phones and tablets get [StarlinkScreen] as it is. On
 * Android XR in Home Space it gets a button to go 3D; in Full Space the globe becomes real 3D
 * content beside a panel with the list, and the app's own panel steps aside until you leave.
 */
@Composable
fun AdaptiveStarlinkScreen(
    modifier: Modifier = Modifier,
    viewModel: StarlinkViewModel = hiltViewModel(),
) {
    val capabilities = LocalSpatialCapabilities.current
    val session = LocalSession.current

    if (session != null && capabilities.isSpatialUiEnabled && capabilities.isContent3dEnabled) {
        Subspace {
            SpatialRow(horizontalArrangement = SpatialArrangement.spacedBy(32.dp)) {
                SpatialPanel(modifier = SubspaceModifier.width(520.dp).height(760.dp)) {
                    // A spatial panel is see-through until something draws a background.
                    Surface(modifier = Modifier.fillMaxSize()) {
                        StarlinkScreen(
                            viewModel = viewModel,
                            layout = StarlinkLayout.ListOnly,
                            action = {
                                FilledTonalButton(onClick = { session.scene.requestHomeSpace() }) {
                                    Text(stringResource(R.string.starlink_xr_exit_3d))
                                }
                            },
                        )
                    }
                }
                SpatialGlobe(viewModel = viewModel, modifier = SubspaceModifier.size(720.dp))
            }
        }
    } else {
        StarlinkScreen(
            viewModel = viewModel,
            action = if (session != null) {
                {
                    FilledTonalButton(onClick = { session.scene.requestFullSpace() }) {
                        Text(stringResource(R.string.starlink_xr_view_in_3d))
                    }
                }
            } else {
                null
            },
            modifier = modifier,
        )
    }
}
