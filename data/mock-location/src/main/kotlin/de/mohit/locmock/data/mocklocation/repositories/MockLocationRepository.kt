package de.mohit.locmock.data.mocklocation.repositories

import de.mohit.locmock.core.common.di.IoDispatcher
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.data.mocklocation.datasources.MockLocationAppOpsDataSource
import de.mohit.locmock.data.mocklocation.datasources.MockLocationDataSource
import de.mohit.locmock.data.mocklocation.models.MockLocationError
import de.mohit.locmock.data.mocklocation.models.MockPosition
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/**
 * Publishes simulated positions to the system as mock locations on the `gps`, `network`, and, where
 * the platform allows it, `fused` providers, without Google Play Services.
 *
 * Call [start] before publishing and [stop] when the simulation ends. Operations return a [Result]
 * whose failure is [MockLocationError.MockPermissionMissing] when LocMock is not the selected mock
 * location app, or the underlying exception otherwise.
 */
class MockLocationRepository @Inject internal constructor(
    private val mockLocationDataSource: MockLocationDataSource,
    private val appOpsDataSource: MockLocationAppOpsDataSource,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    /**
     * Registers the mock providers, replacing any left behind by a previous process.
     *
     * @return Success, or a failure with [MockLocationError.MockPermissionMissing].
     */
    suspend fun start(): Result<Unit> = runCatchingMapped("Registering the mock providers") {
        ensureMockLocationAllowed()
        mockLocationDataSource.addProviders()
    }

    /**
     * Publishes [position] as the current location on every mock provider. Call it at least once
     * per second, also while stationary, so the mock location does not go stale.
     *
     * @param position The position to publish.
     * @return Success, or a failure with [MockLocationError.MockPermissionMissing] if LocMock is no
     * longer the selected mock location app.
     */
    suspend fun publish(position: MockPosition): Result<Unit> = runCatchingMapped("Publishing a mock location") {
        ensureMockLocationAllowed()
        mockLocationDataSource.publish(position)
    }

    /** Removes the mock providers so the device returns to real location data. Never fails. */
    suspend fun stop() {
        runCatchingMapped("Removing the mock providers") { mockLocationDataSource.removeProviders() }
    }

    /**
     * Checks whether LocMock may publish mock locations, either because it is selected as the mock
     * location app in the developer options or because the app op was granted through ADB.
     *
     * @return `true` if LocMock is allowed to mock locations.
     */
    suspend fun isMockLocationAllowed(): Boolean = withContext(ioDispatcher) {
        appOpsDataSource.isMockLocationAllowed()
    }

    private fun ensureMockLocationAllowed() {
        if (!appOpsDataSource.isMockLocationAllowed()) throw MockLocationError.MockPermissionMissing()
    }

    private suspend fun runCatchingMapped(action: String, block: () -> Unit): Result<Unit> =
        withContext(ioDispatcher) {
            try {
                block()
                Result.success(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: MockLocationError) {
                Logger.w(e) { "$action failed" }
                Result.failure(e)
            } catch (e: SecurityException) {
                Logger.w(e) { "$action failed" }
                Result.failure(MockLocationError.MockPermissionMissing(e))
            } catch (e: RuntimeException) {
                Logger.e(e) { "$action failed" }
                Result.failure(e)
            }
        }
}
