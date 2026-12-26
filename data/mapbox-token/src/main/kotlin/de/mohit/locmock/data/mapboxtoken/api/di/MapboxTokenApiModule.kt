package de.mohit.locmock.data.mapboxtoken.api.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.data.mapboxtoken.api.MapboxTokenApi
import retrofit2.Retrofit
import retrofit2.create

/** Provides the Retrofit definition of the Mapbox Tokens API. */
@ExcludeFromJacocoGeneratedReport
@Module
@InstallIn(SingletonComponent::class)
internal object MapboxTokenApiModule {

    private const val BASE_URL = "https://api.mapbox.com/"

    /**
     * Provides the [MapboxTokenApi], derived from the shared [Retrofit] instance.
     *
     * @param retrofit The shared Retrofit instance.
     * @return The Mapbox Tokens API.
     */
    @Provides
    fun provideMapboxTokenApi(retrofit: Retrofit): MapboxTokenApi =
        retrofit.newBuilder().baseUrl(BASE_URL).build().create()
}
