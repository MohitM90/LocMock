package de.mohit.locmock.app.mapbox.providers

import de.mohit.locmock.data.mapboxtoken.repositories.MapboxTokenRepository
import io.mockk.coEvery
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException

class MapboxTokenInitializerTest {

    private val tokenRepositoryMock = mockk<MapboxTokenRepository>()

    private lateinit var sut: MapboxTokenInitializer

    @BeforeEach
    fun setup() {
        sut = MapboxTokenInitializer(tokenRepositoryMock)
    }

    @Test
    suspend fun `initialize returns the result of the token repository`() {
        // Prepare
        val expected = Result.failure<Unit>(IOException("read failed"))
        coEvery { tokenRepositoryMock.initialize() } returns expected

        // Act
        val result = sut.initialize()

        // Assert
        assertEquals(expected, result)
    }
}
