package de.mohit.locmock.feature.simulations.ui.compose

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.simulation.models.SimulationState
import de.mohit.locmock.core.simulation.services.SimulationService
import de.mohit.locmock.data.simulations.models.SimulationDefinition
import de.mohit.locmock.data.simulations.repositories.SimulationRepository
import de.mohit.locmock.feature.simulations.R
import de.mohit.locmock.feature.simulations.ui.SimulationListViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SimulationListRootTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val simulationRepositoryMock = mockk<SimulationRepository>()
    private val simulationServiceMock = mockk<SimulationService>()

    private val savedSimulations = MutableStateFlow<List<SimulationDefinition>>(emptyList())
    private val sessionState = MutableStateFlow<SimulationState>(SimulationState.Idle)

    private lateinit var viewModel: SimulationListViewModel

    @Before
    fun setup() {
        every { simulationRepositoryMock.observeSimulations() } returns savedSimulations
        every { simulationServiceMock.state } returns sessionState
        viewModel = SimulationListViewModel(
            simulationRepositoryMock,
            simulationServiceMock,
            CoroutineScope(Dispatchers.Main.immediate + SupervisorJob()),
        )
    }

    @Test
    fun shows_empty_state_without_saved_simulations() {
        // Prepare
        setContent()

        // Act
        val title = composeRule.onNodeWithText(string(R.string.simulations_empty_title))

        // Assert
        title.assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.simulations_empty_description)).assertIsDisplayed()
    }

    @Test
    fun deletes_simulation_only_after_confirmation() {
        // Prepare
        savedSimulations.value = listOf(COMMUTE)
        coEvery { simulationRepositoryMock.delete(1) } answers {
            savedSimulations.value = emptyList()
            Result.success(Unit)
        }
        setContent()
        composeRule.onNodeWithContentDescription(string(R.string.simulations_more_options, "Commute")).performClick()
        composeRule.onNodeWithText(string(R.string.simulations_delete)).performClick()
        composeRule.onNodeWithText(string(R.string.simulations_delete_title)).assertIsDisplayed()
        coVerify(exactly = 0) { simulationRepositoryMock.delete(any()) }

        // Act
        composeRule.onNodeWithText(string(R.string.simulations_delete)).performClick()

        // Assert
        composeRule.onNodeWithText(string(R.string.simulations_empty_title)).assertIsDisplayed()
        coVerify(exactly = 1) { simulationRepositoryMock.delete(1) }
    }

    @Test
    fun keeps_simulation_when_deleting_is_canceled() {
        // Prepare
        savedSimulations.value = listOf(COMMUTE)
        setContent()
        composeRule.onNodeWithContentDescription(string(R.string.simulations_more_options, "Commute")).performClick()
        composeRule.onNodeWithText(string(R.string.simulations_delete)).performClick()

        // Act
        composeRule.onNodeWithText(composeRule.activity.getString(de.mohit.locmock.core.ui.R.string.cancel)).performClick()

        // Assert
        composeRule.onNodeWithText(string(R.string.simulations_delete_title)).assertDoesNotExist()
        composeRule.onNodeWithText("Commute").assertIsDisplayed()
        coVerify(exactly = 0) { simulationRepositoryMock.delete(any()) }
    }

    @Test
    fun disables_deleting_the_starting_simulation() {
        // Prepare
        savedSimulations.value = listOf(COMMUTE)
        sessionState.value = SimulationState.Preparing(COMMUTE)
        setContent()

        // Act
        composeRule.onNodeWithContentDescription(string(R.string.simulations_more_options, "Commute")).performClick()

        // Assert
        composeRule.onNodeWithText(string(R.string.simulations_delete)).assertIsNotEnabled()
    }

    private fun setContent() {
        composeRule.setContent {
            SimulationListRoot(onOpenSimulation = {}, viewModel = viewModel)
        }
    }

    private fun string(resId: Int, vararg args: Any) = composeRule.activity.getString(resId, *args)

    private companion object {
        val COMMUTE = SimulationDefinition(
            id = 1,
            name = "Commute",
            source = GeoPoint(52.52, 13.405),
            target = GeoPoint(52.50, 13.45),
        )
    }
}
