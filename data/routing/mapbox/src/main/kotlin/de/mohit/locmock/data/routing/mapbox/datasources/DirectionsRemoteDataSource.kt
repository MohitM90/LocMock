package de.mohit.locmock.data.routing.mapbox.datasources

import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.data.routing.mapbox.api.DirectionsApi
import de.mohit.locmock.data.routing.mapbox.models.DirectionsResponse
import java.io.IOException
import java.util.Locale
import javax.inject.Inject

/** Requests routes from the Mapbox Directions API. */
internal class DirectionsRemoteDataSource @Inject constructor(
    private val api: DirectionsApi,
) {

    /**
     * Requests a route that visits the points in order. Driving uses the `mapbox/driving` profile,
     * which does not depend on live traffic; walking uses `mapbox/walking`.
     *
     * @param points The points to visit in order.
     * @param travelMode The mode to compute the route for.
     * @param accessToken The Mapbox access token.
     * @return The directions response.
     * @throws IOException If the request fails because of a network error.
     * @throws retrofit2.HttpException If Mapbox answers with an HTTP error.
     */
    suspend fun fetchRoute(points: List<GeoPoint>, travelMode: TravelMode, accessToken: String): DirectionsResponse =
        api.getDirections(
            profile = travelMode.toProfile(),
            coordinates = points.joinToString(COORDINATE_SEPARATOR) { it.toCoordinate() },
            accessToken = accessToken,
        )

    private fun TravelMode.toProfile(): String = when (this) {
        TravelMode.DRIVING -> PROFILE_DRIVING
        TravelMode.WALKING -> PROFILE_WALKING
    }

    private fun GeoPoint.toCoordinate(): String =
        String.format(Locale.ROOT, COORDINATE_FORMAT, longitude, latitude)

    private companion object {
        const val PROFILE_DRIVING = "driving"
        const val PROFILE_WALKING = "walking"
        const val COORDINATE_SEPARATOR = ";"
        const val COORDINATE_FORMAT = "%.6f,%.6f"
    }
}
