package uk.co.zac_h.spacex.feature.starlink.xr

import uk.co.zac_h.spacex.feature.starlink.list.Shell
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Triangle meshes for the 3D globe on Android XR, in the same scene frame as the phone globe:
 * Earth radii, Y up, through the North Pole.
 *
 * @param positions x, y, z per vertex.
 * @param uvs u, v per vertex, or null for a mesh without a texture.
 * @param colors RGBA per vertex, packed as 0xRRGGBBAA.
 * @param indices three per triangle.
 */
internal class MeshData(
    val positions: FloatArray,
    val uvs: FloatArray?,
    val colors: IntArray,
    val indices: IntArray,
) {
    val vertexCount: Int get() = positions.size / POSITION_SIZE

    /** Bytes per vertex in [vertexBytes]: position, then UV if there is one, then colour. */
    val stride: Int get() = 12 + (if (uvs != null) 8 else 0) + 4

    /** Interleaved vertices, ready for a mesh buffer. */
    fun vertexBytes(): ByteBuffer {
        val buffer = ByteBuffer.allocateDirect(vertexCount * stride).order(ByteOrder.nativeOrder())
        for (v in 0 until vertexCount) {
            buffer.putFloat(positions[v * POSITION_SIZE])
                .putFloat(positions[v * POSITION_SIZE + 1])
                .putFloat(positions[v * POSITION_SIZE + 2])
            if (uvs != null) buffer.putFloat(uvs[v * 2]).putFloat(uvs[v * 2 + 1])
            val color = colors[v]
            buffer.put((color ushr RED_SHIFT).toByte())
                .put((color ushr GREEN_SHIFT).toByte())
                .put((color ushr BLUE_SHIFT).toByte())
                .put(color.toByte())
        }
        return buffer.apply { rewind() }
    }

    fun indexBytes(): ByteBuffer {
        val buffer = ByteBuffer.allocateDirect(indices.size * 4).order(ByteOrder.nativeOrder())
        buffer.asIntBuffer().put(indices)
        return buffer
    }
}

internal object GlobeGeometry {

    /** How far out the outermost satellite can be, so the layout leaves room for it. */
    const val EXTENT = 1.12f

    const val MARKER_SIZE = 0.012f
    const val SELECTED_MARKER_SIZE = 0.03f
    const val ORBIT_WIDTH = 0.004f

    /** Orange, as on the phone globe and the 2D map. */
    const val HIGHLIGHT = 0xFFBF4DFF.toInt()

    /**
     * A unit sphere whose UVs match an equirectangular map with 0° in the middle, like the phone
     * globe. Each vertex is shaded for day and night from [sun], a unit vector to the Sun.
     */
    fun earth(
        sun: FloatArray,
        stacks: Int = 48,
        slices: Int = 96,
    ): MeshData {
        val count = (stacks + 1) * (slices + 1)
        val positions = FloatArray(count * POSITION_SIZE)
        val uvs = FloatArray(count * 2)
        val colors = IntArray(count)
        var v = 0
        for (stack in 0..stacks) {
            val latitude = PI / 2 - PI * stack / stacks
            for (slice in 0..slices) {
                val longitude = -PI + 2 * PI * slice / slices
                val x = (cos(latitude) * cos(longitude)).toFloat()
                val y = sin(latitude).toFloat()
                val z = (-cos(latitude) * sin(longitude)).toFloat()
                positions[v * POSITION_SIZE] = x
                positions[v * POSITION_SIZE + 1] = y
                positions[v * POSITION_SIZE + 2] = z
                uvs[v * 2] = slice.toFloat() / slices
                uvs[v * 2 + 1] = stack.toFloat() / stacks
                colors[v] = grey(daylightShade(x * sun[0] + y * sun[1] + z * sun[2]))
                v++
            }
        }
        val indices = IntArray(stacks * slices * 6)
        var i = 0
        for (stack in 0 until stacks) {
            for (slice in 0 until slices) {
                val topLeft = stack * (slices + 1) + slice
                val bottomLeft = (stack + 1) * (slices + 1) + slice
                // Counter-clockwise seen from outside.
                indices[i++] = topLeft
                indices[i++] = bottomLeft
                indices[i++] = topLeft + 1
                indices[i++] = topLeft + 1
                indices[i++] = bottomLeft
                indices[i++] = bottomLeft + 1
            }
        }
        return MeshData(positions, uvs, colors, indices)
    }

    /**
     * Brightness for a point whose normal makes [cosSun] with the Sun direction: full in daylight,
     * a soft terminator, and dim but readable at night, as on the phone globe.
     */
    fun daylightShade(cosSun: Float): Float {
        val t = ((cosSun + TWILIGHT_DEPTH) / TWILIGHT_WIDTH).coerceIn(0f, 1f)
        val daylight = t * t * (3 - 2 * t)
        return (NIGHT_BRIGHTNESS + DAYLIGHT_GAIN * daylight).coerceAtMost(1f)
    }

    /**
     * A small tetrahedron at each satellite in [positions] (x, y, z triples), coloured by its
     * shell, with the [selected] one larger and orange. Satellites without a position are left out.
     */
    fun markers(
        positions: FloatArray,
        shells: List<Shell>?,
        selected: Int,
    ): MeshData {
        val satellites = positions.size / POSITION_SIZE
        val drawn = (0 until satellites).filter { s ->
            val p = s * POSITION_SIZE
            !positions[p].isNaN() && !positions[p + 1].isNaN() && !positions[p + 2].isNaN()
        }
        val out = FloatArray(drawn.size * TETRA_CORNERS * POSITION_SIZE)
        val colors = IntArray(drawn.size * TETRA_CORNERS)
        val indices = IntArray(drawn.size * TETRA_FACES.size)
        drawn.forEachIndexed { n, s ->
            val size = if (s == selected) SELECTED_MARKER_SIZE else MARKER_SIZE
            val color = if (s == selected) HIGHLIGHT else shellColor(shells?.getOrNull(s))
            for (corner in 0 until TETRA_CORNERS) {
                val v = n * TETRA_CORNERS + corner
                val o = v * POSITION_SIZE
                val p = s * POSITION_SIZE
                val t = corner * POSITION_SIZE
                out[o] = positions[p] + TETRA[t] * size
                out[o + 1] = positions[p + 1] + TETRA[t + 1] * size
                out[o + 2] = positions[p + 2] + TETRA[t + 2] * size
                colors[v] = color
            }
            for (k in TETRA_FACES.indices) {
                indices[n * TETRA_FACES.size + k] = n * TETRA_CORNERS + TETRA_FACES[k]
            }
        }
        return MeshData(out, null, colors, indices)
    }

    /**
     * A thin square tube along [path] (x, y, z triples), visible from both sides, for the selected
     * satellite's orbit. Null if the path is too short to draw.
     */
    fun orbit(
        path: FloatArray,
        width: Float = ORBIT_WIDTH,
        color: Int = HIGHLIGHT,
    ): MeshData? {
        val points = path.size / POSITION_SIZE
        if (points < 2) return null
        val positions = FloatArray(points * TUBE_SIDES * POSITION_SIZE)
        for (p in 0 until points) {
            val prev = max(p - 1, 0)
            val next = minOf(p + 1, points - 1)
            val px = path[p * POSITION_SIZE]
            val py = path[p * POSITION_SIZE + 1]
            val pz = path[p * POSITION_SIZE + 2]
            val radial = normalize(px, py, pz)
            val tangent = floatArrayOf(
                path[next * POSITION_SIZE] - path[prev * POSITION_SIZE],
                path[next * POSITION_SIZE + 1] - path[prev * POSITION_SIZE + 1],
                path[next * POSITION_SIZE + 2] - path[prev * POSITION_SIZE + 2],
            )
            val side = normalize(
                tangent[1] * radial[2] - tangent[2] * radial[1],
                tangent[2] * radial[0] - tangent[0] * radial[2],
                tangent[0] * radial[1] - tangent[1] * radial[0],
            )
            // Corners at +radial, +side, -radial, -side.
            val corners = arrayOf(radial, side, negate(radial), negate(side))
            for (c in 0 until TUBE_SIDES) {
                val v = p * TUBE_SIDES + c
                positions[v * POSITION_SIZE] = px + corners[c][0] * width
                positions[v * POSITION_SIZE + 1] = py + corners[c][1] * width
                positions[v * POSITION_SIZE + 2] = pz + corners[c][2] * width
            }
        }
        val segments = points - 1
        val indices = IntArray(segments * TUBE_SIDES * INDICES_PER_TUBE_SIDE)
        var i = 0
        for (p in 0 until segments) {
            for (c in 0 until TUBE_SIDES) {
                val a = p * TUBE_SIDES + c
                val b = p * TUBE_SIDES + (c + 1) % TUBE_SIDES
                val a2 = a + TUBE_SIDES
                val b2 = b + TUBE_SIDES
                // Both windings, so the tube shows whichever way the renderer culls.
                for (tri in intArrayOf(a, a2, b, b, a2, b2, a, b, a2, b, b2, a2)) indices[i++] = tri
            }
        }
        return MeshData(positions, null, IntArray(points * TUBE_SIDES) { color }, indices)
    }

    /**
     * The satellite in [positions] nearest [x], [y], [z] (globe coordinates), or -1 if none is
     * within [maxDistance].
     */
    fun nearest(
        positions: FloatArray,
        x: Float,
        y: Float,
        z: Float,
        maxDistance: Float,
    ): Int {
        var best = -1
        var bestDistance = maxDistance * maxDistance
        for (s in 0 until positions.size / POSITION_SIZE) {
            val dx = positions[s * POSITION_SIZE] - x
            val dy = positions[s * POSITION_SIZE + 1] - y
            val dz = positions[s * POSITION_SIZE + 2] - z
            val distance = dx * dx + dy * dy + dz * dz
            if (distance < bestDistance) {
                best = s
                bestDistance = distance
            }
        }
        return best
    }

    /**
     * The turn about the globe's axis, in degrees, that brings [longitude] round to face +Z, which
     * is towards the person when the globe is in front of them.
     */
    fun yawFacing(longitude: Double): Float {
        val radians = Math.toRadians(longitude)
        // A point on the equator at this longitude, (cos, 0, -sin), is atan2(x, z) round from +Z.
        return -Math.toDegrees(kotlin.math.atan2(cos(radians), -sin(radians))).toFloat()
    }

    fun shellColor(shell: Shell?): Int = when (shell) {
        Shell.Inclined43 -> INCLINED_43_COLOR
        Shell.Inclined53 -> INCLINED_53_COLOR
        Shell.Inclined70 -> INCLINED_70_COLOR
        Shell.Polar -> POLAR_COLOR
        Shell.Other, null -> OTHER_SHELL_COLOR
    }

    private fun grey(level: Float): Int {
        val c = (level.coerceIn(0f, 1f) * CHANNEL_MAX).toInt()
        return (c shl RED_SHIFT) or (c shl GREEN_SHIFT) or (c shl BLUE_SHIFT) or CHANNEL_MAX
    }

    private fun normalize(
        x: Float,
        y: Float,
        z: Float,
    ): FloatArray {
        val length = sqrt(x * x + y * y + z * z)
        return if (length == 0f) {
            floatArrayOf(0f, 1f, 0f)
        } else {
            floatArrayOf(x / length, y / length, z / length)
        }
    }

    private fun negate(v: FloatArray) = floatArrayOf(-v[0], -v[1], -v[2])

    private val INV_SQRT3 = (1 / sqrt(3.0)).toFloat()

    /** Corners of a regular tetrahedron around the origin, one unit from it. */
    private val TETRA = floatArrayOf(
        INV_SQRT3, INV_SQRT3, INV_SQRT3,
        INV_SQRT3, -INV_SQRT3, -INV_SQRT3,
        -INV_SQRT3, INV_SQRT3, -INV_SQRT3,
        -INV_SQRT3, -INV_SQRT3, INV_SQRT3,
    )

    /** Counter-clockwise seen from outside. */
    private val TETRA_FACES = intArrayOf(0, 1, 2, 0, 3, 1, 0, 2, 3, 1, 3, 2)
}

/** A position is x, y and z. */
private const val POSITION_SIZE = 3

/** Where each channel sits in a colour packed as 0xRRGGBBAA, and its largest value. */
private const val RED_SHIFT = 24
private const val GREEN_SHIFT = 16
private const val BLUE_SHIFT = 8
private const val CHANNEL_MAX = 0xFF

// Day and night shading: brightness ramps up from TWILIGHT_DEPTH below the horizon over
// TWILIGHT_WIDTH, from NIGHT_BRIGHTNESS at night by up to DAYLIGHT_GAIN in full daylight.
private const val TWILIGHT_DEPTH = 0.1f
private const val TWILIGHT_WIDTH = 0.3f
private const val NIGHT_BRIGHTNESS = 0.38f
private const val DAYLIGHT_GAIN = 0.9f

/** A marker is a tetrahedron, so four corners. */
private const val TETRA_CORNERS = 4

/**
 * The orbit is a square tube, so four sides, each drawn as two quads (four triangles) to show
 * from both sides.
 */
private const val TUBE_SIDES = 4
private const val INDICES_PER_TUBE_SIDE = 12

// Each shell's marker colour, packed as 0xRRGGBBAA.
private const val INCLINED_43_COLOR = 0x4DD0E1FF
private const val INCLINED_53_COLOR = 0x9ED9FFFF.toInt()
private const val INCLINED_70_COLOR = 0xC59BFFFF.toInt()
private const val POLAR_COLOR = 0x8BE38BFF.toInt()
private const val OTHER_SHELL_COLOR = 0xC8C8C8FF.toInt()
