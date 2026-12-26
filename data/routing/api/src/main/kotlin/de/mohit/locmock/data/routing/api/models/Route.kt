package de.mohit.locmock.data.routing.api.models

import de.mohit.locmock.core.common.geo.GeoPoint

/**
 * A route computed by a routing provider. Routes are only kept in memory and are never persisted.
 *
 * @property points The route geometry as a polyline from the source to the target, with at least
 * two points.
 * @property segmentSpeeds The expected speed in meters per second for each segment of [points]; the
 * segment at index `i` connects `points[i]` and `points[i + 1]`.
 * @property distanceMeters The total length of the route in meters.
 * @property durationSeconds The estimated travel time of the route in seconds at 1x speed.
 * @throws IllegalArgumentException If the route has fewer than two points, the number of speeds does
 * not match the number of segments, or a speed, the distance, or the duration is negative or not
 * finite.
 */
data class Route(
    val points: List<GeoPoint>,
    val segmentSpeeds: List<Double>,
    val distanceMeters: Double,
    val durationSeconds: Double,
) {

    init {
        require(points.size >= MIN_POINTS) {
            "A route needs at least $MIN_POINTS points but had ${points.size}"
        }
        require(segmentSpeeds.size == points.size - 1) {
            "Expected ${points.size - 1} segment speeds but got ${segmentSpeeds.size}"
        }
        require(segmentSpeeds.all { it.isFinite() && it >= 0.0 }) { "Segment speeds must be finite and not negative" }
        require(distanceMeters.isFinite() && distanceMeters >= 0.0) {
            "Distance must be finite and not negative but was $distanceMeters"
        }
        require(durationSeconds.isFinite() && durationSeconds >= 0.0) {
            "Duration must be finite and not negative but was $durationSeconds"
        }
    }

    companion object {
        /** The minimum number of points of a route. */
        const val MIN_POINTS = 2
    }
}
