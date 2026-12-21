package uk.co.zac_h.spacex.core.xr

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.xr.compose.spatial.Subspace
import androidx.xr.compose.subspace.SpatialPanel
import androidx.xr.compose.subspace.SpatialRow
import androidx.xr.compose.subspace.layout.SpatialArrangement
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.height
import androidx.xr.compose.subspace.layout.width

/**
 * Marks Navigation 3 entries as the list or the detail of a pair, so that in Full Space on a
 * headset [SpatialListDetailPanels] can give each its own floating panel. Add the result to the
 * entry's other metadata.
 */
object SpatialListDetail {
    private const val LIST_KEY = "uk.co.zac_h.spacex.core.xr.list"
    private const val DETAIL_KEY = "uk.co.zac_h.spacex.core.xr.detail"
    private const val PLACEHOLDER_KEY = "uk.co.zac_h.spacex.core.xr.placeholder"

    /**
     * Marks a list. [sceneKey] pairs it with its details, and [detailPlaceholder] fills the detail
     * panel while nothing is selected.
     */
    fun listPane(
        sceneKey: Any,
        detailPlaceholder: @Composable () -> Unit = {},
    ): Map<String, Any> =
        mapOf(LIST_KEY to sceneKey, PLACEHOLDER_KEY to detailPlaceholder)

    /** Marks a detail of the list that has the same [sceneKey]. */
    fun detailPane(sceneKey: Any): Map<String, Any> = mapOf(DETAIL_KEY to sceneKey)

    /**
     * The list and detail to show as panels for [entries], a back stack with its newest entry
     * last: the top entry when it's a list, or the top entry and its list when it's a detail.
     * Null when the top entry is neither, or is a detail without its list.
     */
    fun <T : Any> panes(entries: List<NavEntry<T>>): SpatialListDetailPanes<T>? {
        val top = entries.lastOrNull()
        val detailKey = top?.metadata?.get(DETAIL_KEY)
        return when {
            top == null -> null

            detailKey != null ->
                entries.lastOrNull { it.metadata[LIST_KEY] == detailKey }
                    ?.let { list -> SpatialListDetailPanes(list = list, detail = top) }

            top.metadata[LIST_KEY] != null -> SpatialListDetailPanes(list = top, detail = null)

            else -> null
        }
    }

    @Suppress("UNCHECKED_CAST")
    internal fun placeholder(entry: NavEntry<*>): @Composable () -> Unit =
        entry.metadata[PLACEHOLDER_KEY] as? @Composable () -> Unit ?: {}
}

/** A list entry and the detail showing beside it, if one is open. */
class SpatialListDetailPanes<T : Any>(
    val list: NavEntry<T>,
    val detail: NavEntry<T>?,
)

/**
 * Shows [panes] as two floating panels side by side, in place of the app's own panel, which steps
 * aside while this is composed. Compose it only while [isSpatialUiEnabled] is true, and instead of
 * the NavDisplay rather than inside it: a spatial panel is a separate composition, and NavDisplay
 * can't move an entry into and out of one.
 *
 * @param chrome drawn in the list panel, for anything that should stay attached to the app while
 *   its own panel is away, such as a floating navigation rail.
 */
@Composable
fun <T : Any> SpatialListDetailPanels(
    panes: SpatialListDetailPanes<T>,
    chrome: @Composable () -> Unit = {},
) {
    // A spatial panel keeps its content composed after the panel has gone. An entry left composed
    // there still holds its saved-state key, and showing that entry again anywhere then fails with
    // "key was used multiple times". So the panels' content is emptied and disposed by hand as
    // this leaves, before whatever replaces it is set up.
    val panelHosts = remember { mutableListOf<ComposeView>() }
    DisposableEffect(Unit) {
        onDispose {
            panelHosts.forEach { host ->
                // Emptied first: a disposed view that is still attached composes its content again.
                host.setContent { }
                host.disposeComposition()
            }
            panelHosts.clear()
        }
    }

    Subspace {
        SpatialRow(horizontalArrangement = SpatialArrangement.spacedBy(PanelGap)) {
            SpatialPanel(modifier = SubspaceModifier.width(ListPanelWidth).height(PanelHeight)) {
                RememberPanelHost(panelHosts)
                // A spatial panel is see-through until something draws a background.
                Surface(modifier = Modifier.fillMaxSize()) {
                    chrome()
                    key(panes.list.contentKey) { panes.list.Content() }
                }
            }
            SpatialPanel(modifier = SubspaceModifier.width(DetailPanelWidth).height(PanelHeight)) {
                RememberPanelHost(panelHosts)
                Surface(modifier = Modifier.fillMaxSize()) {
                    val detail = panes.detail
                    if (detail != null) {
                        key(detail.contentKey) { detail.Content() }
                    } else {
                        SpatialListDetail.placeholder(panes.list)()
                    }
                }
            }
        }
    }
}

/** Adds the view hosting this panel's content to [hosts], for the panels to dispose later. */
@Composable
private fun RememberPanelHost(hosts: MutableList<ComposeView>) {
    val host = LocalView.current.parent as? ComposeView
    DisposableEffect(host) {
        if (host != null && host !in hosts) hosts.add(host)
        onDispose { }
    }
}

// Together the panels take the footprint of the app's own panel (1024 x 640dp), so the pair and
// the rail beside it stay in view where that panel was.
private val PanelGap = 24.dp
private val ListPanelWidth = 400.dp
private val DetailPanelWidth = 600.dp
private val PanelHeight = 640.dp
