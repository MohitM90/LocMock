package de.mohit.locmock.data.mapboxtoken.datasources

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.core.common.utils.retryOn
import de.mohit.locmock.data.mapboxtoken.di.MapboxTokenDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject

/** Reads and writes the Mapbox access token in a Preferences DataStore on the device. */
internal class MapboxTokenLocalDataSource @Inject constructor(
    @param:MapboxTokenDataStore private val dataStore: DataStore<Preferences>,
) {

    /**
     * Observes the stored token. A read error is logged and reported as no token, and the token
     * is read again with a backoff, so later changes still arrive.
     *
     * @return A flow of the stored token, or `null` while no token is stored or cannot be read.
     */
    fun observeToken(): Flow<String?> =
        dataStore.data
            .retryOn(IOException::class, fallback = emptyPreferences()) { e ->
                Logger.e(e) { "Reading the Mapbox token failed" }
            }
            .map { it[TOKEN] }
            .distinctUntilChanged()

    /**
     * Stores the token, replacing any stored token.
     *
     * @param token The token to store.
     * @throws IOException If the token file cannot be written.
     */
    suspend fun setToken(token: String) {
        dataStore.edit { it[TOKEN] = token }
    }

    /**
     * Removes the stored token.
     *
     * @throws IOException If the token file cannot be written.
     */
    suspend fun removeToken() {
        dataStore.edit { it.remove(TOKEN) }
    }

    private companion object {
        val TOKEN = stringPreferencesKey("access_token")
    }
}
