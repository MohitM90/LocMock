package de.mohit.locmock.core.simulation.engine

import de.mohit.locmock.data.routing.api.models.Route
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.data.simulations.models.RepeatMode
import kotlin.math.abs

/**
 * The progress of a simulated traveller along a [RoutePath]. It advances by elapsed time at the
 * speed of the segment the traveller is on and applies the [RepeatMode] at the ends of the route.
 *
 * Not thread-safe; the [SimulationEngine] serializes access.
 *
 * @param path The route geometry.
 * @param segmentSpeeds The speed at 1x in meters per second for each segment of [path]; every
 * value must be positive.
 * @param repeatMode What happens at the end of the route.
 */
internal class RouteProgress(
    private val path: RoutePath,
    private val segmentSpeeds: DoubleArray,
    private val repeatMode: RepeatMode,
) {

    /** The distance from the start of the route in meters. */
    var distance: Double = 0.0
        private set

    /** `true` while travelling from the source to the target, `false` on the way back. */
    var forward: Boolean = true
        private set

    /**
     * `true` once the destination was reached with [RepeatMode.NONE]. A route of zero length counts
     * as reached immediately because there is nowhere to move.
     */
    var destinationReached: Boolean = path.length <= 0.0
        private set

    init {
        require(segmentSpeeds.size == path.segmentCount) {
            "Expected ${path.segmentCount} segment speeds but got ${segmentSpeeds.size}"
        }
        require(segmentSpeeds.all { it > 0.0 }) { "Segment speeds must be positive" }
    }

    /**
     * Moves along the route for [seconds] at the segment speeds multiplied by [factor]. Crossing a
     * segment boundary within the interval continues at the next segment's speed.
     *
     * At the end of the route, [RepeatMode.NONE] holds the destination, [RepeatMode.LOOP] places
     * the traveller at the start of the route (the rest of the interval is dropped, so the next
     * position is exactly the start), and [RepeatMode.BACK_AND_FORTH] turns around and uses the rest
     * of the interval on the way back.
     *
     * @param seconds The elapsed time; non-positive values do nothing.
     * @param factor The speed multiplier; must be positive.
     */
    fun advance(seconds: Double, factor: Double) {
        require(factor > 0.0) { "The speed factor must be positive but was $factor" }
        var remaining = seconds
        while (remaining > 0.0 && !destinationReached) {
            val segment = path.segmentAt(distance, forward)
            val speed = segmentSpeeds[segment] * factor
            val boundary = path.distanceToPoint(if (forward) segment + 1 else segment)
            val timeToBoundary = abs(boundary - distance) / speed
            if (timeToBoundary > remaining) {
                distance += if (forward) speed * remaining else -speed * remaining
                remaining = 0.0
            } else {
                distance = boundary
                remaining -= timeToBoundary
                if (isAtEnd()) remaining = turnAtEnd(remaining)
            }
        }
    }

    /**
     * Returns the current position on the route.
     *
     * @return The coordinates, the segment, and the direction of travel.
     */
    fun position(): PathPosition = path.positionAt(distance, forward)

    /**
     * Returns the current speed.
     *
     * @param factor The speed multiplier.
     * @return The speed in meters per second, `0` once the destination is reached.
     */
    fun speed(factor: Double): Double =
        if (destinationReached) 0.0 else segmentSpeeds[path.segmentAt(distance, forward)] * factor

    private fun isAtEnd(): Boolean = if (forward) distance >= path.length else distance <= 0.0

    /** Applies the repeat mode at an end of the route and returns the time left to travel. */
    private fun turnAtEnd(remaining: Double): Double = when (repeatMode) {
        RepeatMode.NONE -> {
            destinationReached = true
            0.0
        }

        RepeatMode.LOOP -> {
            distance = 0.0
            0.0
        }

        RepeatMode.BACK_AND_FORTH -> {
            forward = !forward
            remaining
        }
    }

    companion object {
        /** The constant walking speed at 1x: 5 km/h. */
        const val WALKING_SPEED_METERS_PER_SECOND = 5.0 / 3.6

        /** The driving speed at 1x used when a route reports neither segment speeds nor a duration: 50 km/h. */
        const val FALLBACK_DRIVING_SPEED_METERS_PER_SECOND = 50.0 / 3.6

        /**
         * Determines the speed at 1x for every segment of [route].
         *
         * Walking uses [WALKING_SPEED_METERS_PER_SECOND] everywhere. Driving uses the speed the
         * routing provider reported for each segment; a segment without a reported speed (`0`) uses
         * the route's average speed, or [FALLBACK_DRIVING_SPEED_METERS_PER_SECOND] if the route has
         * no usable distance and duration.
         *
         * @param route The computed route.
         * @param travelMode The mode the route is simulated for.
         * @return One positive speed in meters per second per segment.
         */
        fun resolveSegmentSpeeds(route: Route, travelMode: TravelMode): DoubleArray = when (travelMode) {
            TravelMode.WALKING -> DoubleArray(route.segmentSpeeds.size) { WALKING_SPEED_METERS_PER_SECOND }
            TravelMode.DRIVING -> {
                val average = if (route.durationSeconds > 0.0) route.distanceMeters / route.durationSeconds else 0.0
                val fallback = if (average > 0.0) average else FALLBACK_DRIVING_SPEED_METERS_PER_SECOND
                DoubleArray(route.segmentSpeeds.size) { i ->
                    route.segmentSpeeds[i].takeIf { it > 0.0 } ?: fallback
                }
            }
        }
    }
}
