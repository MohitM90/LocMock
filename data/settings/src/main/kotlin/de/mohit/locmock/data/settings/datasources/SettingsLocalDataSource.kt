package de.mohit.locmock.data.settings.datasources

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.core.common.utils.retryOn
import de.mohit.locmock.data.settings.di.SettingsDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject

/**
 * Reads and writes the app settings in a Preferences DataStore. It reports a setting that was
 * never written as `null`; defaults are applied by the repository.
 */
internal class SettingsLocalDataSource @Inject constructor(
    @param:SettingsDataStore private val dataStore: DataStore<Preferences>,
) {

    /**
     * Observes the stored state of the ADB interface switch. A read error is logged and reported
     * as an unset value, and the settings are read again with a backoff, so later changes still
     * arrive.
     *
     * @return A flow of the stored value, or `null` while it has never been written or cannot be
     * read.
     */
    fun observeAdbInterfaceEnabled(): Flow<Boolean?> =
        dataStore.data
            .retryOn(IOException::class, fallback = emptyPreferences()) { e ->
                Logger.e(e) { "Reading the settings failed" }
            }
            .map { it[ADB_INTERFACE_ENABLED] }
            .distinctUntilChanged()

    /**
     * Stores the state of the ADB interface switch.
     *
     * @param enabled Whether the ADB interface is enabled.
     * @throws IOException If the settings file cannot be written.
     */
    suspend fun setAdbInterfaceEnabled(enabled: Boolean) {
        dataStore.edit { it[ADB_INTERFACE_ENABLED] = enabled }
    }

    private companion object {
        val ADB_INTERFACE_ENABLED = booleanPreferencesKey("adb_interface_enabled")
    }
}
