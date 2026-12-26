package de.mohit.locmock.core.map.api.models

import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.geo.GeoPoint

/**
 * A point of a simulation shown as a marker on the map.
 *
 * @property id Identifies the marker among all markers of a [MapContentState], so a tapped marker
 * can be mapped back to the point it represents.
 * @property position Where the marker is placed.
 * @property type Which role the point has; each type is rendered distinguishably.
 */
@ExcludeFromJacocoGeneratedReport
data class MapMarker(
    val id: String,
    val position: GeoPoint,
    val type: MarkerType,
)

/** The role of a [MapMarker] in a simulation. */
enum class MarkerType {
    /** The point where the simulation starts. */
    SOURCE,

    /** A point the route passes through between the source and the target. */
    WAYPOINT,

    /** The point where the simulation ends. */
    TARGET,
}
