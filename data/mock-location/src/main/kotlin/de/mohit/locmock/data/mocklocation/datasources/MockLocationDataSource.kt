package de.mohit.locmock.data.mocklocation.datasources

import android.annotation.SuppressLint
import android.location.Location
import android.location.LocationManager
import android.location.provider.ProviderProperties
import android.os.SystemClock
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.data.mocklocation.models.MockPosition
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Registers LocMock's test providers with the system [LocationManager] and publishes mock
 * locations on them.
 *
 * The test providers are process-wide system state, so this data source is a singleton that
 * remembers which providers it registered. All calls are blocking binder calls and must not run on
 * the main thread.
 */
@Singleton
internal class MockLocationDataSource @Inject constructor(
    private val locationManager: LocationManager,
    private val clock: Clock,
) {

    private val lock = Any()

    /** The providers registered by [addProviders], guarded by [lock]. */
    private val activeProviders = mutableListOf<String>()

    /**
     * Registers and enables the test providers: `gps` and `network`, and `fused` if the platform
     * accepts it. Providers left behind by a previous process are removed first.
     *
     * @throws SecurityException If LocMock is not allowed to mock locations.
     * @throws IllegalArgumentException If the platform rejects the `gps` or `network` provider.
     */
    fun addProviders() = synchronized(lock) {
        MOCKED_PROVIDERS.forEach(::removeQuietly)
        activeProviders.clear()
        try {
            MOCKED_PROVIDERS.forEach { provider ->
                try {
                    addProvider(provider)
                    activeProviders += provider
                } catch (e: IllegalArgumentException) {
                    if (provider != LocationManager.FUSED_PROVIDER) throw e
                    Logger.w(e) { "The platform does not allow mocking the fused provider, skipping it" }
                }
            }
        } catch (e: RuntimeException) {
            removeActiveProviders()
            throw e
        }
    }

    /**
     * Publishes [position] as the current location on every registered provider.
     *
     * @param position The position to publish.
     * @throws IllegalStateException If no providers are registered.
     * @throws SecurityException If LocMock is no longer allowed to mock locations.
     */
    fun publish(position: MockPosition) = synchronized(lock) {
        check(activeProviders.isNotEmpty()) { "No mock providers are registered" }
        val time = clock.millis()
        val elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        activeProviders.forEach { provider ->
            locationManager.setTestProviderLocation(provider, position.toLocation(provider, time, elapsedRealtimeNanos))
        }
    }

    /**
     * Removes the test providers so the device returns to real location data. Removing also covers
     * providers registered by an earlier process; providers that do not exist are ignored.
     */
    fun removeProviders() = synchronized(lock) {
        MOCKED_PROVIDERS.forEach(::removeQuietly)
        activeProviders.clear()
    }

    /**
     * Adds and enables the test provider [provider]. If enabling fails, the provider is removed
     * again before the exception propagates, so no half-registered provider overrides real data.
     */
    @SuppressLint("InlinedApi")
    private fun addProvider(provider: String) {
        // The overload taking ProviderProperties needs API 31; this one works on every supported
        // level. The ProviderProperties constants are inlined and equal the older Criteria values.
        locationManager.addTestProvider(
            provider,
            false,
            false,
            false,
            false,
            true,
            true,
            true,
            ProviderProperties.POWER_USAGE_LOW,
            ProviderProperties.ACCURACY_FINE,
        )
        try {
            locationManager.setTestProviderEnabled(provider, true)
        } catch (e: RuntimeException) {
            removeQuietly(provider)
            throw e
        }
    }

    private fun removeActiveProviders() {
        activeProviders.forEach(::removeQuietly)
        activeProviders.clear()
    }

    private fun removeQuietly(provider: String) {
        try {
            locationManager.removeTestProvider(provider)
        } catch (e: RuntimeException) {
            // Expected when the provider is not a test provider.
            Logger.d(e) { "Removing the test provider $provider was not possible" }
        }
    }

    private fun MockPosition.toLocation(provider: String, time: Long, elapsedRealtimeNanos: Long) =
        Location(provider).apply {
            latitude = point.latitude
            longitude = point.longitude
            accuracy = HORIZONTAL_ACCURACY_METERS
            speed = speedMetersPerSecond
            speedAccuracyMetersPerSecond = SPEED_ACCURACY_METERS_PER_SECOND
            bearingDegrees?.let {
                bearing = it
                bearingAccuracyDegrees = BEARING_ACCURACY_DEGREES
            }
            this.time = time
            this.elapsedRealtimeNanos = elapsedRealtimeNanos
        }

    private companion object {
        // FUSED_PROVIDER is inlined as "fused"; below API 31 addProviders skips it if rejected.
        @SuppressLint("InlinedApi")
        val MOCKED_PROVIDERS = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.FUSED_PROVIDER,
        )
        const val HORIZONTAL_ACCURACY_METERS = 5f
        const val SPEED_ACCURACY_METERS_PER_SECOND = 0.5f
        const val BEARING_ACCURACY_DEGREES = 5f
    }
}
