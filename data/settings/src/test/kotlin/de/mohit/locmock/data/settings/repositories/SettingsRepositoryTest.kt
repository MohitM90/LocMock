package de.mohit.locmock.data.settings.repositories

import de.mohit.locmock.data.settings.datasources.SettingsLocalDataSource
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.Runs
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException

class SettingsRepositoryTest {

    private val localDataSourceMock = mockk<SettingsLocalDataSource>()

    private lateinit var sut: SettingsRepository

    @BeforeEach
    fun setup() {
        sut = SettingsRepository(localDataSourceMock)
    }

    @Test
    suspend fun `isAdbInterfaceEnabled is true while the setting was never changed`() {
        // Prepare
        every { localDataSourceMock.observeAdbInterfaceEnabled() } returns flowOf(null)

        // Act
        val result = sut.isAdbInterfaceEnabled()

        // Assert
        assertTrue(result)
    }

    @Test
    suspend fun `isAdbInterfaceEnabled is false when the interface was disabled`() {
        // Prepare
        every { localDataSourceMock.observeAdbInterfaceEnabled() } returns flowOf(false)

        // Act
        val result = sut.isAdbInterfaceEnabled()

        // Assert
        assertFalse(result)
    }

    @Test
    suspend fun `observeAdbInterfaceEnabled follows the stored toggle and applies the default`() {
        // Prepare
        every { localDataSourceMock.observeAdbInterfaceEnabled() } returns flowOf(null, false, true)

        // Act
        val result = sut.observeAdbInterfaceEnabled().toList()

        // Assert
        assertEquals(listOf(true, false, true), result)
    }

    @Test
    suspend fun `setAdbInterfaceEnabled stores the new state`() {
        // Prepare
        coEvery { localDataSourceMock.setAdbInterfaceEnabled(false) } just Runs

        // Act
        val result = sut.setAdbInterfaceEnabled(false)

        // Assert
        assertTrue(result.isSuccess)
        coVerify(exactly = 1) { localDataSourceMock.setAdbInterfaceEnabled(false) }
    }

    @Test
    suspend fun `setAdbInterfaceEnabled returns the storage error as a failure`() {
        // Prepare
        val error = IOException("disk full")
        coEvery { localDataSourceMock.setAdbInterfaceEnabled(true) } throws error

        // Act
        val result = sut.setAdbInterfaceEnabled(true)

        // Assert
        assertSame(error, result.exceptionOrNull())
    }
}
