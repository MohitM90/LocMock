package de.mohit.locmock.core.simulation.engine

import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.geo.GeoPoint

/**
 * A route polyline prepared for simulation: it holds the cumulative distance from the start to each
 * point, so a distance along the route can be turned into coordinates and a direction of travel.
 *
 * Distances are measured along the polyline, so [length] may differ slightly from the distance the
 * routing provider reported.
 *
 * @property points The polyline, with at least two points.
 * @throws IllegalArgumentException If [points] has fewer than two points.
 */
internal class RoutePath(val points: List<GeoPoint>) {

    /** `cumulativeDistances[i]` is the distance in meters from the first point to `points[i]`. */
    private val cumulativeDistances: DoubleArray

    /** The bearing of each segment in the forward direction, or `NaN` for a zero-length segment. */
    private val segmentBearings: DoubleArray

    /** The total length of the polyline in meters. */
    val length: Double
        get() = cumulativeDistances.last()

    /** The number of segments; segment `i` connects `points[i]` and `points[i + 1]`. */
    val segmentCount: Int
        get() = points.size - 1

    init {
        require(points.size >= MIN_POINTS) { "A path needs at least $MIN_POINTS points but had ${points.size}" }
        cumulativeDistances = DoubleArray(points.size)
        segmentBearings = DoubleArray(points.size - 1)
        for (i in 0 until points.size - 1) {
            val segmentLength = GeoMath.distanceMeters(points[i], points[i + 1])
            cumulativeDistances[i + 1] = cumulativeDistances[i] + segmentLength
            segmentBearings[i] = if (segmentLength > 0.0) {
                GeoMath.initialBearingDegrees(points[i], points[i + 1])
            } else {
                Double.NaN
            }
        }
    }

    /**
     * Returns the distance from the start of the path to the start of a segment.
     *
     * @param segmentIndex The index of the segment, in `[0, segmentCount]`; [segmentCount] returns
     * the end of the path.
     * @return The distance in meters.
     */
    fun distanceToPoint(segmentIndex: Int): Double = cumulativeDistances[segmentIndex]

    /**
     * Finds the segment a traveller at [distance] is on. At a point shared by two segments, the
     * segment the traveller is about to enter wins: the following one when moving forward, the
     * preceding one when moving backward. Zero-length segments are never returned unless the whole
     * path has zero length.
     *
     * @param distance The distance from the start of the path in meters; clamped to `[0, length]`.
     * @param forward `true` when travelling from the first to the last point.
     * @return The index of the segment.
     */
    fun segmentAt(distance: Double, forward: Boolean): Int {
        if (length <= 0.0) return 0
        val clamped = distance.coerceIn(0.0, length)
        return if (forward) {
            val next = firstIndexWhere { it > clamped }
            if (next < 0) lastNonEmptySegment() else next - 1
        } else {
            val next = firstIndexWhere { it >= clamped }
            if (next <= 0) firstNonEmptySegment() else next - 1
        }
    }

    /**
     * Interpolates the position and the direction of travel at [distance] along the path.
     *
     * @param distance The distance from the start of the path in meters; clamped to `[0, length]`.
     * @param forward `true` when travelling from the first to the last point; `false` reverses the
     * bearing.
     * @return The position, its segment, and the bearing, which is `null` if the path has zero
     * length.
     */
    fun positionAt(distance: Double, forward: Boolean = true): PathPosition {
        val segment = segmentAt(distance, forward)
        if (length <= 0.0) return PathPosition(points.first(), bearingDegrees = null, segmentIndex = segment)

        val clamped = distance.coerceIn(0.0, length)
        val start = cumulativeDistances[segment]
        val end = cumulativeDistances[segment + 1]
        val fraction = (clamped - start) / (end - start)
        val point = interpolate(points[segment], points[segment + 1], fraction)
        val bearing = segmentBearings[segment].let { if (forward) it else GeoMath.reverseBearing(it) }
        return PathPosition(point, bearing, segment)
    }

    /**
     * Interpolates linearly between two points, taking the short way across the antimeridian.
     *
     * @param from The point at fraction `0`.
     * @param to The point at fraction `1`.
     * @param fraction The position between the points.
     * @return [from] or [to] at the ends, otherwise the interpolated point.
     */
    private fun interpolate(from: GeoPoint, to: GeoPoint, fraction: Double): GeoPoint = when {
        fraction <= 0.0 -> from
        fraction >= 1.0 -> to
        else -> GeoPoint(
            latitude = from.latitude + (to.latitude - from.latitude) * fraction,
            longitude = GeoMath.normalizeLongitude(
                from.longitude + GeoMath.longitudeDelta(from.longitude, to.longitude) * fraction,
            ),
        )
    }

    /** Binary search for the first cumulative distance matching [predicate], or `-1` if none does. */
    private inline fun firstIndexWhere(predicate: (Double) -> Boolean): Int {
        var low = 0
        var high = cumulativeDistances.size
        while (low < high) {
            val mid = (low + high) ushr 1
            if (predicate(cumulativeDistances[mid])) high = mid else low = mid + 1
        }
        return if (low == cumulativeDistances.size) -1 else low
    }

    private fun firstNonEmptySegment(): Int =
        (0 until segmentCount).first { cumulativeDistances[it + 1] > cumulativeDistances[it] }

    private fun lastNonEmptySegment(): Int =
        (segmentCount - 1 downTo 0).first { cumulativeDistances[it + 1] > cumulativeDistances[it] }

    private companion object {
        const val MIN_POINTS = 2
    }
}

/**
 * A position on a [RoutePath].
 *
 * @property point The interpolated coordinates.
 * @property bearingDegrees The direction of travel in degrees clockwise from true north in
 * `[0, 360)`, or `null` if the path has no direction because it has zero length.
 * @property segmentIndex The index of the segment the position lies on.
 */
@ExcludeFromJacocoGeneratedReport
internal data class PathPosition(
    val point: GeoPoint,
    val bearingDegrees: Double?,
    val segmentIndex: Int,
)
