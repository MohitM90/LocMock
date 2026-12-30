package de.mohit.locmock.feature.editor.ui.compose

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.map.api.models.MapContentState
import de.mohit.locmock.core.map.api.models.MapMarker
import de.mohit.locmock.core.map.api.ui.MapContent
import de.mohit.locmock.core.simulation.models.SimulationState
import de.mohit.locmock.core.simulation.services.SimulationService
import de.mohit.locmock.data.mocklocation.models.DeviceLocationError
import de.mohit.locmock.data.mocklocation.repositories.DeviceLocationRepository
import de.mohit.locmock.data.routing.api.repositories.RoutingRepository
import de.mohit.locmock.data.simulations.repositories.SimulationRepository
import de.mohit.locmock.feature.editor.R
import de.mohit.locmock.feature.editor.ui.EditorViewModel
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EditorRootTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val simulationRepositoryMock = mockk<SimulationRepository>()
    private val routingRepositoryMock = mockk<RoutingRepository>()
    private val simulationServiceMock = mockk<SimulationService>()
    private val deviceLocationRepositoryMock = mockk<DeviceLocationRepository>()

    private val sessionState = MutableStateFlow<SimulationState>(SimulationState.Idle)
    private var backCount = 0

    private lateinit var viewModel: EditorViewModel

    @Before
    fun setup() {
        every { simulationServiceMock.state } returns sessionState
        every { routingRepositoryMock.maxPoints } returns 25
        coEvery { deviceLocationRepositoryMock.currentLocation() } returns Result.failure(DeviceLocationError.Unavailable())
        viewModel = EditorViewModel(
            null,
            simulationRepositoryMock,
            routingRepositoryMock,
            simulationServiceMock,
            deviceLocationRepositoryMock,
            CoroutineScope(Dispatchers.Main.immediate + SupervisorJob()),
        )
    }

    @Test
    fun leaves_without_asking_when_nothing_was_placed() {
        // Prepare
        setContent()

        // Act
        composeRule.onNodeWithContentDescription(string(R.string.editor_back)).performClick()

        // Assert
        composeRule.waitForIdle()
        assertEquals(1, backCount)
    }

    @Test
    fun asks_before_discarding_unsaved_changes() {
        // Prepare
        setContent()
        composeRule.onNodeWithText(LONG_PRESS).performClick()
        composeRule.onNodeWithText(string(R.string.editor_hint_remove)).assertIsDisplayed()

        // Act
        composeRule.runOnUiThread { composeRule.activity.onBackPressedDispatcher.onBackPressed() }

        // Assert
        composeRule.onNodeWithText(string(R.string.editor_leave_title)).assertIsDisplayed()
        assertEquals(0, backCount)
        composeRule.onNodeWithText(string(R.string.editor_leave_discard)).performClick()
        composeRule.waitForIdle()
        assertEquals(1, backCount)
    }

    @Test
    fun shows_the_panel_beside_the_map_in_landscape() {
        // Prepare
        setContent(Modifier.size(width = 800.dp, height = 380.dp))

        // Act
        composeRule.onNodeWithText(LONG_PRESS).performClick()

        // Assert
        val startButton = composeRule.onNodeWithText(string(R.string.editor_start)).assertIsDisplayed().getUnclippedBoundsInRoot()
        val map = composeRule.onNodeWithText(LONG_PRESS).getUnclippedBoundsInRoot()
        assertTrue(startButton.right < 600.dp)
        assertTrue(map.left >= startButton.right)
    }

    private fun setContent(modifier: Modifier = Modifier) {
        composeRule.setContent {
            Box(modifier = modifier) {
                EditorRoot(
                    simulationId = null,
                    mapContent = FakeMapContent,
                    onBack = { backCount++ },
                    onOpenTokenSettings = {},
                    viewModel = viewModel,
                )
            }
        }
    }

    private fun string(resId: Int): String = composeRule.activity.getString(resId)

    /** Places a point with a button instead of a long press on a real map. */
    private object FakeMapContent : MapContent {
        @Composable
        override fun Map(
            state: MapContentState,
            onLongPress: (GeoPoint) -> Unit,
            onMarkerClick: (MapMarker) -> Unit,
            onCameraMove: () -> Unit,
            contentPadding: PaddingValues,
            ornamentPadding: PaddingValues,
            modifier: Modifier,
        ) {
            Box(modifier = modifier.padding(contentPadding)) {
                Button(onClick = { onLongPress(GeoPoint(52.52, 13.405)) }) { Text(LONG_PRESS) }
            }
        }
    }

    private companion object {
        const val LONG_PRESS = "long press"
    }
}
