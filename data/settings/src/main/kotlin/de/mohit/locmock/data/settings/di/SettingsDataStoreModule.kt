package de.mohit.locmock.data.settings.di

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

/** Qualifies the [DataStore] that holds the app settings. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
internal annotation class SettingsDataStore

/** Provides the DataStore of the app settings. */
@ExcludeFromJacocoGeneratedReport
@Module
@InstallIn(SingletonComponent::class)
internal object SettingsDataStoreModule {

    private const val FILE_NAME = "settings"

    /**
     * Provides the single DataStore instance of the settings file. DataStore requires exactly one
     * instance per file in a process, hence the singleton scope. A corrupt file is replaced with
     * empty preferences, so every setting falls back to its default.
     */
    @Provides
    @Singleton
    @SettingsDataStore
    fun provideSettingsDataStore(
        @ApplicationContext context: Context,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(
        corruptionHandler = ReplaceFileCorruptionHandler { e ->
            Logger.e(e) { "Settings file is corrupt, resetting all settings to their defaults" }
            emptyPreferences()
        },
        scope = CoroutineScope(ioDispatcher + SupervisorJob()),
        produceFile = { context.preferencesDataStoreFile(FILE_NAME) },
    )
}
