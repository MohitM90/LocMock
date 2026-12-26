package de.mohit.locmock.data.mocklocation.repositories

import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.data.mocklocation.datasources.MockLocationAppOpsDataSource
import de.mohit.locmock.data.mocklocation.datasources.MockLocationDataSource
import de.mohit.locmock.data.mocklocation.models.MockLocationError
import de.mohit.locmock.data.mocklocation.models.MockPosition
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MockLocationRepositoryTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val mockLocationDataSourceMock = mockk<MockLocationDataSource>()
    private val appOpsDataSourceMock = mockk<MockLocationAppOpsDataSource>()

    private lateinit var sut: MockLocationRepository

    companion object {
        private val POSITION = MockPosition(GeoPoint(52.5, 13.4), speedMetersPerSecond = 13.9f, bearingDegrees = 90f)
    }

    @BeforeEach
    fun setup() {
        every { appOpsDataSourceMock.isMockLocationAllowed() } returns true
        every { mockLocationDataSourceMock.addProviders() } just Runs
        every { mockLocationDataSourceMock.publish(any()) } just Runs
        every { mockLocationDataSourceMock.removeProviders() } just Runs
        sut = MockLocationRepository(mockLocationDataSourceMock, appOpsDataSourceMock, dispatcher)
    }

    @Test
    suspend fun `start adds the mock providers`() {
        // Act
        val result = sut.start()

        // Assert
        assertTrue(result.isSuccess)
        verify { mockLocationDataSourceMock.addProviders() }
    }

    @Test
    suspend fun `start fails with MockPermissionMissing when LocMock is not the mock location app`() {
        // Prepare
        every { appOpsDataSourceMock.isMockLocationAllowed() } returns false

        // Act
        val result = sut.start()

        // Assert
        assertInstanceOf(MockLocationError.MockPermissionMissing::class.java, result.exceptionOrNull())
        verify(exactly = 0) { mockLocationDataSourceMock.addProviders() }
    }

    @Test
    suspend fun `start maps a security exception to MockPermissionMissing`() {
        // Prepare
        val exception = SecurityException("not allowed")
        every { mockLocationDataSourceMock.addProviders() } throws exception

        // Act
        val result = sut.start()

        // Assert
        val error = assertInstanceOf(MockLocationError.MockPermissionMissing::class.java, result.exceptionOrNull())
        assertSame(exception, error.cause)
    }

    @Test
    suspend fun `start returns other failures unchanged`() {
        // Prepare
        val exception = IllegalArgumentException("gps rejected")
        every { mockLocationDataSourceMock.addProviders() } throws exception

        // Act
        val result = sut.start()

        // Assert
        assertSame(exception, result.exceptionOrNull())
    }

    @Test
    suspend fun `publish publishes the position`() {
        // Act
        val result = sut.publish(POSITION)

        // Assert
        assertTrue(result.isSuccess)
        verify { mockLocationDataSourceMock.publish(POSITION) }
    }

    @Test
    suspend fun `publish fails with MockPermissionMissing when the mock location app was changed`() {
        // Prepare
        every { appOpsDataSourceMock.isMockLocationAllowed() } returns false

        // Act
        val result = sut.publish(POSITION)

        // Assert
        assertInstanceOf(MockLocationError.MockPermissionMissing::class.java, result.exceptionOrNull())
        verify(exactly = 0) { mockLocationDataSourceMock.publish(any()) }
    }

    @Test
    suspend fun `publish maps a security exception to MockPermissionMissing`() {
        // Prepare
        every { mockLocationDataSourceMock.publish(any()) } throws SecurityException("revoked")

        // Act
        val result = sut.publish(POSITION)

        // Assert
        assertInstanceOf(MockLocationError.MockPermissionMissing::class.java, result.exceptionOrNull())
    }

    @Test
    suspend fun `isMockLocationAllowed reports the app op state`() {
        // Prepare
        every { appOpsDataSourceMock.isMockLocationAllowed() } returns false

        // Act
        val result = sut.isMockLocationAllowed()

        // Assert
        assertFalse(result)
    }

    @Test
    suspend fun `stop removes the mock providers`() {
        // Act
        sut.stop()

        // Assert
        verify { mockLocationDataSourceMock.removeProviders() }
    }

    @Test
    suspend fun `stop does not throw when removing the providers fails`() {
        // Prepare
        every { mockLocationDataSourceMock.removeProviders() } throws SecurityException("revoked")

        // Act
        sut.stop()

        // Assert
        verify { mockLocationDataSourceMock.removeProviders() }
    }
}
