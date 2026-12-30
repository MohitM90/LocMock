package de.mohit.locmock.data.mocklocation.repositories

import de.mohit.locmock.core.common.di.IoDispatcher
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.data.mocklocation.datasources.DeviceLocationDataSource
import de.mohit.locmock.data.mocklocation.models.DeviceLocationError
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.seconds

/**
 * Provides the device's current location as the system reports it, for example to use it as the
 * source of a simulation. While a simulation runs, that is the mocked position.
 */
class DeviceLocationRepository @Inject internal constructor(
    private val deviceLocationDataSource: DeviceLocationDataSource,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    /**
     * Determines the current location. A cached location that is at most [MAX_CACHED_AGE] old is
     * returned immediately; otherwise a new fix is awaited for up to [FIX_TIMEOUT], falling back to
     * the newest cached location.
     *
     * @return The current location, or a failure with [DeviceLocationError.PermissionMissing] or
     * [DeviceLocationError.Unavailable].
     */
    suspend fun currentLocation(): Result<GeoPoint> = withContext(ioDispatcher) {
        try {
            val providers = deviceLocationDataSource.enabledProviders()
            if (providers.isEmpty()) throw DeviceLocationError.Unavailable()
            val cached = deviceLocationDataSource.lastKnownLocation(providers)
            val location = cached?.takeIf { deviceLocationDataSource.isRecent(it, MAX_CACHED_AGE) }
                ?: withTimeoutOrNull(FIX_TIMEOUT) { deviceLocationDataSource.awaitLocation(providers) }
                ?: cached
                ?: throw DeviceLocationError.Unavailable()
            Result.success(GeoPoint(location.latitude, location.longitude))
        } catch (e: CancellationException) {
            throw e
        } catch (e: DeviceLocationError) {
            Logger.w(e) { "Determining the current location failed" }
            Result.failure(e)
        } catch (e: SecurityException) {
            Logger.w(e) { "Determining the current location failed" }
            Result.failure(DeviceLocationError.PermissionMissing(e))
        } catch (e: RuntimeException) {
            Logger.e(e) { "Determining the current location failed" }
            Result.failure(DeviceLocationError.Unavailable(e))
        }
    }

    private companion object {
        val MAX_CACHED_AGE = 30.seconds
        val FIX_TIMEOUT = 15.seconds
    }
}
