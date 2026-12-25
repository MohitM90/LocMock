package de.mohit.locmock.data.settings.repositories

import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.data.settings.datasources.SettingsLocalDataSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/**
 * The single source of truth for the app settings. It applies the default of every setting that
 * the user has never changed.
 */
class SettingsRepository @Inject internal constructor(
    private val localDataSource: SettingsLocalDataSource,
) {

    /**
     * Observes whether the ADB interface (external service starts and broadcast commands) is
     * enabled. It is enabled by default.
     *
     * @return A flow of the current state that emits again whenever the state changes.
     */
    fun observeAdbInterfaceEnabled(): Flow<Boolean> =
        localDataSource.observeAdbInterfaceEnabled().map { it ?: DEFAULT_ADB_INTERFACE_ENABLED }

    /**
     * Returns whether the ADB interface is currently enabled, for callers that check it once.
     *
     * @return The current state.
     */
    suspend fun isAdbInterfaceEnabled(): Boolean = observeAdbInterfaceEnabled().first()

    /**
     * Enables or disables the ADB interface.
     *
     * @param enabled Whether the ADB interface is enabled.
     * @return Success, or a failure with the storage error.
     */
    suspend fun setAdbInterfaceEnabled(enabled: Boolean): Result<Unit> =
        try {
            localDataSource.setAdbInterfaceEnabled(enabled)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e(e) { "Storing the ADB interface setting failed" }
            Result.failure(e)
        }

    companion object {
        /** Whether the ADB interface is enabled while the user has never changed the setting. */
        const val DEFAULT_ADB_INTERFACE_ENABLED = true
    }
}
