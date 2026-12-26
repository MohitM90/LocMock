package de.mohit.locmock.feature.simulations.ui

import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.simulation.models.SimulationFailure
import de.mohit.locmock.core.simulation.models.SimulationFrame
import de.mohit.locmock.core.simulation.models.SimulationPhase
import de.mohit.locmock.core.simulation.models.SimulationState
import de.mohit.locmock.core.simulation.services.SimulationService
import de.mohit.locmock.data.routing.api.models.RoutingError
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.data.simulations.models.SimulationDefinition
import de.mohit.locmock.data.simulations.models.SimulationError
import de.mohit.locmock.data.simulations.models.SpeedMultiplier
import de.mohit.locmock.data.simulations.repositories.SimulationRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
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
class SimulationListViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val simulationRepositoryMock = mockk<SimulationRepository>()
    private val simulationServiceMock = mockk<SimulationService>()

    private val scope = TestScope(dispatcher)
    private val savedSimulations = MutableStateFlow(listOf(COMMUTE, PARK_WALK, OFFICE))
    private val sessionState = MutableStateFlow<SimulationState>(SimulationState.Idle)

    private lateinit var sut: SimulationListViewModel

    companion object {
        private val COMMUTE = SimulationDefinition(
            id = 1,
            name = "Commute",
            source = GeoPoint(52.52, 13.405),
            target = GeoPoint(52.50, 13.45),
        )
        private val PARK_WALK = SimulationDefinition(
            id = 2,
            name = "Park walk",
            source = GeoPoint(52.51, 13.36),
            target = GeoPoint(52.515, 13.35),
            travelMode = TravelMode.WALKING,
        )
        private val OFFICE = SimulationDefinition(id = 3, name = "Office", source = GeoPoint(52.53, 13.38))
        private val FRAME = SimulationFrame(
            position = GeoPoint(52.52, 13.405),
            speedMetersPerSecond = 10.0,
            bearingDegrees = 90.0,
            phase = SimulationPhase.RUNNING,
            multiplier = SpeedMultiplier.DEFAULT,
        )
    }

    @BeforeEach
    fun setup() {
        every { simulationRepositoryMock.observeSimulations() } returns savedSimulations
        every { simulationServiceMock.state } returns sessionState
        every { simulationServiceMock.start(any()) } answers {
            sessionState.value = SimulationState.Preparing(firstArg())
        }
        every { simulationServiceMock.stop() } answers { sessionState.value = SimulationState.Idle }
        sut = SimulationListViewModel(simulationRepositoryMock, simulationServiceMock, scope)
    }

    @Test
    fun `uiState lists the saved simulations in the order of the repository`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }

        // Act
        val state = sut.uiState.value

        // Assert
        assertFalse(state.isLoading)
        assertEquals(listOf(1L, 2L, 3L), state.items.map { it.id })
        assertEquals(
            SimulationListItem(2, "Park walk", TravelMode.WALKING, isStaticLocation = false),
            state.items[1],
        )
        assertTrue(state.items[2].isStaticLocation)
    }

    @Test
    fun `uiState shows an empty list when no simulations are saved`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }

        // Act
        savedSimulations.value = emptyList()

        // Assert
        val state = sut.uiState.value
        assertTrue(state.items.isEmpty())
        assertFalse(state.isLoading)
        assertFalse(state.isLoadFailed)
    }

    @Test
    fun `uiState reports a failed load when the saved simulations cannot be read`() = runTest(dispatcher) {
        // Prepare
        every { simulationRepositoryMock.observeSimulations() } returns flow { throw IOException("disk") }
        val sut = SimulationListViewModel(simulationRepositoryMock, simulationServiceMock, scope)

        // Act
        backgroundScope.launch { sut.uiState.collect {} }

        // Assert
        assertTrue(sut.uiState.value.isLoadFailed)
        assertTrue(sut.uiState.value.items.isEmpty())
    }

    @Test
    fun `uiState marks the running simulation`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }

        // Act
        sessionState.value = SimulationState.Active(PARK_WALK, FRAME)

        // Assert
        assertEquals(
            listOf(SimulationRunState.IDLE, SimulationRunState.RUNNING, SimulationRunState.IDLE),
            sut.uiState.value.items.map { it.runState },
        )
    }

    @Test
    fun `uiState marks no simulation when an unsaved simulation is running`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }

        // Act
        sessionState.value = SimulationState.Active(COMMUTE.copy(id = null), FRAME)

        // Assert
        assertTrue(sut.uiState.value.items.all { it.runState == SimulationRunState.IDLE })
    }

    @Test
    fun `onStartClick starts the saved simulation and marks it as starting`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.findById(1) } returns COMMUTE

        // Act
        sut.onStartClick(1)

        // Assert
        verify(exactly = 1) { simulationServiceMock.start(COMMUTE) }
        assertEquals(SimulationRunState.STARTING, sut.uiState.value.items.first().runState)
        assertNull(sut.uiState.value.message)
    }

    @Test
    fun `onStartClick marks the simulation as starting while it is read`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        val read = CompletableDeferred<SimulationDefinition?>()
        coEvery { simulationRepositoryMock.findById(2) } coAnswers { read.await() }

        // Act
        sut.onStartClick(2)

        // Assert
        assertEquals(SimulationRunState.STARTING, sut.uiState.value.items[1].runState)
        verify(exactly = 0) { simulationServiceMock.start(any()) }
    }

    @Test
    fun `onStartClick marks only the latest of two pending starts as starting`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.findById(any()) } coAnswers { CompletableDeferred<SimulationDefinition?>().await() }
        sut.onStartClick(1)

        // Act
        sut.onStartClick(2)

        // Assert
        assertEquals(
            listOf(SimulationRunState.IDLE, SimulationRunState.STARTING, SimulationRunState.IDLE),
            sut.uiState.value.items.map { it.runState },
        )
    }

    @Test
    fun `onStartClick shows the simulation as idle when it cannot be read`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        val read = CompletableDeferred<SimulationDefinition?>()
        coEvery { simulationRepositoryMock.findById(2) } coAnswers { read.await() }
        sut.onStartClick(2)

        // Act
        read.complete(null)

        // Assert
        assertTrue(sut.uiState.value.items.all { it.runState == SimulationRunState.IDLE })
    }

    @Test
    fun `onStopClick cancels a start whose simulation is still read`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        val read = CompletableDeferred<SimulationDefinition?>()
        coEvery { simulationRepositoryMock.findById(2) } coAnswers { read.await() }
        sut.onStartClick(2)

        // Act
        sut.onStopClick()
        read.complete(PARK_WALK)

        // Assert
        assertTrue(sut.uiState.value.items.all { it.runState == SimulationRunState.IDLE })
        verify(exactly = 0) { simulationServiceMock.start(any()) }
    }

    @Test
    fun `onStartClick shows no message once the simulation runs`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.findById(3) } returns OFFICE
        sut.onStartClick(3)

        // Act
        sessionState.value = SimulationState.Active(OFFICE, FRAME)

        // Assert
        assertEquals(SimulationRunState.RUNNING, sut.uiState.value.items[2].runState)
        assertNull(sut.uiState.value.message)
    }

    @Test
    fun `onStartClick shows the reason when the route cannot be computed`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.findById(1) } returns COMMUTE
        sut.onStartClick(1)

        // Act
        sessionState.value = SimulationState.Failed(COMMUTE, SimulationFailure.RoutingFailed(RoutingError.NoRoute()))

        // Assert
        assertEquals(SimulationListMessage.NO_ROUTE, sut.uiState.value.message)
        assertTrue(sut.uiState.value.items.all { it.runState == SimulationRunState.IDLE })
    }

    @Test
    fun `onStartClick maps each start failure to its message`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.findById(1) } returns COMMUTE
        val expected = mapOf(
            SimulationFailure.RoutingFailed(RoutingError.Network()) to SimulationListMessage.ROUTING_NETWORK,
            SimulationFailure.RoutingFailed(RoutingError.Unauthorized()) to SimulationListMessage.ROUTING_UNAUTHORIZED,
            SimulationFailure.RoutingFailed(RoutingError.Provider("boom")) to SimulationListMessage.ROUTING_FAILED,
            SimulationFailure.MockPermissionMissing() to SimulationListMessage.MOCK_PERMISSION_MISSING,
            SimulationFailure.MockLocationFailed(IllegalStateException("x")) to SimulationListMessage.START_FAILED,
        )

        // Act
        val actual = expected.keys.associateWith { failure ->
            sut.onStartClick(1)
            sessionState.value = SimulationState.Failed(COMMUTE, failure)
            sut.uiState.value.message.also { sut.onMessageShown() }
        }

        // Assert
        assertEquals(expected, actual)
    }

    @Test
    fun `onStartClick shows the failure of a repeated start that loaded an equal copy`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.findById(1) } returnsMany listOf(COMMUTE, COMMUTE.copy())
        sut.onStartClick(1)
        sut.onStartClick(1)

        // Act
        sessionState.value = SimulationState.Failed(COMMUTE, SimulationFailure.RoutingFailed(RoutingError.NoRoute()))

        // Assert
        assertEquals(SimulationListMessage.NO_ROUTE, sut.uiState.value.message)
    }

    @Test
    fun `onStartClick shows no message when another simulation replaces the starting one`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.findById(1) } returns COMMUTE
        sut.onStartClick(1)

        // Act
        sessionState.value = SimulationState.Preparing(PARK_WALK)
        sessionState.value = SimulationState.Failed(COMMUTE, SimulationFailure.RoutingFailed(RoutingError.NoRoute()))

        // Assert
        assertNull(sut.uiState.value.message)
    }

    @Test
    fun `onStartClick shows that the simulation no longer exists`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.findById(9) } returns null

        // Act
        sut.onStartClick(9)

        // Assert
        assertEquals(SimulationListMessage.NOT_FOUND, sut.uiState.value.message)
        verify(exactly = 0) { simulationServiceMock.start(any()) }
    }

    @Test
    fun `onStartClick shows a read error when the simulation cannot be read`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.findById(1) } throws IOException("disk")

        // Act
        sut.onStartClick(1)

        // Assert
        assertEquals(SimulationListMessage.READ_FAILED, sut.uiState.value.message)
        verify(exactly = 0) { simulationServiceMock.start(any()) }
    }

    @Test
    fun `onStopClick stops the running simulation`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        sessionState.value = SimulationState.Active(COMMUTE, FRAME)

        // Act
        sut.onStopClick()

        // Assert
        verify(exactly = 1) { simulationServiceMock.stop() }
        assertTrue(sut.uiState.value.items.all { it.runState == SimulationRunState.IDLE })
    }

    @Test
    fun `onMessageShown clears the message`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.findById(9) } returns null
        sut.onStartClick(9)

        // Act
        sut.onMessageShown()

        // Assert
        assertNull(sut.uiState.value.message)
    }

    @Test
    fun `onRenameClick opens the rename dialog with the current name`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }

        // Act
        sut.onRenameClick(sut.uiState.value.items.first())

        // Assert
        assertEquals(SimulationListDialog.Rename(simulationId = 1, input = "Commute"), sut.uiState.value.dialog)
    }

    @Test
    fun `onConfirmRename saves the new name and closes the dialog`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.rename(1, "Way home") } returns Result.success(Unit)
        sut.onRenameClick(sut.uiState.value.items.first())
        sut.onRenameInputChange("Way home")

        // Act
        sut.onConfirmRename()

        // Assert
        coVerify(exactly = 1) { simulationRepositoryMock.rename(1, "Way home") }
        assertNull(sut.uiState.value.dialog)
    }

    @Test
    fun `onConfirmRename keeps the dialog open and shows a duplicate name`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.rename(1, "office") } returns Result.failure(SimulationError.DuplicateName("office"))
        sut.onRenameClick(sut.uiState.value.items.first())
        sut.onRenameInputChange("office")

        // Act
        sut.onConfirmRename()

        // Assert
        assertEquals(
            SimulationListDialog.Rename(simulationId = 1, input = "office", error = SimulationNameError.DUPLICATE),
            sut.uiState.value.dialog,
        )
    }

    @Test
    fun `onConfirmRename keeps the dialog open and shows a blank name`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.rename(1, " ") } returns Result.failure(SimulationError.BlankName())
        sut.onRenameClick(sut.uiState.value.items.first())
        sut.onRenameInputChange(" ")

        // Act
        sut.onConfirmRename()

        // Assert
        assertEquals(SimulationNameError.BLANK, (sut.uiState.value.dialog as SimulationListDialog.Rename).error)
    }

    @Test
    fun `onConfirmRename shows a storage error in the dialog`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.rename(1, "New") } returns Result.failure(IOException("disk"))
        sut.onRenameClick(sut.uiState.value.items.first())
        sut.onRenameInputChange("New")

        // Act
        sut.onConfirmRename()

        // Assert
        val dialog = sut.uiState.value.dialog as SimulationListDialog.Rename
        assertEquals(SimulationNameError.STORAGE, dialog.error)
        assertFalse(dialog.isSaving)
    }

    @Test
    fun `onConfirmRename closes the dialog when the simulation no longer exists`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.rename(1, "New") } returns Result.failure(SimulationError.NotFound(1))
        sut.onRenameClick(sut.uiState.value.items.first())
        sut.onRenameInputChange("New")

        // Act
        sut.onConfirmRename()

        // Assert
        assertNull(sut.uiState.value.dialog)
        assertEquals(SimulationListMessage.NOT_FOUND, sut.uiState.value.message)
    }

    @Test
    fun `onRenameInputChange clears the error of the previous attempt`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.rename(1, "") } returns Result.failure(SimulationError.BlankName())
        sut.onRenameClick(sut.uiState.value.items.first())
        sut.onRenameInputChange("")
        sut.onConfirmRename()

        // Act
        sut.onRenameInputChange("A")

        // Assert
        assertNull((sut.uiState.value.dialog as SimulationListDialog.Rename).error)
    }

    @Test
    fun `onDismissDialog keeps the rename dialog open while the name is saved`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        val result = CompletableDeferred<Result<Unit>>()
        coEvery { simulationRepositoryMock.rename(1, "New") } coAnswers { result.await() }
        sut.onRenameClick(sut.uiState.value.items.first())
        sut.onRenameInputChange("New")
        sut.onConfirmRename()

        // Act
        sut.onDismissDialog()
        sut.onConfirmRename()

        // Assert
        assertTrue((sut.uiState.value.dialog as SimulationListDialog.Rename).isSaving)
        coVerify(exactly = 1) { simulationRepositoryMock.rename(any(), any()) }
        result.complete(Result.success(Unit))
        assertNull(sut.uiState.value.dialog)
    }

    @Test
    fun `onDuplicateClick saves a copy of the simulation`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.duplicate(1) } returns Result.success(COMMUTE.copy(id = 4, name = "Commute (Copy)"))

        // Act
        sut.onDuplicateClick(1)

        // Assert
        coVerify(exactly = 1) { simulationRepositoryMock.duplicate(1) }
        assertNull(sut.uiState.value.message)
    }

    @Test
    fun `onDuplicateClick shows an error when the copy cannot be saved`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.duplicate(1) } returns Result.failure(IOException("disk"))

        // Act
        sut.onDuplicateClick(1)

        // Assert
        assertEquals(SimulationListMessage.STORAGE, sut.uiState.value.message)
    }

    @Test
    fun `onDuplicateClick shows that the simulation no longer exists`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.duplicate(1) } returns Result.failure(SimulationError.NotFound(1))

        // Act
        sut.onDuplicateClick(1)

        // Assert
        assertEquals(SimulationListMessage.NOT_FOUND, sut.uiState.value.message)
    }

    @Test
    fun `onDeleteClick asks for confirmation without deleting`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }

        // Act
        sut.onDeleteClick(sut.uiState.value.items[1])

        // Assert
        assertEquals(SimulationListDialog.Delete(simulationId = 2, name = "Park walk"), sut.uiState.value.dialog)
        coVerify(exactly = 0) { simulationRepositoryMock.delete(any()) }
    }

    @Test
    fun `onDismissDialog cancels deleting`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        sut.onDeleteClick(sut.uiState.value.items[1])

        // Act
        sut.onDismissDialog()

        // Assert
        assertNull(sut.uiState.value.dialog)
        coVerify(exactly = 0) { simulationRepositoryMock.delete(any()) }
    }

    @Test
    fun `onConfirmDelete deletes the simulation and closes the dialog`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.delete(2) } coAnswers {
            savedSimulations.value = listOf(COMMUTE, OFFICE)
            Result.success(Unit)
        }
        sut.onDeleteClick(sut.uiState.value.items[1])

        // Act
        sut.onConfirmDelete()

        // Assert
        assertNull(sut.uiState.value.dialog)
        assertEquals(listOf(1L, 3L), sut.uiState.value.items.map { it.id })
    }

    @Test
    fun `onDeleteClick refuses to delete the starting simulation`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        sessionState.value = SimulationState.Preparing(PARK_WALK)

        // Act
        sut.onDeleteClick(sut.uiState.value.items[1])

        // Assert
        assertNull(sut.uiState.value.dialog)
        assertEquals(SimulationListMessage.DELETE_RUNNING, sut.uiState.value.message)
    }

    @Test
    fun `onConfirmDelete keeps a simulation that was started while the dialog was open`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        sut.onDeleteClick(sut.uiState.value.items[1])
        sessionState.value = SimulationState.Active(PARK_WALK, FRAME)

        // Act
        sut.onConfirmDelete()

        // Assert
        assertNull(sut.uiState.value.dialog)
        assertEquals(SimulationListMessage.DELETE_RUNNING, sut.uiState.value.message)
        coVerify(exactly = 0) { simulationRepositoryMock.delete(any()) }
        verify(exactly = 0) { simulationServiceMock.stop() }
    }

    @Test
    fun `onConfirmDelete keeps a simulation whose start is still reading it`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        val read = CompletableDeferred<SimulationDefinition?>()
        coEvery { simulationRepositoryMock.findById(2) } coAnswers { read.await() }
        sut.onStartClick(2)
        sut.onDeleteClick(sut.uiState.value.items[1])

        // Act
        sut.onConfirmDelete()
        read.complete(PARK_WALK)

        // Assert
        assertEquals(SimulationListMessage.DELETE_RUNNING, sut.uiState.value.message)
        coVerify(exactly = 0) { simulationRepositoryMock.delete(any()) }
        verify { simulationServiceMock.start(PARK_WALK) }
    }

    @Test
    fun `onStartClick does not start a simulation that is being deleted`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        val deletion = CompletableDeferred<Result<Unit>>()
        coEvery { simulationRepositoryMock.findById(2) } returns PARK_WALK
        coEvery { simulationRepositoryMock.delete(2) } coAnswers { deletion.await() }
        sut.onDeleteClick(sut.uiState.value.items[1])
        sut.onConfirmDelete()

        // Act
        sut.onStartClick(2)
        deletion.complete(Result.success(Unit))

        // Assert
        verify(exactly = 0) { simulationServiceMock.start(any()) }
        coVerify(exactly = 0) { simulationRepositoryMock.findById(any()) }
        assertEquals(SimulationListMessage.NOT_FOUND, sut.uiState.value.message)
        assertNull(sut.uiState.value.dialog)
    }

    @Test
    fun `onStartClick does not start a deleted simulation when the deletion finishes before the read`() =
        runTest(dispatcher) {
            // Prepare
            backgroundScope.launch { sut.uiState.collect {} }
            val read = CompletableDeferred<SimulationDefinition?>()
            val deletion = CompletableDeferred<Result<Unit>>()
            coEvery { simulationRepositoryMock.findById(2) } coAnswers { read.await() }
            coEvery { simulationRepositoryMock.delete(2) } coAnswers { deletion.await() }
            sut.onDeleteClick(sut.uiState.value.items[1])
            sut.onConfirmDelete()
            sut.onStartClick(2)

            // Act
            deletion.complete(Result.success(Unit))
            read.complete(PARK_WALK)

            // Assert
            verify(exactly = 0) { simulationServiceMock.start(any()) }
            assertNull(sut.uiState.value.dialog)
        }

    @Test
    fun `onConfirmDelete deletes a simulation while another one is running`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        sessionState.value = SimulationState.Active(COMMUTE, FRAME)
        coEvery { simulationRepositoryMock.delete(2) } coAnswers {
            savedSimulations.value = listOf(COMMUTE, OFFICE)
            Result.success(Unit)
        }
        sut.onDeleteClick(sut.uiState.value.items[1])

        // Act
        sut.onConfirmDelete()

        // Assert
        assertEquals(listOf(1L, 3L), sut.uiState.value.items.map { it.id })
        assertNull(sut.uiState.value.message)
    }

    @Test
    fun `onConfirmDelete shows an error when the simulation cannot be deleted`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.delete(2) } returns Result.failure(IOException("disk"))
        sut.onDeleteClick(sut.uiState.value.items[1])

        // Act
        sut.onConfirmDelete()

        // Assert
        assertNull(sut.uiState.value.dialog)
        assertEquals(SimulationListMessage.STORAGE, sut.uiState.value.message)
    }

    @Test
    fun `onConfirmDelete treats an already deleted simulation as deleted`() = runTest(dispatcher) {
        // Prepare
        backgroundScope.launch { sut.uiState.collect {} }
        coEvery { simulationRepositoryMock.delete(2) } returns Result.failure(SimulationError.NotFound(2))
        sut.onDeleteClick(sut.uiState.value.items[1])

        // Act
        sut.onConfirmDelete()

        // Assert
        assertNull(sut.uiState.value.dialog)
        assertNull(sut.uiState.value.message)
    }
}
