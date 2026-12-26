package de.mohit.locmock.feature.mapboxsetup.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.mohit.locmock.feature.mapboxsetup.ui.onboarding.MapboxTokenOnboardingRoot
import kotlinx.serialization.Serializable

/** The destination of the Mapbox token onboarding, the first and only Mapbox setup step. */
@Serializable
data object MapboxTokenOnboardingKey : NavKey

/**
 * Registers the destinations of the Mapbox setup.
 *
 * @param onTokenSaved Called once a valid token is stored and the token onboarding is complete.
 */
fun EntryProviderScope<NavKey>.mapboxSetupEntries(onTokenSaved: () -> Unit) {
    entry<MapboxTokenOnboardingKey> {
        MapboxTokenOnboardingRoot(onTokenSaved = onTokenSaved)
    }
}
