package uk.co.zac_h.spacex.core.orbit

import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** One satellite to propagate. */
data class Satellite(
    val noradId: Int,
    val name: String,
    val elements: OrbitalElements,
)

/** Where one satellite is at a moment, for the details card. */
data class SatelliteFix(
    val noradId: Int,
    val name: String,
    val position: Geodetic,
    /** Inertial speed, km/s. */
    val speedKmPerSecond: Double,
)

/** A point on a ground track, [minutesFromNow] from the moment it was worked out for. */
data class TrackPoint(
    val latitude: Double,
    val longitude: Double,
    val altitudeKm: Double,
    val minutesFromNow: Double,
)

/**
 * Propagates every satellite in a constellation. Satellites whose elements SGP4 can't use are kept
 * at the origin (inside the globe, so never drawn), so indexes always match [satellites].
 */
class Constellation(
    val satellites: List<Satellite>,
) {

    private val propagators: List<Sgp4?> =
        satellites.map { runCatching { Sgp4(it.elements) }.getOrNull() }

    private val indexById: Map<Int, Int> =
        satellites.withIndex().associate { (index, satellite) -> satellite.noradId to index }

    val size: Int get() = satellites.size

    /** The index of the satellite with catalogue number [noradId], or -1. */
    fun indexOf(noradId: Int): Int = indexById[noradId] ?: -1

    /**
     * Scene positions (Earth radii) of every satellite at [timeMillis], as x, y, z triples.
     * A satellite with no valid orbit then is left at the origin.
     */
    fun scenePositions(timeMillis: Long): FloatArray {
        val out = FloatArray(size * POSITION_SIZE)
        val gmst = greenwichSiderealTime(timeMillis)
        val cosGmst = cos(gmst)
        val sinGmst = sin(gmst)
        val state = DoubleArray(STATE_SIZE)
        propagators.forEachIndexed { index, sgp4 ->
            if (sgp4 != null && sgp4.propagate(minutesSince(sgp4, timeMillis), state)) {
                temeToScene(
                    state[0],
                    state[1],
                    state[2],
                    cosGmst,
                    sinGmst,
                    out,
                    index * POSITION_SIZE,
                )
            }
        }
        return out
    }

    /**
     * One full orbit of the satellite at [index], as scene positions of [points] samples starting
     * at [timeMillis], all turned with the Earth's angle at [timeMillis]. This draws the orbit as
     * the ring it is in space rather than its spiral over the ground.
     */
    fun orbitPath(
        index: Int,
        timeMillis: Long,
        points: Int = 180,
    ): FloatArray? {
        val sgp4 = propagators.getOrNull(index) ?: return null
        val periodMinutes = 1440.0 / satellites[index].elements.meanMotion
        val gmst = greenwichSiderealTime(timeMillis)
        val cosGmst = cos(gmst)
        val sinGmst = sin(gmst)
        val start = minutesSince(sgp4, timeMillis)
        val state = DoubleArray(STATE_SIZE)
        val out = FloatArray((points + 1) * POSITION_SIZE)
        // all stops at the first sample with no valid orbit, and then there is no path.
        val complete = (0..points).all { i ->
            val valid = sgp4.propagate(start + periodMinutes * i / points, state)
            if (valid) {
                temeToScene(state[0], state[1], state[2], cosGmst, sinGmst, out, i * POSITION_SIZE)
            }
            valid
        }
        return if (complete) out else null
    }

    /** Where the satellite at [index] is at [timeMillis], or null if it has no valid orbit. */
    fun fix(
        index: Int,
        timeMillis: Long,
    ): SatelliteFix? {
        val gmst = greenwichSiderealTime(timeMillis)
        return fix(index, timeMillis, cos(gmst), sin(gmst), DoubleArray(STATE_SIZE))
    }

    /** Where every satellite is at [timeMillis], indexed like [satellites]. */
    fun fixes(timeMillis: Long): List<SatelliteFix?> {
        val gmst = greenwichSiderealTime(timeMillis)
        val cosGmst = cos(gmst)
        val sinGmst = sin(gmst)
        val state = DoubleArray(STATE_SIZE)
        return List(size) { fix(it, timeMillis, cosGmst, sinGmst, state) }
    }

    /**
     * The satellite's path over the ground from [minutesBefore] before [timeMillis] to
     * [minutesAfter] after it, one point every [stepMinutes]. Each point is where the satellite is
     * over the turning Earth at that moment, so successive orbits drift west.
     */
    fun groundTrack(
        index: Int,
        timeMillis: Long,
        minutesBefore: Double,
        minutesAfter: Double,
        stepMinutes: Double = 0.5,
    ): List<TrackPoint> {
        val sgp4 = propagators.getOrNull(index) ?: return emptyList()
        val state = DoubleArray(STATE_SIZE)
        val points = mutableListOf<TrackPoint>()
        var offset = -minutesBefore
        while (offset <= minutesAfter + TRACK_END_TOLERANCE_MINUTES) {
            val time = timeMillis + (offset * MILLIS_PER_MINUTE).toLong()
            if (sgp4.propagate(minutesSince(sgp4, time), state)) {
                val gmst = greenwichSiderealTime(time)
                val position = temeToGeodetic(state, cos(gmst), sin(gmst))
                points += TrackPoint(
                    position.latitude,
                    position.longitude,
                    position.altitudeKm,
                    offset,
                )
            }
            offset += stepMinutes
        }
        return points
    }

    private fun fix(
        index: Int,
        timeMillis: Long,
        cosGmst: Double,
        sinGmst: Double,
        state: DoubleArray,
    ): SatelliteFix? {
        val sgp4 = propagators[index]
        if (sgp4 == null || !sgp4.propagate(minutesSince(sgp4, timeMillis), state)) return null
        val satellite = satellites[index]
        return SatelliteFix(
            noradId = satellite.noradId,
            name = satellite.name,
            position = temeToGeodetic(state, cosGmst, sinGmst),
            speedKmPerSecond =
                sqrt(state[VX] * state[VX] + state[VY] * state[VY] + state[VZ] * state[VZ]),
        )
    }

    private fun temeToGeodetic(
        state: DoubleArray,
        cosGmst: Double,
        sinGmst: Double,
    ): Geodetic {
        val ecefX = cosGmst * state[0] + sinGmst * state[1]
        val ecefY = -sinGmst * state[0] + cosGmst * state[1]
        return ecefToGeodetic(ecefX, ecefY, state[2])
    }

    private fun minutesSince(
        sgp4: Sgp4,
        timeMillis: Long,
    ) = (timeMillis - sgp4.epochMillis) / MILLIS_PER_MINUTE
}

private const val MILLIS_PER_MINUTE = 60_000.0

/** A scene position is x, y and z. */
private const val POSITION_SIZE = 3

/** An SGP4 state is x, y, z, then the velocity vx, vy, vz. */
private const val STATE_SIZE = 6
private const val VX = 3
private const val VY = 4
private const val VZ = 5

/** Lets the last ground track sample land on the end time despite rounding in the steps. */
private const val TRACK_END_TOLERANCE_MINUTES = 1e-9
