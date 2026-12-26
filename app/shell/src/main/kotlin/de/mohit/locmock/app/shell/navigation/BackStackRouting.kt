package de.mohit.locmock.app.shell.navigation

import androidx.navigation3.runtime.NavKey
import de.mohit.locmock.feature.simulations.navigation.SimulationListKey

/**
 * Brings the back stack in line with the setup. While an onboarding step is required, it becomes
 * the only destination, so the user cannot navigate back into the app with an incomplete setup.
 * Once no onboarding is required any more, an onboarding destination still on the back stack is
 * replaced with the simulation list. A complete setup leaves the back stack of the app unchanged.
 *
 * @param requiredOnboarding The onboarding destination the setup requires, or `null` if the setup
 * is complete.
 * @param onboardingKeys The destinations that belong to an onboarding.
 */
internal fun MutableList<NavKey>.showRequiredFlow(requiredOnboarding: NavKey?, onboardingKeys: Set<NavKey>) {
    val target = when {
        requiredOnboarding != null -> requiredOnboarding
        any { it in onboardingKeys } -> SimulationListKey
        else -> return
    }
    if (size == 1 && first() == target) return
    // The target is added before the other destinations are removed, so the back stack is never empty.
    add(target)
    while (size > 1) removeAt(0)
}

/**
 * Switches to a top-level destination. The back stack is reduced to the start destination,
 * followed by [key] unless [key] is the start destination itself, so navigating back from any
 * top-level destination leads to the start destination. Nothing changes if [key] is already shown.
 *
 * @param key The top-level destination to show.
 * @param startKey The start destination that stays at the bottom of the back stack.
 */
internal fun MutableList<NavKey>.navigateToTopLevel(key: NavKey, startKey: NavKey = SimulationListKey) {
    if (lastOrNull() == key) return
    // The bottom entry is replaced instead of removed, so the back stack is never empty.
    while (size > 1) removeAt(lastIndex)
    if (isEmpty()) add(startKey) else if (first() != startKey) set(0, startKey)
    if (key != startKey) add(key)
}
