package de.mohit.locmock.feature.onboarding.ui

import de.mohit.locmock.data.setup.models.CommonPrerequisite
import de.mohit.locmock.data.setup.models.SetupState
import de.mohit.locmock.data.setup.repositories.SetupRepository
import io.mockk.coEvery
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

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val setupRepositoryMock = mockk<SetupRepository>()

    private val scope = TestScope(dispatcher)

    private lateinit var sut: OnboardingViewModel

    @BeforeEach
    fun setup() {
        sut = OnboardingViewModel(setupRepositoryMock, scope)
    }

    @Test
    fun `refresh shows the first missing common prerequisite`() {
        // Prepare
        givenSetupState(CommonPrerequisite.PRECISE_LOCATION, CommonPrerequisite.NOTIFICATIONS, CommonPrerequisite.MOCK_LOCATION_APP)

        // Act
        sut.refresh()

        // Assert
        assertEquals(CommonPrerequisite.PRECISE_LOCATION, sut.uiState.value.step)
        assertFalse(sut.uiState.value.isComplete)
    }

    @Test
    fun `granting the permission advances to the next missing step`() {
        // Prepare
        givenSetupState(CommonPrerequisite.PRECISE_LOCATION, CommonPrerequisite.MOCK_LOCATION_APP)
        sut.refresh()
        givenSetupState(CommonPrerequisite.MOCK_LOCATION_APP, developerOptionsEnabled = false)

        // Act
        sut.onPermissionResult(granted = true, canRequestAgain = false)

        // Assert
        val state = sut.uiState.value
        assertEquals(CommonPrerequisite.MOCK_LOCATION_APP, state.step)
        assertFalse(state.developerOptionsEnabled)
        assertFalse(state.isPermissionPermanentlyDenied)
    }

    @Test
    fun `a denial that cannot be requested again is shown as permanently denied`() {
        // Prepare
        givenSetupState(CommonPrerequisite.PRECISE_LOCATION)
        sut.refresh()

        // Act
        sut.onPermissionResult(granted = false, canRequestAgain = false)

        // Assert
        assertEquals(CommonPrerequisite.PRECISE_LOCATION, sut.uiState.value.step)
        assertTrue(sut.uiState.value.isPermissionPermanentlyDenied)
    }

    @Test
    fun `a denial that can be requested again is not shown as permanently denied`() {
        // Prepare
        givenSetupState(CommonPrerequisite.NOTIFICATIONS)
        sut.refresh()

        // Act
        sut.onPermissionResult(granted = false, canRequestAgain = true)

        // Assert
        assertFalse(sut.uiState.value.isPermissionPermanentlyDenied)
    }

    @Test
    fun `the permanent denial ends when the permission is granted in the system settings`() {
        // Prepare
        givenSetupState(CommonPrerequisite.PRECISE_LOCATION, CommonPrerequisite.NOTIFICATIONS)
        sut.refresh()
        sut.onPermissionResult(granted = false, canRequestAgain = false)
        givenSetupState(CommonPrerequisite.NOTIFICATIONS)

        // Act
        sut.refresh()

        // Assert
        assertEquals(CommonPrerequisite.NOTIFICATIONS, sut.uiState.value.step)
        assertFalse(sut.uiState.value.isPermissionPermanentlyDenied)
    }

    @Test
    fun `refresh after selecting the mock location app completes the onboarding`() {
        // Prepare
        givenSetupState(CommonPrerequisite.MOCK_LOCATION_APP)
        sut.refresh()
        givenSetupState()

        // Act
        sut.refresh()

        // Assert
        assertNull(sut.uiState.value.step)
        assertTrue(sut.uiState.value.isComplete)
    }

    @Test
    fun `refresh completes the onboarding although a provider requirement is missing`() {
        // Prepare
        coEvery { setupRepositoryMock.getSetupState() } returns SetupState(emptyList(), listOf("mapbox-token"), developerOptionsEnabled = true)

        // Act
        sut.refresh()

        // Assert
        assertTrue(sut.uiState.value.isComplete)
    }

    @Test
    fun `refresh shows only the result of the latest check`() {
        // Prepare
        val slowCheck = CompletableDeferred<SetupState>()
        coEvery { setupRepositoryMock.getSetupState() } coAnswers { slowCheck.await() }
        sut.refresh()
        givenSetupState(CommonPrerequisite.MOCK_LOCATION_APP)

        // Act
        sut.refresh()
        slowCheck.complete(setupState(CommonPrerequisite.PRECISE_LOCATION))

        // Assert
        assertEquals(CommonPrerequisite.MOCK_LOCATION_APP, sut.uiState.value.step)
    }

    private fun givenSetupState(vararg missing: CommonPrerequisite, developerOptionsEnabled: Boolean = true) {
        coEvery { setupRepositoryMock.getSetupState() } returns setupState(*missing, developerOptionsEnabled = developerOptionsEnabled)
    }

    private fun setupState(vararg missing: CommonPrerequisite, developerOptionsEnabled: Boolean = true) =
        SetupState(missing.toList(), emptyList(), developerOptionsEnabled)
}
