package de.mohit.locmock.app.shell.ui

import androidx.navigation3.runtime.NavKey
import de.mohit.locmock.app.shell.providers.ProviderInitializer
import de.mohit.locmock.app.shell.providers.ProviderOnboarding
import de.mohit.locmock.data.setup.models.CommonPrerequisite
import de.mohit.locmock.data.setup.models.SetupState
import de.mohit.locmock.data.setup.repositories.SetupRepository
import de.mohit.locmock.feature.onboarding.navigation.CommonOnboardingKey
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val initializerMock = mockk<ProviderInitializer>()
    private val providerOnboardingMock = mockk<ProviderOnboarding>()
    private val setupRepositoryMock = mockk<SetupRepository>()

    private val scope = TestScope(dispatcher)

    private lateinit var sut: MainViewModel

    @BeforeEach
    fun setup() {
        coEvery { initializerMock.initialize() } returns Result.success(Unit)
        every { providerOnboardingMock.firstStep } returns ProviderStepKey
    }

    @Test
    fun `a failed initializer shows an error without checking the setup`() {
        // Prepare
        coEvery { initializerMock.initialize() } returns Result.failure(IOException("read failed"))

        // Act
        createSut()

        // Assert
        assertEquals(MainUiState.Failed, sut.uiState.value)
        verify(exactly = 0) { setupRepositoryMock.observeSetupState() }
    }

    @Test
    fun `a missing common prerequisite requires the common onboarding`() {
        // Prepare
        every { setupRepositoryMock.observeSetupState() } returns flowOf(setupState(listOf(CommonPrerequisite.NOTIFICATIONS), listOf("token")))

        // Act
        createSut()

        // Assert
        assertEquals(MainUiState.Ready(CommonOnboardingKey), sut.uiState.value)
    }

    @Test
    fun `a missing provider requirement requires the provider onboarding`() {
        // Prepare
        every { setupRepositoryMock.observeSetupState() } returns flowOf(setupState(emptyList(), listOf("token")))

        // Act
        createSut()

        // Assert
        assertEquals(MainUiState.Ready(ProviderStepKey), sut.uiState.value)
    }

    @Test
    fun `a complete setup requires no onboarding`() {
        // Prepare
        every { setupRepositoryMock.observeSetupState() } returns flowOf(setupState(emptyList(), emptyList()))

        // Act
        createSut()

        // Assert
        assertEquals(MainUiState.Ready(null), sut.uiState.value)
    }

    @Test
    fun `a provider requirement that is no longer satisfied requires the provider onboarding again`() {
        // Prepare
        val setupStates = MutableStateFlow(setupState(emptyList(), emptyList()))
        every { setupRepositoryMock.observeSetupState() } returns setupStates
        createSut()

        // Act
        setupStates.value = setupState(emptyList(), listOf("token"))

        // Assert
        assertEquals(MainUiState.Ready(ProviderStepKey), sut.uiState.value)
    }

    @Test
    fun `refreshSetup checks the setup again`() {
        // Prepare
        every { setupRepositoryMock.observeSetupState() } returnsMany listOf(
            flowOf(setupState(emptyList(), emptyList())),
            flowOf(setupState(listOf(CommonPrerequisite.MOCK_LOCATION_APP), emptyList())),
        )
        createSut()

        // Act
        sut.refreshSetup()

        // Assert
        assertEquals(MainUiState.Ready(CommonOnboardingKey), sut.uiState.value)
        verify(exactly = 2) { setupRepositoryMock.observeSetupState() }
    }

    @Test
    fun `a failed setup check shows an error`() {
        // Prepare
        every { setupRepositoryMock.observeSetupState() } returns flow { throw IOException("read failed") }

        // Act
        createSut()

        // Assert
        assertEquals(MainUiState.Failed, sut.uiState.value)
    }

    @Test
    fun `retry prepares the provider again and opens the app once it succeeds`() {
        // Prepare
        coEvery { initializerMock.initialize() } returnsMany listOf(Result.failure(IOException("read failed")), Result.success(Unit))
        every { setupRepositoryMock.observeSetupState() } returns flowOf(setupState(emptyList(), emptyList()))
        createSut()

        // Act
        sut.retry()

        // Assert
        assertEquals(MainUiState.Ready(null), sut.uiState.value)
        coVerify(exactly = 2) { initializerMock.initialize() }
    }

    @Test
    fun `a provider without onboarding requires no onboarding for a missing provider requirement`() {
        // Prepare
        every { providerOnboardingMock.firstStep } returns null
        every { setupRepositoryMock.observeSetupState() } returns flowOf(setupState(emptyList(), listOf("token")))

        // Act
        createSut()

        // Assert
        assertEquals(MainUiState.Ready(null), sut.uiState.value)
    }

    private fun createSut() {
        sut = MainViewModel(setOf(initializerMock), providerOnboardingMock, setupRepositoryMock, scope)
    }

    private fun setupState(missingCommon: List<CommonPrerequisite>, missingProvider: List<String>) =
        SetupState(missingCommon, missingProvider, developerOptionsEnabled = true)

    private data object ProviderStepKey : NavKey
}
