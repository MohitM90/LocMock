package de.mohit.locmock.app.mapbox.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import de.mohit.locmock.app.mapbox.providers.MapboxProviderOnboarding
import de.mohit.locmock.app.mapbox.providers.MapboxTokenInitializer
import de.mohit.locmock.app.mapbox.providers.MapboxTokenSetupRequirement
import de.mohit.locmock.app.shell.providers.ProviderInitializer
import de.mohit.locmock.app.shell.providers.ProviderOnboarding
import de.mohit.locmock.core.map.api.ui.MapContent
import de.mohit.locmock.core.map.mapbox.ui.compose.MapboxMapContent
import de.mohit.locmock.data.routing.api.repositories.RoutingRepository
import de.mohit.locmock.data.routing.mapbox.repositories.MapboxRoutingRepository
import de.mohit.locmock.data.setup.models.SetupRequirement

/** Binds the Mapbox implementations to the extension points of the shared modules. */
@Module
@InstallIn(SingletonComponent::class)
internal interface MapboxProviderModule {

    /** Requires a stored Mapbox access token before the app opens. */
    @Binds
    @IntoSet
    fun bindTokenSetupRequirement(requirement: MapboxTokenSetupRequirement): SetupRequirement

    /** Applies the stored Mapbox access token before the start-up gate opens. */
    @Binds
    @IntoSet
    fun bindTokenInitializer(initializer: MapboxTokenInitializer): ProviderInitializer

    /** Shows the token onboarding after the common onboarding. */
    @Binds
    fun bindProviderOnboarding(onboarding: MapboxProviderOnboarding): ProviderOnboarding

    /** Calculates routes with the Mapbox Directions API. */
    @Binds
    fun bindRoutingRepository(repository: MapboxRoutingRepository): RoutingRepository

    /** Renders the map with the Mapbox Maps SDK. */
    @Binds
    fun bindMapContent(content: MapboxMapContent): MapContent
}
