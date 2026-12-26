package de.mohit.locmock.core.simulation.engine

import de.mohit.locmock.core.common.geo.GeoPoint
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** Spherical-earth formulas for distances and bearings between [GeoPoint]s. */
internal object GeoMath {

    /** The mean earth radius in meters (IUGG). */
    private const val EARTH_RADIUS_METERS = 6_371_008.8
    private const val FULL_CIRCLE_DEGREES = 360.0
    private const val HALF_CIRCLE_DEGREES = 180.0

    /**
     * Computes the great-circle distance between two points with the haversine formula.
     *
     * @param from The first point.
     * @param to The second point.
     * @return The distance in meters, `0` for identical points.
     */
    fun distanceMeters(from: GeoPoint, to: GeoPoint): Double {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val deltaLat = lat2 - lat1
        val deltaLng = Math.toRadians(to.longitude - from.longitude)
        val a = sin(deltaLat / 2).let { it * it } +
            cos(lat1) * cos(lat2) * sin(deltaLng / 2).let { it * it }
        return 2 * EARTH_RADIUS_METERS * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    /**
     * Computes the initial great-circle bearing when travelling from [from] to [to].
     *
     * @param from The start point.
     * @param to The end point.
     * @return The bearing in degrees clockwise from true north in `[0, 360)`.
     */
    fun initialBearingDegrees(from: GeoPoint, to: GeoPoint): Double {
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val deltaLng = Math.toRadians(to.longitude - from.longitude)
        val y = sin(deltaLng) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLng)
        return normalizeBearing(Math.toDegrees(atan2(y, x)))
    }

    /**
     * Turns a bearing around.
     *
     * @param bearingDegrees A bearing in degrees.
     * @return The opposite bearing in `[0, 360)`.
     */
    fun reverseBearing(bearingDegrees: Double): Double = normalizeBearing(bearingDegrees + HALF_CIRCLE_DEGREES)

    /**
     * Maps any angle in degrees to the range `[0, 360)`.
     *
     * @param degrees The angle to normalize.
     * @return The equivalent angle in `[0, 360)`.
     */
    fun normalizeBearing(degrees: Double): Double {
        val normalized = degrees % FULL_CIRCLE_DEGREES
        val positive = if (normalized < 0) normalized + FULL_CIRCLE_DEGREES else normalized
        return if (positive >= FULL_CIRCLE_DEGREES) 0.0 else positive
    }

    /**
     * Computes the shortest signed longitude difference from [fromLongitude] to [toLongitude], so a
     * step across the antimeridian is small rather than almost a full circle.
     *
     * @param fromLongitude The start longitude in degrees.
     * @param toLongitude The end longitude in degrees.
     * @return The difference in degrees in `[-180, 180)`; positive means eastward.
     */
    fun longitudeDelta(fromLongitude: Double, toLongitude: Double): Double =
        normalizeBearing(toLongitude - fromLongitude + HALF_CIRCLE_DEGREES) - HALF_CIRCLE_DEGREES

    /**
     * Maps any longitude in degrees to the range `[-180, 180]`, keeping `180` as given.
     *
     * @param degrees The longitude to normalize.
     * @return The equivalent longitude in `[-180, 180]`.
     */
    fun normalizeLongitude(degrees: Double): Double = when {
        degrees > HALF_CIRCLE_DEGREES -> degrees - FULL_CIRCLE_DEGREES
        degrees < -HALF_CIRCLE_DEGREES -> degrees + FULL_CIRCLE_DEGREES
        else -> degrees
    }
}
