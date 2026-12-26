@file:ExcludeFromJacocoGeneratedReport // only registers composable entries; covered by instrumented tests.

package de.mohit.locmock.feature.onboarding.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.feature.onboarding.ui.compose.OnboardingRoot
import kotlinx.serialization.Serializable

/**
 * The destination of the common onboarding. It always shows the first common prerequisite that is
 * not met, so the same destination serves every step.
 */
@ExcludeFromJacocoGeneratedReport
@Serializable
data object CommonOnboardingKey : NavKey

/**
 * Registers the destinations of the common onboarding.
 *
 * @param onCommonSetupComplete Called once every common prerequisite is met.
 */
fun EntryProviderScope<NavKey>.onboardingEntries(onCommonSetupComplete: () -> Unit) {
    entry<CommonOnboardingKey> {
        OnboardingRoot(onCommonSetupComplete = onCommonSetupComplete)
    }
}
