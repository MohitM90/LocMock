package de.mohit.locmock.data.mocklocation.datasources

import android.annotation.SuppressLint
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import android.os.SystemClock
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import kotlin.coroutines.resume
import kotlin.time.Duration

/**
 * Reads the device's location from the system [LocationManager], as other apps see it. While a
 * simulation runs, that is the mocked position.
 *
 * The onboarding requires the precise location permission before any screen can use this data
 * source; a revoked permission surfaces as a [SecurityException] from every method.
 */
// The permission is checked by the onboarding and its loss is reported as a SecurityException.
@SuppressLint("MissingPermission")
internal class DeviceLocationDataSource @Inject constructor(
    private val locationManager: LocationManager,
) {

    /**
     * Returns the location providers that are currently enabled, in order of preference.
     *
     * @return The enabled providers among `fused`, `gps`, and `network`; empty if location is off.
     */
    fun enabledProviders(): List<String> = PROVIDERS.filter { provider ->
        provider in locationManager.allProviders && locationManager.isProviderEnabled(provider)
    }

    /**
     * Returns the most recent location any of [providers] has cached.
     *
     * @param providers The providers to ask.
     * @return The newest cached location, or `null` if none has one.
     * @throws SecurityException If the location permission is missing.
     */
    fun lastKnownLocation(providers: List<String>): Location? =
        providers.mapNotNull { locationManager.getLastKnownLocation(it) }.maxByOrNull { it.elapsedRealtimeNanos }

    /**
     * Checks whether [location] was determined within [maxAge].
     *
     * @param location The location to check.
     * @param maxAge The maximum age.
     * @return `true` if the location is not older than [maxAge].
     */
    fun isRecent(location: Location, maxAge: Duration): Boolean =
        SystemClock.elapsedRealtimeNanos() - location.elapsedRealtimeNanos <= maxAge.inWholeNanoseconds

    /**
     * Requests location updates from [providers] and returns the first location that arrives. The
     * updates are removed once a location arrived or the caller is canceled.
     *
     * The updates are requested on the caller's thread, while locations arrive on the main looper.
     * A location or cancellation may therefore finish the request before every provider is
     * registered; providers registered after that are removed again right away.
     *
     * @param providers The providers to request updates from; the first one to report wins.
     * @return The first reported location.
     * @throws SecurityException If the location permission is missing.
     */
    suspend fun awaitLocation(providers: List<String>): Location = suspendCancellableCoroutine { continuation ->
        val isFinished = AtomicBoolean(false)
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                isFinished.set(true)
                locationManager.removeUpdates(this)
                if (continuation.isActive) continuation.resume(location)
            }

            // Overridden because these methods only have default implementations from API 30 on.
            @Deprecated("Deprecated in the platform API", ReplaceWith("Unit"))
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

            override fun onProviderEnabled(provider: String) = Unit

            override fun onProviderDisabled(provider: String) = Unit
        }
        continuation.invokeOnCancellation {
            isFinished.set(true)
            locationManager.removeUpdates(listener)
        }
        try {
            for (provider in providers) {
                locationManager.requestLocationUpdates(provider, 0L, 0f, listener, Looper.getMainLooper())
                // The flag is set before the listener is removed, so this sees every finish that
                // could have removed the listener before this registration.
                if (isFinished.get()) {
                    locationManager.removeUpdates(listener)
                    break
                }
            }
        } catch (e: RuntimeException) {
            locationManager.removeUpdates(listener)
            throw e
        }
    }

    private companion object {
        // FUSED_PROVIDER is inlined as "fused"; providers the platform lacks are skipped.
        @SuppressLint("InlinedApi")
        val PROVIDERS = listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
        )
    }
}
