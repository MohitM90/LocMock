package de.mohit.locmock.app.mapbox.ui.compose.providers

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import de.mohit.locmock.feature.mapboxsetup.ui.compose.settings.MapboxTokenSettingsRoot
import de.mohit.locmock.feature.settings.providers.ProviderSettingsSection
import javax.inject.Inject

/** The Mapbox app's settings section, in which the user replaces or removes the access token. */
class MapboxProviderSettingsSection @Inject constructor() : ProviderSettingsSection {

    @Composable
    override fun Content(modifier: Modifier) {
        MapboxTokenSettingsRoot(modifier = modifier)
    }
}
