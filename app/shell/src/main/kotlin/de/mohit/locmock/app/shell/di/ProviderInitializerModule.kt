package de.mohit.locmock.app.shell.di

import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import de.mohit.locmock.app.shell.providers.ProviderInitializer

/** Declares the set of provider initializers, so a provider app may contribute none. */
@Module
@InstallIn(SingletonComponent::class)
internal fun interface ProviderInitializerModule {

    /** The initializers that run before the start-up gate opens. */
    @Multibinds
    fun providerInitializers(): Set<ProviderInitializer>
}
