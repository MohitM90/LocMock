package de.mohit.locmock.app.shell.providers

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey

/**
 * Extension point for the onboarding of the map provider, shown after the common onboarding while
 * a provider requirement is not satisfied. Every provider app binds it; a provider app without
 * setup steps binds one without a first step and without entries.
 */
interface ProviderOnboarding {

    /** The destination of the provider's first onboarding step, or `null` if it has none. */
    val firstStep: NavKey?

    /**
     * Registers the destinations of the provider's onboarding.
     *
     * @param scope The scope in which the destinations are registered.
     * @param onComplete Called when the user has finished a step, so the app re-checks the setup.
     */
    fun registerEntries(scope: EntryProviderScope<NavKey>, onComplete: () -> Unit)
}
