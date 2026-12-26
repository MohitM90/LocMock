package de.mohit.locmock.core.map.api.models

import de.mohit.locmock.core.common.geo.GeoPoint

/**
 * A line drawn on the map, such as a computed route.
 *
 * @property points The vertices of the line in order; at least two.
 * @throws IllegalArgumentException If fewer than two points are given.
 */
data class MapPolyline(val points: List<GeoPoint>) {

    init {
        require(points.size >= MIN_POINTS) { "A polyline needs at least $MIN_POINTS points but had ${points.size}" }
    }

    companion object {
        /** The minimum number of points of a polyline. */
        const val MIN_POINTS = 2
    }
}
