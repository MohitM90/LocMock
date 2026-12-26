package de.mohit.locmock.data.mapboxtoken.datasources

import de.mohit.locmock.data.mapboxtoken.api.MapboxTokenApi
import java.io.IOException
import javax.inject.Inject

/** Validates Mapbox access tokens against the Mapbox Tokens API. */
internal class MapboxTokenRemoteDataSource @Inject constructor(
    private val api: MapboxTokenApi,
) {

    /**
     * Asks Mapbox whether a token is valid.
     *
     * @param token The token to validate.
     * @return `true` if Mapbox confirms the token as valid, `false` if it reports it as invalid,
     * malformed, expired or revoked.
     * @throws IOException If the request fails because of a network error.
     * @throws retrofit2.HttpException If Mapbox answers with an HTTP error.
     */
    suspend fun validateToken(token: String): Boolean = api.validateToken(token).isValid
}
