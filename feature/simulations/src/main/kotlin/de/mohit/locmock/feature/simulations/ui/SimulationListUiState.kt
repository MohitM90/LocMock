package de.mohit.locmock.feature.simulations.ui

import androidx.annotation.StringRes
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.feature.simulations.R

/**
 * UI state of the simulation list.
 *
 * @property isLoading `true` until the saved simulations were read for the first time.
 * @property isLoadFailed `true` if the saved simulations could not be read.
 * @property items The saved simulations, most recently modified first.
 * @property dialog The dialog that is currently shown, or `null`.
 * @property message A one-time message to show, e.g. why a simulation could not be started, or `null`.
 */
@ExcludeFromJacocoGeneratedReport
data class SimulationListUiState(
    val isLoading: Boolean = true,
    val isLoadFailed: Boolean = false,
    val items: List<SimulationListItem> = emptyList(),
    val dialog: SimulationListDialog? = null,
    val message: SimulationListMessage? = null,
)

/**
 * A saved simulation as shown in the list.
 *
 * @property id The ID of the saved simulation.
 * @property name The name of the simulation.
 * @property travelMode The travel mode of the simulation.
 * @property isStaticLocation `true` if the simulation has no target and mocks a single position.
 * @property runState Whether this simulation is currently starting or running.
 */
@ExcludeFromJacocoGeneratedReport
data class SimulationListItem(
    val id: Long,
    val name: String,
    val travelMode: TravelMode,
    val isStaticLocation: Boolean,
    val runState: SimulationRunState = SimulationRunState.IDLE,
)

/** Whether a listed simulation is the one the session is running. */
enum class SimulationRunState {

    /** The simulation is not running. */
    IDLE,

    /** The simulation was started and its route is being computed. */
    STARTING,

    /** The simulation is producing positions. */
    RUNNING,
}

/** The dialogs of the simulation list. */
sealed interface SimulationListDialog {

    /**
     * The dialog in which the user enters a new name for a simulation.
     *
     * @property simulationId The ID of the simulation to rename.
     * @property input The name entered so far.
     * @property error Why the entered name was rejected, or `null`.
     * @property isSaving `true` while the new name is saved.
     */
    @ExcludeFromJacocoGeneratedReport
    data class Rename(
        val simulationId: Long,
        val input: String,
        val error: SimulationNameError? = null,
        val isSaving: Boolean = false,
    ) : SimulationListDialog

    /**
     * The dialog in which the user confirms deleting a simulation.
     *
     * @property simulationId The ID of the simulation to delete.
     * @property name The name of the simulation, shown in the question.
     * @property isDeleting `true` while the simulation is deleted.
     */
    @ExcludeFromJacocoGeneratedReport
    data class Delete(val simulationId: Long, val name: String, val isDeleting: Boolean = false) : SimulationListDialog
}

/**
 * The reason, shown in the rename dialog, why a name was rejected.
 *
 * @property messageRes The message that explains the reason.
 */
enum class SimulationNameError(@param:StringRes val messageRes: Int) {

    /** The name is blank. */
    BLANK(R.string.simulations_name_error_blank),

    /** Another simulation already uses the name. */
    DUPLICATE(R.string.simulations_name_error_duplicate),

    /** The name could not be saved. */
    STORAGE(R.string.simulations_error_storage),
}

/**
 * A one-time message of the simulation list.
 *
 * @property messageRes The text of the message.
 */
enum class SimulationListMessage(@param:StringRes val messageRes: Int) {

    /** A change to the saved simulations could not be stored. */
    STORAGE(R.string.simulations_error_storage),

    /** The saved simulation could not be read. */
    READ_FAILED(R.string.simulations_error_read),

    /** The simulation was deleted in the meantime. */
    NOT_FOUND(R.string.simulations_error_not_found),

    /** The simulation cannot be deleted while it is starting or running. */
    DELETE_RUNNING(R.string.simulations_error_delete_running),

    /** No route connects the points of the simulation. */
    NO_ROUTE(R.string.simulations_error_no_route),

    /** The routing provider could not be reached. */
    ROUTING_NETWORK(R.string.simulations_error_network),

    /** The routing provider rejected the access token. */
    ROUTING_UNAUTHORIZED(R.string.simulations_error_unauthorized),

    /** The routing provider reported another error. */
    ROUTING_FAILED(R.string.simulations_error_routing),

    /** LocMock is not the selected mock location app. */
    MOCK_PERMISSION_MISSING(R.string.simulations_error_mock_permission),

    /** The simulation could not be started for another reason. */
    START_FAILED(R.string.simulations_error_start),
}
