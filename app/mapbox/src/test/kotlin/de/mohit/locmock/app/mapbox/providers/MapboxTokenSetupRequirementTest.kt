package de.mohit.locmock.app.mapbox.providers

import de.mohit.locmock.data.mapboxtoken.repositories.MapboxTokenRepository
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class MapboxTokenSetupRequirementTest {

    private val tokenRepositoryMock = mockk<MapboxTokenRepository>()

    private lateinit var sut: MapboxTokenSetupRequirement

    @BeforeEach
    fun setup() {
        sut = MapboxTokenSetupRequirement(tokenRepositoryMock)
    }

    @Test
    suspend fun `observeSatisfied emits true when a token is stored`() {
        // Prepare
        every { tokenRepositoryMock.observeToken() } returns flowOf("pk.token")

        // Act
        val satisfied = sut.observeSatisfied().first()

        // Assert
        assertTrue(satisfied)
    }

    @Test
    suspend fun `observeSatisfied emits false when no token is stored`() {
        // Prepare
        every { tokenRepositoryMock.observeToken() } returns flowOf(null)

        // Act
        val satisfied = sut.observeSatisfied().first()

        // Assert
        assertFalse(satisfied)
    }
}
