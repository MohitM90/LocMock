package de.mohit.locmock.data.mocklocation.datasources

import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.data.mocklocation.models.MockPosition
import io.mockk.Runs
import io.mockk.clearConstructorMockk
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkConstructor
import io.mockk.mockkStatic
import io.mockk.unmockkConstructor
import io.mockk.unmockkStatic
import io.mockk.verify
import io.mockk.verifyOrder
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class MockLocationDataSourceTest {

    private val locationManagerMock = mockk<LocationManager>()

    private val clock = Clock.fixed(Instant.ofEpochMilli(NOW_MILLIS), ZoneOffset.UTC)

    private lateinit var sut: MockLocationDataSource

    companion object {
        private const val NOW_MILLIS = 1_700_000_000_000L
        private const val ELAPSED_REALTIME_NANOS = 42_000_000_000L
        private val PROVIDERS = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.FUSED_PROVIDER,
        )

        @JvmStatic
        @BeforeAll
        fun setupAll() {
            mockkStatic(SystemClock::class)
            every { SystemClock.elapsedRealtimeNanos() } returns ELAPSED_REALTIME_NANOS
            mockkConstructor(Location::class)
        }

        @JvmStatic
        @AfterAll
        fun teardown() {
            unmockkConstructor(Location::class)
            unmockkStatic(SystemClock::class)
        }
    }

    @BeforeEach
    fun setup() {
        clearConstructorMockk(Location::class)
        every { locationManagerMock.removeTestProvider(any()) } just Runs
        every {
            locationManagerMock.addTestProvider(
                any(), any(), any(), any(), any(), any(), any(), any(), any(), any(),
            )
        } just Runs
        every { locationManagerMock.setTestProviderEnabled(any(), any()) } just Runs
        every { locationManagerMock.setTestProviderLocation(any(), any()) } just Runs
        every { anyConstructed<Location>().latitude = any() } just Runs
        every { anyConstructed<Location>().longitude = any() } just Runs
        every { anyConstructed<Location>().accuracy = any() } just Runs
        every { anyConstructed<Location>().speed = any() } just Runs
        every { anyConstructed<Location>().speedAccuracyMetersPerSecond = any() } just Runs
        every { anyConstructed<Location>().bearing = any() } just Runs
        every { anyConstructed<Location>().bearingAccuracyDegrees = any() } just Runs
        every { anyConstructed<Location>().time = any() } just Runs
        every { anyConstructed<Location>().elapsedRealtimeNanos = any() } just Runs
        sut = MockLocationDataSource(locationManagerMock, clock)
    }

    @Test
    fun `addProviders removes stale providers before adding and enabling gps, network and fused`() {
        // Act
        sut.addProviders()

        // Assert
        verifyOrder {
            PROVIDERS.forEach { locationManagerMock.removeTestProvider(it) }
            PROVIDERS.forEach {
                locationManagerMock.addTestProvider(
                    it, false, false, false, false, true, true, true, any(), any(),
                )
                locationManagerMock.setTestProviderEnabled(it, true)
            }
        }
    }

    @Test
    fun `addProviders ignores failures while removing stale providers`() {
        // Prepare
        every { locationManagerMock.removeTestProvider(any()) } throws IllegalArgumentException("not a test provider")

        // Act
        sut.addProviders()

        // Assert
        PROVIDERS.forEach { verify { locationManagerMock.setTestProviderEnabled(it, true) } }
    }

    @Test
    fun `addProviders skips the fused provider when the platform rejects it`() {
        // Prepare
        every {
            locationManagerMock.addTestProvider(
                LocationManager.FUSED_PROVIDER, any(), any(), any(), any(), any(), any(), any(), any(), any(),
            )
        } throws IllegalArgumentException("unknown provider")

        // Act
        sut.addProviders()
        sut.publish(MockPosition(GeoPoint(52.5, 13.4), 0f))

        // Assert
        verify(exactly = 0) { locationManagerMock.setTestProviderEnabled(LocationManager.FUSED_PROVIDER, any()) }
        verify(exactly = 0) { locationManagerMock.setTestProviderLocation(LocationManager.FUSED_PROVIDER, any()) }
        verify { locationManagerMock.setTestProviderLocation(LocationManager.GPS_PROVIDER, any()) }
        verify { locationManagerMock.setTestProviderLocation(LocationManager.NETWORK_PROVIDER, any()) }
    }

    @Test
    fun `addProviders propagates a security exception and removes the providers added so far`() {
        // Prepare
        every {
            locationManagerMock.addTestProvider(
                LocationManager.NETWORK_PROVIDER, any(), any(), any(), any(), any(), any(), any(), any(), any(),
            )
        } throws SecurityException("not allowed")

        // Act & Assert
        assertThrows(SecurityException::class.java) { sut.addProviders() }
        verify(exactly = 2) { locationManagerMock.removeTestProvider(LocationManager.GPS_PROVIDER) }
        assertThrows(IllegalStateException::class.java) { sut.publish(MockPosition(GeoPoint(52.5, 13.4), 0f)) }
    }

    @Test
    fun `addProviders removes a provider whose enabling fails and rolls back the others`() {
        // Prepare
        every { locationManagerMock.setTestProviderEnabled(LocationManager.NETWORK_PROVIDER, true) } throws
            SecurityException("not allowed")

        // Act & Assert
        assertThrows(SecurityException::class.java) { sut.addProviders() }
        verify(exactly = 2) { locationManagerMock.removeTestProvider(LocationManager.NETWORK_PROVIDER) }
        verify(exactly = 2) { locationManagerMock.removeTestProvider(LocationManager.GPS_PROVIDER) }
        assertThrows(IllegalStateException::class.java) { sut.publish(MockPosition(GeoPoint(52.5, 13.4), 0f)) }
    }

    @Test
    fun `publish sets a complete location on every registered provider`() {
        // Prepare
        sut.addProviders()

        // Act
        sut.publish(MockPosition(GeoPoint(52.5, 13.4), speedMetersPerSecond = 13.9f, bearingDegrees = 90f))

        // Assert
        PROVIDERS.forEach { verify { locationManagerMock.setTestProviderLocation(it, any()) } }
        verify(exactly = 3) {
            anyConstructed<Location>().latitude = 52.5
            anyConstructed<Location>().longitude = 13.4
            anyConstructed<Location>().accuracy = 5f
            anyConstructed<Location>().speed = 13.9f
            anyConstructed<Location>().speedAccuracyMetersPerSecond = any()
            anyConstructed<Location>().bearing = 90f
            anyConstructed<Location>().bearingAccuracyDegrees = any()
            anyConstructed<Location>().time = NOW_MILLIS
            anyConstructed<Location>().elapsedRealtimeNanos = ELAPSED_REALTIME_NANOS
        }
    }

    @Test
    fun `publish leaves the bearing unset for a position without a direction`() {
        // Prepare
        sut.addProviders()

        // Act
        sut.publish(MockPosition(GeoPoint(52.5, 13.4), speedMetersPerSecond = 0f))

        // Assert
        verify(exactly = 0) { anyConstructed<Location>().bearing = any() }
        verify(exactly = 0) { anyConstructed<Location>().bearingAccuracyDegrees = any() }
    }

    @Test
    fun `publish fails before the providers are registered`() {
        // Act & Assert
        assertThrows(IllegalStateException::class.java) { sut.publish(MockPosition(GeoPoint(52.5, 13.4), 0f)) }
        verify(exactly = 0) { locationManagerMock.setTestProviderLocation(any(), any()) }
    }

    @Test
    fun `publish propagates a security exception`() {
        // Prepare
        sut.addProviders()
        every { locationManagerMock.setTestProviderLocation(any(), any()) } throws SecurityException("revoked")

        // Act & Assert
        assertThrows(SecurityException::class.java) { sut.publish(MockPosition(GeoPoint(52.5, 13.4), 0f)) }
    }

    @Test
    fun `removeProviders removes every mock provider and stops publishing`() {
        // Prepare
        sut.addProviders()
        every { locationManagerMock.removeTestProvider(LocationManager.FUSED_PROVIDER) } throws
            IllegalArgumentException("not a test provider")

        // Act
        sut.removeProviders()

        // Assert
        PROVIDERS.forEach { verify(exactly = 2) { locationManagerMock.removeTestProvider(it) } }
        assertThrows(IllegalStateException::class.java) { sut.publish(MockPosition(GeoPoint(52.5, 13.4), 0f)) }
    }
}
