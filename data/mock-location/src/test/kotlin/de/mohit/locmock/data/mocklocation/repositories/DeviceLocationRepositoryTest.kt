package de.mohit.locmock.data.mocklocation.repositories

import android.location.Location
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.data.mocklocation.datasources.DeviceLocationDataSource
import de.mohit.locmock.data.mocklocation.models.DeviceLocationError
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DeviceLocationRepositoryTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val deviceLocationDataSourceMock = mockk<DeviceLocationDataSource>()

    private lateinit var sut: DeviceLocationRepository

    companion object {
        private val PROVIDERS = listOf("fused", "gps")
        private val CACHED = GeoPoint(52.52, 13.405)
        private val FRESH = GeoPoint(48.137, 11.575)
    }

    @BeforeEach
    fun setup() {
        every { deviceLocationDataSourceMock.enabledProviders() } returns PROVIDERS
        sut = DeviceLocationRepository(deviceLocationDataSourceMock, dispatcher)
    }

    @Test
    fun `currentLocation returns a recent cached location without waiting for a fix`() = runTest(dispatcher) {
        // Prepare
        val cached = location(CACHED)
        every { deviceLocationDataSourceMock.lastKnownLocation(PROVIDERS) } returns cached
        every { deviceLocationDataSourceMock.isRecent(cached, any()) } returns true

        // Act
        val result = sut.currentLocation()

        // Assert
        assertEquals(CACHED, result.getOrNull())
        coVerify(exactly = 0) { deviceLocationDataSourceMock.awaitLocation(any()) }
    }

    @Test
    fun `currentLocation waits for a fix when the cached location is old`() = runTest(dispatcher) {
        // Prepare
        val cached = location(CACHED)
        every { deviceLocationDataSourceMock.lastKnownLocation(PROVIDERS) } returns cached
        every { deviceLocationDataSourceMock.isRecent(cached, any()) } returns false
        coEvery { deviceLocationDataSourceMock.awaitLocation(PROVIDERS) } returns location(FRESH)

        // Act
        val result = sut.currentLocation()

        // Assert
        assertEquals(FRESH, result.getOrNull())
    }

    @Test
    fun `currentLocation falls back to the cached location when no fix arrives in time`() = runTest(dispatcher) {
        // Prepare
        val cached = location(CACHED)
        every { deviceLocationDataSourceMock.lastKnownLocation(PROVIDERS) } returns cached
        every { deviceLocationDataSourceMock.isRecent(cached, any()) } returns false
        coEvery { deviceLocationDataSourceMock.awaitLocation(PROVIDERS) } coAnswers { awaitCancellation() }

        // Act
        val result = sut.currentLocation()

        // Assert
        assertEquals(CACHED, result.getOrNull())
    }

    @Test
    fun `currentLocation fails as unavailable without a cached location or a fix`() = runTest(dispatcher) {
        // Prepare
        every { deviceLocationDataSourceMock.lastKnownLocation(PROVIDERS) } returns null
        coEvery { deviceLocationDataSourceMock.awaitLocation(PROVIDERS) } coAnswers { awaitCancellation() }

        // Act
        val result = sut.currentLocation()

        // Assert
        assertInstanceOf(DeviceLocationError.Unavailable::class.java, result.exceptionOrNull())
    }

    @Test
    fun `currentLocation fails as unavailable when location is turned off`() = runTest(dispatcher) {
        // Prepare
        every { deviceLocationDataSourceMock.enabledProviders() } returns emptyList()

        // Act
        val result = sut.currentLocation()

        // Assert
        assertInstanceOf(DeviceLocationError.Unavailable::class.java, result.exceptionOrNull())
        coVerify(exactly = 0) { deviceLocationDataSourceMock.awaitLocation(any()) }
    }

    @Test
    fun `currentLocation reports a missing permission`() = runTest(dispatcher) {
        // Prepare
        every { deviceLocationDataSourceMock.lastKnownLocation(PROVIDERS) } throws SecurityException("denied")

        // Act
        val result = sut.currentLocation()

        // Assert
        assertInstanceOf(DeviceLocationError.PermissionMissing::class.java, result.exceptionOrNull())
    }

    private fun location(point: GeoPoint) = mockk<Location> {
        every { latitude } returns point.latitude
        every { longitude } returns point.longitude
    }
}
