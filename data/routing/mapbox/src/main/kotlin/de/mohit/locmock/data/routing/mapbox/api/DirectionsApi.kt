package de.mohit.locmock.data.routing.mapbox.api

import de.mohit.locmock.data.routing.mapbox.models.DirectionsResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/** Retrofit definition of the Mapbox Directions API v5. */
internal interface DirectionsApi {

    /**
     * Requests a route through the given coordinates.
     *
     * @param profile The routing profile without the `mapbox/` prefix, e.g. `driving` or `walking`.
     * @param coordinates The coordinates to visit in order, as `lng,lat` pairs separated by `;`.
     * @param accessToken The Mapbox access token.
     * @param geometries The encoding of the returned geometry.
     * @param overview The detail of the returned overview geometry.
     * @param annotations The per-segment annotations to return, separated by `,`.
     * @return The directions response; routes are only present if its code is `Ok`.
     */
    @GET("directions/v5/mapbox/{profile}/{coordinates}")
    suspend fun getDirections(
        @Path("profile") profile: String,
        @Path("coordinates", encoded = true) coordinates: String,
        @Query("access_token") accessToken: String,
        @Query("geometries") geometries: String = GEOMETRIES_POLYLINE6,
        @Query("overview") overview: String = OVERVIEW_FULL,
        @Query("annotations", encoded = true) annotations: String = ANNOTATIONS,
    ): DirectionsResponse

    companion object {
        /** Polyline encoding with a precision of six decimal places. */
        const val GEOMETRIES_POLYLINE6 = "polyline6"

        /** The most detailed overview geometry, which concatenates the geometries of all legs. */
        const val OVERVIEW_FULL = "full"

        /** The speed and distance of each segment of the geometry. */
        const val ANNOTATIONS = "speed,distance"
    }
}
