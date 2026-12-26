package de.mohit.locmock.data.routing.mapbox.mappers

import de.mohit.locmock.data.routing.api.models.Route
import de.mohit.locmock.data.routing.mapbox.models.DirectionsLeg
import de.mohit.locmock.data.routing.mapbox.models.DirectionsRoute

/**
 * Converts a Mapbox directions route into a [Route].
 *
 * The speed of each segment comes from the speed annotation. A segment without a usable speed gets
 * the average speed of its leg (the leg's distance divided by its duration). If the annotations do
 * not cover exactly the segments of the geometry, every segment gets the average speed of the route.
 *
 * @return The route with its decoded geometry, segment speeds, distance and duration.
 * @throws IllegalArgumentException If the geometry cannot be decoded or has fewer than two points.
 */
internal fun DirectionsRoute.toRoute(): Route {
    val points = Polyline6Decoder.decode(geometry)
    val segmentCount = points.size - 1
    val distanceMeters = distance.finiteOrZero()
    val durationSeconds = duration.finiteOrZero()
    val legSpeeds = legs.map { it.segmentSpeeds() }
    val annotatedSpeeds = if (legSpeeds.isEmpty() || legSpeeds.any { it == null }) null else legSpeeds.flatMap { it.orEmpty() }
    val segmentSpeeds = annotatedSpeeds?.takeIf { it.size == segmentCount }
        ?: List(segmentCount.coerceAtLeast(0)) { averageSpeed(distanceMeters, durationSeconds) }
    return Route(
        points = points,
        segmentSpeeds = segmentSpeeds,
        distanceMeters = distanceMeters,
        durationSeconds = durationSeconds,
    )
}

/**
 * Returns the speed of each segment of the leg, using the leg's average speed for segments without a
 * usable speed annotation, or `null` if the annotations do not tell how many segments the leg has.
 */
private fun DirectionsLeg.segmentSpeeds(): List<Double>? {
    val legAverage = averageSpeed(distance.finiteOrZero(), duration.finiteOrZero())
    annotation?.speed?.let { speeds ->
        return speeds.map { speed -> speed?.takeIf { it.isFinite() && it >= 0.0 } ?: legAverage }
    }
    return annotation?.distance?.let { distances -> List(distances.size) { legAverage } }
}

private fun averageSpeed(distanceMeters: Double, durationSeconds: Double): Double =
    if (durationSeconds > 0.0) distanceMeters / durationSeconds else 0.0

private fun Double.finiteOrZero(): Double = if (isFinite() && this >= 0.0) this else 0.0
