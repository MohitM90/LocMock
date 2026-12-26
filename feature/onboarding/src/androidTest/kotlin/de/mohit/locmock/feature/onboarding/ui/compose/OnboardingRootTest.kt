package de.mohit.locmock.feature.onboarding.ui.compose

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.mohit.locmock.data.setup.models.CommonPrerequisite
import de.mohit.locmock.data.setup.models.SetupState
import de.mohit.locmock.data.setup.repositories.SetupRepository
import de.mohit.locmock.feature.onboarding.R
import de.mohit.locmock.feature.onboarding.ui.OnboardingViewModel
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OnboardingRootTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val setupRepositoryMock = mockk<SetupRepository>()

    private var setupState = SetupState(emptyList(), emptyList(), developerOptionsEnabled = true)

    private var completeCalls = 0

    private lateinit var viewModel: OnboardingViewModel

    @Before
    fun setup() {
        coEvery { setupRepositoryMock.getSetupState() } answers { setupState }
        viewModel = OnboardingViewModel(setupRepositoryMock, CoroutineScope(Dispatchers.Main.immediate + SupervisorJob()))
    }

    @Test
    fun progresses_through_the_missing_steps_and_completes() {
        // Prepare
        givenMissing(
            CommonPrerequisite.PRECISE_LOCATION,
            CommonPrerequisite.NOTIFICATIONS,
            CommonPrerequisite.MOCK_LOCATION_APP,
            developerOptionsEnabled = false,
        )
        setContent()
        composeRule.onNodeWithText(string(R.string.onboarding_location_description)).performScrollTo().assertIsDisplayed()

        // Act
        givenMissing(CommonPrerequisite.NOTIFICATIONS, CommonPrerequisite.MOCK_LOCATION_APP, developerOptionsEnabled = false)
        composeRule.runOnIdle { viewModel.onPermissionResult(granted = true, canRequestAgain = false) }

        // Assert
        composeRule.onNodeWithText(string(R.string.onboarding_notifications_description)).performScrollTo().assertIsDisplayed()

        // Act
        givenMissing(CommonPrerequisite.MOCK_LOCATION_APP, developerOptionsEnabled = false)
        composeRule.runOnIdle { viewModel.onPermissionResult(granted = true, canRequestAgain = false) }

        // Assert
        composeRule.onNodeWithText(string(R.string.onboarding_developer_options_disabled)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.onboarding_open_device_info)).assertIsDisplayed()
        // Android 17 and later always report the developer options as disabled, so they can still be opened.
        composeRule.onNodeWithText(string(R.string.onboarding_mock_location_open_developer_options)).assertIsDisplayed()

        // Act
        givenMissing(CommonPrerequisite.MOCK_LOCATION_APP, developerOptionsEnabled = true)
        composeRule.runOnIdle { viewModel.refresh() }

        // Assert
        composeRule.onNodeWithText(string(R.string.onboarding_mock_location_instructions)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.onboarding_mock_location_open_developer_options)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.onboarding_developer_options_disabled)).assertDoesNotExist()
        assertEquals(0, completeCalls)

        // Act
        givenMissing(developerOptionsEnabled = true)
        composeRule.runOnIdle { viewModel.refresh() }

        // Assert
        composeRule.waitForIdle()
        assertEquals(1, completeCalls)
    }

    @Test
    fun offers_app_settings_when_location_is_permanently_denied() {
        // Prepare
        givenMissing(CommonPrerequisite.PRECISE_LOCATION, developerOptionsEnabled = true)
        setContent()

        // Act
        composeRule.runOnIdle { viewModel.onPermissionResult(granted = false, canRequestAgain = false) }

        // Assert
        composeRule.onNodeWithText(string(R.string.onboarding_location_denied)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.onboarding_open_app_settings)).assertIsDisplayed()
    }

    @Test
    fun skips_steps_that_are_already_met() {
        // Prepare
        givenMissing(CommonPrerequisite.MOCK_LOCATION_APP, developerOptionsEnabled = true)

        // Act
        setContent()

        // Assert
        composeRule.onNodeWithText(string(R.string.onboarding_mock_location_instructions)).performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.onboarding_location_description)).assertDoesNotExist()
    }

    private fun givenMissing(vararg missing: CommonPrerequisite, developerOptionsEnabled: Boolean) {
        setupState = SetupState(missing.toList(), emptyList(), developerOptionsEnabled)
    }

    private fun setContent() {
        composeRule.setContent {
            OnboardingRoot(onCommonSetupComplete = { completeCalls++ }, viewModel = viewModel)
        }
    }

    private fun string(resId: Int) = composeRule.activity.getString(resId)
}
