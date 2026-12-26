package de.mohit.locmock.app.mapbox.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.mohit.locmock.app.mapbox.ui.compose.providers.MapboxProviderSettingsSection
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.feature.settings.providers.ProviderSettingsSection

/** Provides the Mapbox implementations of extension points that a provider app may leave empty. */
@ExcludeFromJacocoGeneratedReport
@Module
@InstallIn(SingletonComponent::class)
internal object MapboxOptionalProviderModule {

    /**
     * Shows the token settings on the settings screen.
     *
     * @param section The Mapbox settings section.
     * @return The provider's settings section.
     */
    @Provides
    fun provideProviderSettingsSection(section: MapboxProviderSettingsSection): ProviderSettingsSection = section
}
