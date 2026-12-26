package de.mohit.locmock.app.mapbox.providers

import de.mohit.locmock.data.mapboxtoken.repositories.MapboxTokenRepository
import de.mohit.locmock.data.setup.models.SetupRequirement
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * The Mapbox app's setup requirement: a Mapbox access token must be stored. Removing the token
 * makes the requirement unsatisfied again, so the app returns to the token onboarding.
 *
 * @param tokenRepository Stores the Mapbox access token.
 */
class MapboxTokenSetupRequirement @Inject constructor(
    private val tokenRepository: MapboxTokenRepository,
) : SetupRequirement {

    override val id: String = ID

    /** Emits whether a token is stored, again whenever it changes; fails if the token cannot be read. */
    override fun observeSatisfied(): Flow<Boolean> = tokenRepository.observeToken().map { it != null }

    private companion object {
        const val ID = "mapbox-token"
    }
}
