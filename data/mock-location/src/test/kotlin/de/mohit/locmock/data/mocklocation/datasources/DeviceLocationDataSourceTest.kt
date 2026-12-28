package de.mohit.locmock.data.mocklocation.datasources

import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import io.mockk.verify
import io.mockk.verifyOrder
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.BeforeAll
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class DeviceLocationDataSourceTest {

    private val locationManagerMock = mockk<LocationManager>()
    private val locationMock = mockk<Location>()

    private lateinit var sut: DeviceLocationDataSource

    companion object {
        private val mainLooperMock = mockk<Looper>()

        @JvmStatic
        @BeforeAll
        fun setupAll() {
            mockkStatic(Looper::class)
            every { Looper.getMainLooper() } returns mainLooperMock
        }

        @JvmStatic
        @AfterAll
        fun teardown() {
            unmockkStatic(Looper::class)
        }
    }

    @BeforeEach
    fun setup() {
        every { locationManagerMock.removeUpdates(any<LocationListener>()) } just Runs
        sut = DeviceLocationDataSource(locationManagerMock)
    }

    @Test
    suspend fun `awaitLocation registers no further provider once a location arrived during registration`() {
        // Prepare
        every {
            locationManagerMock.requestLocationUpdates(
                LocationManager.FUSED_PROVIDER, any<Long>(), any<Float>(), any<LocationListener>(), any<Looper>(),
            )
        } answers {
            arg<LocationListener>(3).onLocationChanged(locationMock)
        }
        every {
            locationManagerMock.requestLocationUpdates(
                LocationManager.GPS_PROVIDER, any<Long>(), any<Float>(), any<LocationListener>(), any<Looper>(),
            )
        } just Runs

        // Act
        val result = sut.awaitLocation(listOf(LocationManager.FUSED_PROVIDER, LocationManager.GPS_PROVIDER))

        // Assert
        assertSame(locationMock, result)
        verify(exactly = 0) {
            locationManagerMock.requestLocationUpdates(
                LocationManager.GPS_PROVIDER, any<Long>(), any<Float>(), any<LocationListener>(), any<Looper>(),
            )
        }
        verifyOrder {
            locationManagerMock.requestLocationUpdates(
                LocationManager.FUSED_PROVIDER, any<Long>(), any<Float>(), any<LocationListener>(), any<Looper>(),
            )
            locationManagerMock.removeUpdates(any<LocationListener>())
        }
    }
}
