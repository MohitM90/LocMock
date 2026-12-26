package de.mohit.locmock.data.routing.mapbox.api.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.data.routing.mapbox.api.DirectionsApi
import retrofit2.Retrofit
import retrofit2.create

/** Provides the Retrofit definition of the Mapbox Directions API. */
@ExcludeFromJacocoGeneratedReport
@Module
@InstallIn(SingletonComponent::class)
internal object DirectionsApiModule {

    private const val BASE_URL = "https://api.mapbox.com/"

    /**
     * Provides the [DirectionsApi], derived from the shared [Retrofit] instance.
     *
     * @param retrofit The shared Retrofit instance.
     * @return The Mapbox Directions API.
     */
    @Provides
    fun provideDirectionsApi(retrofit: Retrofit): DirectionsApi =
        retrofit.newBuilder().baseUrl(BASE_URL).build().create()
}
