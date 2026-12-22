package uk.co.zac_h.spacex.feature.starlink.xr

import android.annotation.SuppressLint
import androidx.annotation.MainThread
import androidx.xr.runtime.Session
import androidx.xr.runtime.math.Quaternion
import androidx.xr.runtime.math.Vector3
import androidx.xr.runtime.math.Vector4
import androidx.xr.scenecore.AlphaMode
import androidx.xr.scenecore.ByteBufferRegion
import androidx.xr.scenecore.CustomMesh
import androidx.xr.scenecore.Entity
import androidx.xr.scenecore.InputEvent
import androidx.xr.scenecore.InteractableComponent
import androidx.xr.scenecore.KhronosUnlitMaterial
import androidx.xr.scenecore.Material
import androidx.xr.scenecore.MeshBuffer
import androidx.xr.scenecore.MeshEntity
import androidx.xr.scenecore.MeshSubset
import androidx.xr.scenecore.MeshSubsetTopology
import androidx.xr.scenecore.Texture
import androidx.xr.scenecore.VertexAttribute
import androidx.xr.scenecore.VertexAttributeType
import androidx.xr.scenecore.VertexLayout
import java.nio.file.Paths
import kotlin.math.abs
import kotlin.math.atan2

/**
 * The SceneCore entities for the 3D globe: a textured Earth, a marker per satellite and the
 * selected satellite's orbit, all under one pivot that turns about the Earth's axis.
 *
 * Meshes are built in Earth radii, as on the phone, and the pivot is scaled to the size Compose
 * lays the globe out at. Every call must be on the main thread.
 */
internal class GlobeScene(
    private val session: Session,
) : AutoCloseable {

    /** What Compose lays out. */
    val root: Entity = Entity.create(session, name = "StarlinkGlobe")

    private val pivot: Entity = Entity.create(session, name = "StarlinkGlobePivot", parent = root)

    private var texture: Texture? = null
    private var earthMaterial: KhronosUnlitMaterial? = null
    private var markerMaterial: KhronosUnlitMaterial? = null
    private var orbitMaterial: KhronosUnlitMaterial? = null

    private var earth: Shown? = null
    private var markers: Shown? = null
    private var orbit: Shown? = null

    /** Satellite positions the markers were last drawn at, in Earth radii, for picking. */
    private var drawnPositions = FloatArray(0)

    private var yaw = 0f
    private var dragStartYaw = 0f
    private var dragStartRay = 0f
    private var dragged = false

    /**
     * Called with the index of the satellite tapped, or -1 for a tap on the Earth or empty space.
     */
    var onPick: (Int) -> Unit = {}

    private val input = InteractableComponent.create(session, ::onInput)

    val isLoaded: Boolean get() = earthMaterial != null

    /** Loads the materials and the Earth texture. */
    @MainThread
    suspend fun load() {
        texture = Texture.create(session, Paths.get(EARTH_TEXTURE))
        earthMaterial = KhronosUnlitMaterial.create(session, AlphaMode.OPAQUE).apply {
            texture?.let { setBaseColorTexture(it) }
        }
        markerMaterial = KhronosUnlitMaterial.create(session, AlphaMode.OPAQUE).apply {
            setBaseColorFactor(Vector4(1f, 1f, 1f, 1f))
        }
        orbitMaterial = KhronosUnlitMaterial.create(session, AlphaMode.OPAQUE).apply {
            setBaseColorFactor(Vector4(1f, 1f, 1f, 1f))
        }
        pivot.addComponent(input)
    }

    /** Sizes the globe so the Earth is [meters] in radius. */
    fun setEarthRadius(meters: Float) {
        if (meters > 0f) pivot.setScale(meters)
    }

    /** Turns the globe so [longitude] faces the person. */
    fun face(longitude: Double) {
        setYaw(GlobeGeometry.yawFacing(longitude))
    }

    @MainThread
    fun showEarth(data: MeshData) {
        val material = earthMaterial ?: return
        earth = replace(earth, data, material, withUv = true)
    }

    @MainThread
    fun showMarkers(
        data: MeshData,
        positions: FloatArray,
    ) {
        val material = markerMaterial ?: return
        if (data.indices.isEmpty()) return
        markers = replace(markers, data, material, withUv = false)
        drawnPositions = positions
    }

    @MainThread
    fun showOrbit(data: MeshData?) {
        val material = orbitMaterial ?: return
        if (data == null) {
            orbit?.close()
            orbit = null
        } else {
            orbit = replace(orbit, data, material, withUv = false)
        }
    }

    @MainThread
    override fun close() {
        earth?.close()
        markers?.close()
        orbit?.close()
        earth = null
        markers = null
        orbit = null
        earthMaterial?.close()
        markerMaterial?.close()
        orbitMaterial?.close()
        texture?.close()
        // Entities are reclaimed once detached; dispose() is restricted to androidx.xr.
        pivot.parent = null
        root.parent = null
    }

    /** Builds a mesh entity for [data] under the pivot, then removes the one it replaces. */
    private fun replace(
        old: Shown?,
        data: MeshData,
        material: Material,
        withUv: Boolean,
    ): Shown {
        val layout = VertexLayout.Builder()
            .addAttribute(VertexAttribute.POSITION, VertexAttributeType.FLOAT3)
            .apply { if (withUv) addAttribute(VertexAttribute.UV0, VertexAttributeType.FLOAT2) }
            .addAttribute(VertexAttribute.COLOR, VertexAttributeType.UBYTE4_NORM)
            .build()
        val vertices = data.vertexBytes()
        val indices = data.indexBytes()
        val buffer = MeshBuffer.create(
            session,
            layout,
            listOf(ByteBufferRegion(vertices, 0, vertices.capacity())),
            ByteBufferRegion(indices, 0, indices.capacity()),
        )
        val mesh = CustomMesh.BuilderFromMeshBuffer(session, buffer)
            .addSubset(MeshSubset(MeshSubsetTopology.TRIANGLES, 0, data.indices.size))
            .build()
        val entity = MeshEntity.create(session, mesh, listOf(material), parent = pivot)
        old?.close()
        return Shown(entity, mesh, buffer)
    }

    private fun setYaw(degrees: Float) {
        yaw = degrees
        pivot.setPose(
            pivot.getPose().copy(rotation = Quaternion.fromAxisAngle(Vector3.Up, degrees)),
        )
    }

    /**
     * A drag turns the globe about its axis, and a tap without much movement picks the satellite
     * nearest where the ray hit.
     */
    private fun onInput(event: InputEvent) {
        val ray = Math.toDegrees(atan2(event.direction.x, -event.direction.z).toDouble()).toFloat()
        when (event.action) {
            InputEvent.Action.DOWN -> {
                dragStartYaw = yaw
                dragStartRay = ray
                dragged = false
            }

            InputEvent.Action.MOVE -> {
                val delta = ray - dragStartRay
                if (abs(delta) > TAP_SLOP_DEGREES) dragged = true
                if (dragged) setYaw(dragStartYaw + delta * DRAG_GAIN)
            }

            InputEvent.Action.UP -> if (!dragged) pick(event)
        }
    }

    private fun pick(event: InputEvent) {
        val hit = event.hitInfoList.firstOrNull()
        val position = hit?.hitPosition
        if (hit == null || position == null) {
            onPick(-1)
            return
        }
        // The hit's transform takes activity space into the hit entity's own space, which for
        // every mesh here is the pivot's: Earth radii, turned with the globe.
        val m = hit.transform.data
        val x = m[0] * position.x + m[4] * position.y + m[8] * position.z + m[12]
        val y = m[1] * position.x + m[5] * position.y + m[9] * position.z + m[13]
        val z = m[2] * position.x + m[6] * position.y + m[10] * position.z + m[14]
        onPick(GlobeGeometry.nearest(drawnPositions, x, y, z, PICK_RADIUS))
    }

    private class Shown(
        val entity: MeshEntity,
        val mesh: CustomMesh,
        val buffer: MeshBuffer,
    ) {
        // The entity borrows the mesh until it is disposed, and closing a borrowed mesh aborts
        // the process. Detaching alone does not release it, and the markers are rebuilt on every
        // position update, so they cannot wait for the entity to be reclaimed. dispose() is
        // deprecated and restricted to androidx.xr, but it is the only way to release the mesh
        // before closing it.
        @SuppressLint("RestrictedApi")
        @Suppress("DEPRECATION")
        fun close() {
            entity.dispose()
            mesh.close()
            buffer.close()
        }
    }

    private companion object {
        /** Relative to the module's assets folder. */
        const val EARTH_TEXTURE = "starlink/earth.png"

        /** How far from a satellite a tap can land and still pick it, in Earth radii. */
        const val PICK_RADIUS = 0.06f

        /** A small sweep of the hand turns the globe a long way. */
        const val DRAG_GAIN = 4f
        const val TAP_SLOP_DEGREES = 1f
    }
}
