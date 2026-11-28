package uk.co.zac_h.spacex.core.xr

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.AbstractComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import androidx.xr.compose.spatial.Subspace
import androidx.xr.compose.subspace.SpatialPanel
import androidx.xr.compose.subspace.SpatialRow
import androidx.xr.compose.subspace.layout.SpatialArrangement
import androidx.xr.compose.subspace.layout.SubspaceModifier
import androidx.xr.compose.subspace.layout.height
import androidx.xr.compose.subspace.layout.width

/**
 * Marks Navigation 3 entries as the list or the detail of a pair, so that in Full Space on a
 * headset [rememberSpatialListDetailSceneStrategy] can give each its own floating panel. Add the
 * result to the entry's other metadata.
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
        detailPlaceholder: @Composable () -> Unit = {}
    ): Map<String, Any> = mapOf(LIST_KEY to sceneKey, PLACEHOLDER_KEY to detailPlaceholder)

    /** Marks a detail of the list that has the same [sceneKey]. */
    fun detailPane(sceneKey: Any): Map<String, Any> = mapOf(DETAIL_KEY to sceneKey)

    internal fun listKey(entry: NavEntry<*>): Any? = entry.metadata[LIST_KEY]

    internal fun detailKey(entry: NavEntry<*>): Any? = entry.metadata[DETAIL_KEY]

    @Suppress("UNCHECKED_CAST")
    internal fun placeholder(entry: NavEntry<*>): @Composable () -> Unit =
        entry.metadata[PLACEHOLDER_KEY] as? @Composable () -> Unit ?: {}
}

/**
 * A scene strategy for Full Space on a headset. A list entry, alone or with one of its details on
 * top, is shown as two floating panels side by side in place of the app's own panel. Every other
 * entry, and everything outside Full Space, is left to the strategies after this one.
 *
 * @param chrome drawn in the list panel, for anything that should stay attached to the app while
 *   its own panel is away, such as a floating navigation rail.
 * @param onShowingChange told when the panels appear and when they go.
 */
@Composable
fun <T : Any> rememberSpatialListDetailSceneStrategy(
    chrome: @Composable () -> Unit = {},
    onShowingChange: (Boolean) -> Unit = {}
): SceneStrategy<T> {
    val enabled = isSpatialUiEnabled()
    val currentChrome by rememberUpdatedState(chrome)
    val currentOnShowingChange by rememberUpdatedState(onShowingChange)
    // Moving from one pair of panels to another, the new scene arrives before the old one goes,
    // so the scenes on screen are counted rather than the last one to speak winning.
    val showing = remember { ShowingCount { currentOnShowingChange(it) } }
    return remember(enabled) {
        SpatialListDetailSceneStrategy(
            enabled = enabled,
            chrome = { currentChrome() },
            showing = showing
        )
    }
}

/** Counts the spatial scenes on screen and reports when the first arrives and the last goes. */
private class ShowingCount(private val onChange: (Boolean) -> Unit) {
    private var count = 0

    fun enter() {
        if (count++ == 0) onChange(true)
    }

    fun leave() {
        if (--count == 0) onChange(false)
    }
}

private class SpatialListDetailSceneStrategy<T : Any>(
    private val enabled: Boolean,
    private val chrome: @Composable () -> Unit,
    private val showing: ShowingCount
) : SceneStrategy<T> {

    override fun SceneStrategyScope<T>.calculateScene(entries: List<NavEntry<T>>): Scene<T>? {
        if (!enabled) return null
        val top = entries.lastOrNull() ?: return null

        val list: NavEntry<T>
        val detail: NavEntry<T>?
        val detailKey = SpatialListDetail.detailKey(top)
        if (detailKey != null) {
            list = entries.lastOrNull { SpatialListDetail.listKey(it) == detailKey } ?: return null
            detail = top
        } else if (SpatialListDetail.listKey(top) != null) {
            list = top
            detail = null
        } else {
            return null
        }

        return SpatialListDetailScene(
            key = checkNotNull(SpatialListDetail.listKey(list)),
            list = list,
            detail = detail,
            // Back from a detail returns to the list alone; back from the list leaves it.
            previousEntries = entries.dropLast(1),
            chrome = chrome,
            showing = showing
        )
    }
}

private class SpatialListDetailScene<T : Any>(
    override val key: Any,
    private val list: NavEntry<T>,
    private val detail: NavEntry<T>?,
    override val previousEntries: List<NavEntry<T>>,
    private val chrome: @Composable () -> Unit,
    private val showing: ShowingCount
) : Scene<T> {

    override val entries: List<NavEntry<T>> = listOfNotNull(list, detail)

    override val content: @Composable () -> Unit = {
        DisposableEffect(Unit) {
            showing.enter()
            onDispose { showing.leave() }
        }
        // A spatial panel keeps its content composed after the panel has gone. An entry left
        // composed there still holds its saved-state key, and showing that entry again anywhere
        // then fails with "key was used multiple times". So the panels' content is disposed by
        // hand when this scene goes.
        val panelHosts = remember { mutableListOf<AbstractComposeView>() }
        DisposableEffect(Unit) {
            onDispose {
                panelHosts.forEach { host -> host.post { host.disposeComposition() } }
                panelHosts.clear()
            }
        }
        // While a Subspace is showing, the app's own panel steps aside for these two.
        Subspace {
            SpatialRow(horizontalArrangement = SpatialArrangement.spacedBy(PanelGap)) {
                SpatialPanel(
                    modifier = SubspaceModifier.width(ListPanelWidth).height(PanelHeight)
                ) {
                    // A spatial panel is see-through until something draws a background.
                    RememberPanelHost(panelHosts)
                    Surface(modifier = Modifier.fillMaxSize()) {
                        chrome()
                        list.Content()
                    }
                }
                SpatialPanel(
                    modifier = SubspaceModifier.width(DetailPanelWidth).height(PanelHeight)
                ) {
                    RememberPanelHost(panelHosts)
                    Surface(modifier = Modifier.fillMaxSize()) {
                        if (detail != null) {
                            key(detail.contentKey) { detail.Content() }
                        } else {
                            SpatialListDetail.placeholder(list)()
                        }
                    }
                }
            }
        }
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is SpatialListDetailScene<*>) return false
        return key == other.key &&
            list == other.list &&
            detail == other.detail &&
            previousEntries == other.previousEntries
    }

    override fun hashCode(): Int {
        var result = key.hashCode()
        result = 31 * result + list.hashCode()
        result = 31 * result + (detail?.hashCode() ?: 0)
        result = 31 * result + previousEntries.hashCode()
        return result
    }
}

// Together the panels take the footprint of the app's own panel (1024 x 640dp), so the pair and
// the rail beside it stay in view where that panel was.
/** Adds the view hosting this panel's content to [hosts], for the scene to dispose later. */
@Composable
private fun RememberPanelHost(hosts: MutableList<AbstractComposeView>) {
    val host = LocalView.current.parent as? AbstractComposeView
    DisposableEffect(host) {
        if (host != null && host !in hosts) hosts.add(host)
        onDispose { }
    }
}

private val PanelGap = 24.dp
private val ListPanelWidth = 400.dp
private val DetailPanelWidth = 600.dp
private val PanelHeight = 640.dp
