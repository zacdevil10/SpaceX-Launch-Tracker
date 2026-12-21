package uk.co.zac_h.spacex.core.xr

import androidx.navigation3.runtime.NavEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SpatialListDetailTest {

    private fun entry(
        key: String,
        metadata: Map<String, Any> = emptyMap(),
    ) =
        NavEntry(key = key, metadata = metadata) {}

    private val launches = entry("launches", SpatialListDetail.listPane(sceneKey = "launches"))
    private val launch = entry("launch", SpatialListDetail.detailPane(sceneKey = "launches"))
    private val assets = entry("assets", SpatialListDetail.listPane(sceneKey = "assets"))
    private val vehicle = entry("vehicle", SpatialListDetail.detailPane(sceneKey = "assets"))
    private val settings = entry("settings")

    @Test
    fun `a list on top shows alone`() {
        val panes = SpatialListDetail.panes(listOf(launches))

        assertEquals(launches, panes?.list)
        assertNull(panes?.detail)
    }

    @Test
    fun `a detail on top shows beside its list`() {
        val panes = SpatialListDetail.panes(listOf(launches, launch))

        assertEquals(launches, panes?.list)
        assertEquals(launch, panes?.detail)
    }

    @Test
    fun `a detail pairs with its own list, not the one under it`() {
        val panes = SpatialListDetail.panes(listOf(launches, assets, vehicle))

        assertEquals(assets, panes?.list)
        assertEquals(vehicle, panes?.detail)
    }

    @Test
    fun `an entry that is neither a list nor a detail has no panes`() {
        assertNull(SpatialListDetail.panes(listOf(launches, settings)))
    }

    @Test
    fun `a detail without its list has no panes`() {
        assertNull(SpatialListDetail.panes(listOf(assets, launch)))
    }

    @Test
    fun `an empty back stack has no panes`() {
        assertNull(SpatialListDetail.panes(emptyList<NavEntry<String>>()))
    }
}
