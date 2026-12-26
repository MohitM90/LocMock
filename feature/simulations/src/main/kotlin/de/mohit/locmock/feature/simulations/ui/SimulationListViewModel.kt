package de.mohit.locmock.feature.simulations.ui

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import de.mohit.locmock.core.common.di.ViewModelCoroutineScope
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.core.simulation.models.SimulationFailure
import de.mohit.locmock.core.simulation.models.SimulationState
import de.mohit.locmock.core.simulation.services.SimulationService
import de.mohit.locmock.data.routing.api.models.RoutingError
import de.mohit.locmock.data.simulations.models.SimulationDefinition
import de.mohit.locmock.data.simulations.models.SimulationError
import de.mohit.locmock.data.simulations.repositories.SimulationRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

private const val STOP_TIMEOUT_MILLIS = 5_000L

/**
 * Holds the state of the simulation list: the saved simulations with the one that is running, and
 * the actions to start, stop, rename, duplicate, and delete them. Creating and opening simulations
 * are navigation and handled by the screen.
 *
 * @param simulationRepository Provides and changes the saved simulations.
 * @param simulationService Runs the simulation session.
 * @param scope The scope of this ViewModel, canceled when it is cleared.
 */
@HiltViewModel
class SimulationListViewModel @Inject constructor(
    private val simulationRepository: SimulationRepository,
    private val simulationService: SimulationService,
    @param:ViewModelCoroutineScope private val scope: CoroutineScope,
) : ViewModel(scope) {

    private val localState = MutableStateFlow(LocalState())

    /** The job that starts a simulation and waits for its outcome, or `null`. */
    private var startJob: Job? = null

    /** Counts start requests, so a replaced request does not clear the pending start of its successor. */
    private var startRequest = 0

    /**
     * The current state of the list. The saved simulations are read once; if reading fails, the
     * state reports it and the read is not retried.
     */
    val uiState: StateFlow<SimulationListUiState> =
        combine(savedSimulations(), simulationService.state, localState) { simulations, sessionState, local ->
            SimulationListUiState(
                isLoading = false,
                isLoadFailed = simulations == null,
                items = simulations.orEmpty().mapNotNull { it.toListItem(sessionState, local.pendingStartId) },
                dialog = local.dialog,
                message = local.message,
            )
        }.stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SimulationListUiState())

    private fun savedSimulations(): Flow<List<SimulationDefinition>?> =
        simulationRepository.observeSimulations()
            .map<List<SimulationDefinition>, List<SimulationDefinition>?> { it }
            .catch { e ->
                if (e is CancellationException) throw e
                Logger.e(e) { "Reading the saved simulations failed" }
                emit(null)
            }

    /**
     * Starts the saved simulation with [id] with its saved speed multiplier and repeat mode,
     * replacing any running simulation. If it cannot be started, e.g. because its route cannot be
     * computed, [SimulationListUiState.message] shows the reason. From the tap until the session
     * takes over, the simulation is listed as starting. A simulation that is being deleted is not
     * started. Deleting refuses a simulation whose start is pending, so checking before the read is
     * enough.
     *
     * @param id The ID of the saved simulation.
     */
    fun onStartClick(id: Long) {
        if (isBeingDeleted(id)) {
            showMessage(SimulationListMessage.NOT_FOUND)
            return
        }
        startJob?.cancel()
        val request = ++startRequest
        localState.update { it.copy(pendingStartId = id) }
        startJob = scope.launch {
            val definition = try {
                findForStart(id)?.also { simulationService.start(it) } ?: return@launch
            } finally {
                // The session state shows the start from here on; a canceled or failed read ends it.
                if (request == startRequest) localState.update { it.copy(pendingStartId = null) }
            }
            // Structural equality: the state flow keeps an equal earlier state, which may hold another
            // copy of the same definition, e.g. after a repeated tap.
            val outcome = simulationService.state.first { state ->
                !(state is SimulationState.Preparing && state.definition == definition)
            }
            if (outcome is SimulationState.Failed && outcome.definition == definition) {
                showMessage(outcome.failure.toMessage())
            }
        }
    }

    /** Stops the running simulation and cancels a start whose simulation is still being read. */
    fun onStopClick() {
        startJob?.cancel()
        simulationService.stop()
    }

    /**
     * Reads the simulation with [id] to start it. If it cannot be read or no longer exists,
     * [SimulationListUiState.message] shows why.
     *
     * @param id The ID of the saved simulation.
     * @return The simulation, or `null` if it cannot be started.
     */
    private suspend fun findForStart(id: Long): SimulationDefinition? {
        val definition: SimulationDefinition? = try {
            simulationRepository.findById(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Logger.e(e) { "Reading the simulation to start failed" }
            showMessage(SimulationListMessage.READ_FAILED)
            return null
        }
        if (definition == null) showMessage(SimulationListMessage.NOT_FOUND)
        return definition
    }

    /**
     * Opens the dialog in which the user enters a new name for [item], prefilled with its name.
     *
     * @param item The simulation to rename.
     */
    fun onRenameClick(item: SimulationListItem) {
        localState.update { it.copy(dialog = SimulationListDialog.Rename(simulationId = item.id, input = item.name)) }
    }

    /**
     * Updates the name entered in the rename dialog and clears the error of the previous attempt.
     *
     * @param input The text the user entered.
     */
    fun onRenameInputChange(input: String) {
        updateDialog<SimulationListDialog.Rename> { it.copy(input = input, error = null) }
    }

    /**
     * Saves the name entered in the rename dialog. Closes the dialog on success; otherwise the
     * dialog shows why the name was rejected.
     */
    fun onConfirmRename() {
        val dialog = localState.value.dialog as? SimulationListDialog.Rename ?: return
        if (dialog.isSaving) return
        updateDialog<SimulationListDialog.Rename> { it.copy(isSaving = true, error = null) }
        scope.launch {
            val error = simulationRepository.rename(dialog.simulationId, dialog.input).exceptionOrNull()
            when (error) {
                null -> closeDialog()
                is SimulationError.NotFound -> closeDialog(SimulationListMessage.NOT_FOUND)
                else -> updateDialog<SimulationListDialog.Rename> {
                    it.copy(isSaving = false, error = error.toNameError())
                }
            }
        }
    }

    /**
     * Saves a copy of the simulation with [id] under a new unique name derived from its name.
     *
     * @param id The ID of the simulation to duplicate.
     */
    fun onDuplicateClick(id: Long) {
        scope.launch {
            simulationRepository.duplicate(id).onFailure { error ->
                showMessage(if (error is SimulationError.NotFound) SimulationListMessage.NOT_FOUND else SimulationListMessage.STORAGE)
            }
        }
    }

    /**
     * Opens the dialog in which the user confirms deleting [item]. A starting or running simulation
     * cannot be deleted; a message asks the user to stop it first.
     *
     * @param item The simulation to delete.
     */
    fun onDeleteClick(item: SimulationListItem) {
        if (isRunning(item.id)) {
            showMessage(SimulationListMessage.DELETE_RUNNING)
            return
        }
        localState.update { it.copy(dialog = SimulationListDialog.Delete(simulationId = item.id, name = item.name)) }
    }

    /**
     * Deletes the simulation of the delete dialog and closes the dialog. If the simulation was
     * started while the dialog was open, it is kept and a message asks the user to stop it first.
     */
    fun onConfirmDelete() {
        val dialog = localState.value.dialog as? SimulationListDialog.Delete ?: return
        if (dialog.isDeleting) return
        if (isRunning(dialog.simulationId)) {
            closeDialog(SimulationListMessage.DELETE_RUNNING)
            return
        }
        updateDialog<SimulationListDialog.Delete> { it.copy(isDeleting = true) }
        scope.launch {
            val error = simulationRepository.delete(dialog.simulationId).exceptionOrNull()
            // A simulation that no longer exists is already gone, which is what the user wanted.
            closeDialog(if (error == null || error is SimulationError.NotFound) null else SimulationListMessage.STORAGE)
        }
    }

    /** Closes the open dialog, unless its change is being saved. */
    fun onDismissDialog() {
        localState.update { state ->
            val busy = when (val dialog = state.dialog) {
                is SimulationListDialog.Rename -> dialog.isSaving
                is SimulationListDialog.Delete -> dialog.isDeleting
                null -> false
            }
            if (busy) state else state.copy(dialog = null)
        }
    }

    /** Clears the message after the screen has shown it. */
    fun onMessageShown() {
        localState.update { it.copy(message = null) }
    }

    private fun showMessage(message: SimulationListMessage) {
        localState.update { it.copy(message = message) }
    }

    private fun closeDialog(message: SimulationListMessage? = null) {
        localState.update { it.copy(dialog = null, message = message ?: it.message) }
    }

    private inline fun <reified T : SimulationListDialog> updateDialog(crossinline transform: (T) -> T) {
        localState.update { state ->
            val dialog = state.dialog as? T ?: return@update state
            state.copy(dialog = transform(dialog))
        }
    }

    /**
     * Whether the simulation with [id] is starting or running. A start counts from the tap on, so a
     * simulation whose definition is still being read cannot be deleted either.
     */
    private fun isRunning(id: Long): Boolean {
        return localState.value.pendingStartId == id || when (val state = simulationService.state.value) {
            is SimulationState.Preparing -> state.definition.id == id
            is SimulationState.Active -> state.definition.id == id
            else -> false
        }
    }

    private fun isBeingDeleted(id: Long): Boolean =
        (localState.value.dialog as? SimulationListDialog.Delete)?.let { it.isDeleting && it.simulationId == id } == true

    private fun SimulationDefinition.toListItem(sessionState: SimulationState, pendingStartId: Long?): SimulationListItem? {
        val id = id ?: return null
        val runState = when (sessionState) {
            is SimulationState.Active if sessionState.definition.id == id -> SimulationRunState.RUNNING
            is SimulationState.Preparing if sessionState.definition.id == id -> SimulationRunState.STARTING
            else if pendingStartId == id -> SimulationRunState.STARTING
            else -> SimulationRunState.IDLE
        }
        return SimulationListItem(
            id = id,
            name = name.orEmpty(),
            travelMode = travelMode,
            isStaticLocation = isStaticLocation,
            runState = runState,
        )
    }

    private fun Throwable.toNameError(): SimulationNameError = when (this) {
        is SimulationError.BlankName -> SimulationNameError.BLANK
        is SimulationError.DuplicateName -> SimulationNameError.DUPLICATE
        else -> SimulationNameError.STORAGE
    }

    private fun SimulationFailure.toMessage(): SimulationListMessage = when (this) {
        is SimulationFailure.RoutingFailed -> when (this.error) {
            is RoutingError.NoRoute -> SimulationListMessage.NO_ROUTE
            is RoutingError.Network -> SimulationListMessage.ROUTING_NETWORK
            is RoutingError.Unauthorized -> SimulationListMessage.ROUTING_UNAUTHORIZED
            is RoutingError.Provider -> SimulationListMessage.ROUTING_FAILED
        }
        is SimulationFailure.MockPermissionMissing -> SimulationListMessage.MOCK_PERMISSION_MISSING
        else -> SimulationListMessage.START_FAILED
    }

    /**
     * The state that only this ViewModel changes.
     *
     * @property dialog The open dialog, or `null`.
     * @property message The message to show, or `null`.
     * @property pendingStartId The ID of the simulation whose start is still reading it, or `null`.
     */
    private data class LocalState(
        val dialog: SimulationListDialog? = null,
        val message: SimulationListMessage? = null,
        val pendingStartId: Long? = null,
    )
}
