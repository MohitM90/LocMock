package de.mohit.locmock.data.mapboxtoken.api

import de.mohit.locmock.data.mapboxtoken.models.TokenValidationResponse
import retrofit2.http.GET
import retrofit2.http.Query

/** Retrofit definition of the Mapbox Tokens API v2. */
internal fun interface MapboxTokenApi {

    /**
     * Asks Mapbox whether a token is valid. Mapbox answers with HTTP 200 for invalid tokens too;
     * the result is in [TokenValidationResponse.code].
     *
     * @param accessToken The token to validate.
     * @return The validation result.
     */
    @GET("tokens/v2")
    suspend fun validateToken(@Query("access_token") accessToken: String): TokenValidationResponse
}
