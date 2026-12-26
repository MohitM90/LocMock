package de.mohit.locmock.app.mapbox.providers

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.mohit.locmock.app.shell.providers.ProviderOnboarding
import de.mohit.locmock.feature.mapboxsetup.navigation.MapboxTokenOnboardingKey
import de.mohit.locmock.feature.mapboxsetup.navigation.mapboxSetupEntries
import javax.inject.Inject

/** The Mapbox app's onboarding: a single step in which the user enters a Mapbox access token. */
class MapboxProviderOnboarding @Inject constructor() : ProviderOnboarding {

    override val firstStep: NavKey = MapboxTokenOnboardingKey

    override fun registerEntries(scope: EntryProviderScope<NavKey>, onComplete: () -> Unit) {
        scope.mapboxSetupEntries(onTokenSaved = onComplete)
    }
}
