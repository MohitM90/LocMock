package de.mohit.locmock.app.mapbox.providers

import de.mohit.locmock.app.shell.providers.ProviderInitializer
import de.mohit.locmock.data.mapboxtoken.repositories.MapboxTokenRepository
import javax.inject.Inject

/**
 * Applies the stored Mapbox access token to the SDK before the start-up gate opens, so no map is
 * created without it. A token that cannot be read keeps the app from starting.
 *
 * @param tokenRepository Stores the Mapbox access token.
 */
class MapboxTokenInitializer @Inject constructor(
    private val tokenRepository: MapboxTokenRepository,
) : ProviderInitializer {

    override suspend fun initialize(): Result<Unit> = tokenRepository.initialize()
}
