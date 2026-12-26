@file:ExcludeFromJacocoGeneratedReport // only registers composable entries; covered by instrumented tests.

package de.mohit.locmock.feature.settings.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.feature.settings.providers.ProviderSettingsSection
import de.mohit.locmock.feature.settings.ui.compose.SettingsScreen
import kotlinx.serialization.Serializable

/** The destination of the settings, one of the app's top-level destinations. */
@ExcludeFromJacocoGeneratedReport
@Serializable
data object SettingsKey : NavKey

/**
 * Registers the destinations of the settings.
 *
 * @param providerSection The provider's settings section, or `null` if the provider app has none.
 */
fun EntryProviderScope<NavKey>.settingsEntries(providerSection: ProviderSettingsSection?) {
    entry<SettingsKey> {
        SettingsScreen(providerSection = providerSection)
    }
}