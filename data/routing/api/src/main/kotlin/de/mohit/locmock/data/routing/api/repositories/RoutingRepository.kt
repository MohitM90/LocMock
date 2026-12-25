package de.mohit.locmock.data.routing.api.repositories

import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.data.routing.api.models.Route
import de.mohit.locmock.data.routing.api.models.RoutingError
import de.mohit.locmock.data.routing.api.models.TravelMode

/**
 * Computes routes through the routing provider that belongs to the installed app's map provider.
 * Each provider app binds its own implementation.
 */
interface RoutingRepository {

    /** The maximum number of points (source, waypoints, and target together) accepted in one route. */
    val maxPoints: Int

    /**
     * Computes a route that visits [points] in the given order.
     *
     * @param points The source, the waypoints in order, and the target; between 2 and [maxPoints]
     * points.
     * @param travelMode The mode to compute the route for.
     * @return The computed [Route], or a failure holding a [RoutingError] that describes why no
     * route could be computed.
     */
    suspend fun computeRoute(points: List<GeoPoint>, travelMode: TravelMode): Result<Route>
}
