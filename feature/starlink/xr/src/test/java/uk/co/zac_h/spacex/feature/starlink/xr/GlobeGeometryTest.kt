package uk.co.zac_h.spacex.feature.starlink.xr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import uk.co.zac_h.spacex.feature.starlink.list.Shell
import kotlin.math.cos
import kotlin.math.sin

class GlobeGeometryTest {

    @Test
    fun `earth triangles face outwards and stay on the unit sphere`() {
        val earth = GlobeGeometry.earth(sun = floatArrayOf(1f, 0f, 0f), stacks = 12, slices = 24)
        for (v in 0 until earth.vertexCount) {
            val x = earth.positions[v * 3]
            val y = earth.positions[v * 3 + 1]
            val z = earth.positions[v * 3 + 2]
            assertEquals(1f, x * x + y * y + z * z, 1e-4f)
        }
        var checked = 0
        for (t in 0 until earth.indices.size / 3) {
            val normal = normal(earth.positions, earth.indices, t) ?: continue // pole slivers
            val centroid = centroid(earth.positions, earth.indices, t)
            assertTrue("triangle $t faces inwards", dot(normal, centroid) > 0)
            checked++
        }
        assertTrue(checked > 0)
    }

    @Test
    fun `the earth is lit on the sunward side and dim on the other`() {
        val earth = GlobeGeometry.earth(sun = floatArrayOf(1f, 0f, 0f), stacks = 12, slices = 24)
        val brightest = (0 until earth.vertexCount).maxBy { earth.positions[it * 3] }
        val darkest = (0 until earth.vertexCount).minBy { earth.positions[it * 3] }
        assertTrue(red(earth.colors[brightest]) > 240)
        assertTrue(red(earth.colors[darkest]) in 80..110)
    }

    @Test
    fun `markers skip satellites without a position and highlight the selected one`() {
        val positions = floatArrayOf(1.1f, 0f, 0f, Float.NaN, Float.NaN, Float.NaN, 0f, 1.1f, 0f)
        val markers = GlobeGeometry.markers(
            positions,
            listOf(Shell.Polar, Shell.Polar, Shell.Inclined53),
            selected = 2,
        )
        assertEquals(8, markers.vertexCount)
        assertEquals(24, markers.indices.size)
        assertEquals(GlobeGeometry.shellColor(Shell.Polar), markers.colors[0])
        assertEquals(GlobeGeometry.HIGHLIGHT, markers.colors[4])
        assertTrue(markers.indices.all { it in 0 until markers.vertexCount })
        for (t in 0 until markers.indices.size / 3) {
            val normal = normal(markers.positions, markers.indices, t)!!
            val centre = if (t < 4) floatArrayOf(1.1f, 0f, 0f) else floatArrayOf(0f, 1.1f, 0f)
            val c = centroid(markers.positions, markers.indices, t)
            assertTrue(
                dot(normal, floatArrayOf(c[0] - centre[0], c[1] - centre[1], c[2] - centre[2])) > 0,
            )
        }
    }

    @Test
    fun `the orbit tube follows the path`() {
        val points = 90
        val path = FloatArray(points * 3) { i ->
            val angle = 2 * Math.PI * (i / 3) / (points - 1)
            when (i % 3) {
                0 -> (1.08 * cos(angle)).toFloat()
                1 -> 0f
                else -> (1.08 * sin(angle)).toFloat()
            }
        }
        val tube = GlobeGeometry.orbit(path)!!
        assertEquals(points * 4, tube.vertexCount)
        assertTrue(tube.indices.all { it in 0 until tube.vertexCount })
        for (v in 0 until tube.vertexCount) {
            val p = v / 4
            val dx = tube.positions[v * 3] - path[p * 3]
            val dy = tube.positions[v * 3 + 1] - path[p * 3 + 1]
            val dz = tube.positions[v * 3 + 2] - path[p * 3 + 2]
            assertEquals(
                GlobeGeometry.ORBIT_WIDTH * GlobeGeometry.ORBIT_WIDTH,
                dx * dx + dy * dy + dz * dz,
                1e-7f,
            )
        }
        assertNull(GlobeGeometry.orbit(floatArrayOf(1f, 0f, 0f)))
    }

    @Test
    fun `vertex bytes interleave position, uv and colour`() {
        val earth = GlobeGeometry.earth(sun = floatArrayOf(0f, 1f, 0f), stacks = 2, slices = 4)
        val bytes = earth.vertexBytes()
        assertEquals(24, earth.stride)
        assertEquals(earth.vertexCount * 24, bytes.capacity())
        assertEquals(earth.positions[3], bytes.getFloat(24), 0f)
        assertEquals(earth.uvs!![2], bytes.getFloat(24 + 12), 0f)
        assertEquals(earth.indices.size * 4, earth.indexBytes().capacity())
        assertEquals(16, GlobeGeometry.markers(floatArrayOf(1f, 0f, 0f), null, -1).stride)
    }

    @Test
    fun `taps pick the nearest satellite within reach`() {
        val positions = floatArrayOf(1.1f, 0f, 0f, 0f, 1.1f, 0f)
        assertEquals(1, GlobeGeometry.nearest(positions, 0.02f, 1.09f, 0f, 0.05f))
        assertEquals(-1, GlobeGeometry.nearest(positions, 0f, 0f, 1f, 0.05f))
    }

    @Test
    fun `yaw turns a longitude to face the viewer`() {
        for (longitude in listOf(0.0, 45.0, 90.0, -120.0, 179.0)) {
            val radians = Math.toRadians(longitude)
            val x = cos(radians)
            val z = -sin(radians)
            val yaw = Math.toRadians(GlobeGeometry.yawFacing(longitude).toDouble())
            // Rotation about +Y, right-handed.
            val rx = x * cos(yaw) + z * sin(yaw)
            val rz = -x * sin(yaw) + z * cos(yaw)
            assertEquals("longitude $longitude", 0.0, rx, 1e-6)
            assertEquals("longitude $longitude", 1.0, rz, 1e-6)
        }
    }

    private fun red(color: Int) = color ushr 24

    private fun vertex(
        positions: FloatArray,
        index: Int,
    ) = floatArrayOf(positions[index * 3], positions[index * 3 + 1], positions[index * 3 + 2])

    private fun normal(
        positions: FloatArray,
        indices: IntArray,
        t: Int,
    ): FloatArray? {
        val a = vertex(positions, indices[t * 3])
        val b = vertex(positions, indices[t * 3 + 1])
        val c = vertex(positions, indices[t * 3 + 2])
        val e1 = floatArrayOf(b[0] - a[0], b[1] - a[1], b[2] - a[2])
        val e2 = floatArrayOf(c[0] - a[0], c[1] - a[1], c[2] - a[2])
        val n = floatArrayOf(
            e1[1] * e2[2] - e1[2] * e2[1],
            e1[2] * e2[0] - e1[0] * e2[2],
            e1[0] * e2[1] - e1[1] * e2[0],
        )
        return if (dot(n, n) < 1e-12f) null else n
    }

    private fun centroid(
        positions: FloatArray,
        indices: IntArray,
        t: Int,
    ): FloatArray {
        val a = vertex(positions, indices[t * 3])
        val b = vertex(positions, indices[t * 3 + 1])
        val c = vertex(positions, indices[t * 3 + 2])
        return floatArrayOf(
            (a[0] + b[0] + c[0]) / 3,
            (a[1] + b[1] + c[1]) / 3,
            (a[2] + b[2] + c[2]) / 3,
        )
    }

    private fun dot(
        a: FloatArray,
        b: FloatArray,
    ) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
}
