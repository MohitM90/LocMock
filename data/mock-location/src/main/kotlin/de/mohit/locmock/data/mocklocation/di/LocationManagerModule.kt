package de.mohit.locmock.data.mocklocation.di

import android.content.Context
import android.location.LocationManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport

/** Provides the system [LocationManager] that the mock providers are registered with. */
@ExcludeFromJacocoGeneratedReport
@Module
@InstallIn(SingletonComponent::class)
internal object LocationManagerModule {

    /** Provides the system location service. */
    @Provides
    fun provideLocationManager(@ApplicationContext context: Context): LocationManager =
        checkNotNull(context.getSystemService(LocationManager::class.java)) { "LocationManager is unavailable" }
}
