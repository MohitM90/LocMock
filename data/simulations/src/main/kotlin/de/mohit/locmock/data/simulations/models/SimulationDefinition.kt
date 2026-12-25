package de.mohit.locmock.data.simulations.models

import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.data.routing.api.models.TravelMode

/**
 * The user-defined input of a simulation. It never contains data returned by a routing provider;
 * the route is computed again whenever it is needed.
 *
 * A definition without a [target] is a static location: the device is mocked at [source] without
 * movement, and [travelMode], [speedMultiplier] and [repeatMode] do not apply.
 *
 * @property id The ID of the saved simulation, or `null` for unsaved and ad-hoc simulations.
 * @property name The name of the saved simulation, or `null` if it has none yet.
 * @property source The start of the route, or the position of a static location.
 * @property target The end of the route, or `null` for a static location.
 * @property waypoints The points visited in order between [source] and [target]. Only allowed when a
 * [target] is set.
 * @property travelMode The mode the route is computed and simulated for.
 * @property speedMultiplier The factor applied to the simulated speed.
 * @property repeatMode What happens when the end of the route is reached.
 * @throws IllegalArgumentException If waypoints are set without a target.
 */
data class SimulationDefinition(
    val id: Long? = null,
    val name: String? = null,
    val source: GeoPoint,
    val target: GeoPoint? = null,
    val waypoints: List<GeoPoint> = emptyList(),
    val travelMode: TravelMode = TravelMode.DRIVING,
    val speedMultiplier: SpeedMultiplier = SpeedMultiplier.DEFAULT,
    val repeatMode: RepeatMode = RepeatMode.NONE,
) {

    /** `true` if this definition has no target and therefore mocks a single fixed position. */
    val isStaticLocation: Boolean
        get() = target == null

    /** All points of the route in order: the source, the waypoints, and the target if set. */
    val points: List<GeoPoint>
        get() = listOf(source) + waypoints + listOfNotNull(target)

    init {
        require(target != null || waypoints.isEmpty()) { "Waypoints require a target" }
    }
}
