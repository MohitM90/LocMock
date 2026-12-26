package de.mohit.locmock.feature.settings.providers

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Extension point for a settings section of the map provider, shown on the settings screen. Every
 * provider app provides a nullable `ProviderSettingsSection?`, which is `null` if the provider has
 * no provider-specific settings.
 */
fun interface ProviderSettingsSection {

    /**
     * Renders the provider's settings section.
     *
     * @param modifier The modifier for the section.
     */
    @Composable
    fun Content(modifier: Modifier)
}
