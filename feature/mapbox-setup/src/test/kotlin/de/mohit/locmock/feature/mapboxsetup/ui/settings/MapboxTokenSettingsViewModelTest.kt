package de.mohit.locmock.feature.mapboxsetup.ui.settings

import de.mohit.locmock.data.mapboxtoken.models.MapboxTokenError
import de.mohit.locmock.data.mapboxtoken.repositories.MapboxTokenRepository
import de.mohit.locmock.feature.mapboxsetup.ui.models.TokenEntryError
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MapboxTokenSettingsViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val tokenRepositoryMock = mockk<MapboxTokenRepository>()

    private val scope = TestScope(dispatcher)
    private val storedToken = MutableStateFlow<String?>(STORED_TOKEN)

    private lateinit var sut: MapboxTokenSettingsViewModel

    companion object {
        private const val STORED_TOKEN = "pk.eyJ1IjoidGVzdCJ9.abcdefghij"
    }

    @BeforeEach
    fun setup() {
        every { tokenRepositoryMock.observeToken() } returns storedToken
        sut = MapboxTokenSettingsViewModel(tokenRepositoryMock, scope)
    }

    @Test
    fun `uiState shows the stored token in masked form`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }

        // Act
        val maskedToken = sut.uiState.value.maskedToken

        // Assert
        assertEquals("pk.eyJ1••••ghij", maskedToken)
    }

    @Test
    fun `uiState shows only the start of a short token`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }

        // Act
        storedToken.value = "pk.short"

        // Assert
        assertEquals("pk.••••", sut.uiState.value.maskedToken)
    }

    @Test
    fun `uiState shows no token after the token was removed elsewhere`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }

        // Act
        storedToken.value = null

        // Assert
        assertNull(sut.uiState.value.maskedToken)
    }

    @Test
    fun `uiState reports an unreadable token when the token cannot be read`() = runTest(dispatcher) {
        // Prepare
        every { tokenRepositoryMock.observeToken() } returns flow {
            throw MapboxTokenError.Storage(IOException("read failed"))
        }
        val sut = MapboxTokenSettingsViewModel(tokenRepositoryMock, scope)

        // Act
        backgroundScope.launch { sut.uiState.collect {} }

        // Assert
        assertTrue(sut.uiState.value.isTokenUnreadable)
        assertNull(sut.uiState.value.maskedToken)
    }

    @Test
    fun `onSubmitReplacement replaces the token and closes the dialog`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { tokenRepositoryMock.setToken("pk.new") } coAnswers {
            storedToken.value = "pk.newtoken.1234567890"
            Result.success(Unit)
        }
        sut.onReplaceClick()
        sut.onInputChange("pk.new")

        // Act
        sut.onSubmitReplacement()

        // Assert
        val state = sut.uiState.value
        assertEquals(MapboxTokenSettingsDialog.NONE, state.dialog)
        assertEquals("pk.newt••••7890", state.maskedToken)
        assertEquals("", state.replacement.input)
    }

    @Test
    fun `onSubmitReplacement keeps the dialog open and shows why the token was rejected`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { tokenRepositoryMock.setToken(any()) } returns Result.failure(MapboxTokenError.Invalid())
        sut.onReplaceClick()
        sut.onInputChange("pk.invalid")

        // Act
        sut.onSubmitReplacement()

        // Assert
        val state = sut.uiState.value
        assertEquals(MapboxTokenSettingsDialog.REPLACE, state.dialog)
        assertEquals(TokenEntryError.INVALID, state.replacement.error)
        assertFalse(state.replacement.isValidating)
        assertEquals("pk.eyJ1••••ghij", state.maskedToken)
    }

    @Test
    fun `onReplaceClick opens the replace dialog with an empty form`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { tokenRepositoryMock.setToken(any()) } returns Result.failure(MapboxTokenError.NotPublicToken())
        sut.onReplaceClick()
        sut.onInputChange("abc")
        sut.onSubmitReplacement()
        sut.onDismissDialog()

        // Act
        sut.onReplaceClick()

        // Assert
        val state = sut.uiState.value
        assertEquals(MapboxTokenSettingsDialog.REPLACE, state.dialog)
        assertEquals("", state.replacement.input)
        assertNull(state.replacement.error)
    }

    @Test
    fun `onDismissDialog keeps the dialog open while the new token is checked`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        val result = CompletableDeferred<Result<Unit>>()
        coEvery { tokenRepositoryMock.setToken(any()) } coAnswers { result.await() }
        sut.onReplaceClick()
        sut.onInputChange("pk.new")
        sut.onSubmitReplacement()

        // Act
        sut.onDismissDialog()

        // Assert
        assertEquals(MapboxTokenSettingsDialog.REPLACE, sut.uiState.value.dialog)
        result.complete(Result.success(Unit))
        assertEquals(MapboxTokenSettingsDialog.NONE, sut.uiState.value.dialog)
    }

    @Test
    fun `onConfirmRemove removes the token and closes the dialog`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { tokenRepositoryMock.removeToken() } coAnswers {
            storedToken.value = null
            Result.success(Unit)
        }
        sut.onRemoveClick()

        // Act
        sut.onConfirmRemove()

        // Assert
        val state = sut.uiState.value
        assertEquals(MapboxTokenSettingsDialog.NONE, state.dialog)
        assertNull(state.maskedToken)
        coVerify(exactly = 1) { tokenRepositoryMock.removeToken() }
    }

    @Test
    fun `onConfirmRemove keeps the dialog open and shows the storage error on failure`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { tokenRepositoryMock.removeToken() } returns Result.failure(MapboxTokenError.Storage(IOException("disk")))
        sut.onRemoveClick()

        // Act
        sut.onConfirmRemove()

        // Assert
        val state = sut.uiState.value
        assertEquals(MapboxTokenSettingsDialog.REMOVE, state.dialog)
        assertEquals(TokenEntryError.STORAGE, state.removeError)
        assertFalse(state.isRemoving)
    }

    @Test
    fun `onSubmitReplacement does not check a blank token`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        sut.onReplaceClick()
        sut.onInputChange("   ")

        // Act
        sut.onSubmitReplacement()

        // Assert
        coVerify(exactly = 0) { tokenRepositoryMock.setToken(any()) }
        assertFalse(sut.uiState.value.replacement.isValidating)
    }

    @Test
    fun `onConfirmRemove ignores further confirmations while the token is being removed`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        val result = CompletableDeferred<Result<Unit>>()
        coEvery { tokenRepositoryMock.removeToken() } coAnswers { result.await() }
        sut.onRemoveClick()
        sut.onConfirmRemove()

        // Act
        sut.onConfirmRemove()

        // Assert
        coVerify(exactly = 1) { tokenRepositoryMock.removeToken() }
        result.complete(Result.success(Unit))
    }

    @Test
    fun `onDismissDialog keeps the dialog open while the token is being removed`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        val result = CompletableDeferred<Result<Unit>>()
        coEvery { tokenRepositoryMock.removeToken() } coAnswers { result.await() }
        sut.onRemoveClick()
        sut.onConfirmRemove()

        // Act
        sut.onDismissDialog()

        // Assert
        assertEquals(MapboxTokenSettingsDialog.REMOVE, sut.uiState.value.dialog)
        result.complete(Result.success(Unit))
        assertEquals(MapboxTokenSettingsDialog.NONE, sut.uiState.value.dialog)
    }
}
