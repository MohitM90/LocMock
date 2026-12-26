package de.mohit.locmock.feature.mapboxsetup.ui.onboarding

import de.mohit.locmock.data.mapboxtoken.models.MapboxTokenError
import de.mohit.locmock.data.mapboxtoken.repositories.MapboxTokenRepository
import de.mohit.locmock.feature.mapboxsetup.ui.models.TokenEntryError
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MapboxTokenOnboardingViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val tokenRepositoryMock = mockk<MapboxTokenRepository>()

    private val scope = TestScope(dispatcher)

    private lateinit var sut: MapboxTokenOnboardingViewModel

    @BeforeEach
    fun setup() {
        sut = MapboxTokenOnboardingViewModel(tokenRepositoryMock, scope)
    }

    @Test
    fun `onSubmit stores the entered token and reports it as saved`() {
        // Prepare
        coEvery { tokenRepositoryMock.setToken("pk.valid") } returns Result.success(Unit)
        sut.onInputChange("pk.valid")

        // Act
        sut.onSubmit()

        // Assert
        val state = sut.uiState.value
        assertTrue(state.isTokenSaved)
        assertFalse(state.entry.isValidating)
        assertNull(state.entry.error)
        coVerify(exactly = 1) { tokenRepositoryMock.setToken("pk.valid") }
    }

    @Test
    fun `onSubmit shows the secret token error and does not report the token as saved`() {
        // Prepare
        coEvery { tokenRepositoryMock.setToken(any()) } returns Result.failure(MapboxTokenError.SecretToken())
        sut.onInputChange("sk.secret")

        // Act
        sut.onSubmit()

        // Assert
        val state = sut.uiState.value
        assertFalse(state.isTokenSaved)
        assertEquals(TokenEntryError.SECRET_TOKEN, state.entry.error)
        assertEquals("sk.secret", state.entry.input)
    }

    @Test
    fun `onSubmit shows the invalid error when Mapbox rejects the token`() {
        // Prepare
        coEvery { tokenRepositoryMock.setToken(any()) } returns Result.failure(MapboxTokenError.Invalid())
        sut.onInputChange("pk.revoked")

        // Act
        sut.onSubmit()

        // Assert
        assertEquals(TokenEntryError.INVALID, sut.uiState.value.entry.error)
    }

    @Test
    fun `onSubmit after a network error lets the user retry successfully`() {
        // Prepare
        coEvery { tokenRepositoryMock.setToken(any()) } returnsMany listOf(
            Result.failure(MapboxTokenError.Network(IOException("offline"))),
            Result.success(Unit),
        )
        sut.onInputChange("pk.valid")
        sut.onSubmit()
        val errorAfterFirstAttempt = sut.uiState.value.entry.error

        // Act
        sut.onSubmit()

        // Assert
        assertEquals(TokenEntryError.NETWORK, errorAfterFirstAttempt)
        assertNull(sut.uiState.value.entry.error)
        assertTrue(sut.uiState.value.isTokenSaved)
    }

    @Test
    fun `onInputChange clears the error of the previous attempt`() {
        // Prepare
        coEvery { tokenRepositoryMock.setToken(any()) } returns Result.failure(MapboxTokenError.NotPublicToken())
        sut.onInputChange("abc")
        sut.onSubmit()

        // Act
        sut.onInputChange("pk.")

        // Assert
        assertNull(sut.uiState.value.entry.error)
        assertEquals("pk.", sut.uiState.value.entry.input)
    }

    @Test
    fun `onSubmit does nothing while no text is entered`() {
        // Prepare
        sut.onInputChange("  ")

        // Act
        sut.onSubmit()

        // Assert
        coVerify(exactly = 0) { tokenRepositoryMock.setToken(any()) }
    }

    @Test
    fun `onSubmit shows the check in progress and ignores further submits until it completes`() {
        // Prepare
        val result = CompletableDeferred<Result<Unit>>()
        coEvery { tokenRepositoryMock.setToken(any()) } coAnswers { result.await() }
        sut.onInputChange("pk.valid")

        // Act
        sut.onSubmit()
        sut.onSubmit()
        val isValidatingWhilePending = sut.uiState.value.entry.isValidating
        result.complete(Result.success(Unit))

        // Assert
        assertTrue(isValidatingWhilePending)
        assertFalse(sut.uiState.value.entry.isValidating)
        coVerify(exactly = 1) { tokenRepositoryMock.setToken(any()) }
    }
}
