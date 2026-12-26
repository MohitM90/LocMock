package de.mohit.locmock.data.mapboxtoken.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.di.IoDispatcher
import de.mohit.locmock.core.common.logging.Logger
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

/** Qualifies the [DataStore] that holds the Mapbox access token. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class MapboxTokenDataStore

/**
 * Provides the DataStore of the Mapbox access token. The file is `datastore/mapbox_token.preferences_pb`
 * in the app's files directory; the backup and data extraction rules of the Mapbox app exclude it.
 */
@ExcludeFromJacocoGeneratedReport
@Module
@InstallIn(SingletonComponent::class)
internal object MapboxTokenDataStoreModule {

    private const val FILE_NAME = "mapbox_token"

    /**
     * Provides the single DataStore instance of the token file. DataStore requires exactly one
     * instance per file in a process, hence the singleton scope. A corrupt file is replaced with
     * empty preferences, so the user is asked for the token again.
     */
    @Provides
    @Singleton
    @MapboxTokenDataStore
    fun provideMapboxTokenDataStore(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { e ->
            Logger.e(e) { "Mapbox token file is corrupt, removing the token" }
            emptyPreferences()
        },
        scope = CoroutineScope(ioDispatcher + SupervisorJob()),
        produceFile = { context.preferencesDataStoreFile(FILE_NAME) },
    )
}
