package de.mohit.locmock.feature.mapboxsetup.ui.compose.onboarding

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.mohit.locmock.data.mapboxtoken.models.MapboxTokenError
import de.mohit.locmock.data.mapboxtoken.repositories.MapboxTokenRepository
import de.mohit.locmock.feature.mapboxsetup.R
import de.mohit.locmock.feature.mapboxsetup.ui.compose.components.TOKEN_INPUT_TEST_TAG
import de.mohit.locmock.feature.mapboxsetup.ui.onboarding.MapboxTokenOnboardingViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@RunWith(AndroidJUnit4::class)
class MapboxTokenOnboardingRootTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val tokenRepositoryMock = mockk<MapboxTokenRepository>()

    private var tokenSavedCalls = 0

    private lateinit var viewModel: MapboxTokenOnboardingViewModel

    @Before
    fun setup() {
        viewModel = MapboxTokenOnboardingViewModel(tokenRepositoryMock, CoroutineScope(Dispatchers.Main.immediate + SupervisorJob()))
    }

    @Test
    fun shows_link_to_mapbox_account_and_disables_save_without_input() {
        // Prepare
        setContent()

        // Act
        val link = composeRule.onNodeWithText(string(R.string.mapbox_token_open_account))

        // Assert
        link.assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.mapbox_token_save)).assertIsNotEnabled()
    }

    @Test
    fun rejects_secret_token_with_explanation() {
        // Prepare
        coEvery { tokenRepositoryMock.setToken("sk.secret") } returns Result.failure(MapboxTokenError.SecretToken())
        setContent()
        composeRule.onNodeWithTag(TOKEN_INPUT_TEST_TAG).performTextInput("sk.secret")

        // Act
        composeRule.onNodeWithText(string(R.string.mapbox_token_save)).performClick()

        // Assert
        composeRule.onNodeWithText(string(R.string.mapbox_token_error_secret)).assertIsDisplayed()
        assertEquals(0, tokenSavedCalls)
    }

    @Test
    fun saves_valid_token_and_completes_onboarding_after_network_error() {
        // Prepare
        coEvery { tokenRepositoryMock.setToken("pk.valid") } returnsMany listOf(
            Result.failure(MapboxTokenError.Network(IOException("offline"))),
            Result.success(Unit),
        )
        setContent()
        composeRule.onNodeWithTag(TOKEN_INPUT_TEST_TAG).performTextInput("pk.valid")
        composeRule.onNodeWithText(string(R.string.mapbox_token_save)).performClick()
        composeRule.onNodeWithText(string(R.string.mapbox_token_error_network)).assertIsDisplayed()

        // Act
        composeRule.onNodeWithText(string(R.string.mapbox_token_save)).performClick()

        // Assert
        composeRule.waitForIdle()
        assertEquals(1, tokenSavedCalls)
        coVerify(exactly = 2) { tokenRepositoryMock.setToken("pk.valid") }
    }

    private fun setContent() {
        composeRule.setContent {
            MapboxTokenOnboardingRoot(onTokenSaved = { tokenSavedCalls++ }, viewModel = viewModel)
        }
    }

    private fun string(resId: Int) = composeRule.activity.getString(resId)
}
