package de.mohit.locmock.feature.editor.ui

import androidx.annotation.StringRes
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.map.api.models.MapContentState
import de.mohit.locmock.core.simulation.models.SimulationPhase
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.data.simulations.models.RepeatMode
import de.mohit.locmock.data.simulations.models.SpeedMultiplier
import de.mohit.locmock.feature.editor.R

/**
 * UI state of the map editor.
 *
 * @property isNewSimulation `true` if the editor creates a new simulation, `false` if it edits a saved one.
 * @property loadState Whether the saved simulation is still being read, could not be read, or is ready.
 * @property name The saved name of the simulation, or `null` while it is not saved.
 * @property mapState What the map shows: the markers, the route, the simulated position, and camera moves.
 * @property hasSource `true` once the source is placed, so the simulation can be started and saved.
 * @property isStaticLocation `true` if only the source is placed; the playback controls are hidden then.
 * @property travelMode The travel mode the route is computed for.
 * @property speedMultiplier The speed multiplier the simulation starts with.
 * @property repeatMode What happens at the end of the route.
 * @property route The state of the route between the placed points.
 * @property run The state of the simulation started from this editor or the saved one shown here,
 * or `null` if it is not running.
 * @property hasUnsavedChanges `true` if the editor holds changes that are not saved.
 * @property isSaving `true` while the simulation is saved under its name without the save dialog.
 * @property isLocating `true` while the device's current location is determined.
 * @property currentLocation The device location that was just determined and that the user may use
 * as the source, or `null`.
 * @property maxPoints The maximum number of points of one route, stated when the limit is reached.
 * @property dialog The dialog that is shown, or `null`.
 * @property message A one-time message to show, or `null`.
 * @property isClosed `true` once the user left the editor; the screen then navigates back.
 */
@ExcludeFromJacocoGeneratedReport
data class EditorUiState(
    val isNewSimulation: Boolean = true,
    val loadState: EditorLoadState = EditorLoadState.READY,
    val name: String? = null,
    val mapState: MapContentState = MapContentState(),
    val hasSource: Boolean = false,
    val isStaticLocation: Boolean = false,
    val travelMode: TravelMode = TravelMode.DRIVING,
    val speedMultiplier: SpeedMultiplier = SpeedMultiplier.DEFAULT,
    val repeatMode: RepeatMode = RepeatMode.NONE,
    val route: EditorRouteState = EditorRouteState.None,
    val run: EditorRunState? = null,
    val hasUnsavedChanges: Boolean = false,
    val isSaving: Boolean = false,
    val isLocating: Boolean = false,
    val currentLocation: GeoPoint? = null,
    val maxPoints: Int = 0,
    val dialog: EditorDialog? = null,
    val message: EditorMessage? = null,
    val isClosed: Boolean = false,
)

/** Whether the simulation shown in the editor is available. */
enum class EditorLoadState {

    /** The saved simulation is being read. */
    LOADING,

    /** The simulation can be edited. */
    READY,

    /** The saved simulation no longer exists. */
    NOT_FOUND,

    /** The saved simulation could not be read. */
    READ_FAILED,
}

/** The state of the route between the placed points. */
sealed interface EditorRouteState {

    /** No route is needed because no target is placed. */
    @ExcludeFromJacocoGeneratedReport
    data object None : EditorRouteState

    /** The route is being computed. */
    @ExcludeFromJacocoGeneratedReport
    data object Loading : EditorRouteState

    /**
     * The route was computed.
     *
     * @property summary The distance and duration of the route at 1x speed.
     */
    @ExcludeFromJacocoGeneratedReport
    data class Ready(val summary: RouteSummary) : EditorRouteState

    /**
     * The route could not be computed. The placed points stay unchanged.
     *
     * @property error Why the route could not be computed.
     */
    @ExcludeFromJacocoGeneratedReport
    data class Failed(val error: EditorRouteError) : EditorRouteState
}

/**
 * Why the route could not be computed.
 *
 * @property messageRes The message that explains the reason.
 * @property offersTokenSettings `true` if the user should be offered to open the token settings.
 */
enum class EditorRouteError(@param:StringRes val messageRes: Int, val offersTokenSettings: Boolean = false) {

    /** No route connects the points. */
    NO_ROUTE(R.string.editor_route_error_no_route),

    /** The routing provider could not be reached. */
    NETWORK(R.string.editor_route_error_network),

    /** The routing provider rejected the access token. */
    UNAUTHORIZED(R.string.editor_route_error_unauthorized, offersTokenSettings = true),

    /** The routing provider reported another error. */
    PROVIDER(R.string.editor_route_error_provider),
}

/**
 * The state of the simulation that runs from this editor.
 *
 * @property isStarting `true` while the simulation is being prepared, e.g. its route is computed.
 * @property phase What the simulation is doing, or `null` while it is starting.
 * @property multiplier The speed multiplier in effect.
 * @property isStaticLocation `true` if the simulation stays at a single position; only stopping applies then.
 */
@ExcludeFromJacocoGeneratedReport
data class EditorRunState(
    val isStarting: Boolean,
    val phase: SimulationPhase?,
    val multiplier: SpeedMultiplier,
    val isStaticLocation: Boolean,
)

/** The dialogs of the map editor. */
sealed interface EditorDialog {

    /**
     * The dialog in which the user enters the name to save the simulation under.
     *
     * @property input The name entered so far.
     * @property error Why the name could not be saved, or `null`.
     * @property isSaving `true` while the simulation is saved.
     * @property closeAfterSave `true` if the editor closes after saving, because the user chose to
     * save when leaving.
     */
    @ExcludeFromJacocoGeneratedReport
    data class Save(
        val input: String,
        val error: EditorSaveError? = null,
        val isSaving: Boolean = false,
        val closeAfterSave: Boolean = false,
    ) : EditorDialog

    /**
     * The dialog that asks whether to save or discard the unsaved changes when the user leaves.
     *
     * @property canSave `false` if the changes cannot be saved because no source is placed.
     */
    @ExcludeFromJacocoGeneratedReport
    data class Leave(val canSave: Boolean) : EditorDialog
}

/**
 * The reason, shown in the save dialog, why the simulation could not be saved.
 *
 * @property messageRes The message that explains the reason.
 */
enum class EditorSaveError(@param:StringRes val messageRes: Int) {

    /** The name is blank. */
    BLANK(R.string.editor_save_error_blank),

    /** Another simulation already uses the name. */
    DUPLICATE(R.string.editor_save_error_duplicate),

    /** The saved simulation was deleted in the meantime; saving again creates it anew. */
    NOT_FOUND(R.string.editor_save_error_not_found),

    /** The simulation could not be stored. */
    STORAGE(R.string.editor_save_error_storage),
}

/**
 * A one-time message of the map editor. Messages may use the maximum number of points as their
 * first format argument.
 *
 * @property messageRes The text of the message.
 */
enum class EditorMessage(@param:StringRes val messageRes: Int) {

    /** A long-press was ignored because the route already has the maximum number of points. */
    POINT_LIMIT(R.string.editor_message_point_limit),

    /** The simulation was saved. */
    SAVED(R.string.editor_message_saved),

    /** The simulation could not be saved under its name. */
    SAVE_FAILED(R.string.editor_save_error_storage),

    /** A change to the route was ignored because the simulation of this editor runs. */
    ROUTE_LOCKED(R.string.editor_message_route_locked),

    /** No route connects the points of the started simulation. */
    START_NO_ROUTE(R.string.editor_route_error_no_route),

    /** The routing provider could not be reached when starting. */
    START_NETWORK(R.string.editor_route_error_network),

    /** The routing provider rejected the access token when starting. */
    START_UNAUTHORIZED(R.string.editor_route_error_unauthorized),

    /** The routing provider reported another error when starting. */
    START_ROUTING(R.string.editor_route_error_provider),

    /** LocMock is not the selected mock location app. */
    MOCK_PERMISSION_MISSING(R.string.editor_message_mock_permission),

    /** The simulation could not be started for another reason. */
    START_FAILED(R.string.editor_message_start_failed),

    /** The current location cannot be read without the location permission. */
    LOCATION_PERMISSION_MISSING(R.string.editor_message_location_permission),

    /** The current location is not available. */
    LOCATION_UNAVAILABLE(R.string.editor_message_location_unavailable),
}
