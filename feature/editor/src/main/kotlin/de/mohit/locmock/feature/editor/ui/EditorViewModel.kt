package de.mohit.locmock.feature.editor.ui

import androidx.lifecycle.ViewModel
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import de.mohit.locmock.core.common.di.ViewModelCoroutineScope
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.core.map.api.models.CameraTarget
import de.mohit.locmock.core.map.api.models.CameraUpdate
import de.mohit.locmock.core.map.api.models.MapContentState
import de.mohit.locmock.core.map.api.models.MapMarker
import de.mohit.locmock.core.map.api.models.MapPolyline
import de.mohit.locmock.core.map.api.models.MarkerType
import de.mohit.locmock.core.map.api.models.SimulatedPosition
import de.mohit.locmock.core.simulation.models.SimulationFailure
import de.mohit.locmock.core.simulation.models.SimulationState
import de.mohit.locmock.core.simulation.services.SimulationService
import de.mohit.locmock.data.mocklocation.models.DeviceLocationError
import de.mohit.locmock.data.mocklocation.repositories.DeviceLocationRepository
import de.mohit.locmock.data.routing.api.models.Route
import de.mohit.locmock.data.routing.api.models.RoutingError
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.data.routing.api.repositories.RoutingRepository
import de.mohit.locmock.data.simulations.models.RepeatMode
import de.mohit.locmock.data.simulations.models.SimulationDefinition
import de.mohit.locmock.data.simulations.models.SimulationError
import de.mohit.locmock.data.simulations.models.SpeedMultiplier
import de.mohit.locmock.data.simulations.repositories.SimulationRepository
import de.mohit.locmock.feature.editor.domain.models.RouteDraft
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Duration.Companion.milliseconds

private const val STOP_TIMEOUT_MILLIS = 5_000L

/** The time the draft must stay unchanged before its route is computed. */
internal const val ROUTE_DEBOUNCE_MILLIS = 300L

/** The zoom level the map is centered at on the device's current location. */
internal const val CURRENT_LOCATION_ZOOM = 15.0

/**
 * Holds the state of the map editor. It keeps the simulation being edited as an in-memory draft,
 * places and removes its points following the rules of [RouteDraft], recomputes its route whenever
 * the points or the travel mode change, saves it, and starts it with the editor's current values.
 *
 * @param simulationId The ID of the saved simulation to edit, or `null` for a new simulation.
 * @param simulationRepository Reads and saves the simulation.
 * @param routingRepository Computes the route of the draft.
 * @param simulationService Runs the simulation session.
 * @param deviceLocationRepository Provides the device's current location.
 * @param scope The scope of this ViewModel, canceled when it is cleared.
 */
@HiltViewModel(assistedFactory = EditorViewModel.Factory::class)
class EditorViewModel @AssistedInject constructor(
    @Assisted private val simulationId: Long?,
    private val simulationRepository: SimulationRepository,
    private val routingRepository: RoutingRepository,
    private val simulationService: SimulationService,
    private val deviceLocationRepository: DeviceLocationRepository,
    @param:ViewModelCoroutineScope private val scope: CoroutineScope,
) : ViewModel(scope) {

    private val localState = MutableStateFlow(
        LocalState(loadState = if (simulationId == null) EditorLoadState.READY else EditorLoadState.LOADING),
    )

    /** Counts requests to compute the route again, so a retry recomputes an unchanged draft. */
    private val routeRetries = MutableStateFlow(0)

    /** The job that waits for the outcome of the start from this editor, or `null`. */
    private var startJob: Job? = null

    /** The ID of the latest camera move. */
    private var cameraUpdateId = 0L

    /** The current state of the editor. */
    val uiState: StateFlow<EditorUiState> =
        combine(localState, simulationService.state, ::toUiState)
            .stateIn(
                scope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                toUiState(localState.value, simulationService.state.value),
            )

    init {
        if (simulationId != null) load(simulationId) else centerOnInitialLocation()
        scope.launch { computeRoutes() }
    }

    /**
     * Centers the map of a new simulation on the device's current location. The camera stays where
     * it is if the location is not available, or if the user already moved the map, moved the
     * camera otherwise, or placed a point while the location was determined.
     */
    private fun centerOnInitialLocation() {
        scope.launch {
            deviceLocationRepository.currentLocation()
                .onSuccess { point ->
                    localState.update {
                        if (it.hasUserMovedCamera || it.cameraUpdate != null || it.draft.route.source != null) {
                            it
                        } else {
                            it.copy(cameraUpdate = nextCameraUpdate(CameraTarget.Center(point, CURRENT_LOCATION_ZOOM)))
                        }
                    }
                }
                .onFailure { error -> Logger.i(error) { "The map of the new simulation is not centered on the current location" } }
        }
    }

    /**
     * Remembers that the user moved the map, so neither the pending initial centering nor the
     * pending fit of a loaded route moves it.
     */
    fun onCameraMove() {
        localState.update { state ->
            if (state.hasUserMovedCamera && !state.isFittingLoadedRoute) {
                state
            } else {
                state.copy(hasUserMovedCamera = true, isFittingLoadedRoute = false)
            }
        }
    }

    /** Reads the saved simulation again after reading it failed. */
    fun onRetryLoadClick() {
        if (simulationId != null && localState.value.loadState == EditorLoadState.READ_FAILED) load(simulationId)
    }

    private fun load(id: Long) {
        localState.update { it.copy(loadState = EditorLoadState.LOADING) }
        scope.launch {
            val definition: SimulationDefinition? = try {
                simulationRepository.findById(id)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Logger.e(e) { "Reading the simulation to edit failed" }
                localState.update { it.copy(loadState = EditorLoadState.READ_FAILED) }
                return@launch
            }
            if (definition == null) {
                localState.update { it.copy(loadState = EditorLoadState.NOT_FOUND) }
                return@launch
            }
            val draft = Draft.of(definition)
            localState.update {
                it.copy(
                    loadState = EditorLoadState.READY,
                    draft = draft,
                    saved = Saved(id = id, name = definition.name.orEmpty(), draft = draft),
                    cameraUpdate = nextCameraUpdate(CameraTarget.Fit(draft.route.points)),
                    isFittingLoadedRoute = draft.route.target != null,
                )
            }
        }
    }

    /**
     * Places a point at [point] following the long-press sequence of [RouteDraft.addPoint]. If the
     * route already has the maximum number of points, the press is ignored and a message states
     * the limit. While the simulation of this editor runs, the route cannot change and a message
     * states that.
     *
     * @param point The pressed location.
     */
    fun onMapLongPress(point: GeoPoint) {
        if (localState.value.loadState != EditorLoadState.READY || isRouteLocked()) return
        val route = localState.value.draft.route.addPoint(point, routingRepository.maxPoints)
        if (route == null) {
            showMessage(EditorMessage.POINT_LIMIT)
        } else {
            updateDraft { it.copy(route = route) }
        }
    }

    /**
     * Removes the point of [marker] following the rules of [RouteDraft.removePoint]. While the
     * simulation of this editor runs, the route cannot change and a message states that.
     *
     * @param marker The marker the user selected.
     */
    fun onMarkerClick(marker: MapMarker) {
        if (localState.value.loadState != EditorLoadState.READY || isRouteLocked()) return
        updateDraft { it.copy(route = it.route.removePoint(marker.id)) }
    }

    /**
     * Sets the travel mode the route is computed for, unless the simulation of this editor runs.
     *
     * @param travelMode The selected travel mode.
     */
    fun onTravelModeChange(travelMode: TravelMode) {
        if (isRunning()) return
        updateDraft { it.copy(travelMode = travelMode) }
    }

    /**
     * Tells whether the route is locked because the simulation of this editor runs, and states
     * that it is.
     *
     * @return `true` if the route must not change.
     */
    private fun isRouteLocked(): Boolean {
        val isRunning = isRunning()
        if (isRunning) showMessage(EditorMessage.ROUTE_LOCKED)
        return isRunning
    }

    /** @return `true` while the simulation of this editor is being started or runs. */
    private fun isRunning(): Boolean = ownDefinition(localState.value, simulationService.state.value) != null

    /** Lowers the speed multiplier the simulation starts with by one step. */
    fun onSlowerMultiplierClick() {
        updateDraft { it.copy(speedMultiplier = it.speedMultiplier.slower()) }
    }

    /** Raises the speed multiplier the simulation starts with by one step. */
    fun onFasterMultiplierClick() {
        updateDraft { it.copy(speedMultiplier = it.speedMultiplier.faster()) }
    }

    /**
     * Sets what happens at the end of the route.
     *
     * @param repeatMode The selected repeat mode.
     */
    fun onRepeatModeChange(repeatMode: RepeatMode) {
        updateDraft { it.copy(repeatMode = repeatMode) }
    }

    /** Computes the route again after it failed, e.g. once the network is back or the token was fixed. */
    fun onRetryRouteClick() {
        routeRetries.update { it + 1 }
    }

    private fun updateDraft(transform: (Draft) -> Draft) {
        localState.update { state ->
            if (state.loadState != EditorLoadState.READY) state else state.copy(draft = transform(state.draft))
        }
    }

    /**
     * Computes the route whenever the points with a target or the travel mode change, once they
     * stayed unchanged for [ROUTE_DEBOUNCE_MILLIS]. A newer change cancels the pending computation.
     */
    private suspend fun computeRoutes() {
        localState
            .map { state -> state.draft.toRouteRequest() }
            .distinctUntilChanged()
            .combine(routeRetries) { request, _ -> request }
            .collectLatest { request ->
                if (request == null) {
                    localState.update { it.copy(route = EditorRouteState.None, routePoints = null) }
                    return@collectLatest
                }
                localState.update { it.copy(route = EditorRouteState.Loading, routePoints = null) }
                delay(ROUTE_DEBOUNCE_MILLIS.milliseconds)
                val result = try {
                    routingRepository.computeRoute(request.points, request.travelMode)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Result.failure(e)
                }
                result
                    .onSuccess { route ->
                        localState.update {
                            it.copy(
                                route = route.toRouteState(),
                                routePoints = route.points,
                                cameraUpdate = if (it.isFittingLoadedRoute && request == it.saved?.draft?.toRouteRequest()) {
                                    nextCameraUpdate(CameraTarget.Fit(request.points + route.points))
                                } else {
                                    it.cameraUpdate
                                },
                                isFittingLoadedRoute = false,
                            )
                        }
                    }
                    .onFailure { error ->
                        Logger.w(error) { "Computing the route of the draft failed" }
                        localState.update {
                            it.copy(
                                route = EditorRouteState.Failed(error.toRouteError()),
                                routePoints = null,
                                isFittingLoadedRoute = false,
                            )
                        }
                    }
            }
    }

    /**
     * Moves the camera so it shows the whole route: all placed points and, once computed, the
     * route line. Does nothing while no point is placed.
     */
    fun onRouteOverviewClick() {
        localState.update { state ->
            val points = state.draft.route.points + state.routePoints.orEmpty()
            if (points.isEmpty()) state else state.copy(cameraUpdate = nextCameraUpdate(CameraTarget.Fit(points)))
        }
    }

    /**
     * Determines the device's current location, centers the map on it, and offers it as the source
     * through [EditorUiState.currentLocation], unless the simulation of this editor runs. If it
     * cannot be determined, a message states why.
     */
    fun onMyLocationClick() {
        if (localState.value.isLocating) return
        localState.update { it.copy(isLocating = true) }
        scope.launch {
            deviceLocationRepository.currentLocation()
                .onSuccess { point ->
                    val offer = point.takeUnless { isRunning() }
                    localState.update {
                        it.copy(
                            isLocating = false,
                            currentLocation = offer,
                            cameraUpdate = nextCameraUpdate(CameraTarget.Center(point, CURRENT_LOCATION_ZOOM)),
                            isFittingLoadedRoute = false,
                        )
                    }
                }
                .onFailure { error ->
                    val message = if (error is DeviceLocationError.PermissionMissing) {
                        EditorMessage.LOCATION_PERMISSION_MISSING
                    } else {
                        EditorMessage.LOCATION_UNAVAILABLE
                    }
                    localState.update { it.copy(isLocating = false, message = message) }
                }
        }
    }

    /**
     * Uses the offered current location as the source, replacing a source that is already placed.
     * While the simulation of this editor runs, the offer is withdrawn and a message states that
     * the route cannot change.
     */
    fun onUseCurrentLocationClick() {
        val point = localState.value.currentLocation ?: return
        localState.update { it.copy(currentLocation = null) }
        if (isRouteLocked()) return
        updateDraft { it.copy(route = it.route.withSource(point)) }
    }

    /** Withdraws the offer to use the current location as the source. */
    fun onCurrentLocationDismissed() {
        localState.update { it.copy(currentLocation = null) }
    }

    /**
     * Starts the simulation with the editor's current values, replacing any running simulation. A
     * draft without unsaved changes starts as the saved simulation; otherwise it starts unsaved. If
     * it cannot be started, [EditorUiState.message] shows the reason.
     */
    fun onStartClick() {
        val state = localState.value
        if (state.loadState != EditorLoadState.READY) return
        val saved = state.saved?.takeIf { it.draft == state.draft }
        val definition = state.draft.toDefinition(id = saved?.id, name = saved?.name) ?: return
        localState.update { it.copy(startedDefinition = definition) }
        startJob?.cancel()
        simulationService.start(definition)
        startJob = scope.launch {
            // Structural equality, because the state flow keeps an equal earlier state.
            val outcome = simulationService.state.first { session ->
                !(session is SimulationState.Preparing && session.definition == definition)
            }
            if (outcome is SimulationState.Failed && outcome.definition == definition) {
                showMessage(outcome.failure.toMessage())
            }
        }
    }

    /** Pauses the running simulation at its current position. */
    fun onPauseClick() {
        simulationService.pause()
    }

    /** Resumes the paused simulation. */
    fun onResumeClick() {
        simulationService.resume()
    }

    /** Lowers the speed multiplier of the running simulation by one step. */
    fun onRunSlowerClick() {
        simulationService.slower()
    }

    /** Raises the speed multiplier of the running simulation by one step. */
    fun onRunFasterClick() {
        simulationService.faster()
    }

    /** Stops the running simulation. */
    fun onStopClick() {
        startJob?.cancel()
        simulationService.stop()
    }

    /**
     * Saves the simulation. A simulation that already has a name is saved under it right away;
     * renaming it is up to the simulation list. Otherwise, the save dialog asks for the name.
     */
    fun onSaveClick() {
        save(closeAfterSave = false)
    }

    /**
     * Updates the name entered in the save dialog and clears the error of the previous attempt.
     *
     * @param input The text the user entered.
     */
    fun onSaveInputChange(input: String) {
        localState.update { state ->
            val dialog = state.dialog as? EditorDialog.Save ?: return@update state
            state.copy(dialog = dialog.copy(input = input, error = null))
        }
    }

    /**
     * Saves the simulation under the name entered in the save dialog. On success the dialog closes,
     * and the editor too if the user chose to save when leaving; otherwise the dialog shows why the
     * simulation could not be saved. If the saved simulation was deleted in the meantime, the next
     * attempt saves it as a new simulation.
     */
    fun onConfirmSave() {
        val state = localState.value
        val dialog = state.dialog as? EditorDialog.Save ?: return
        if (dialog.isSaving) return
        val draft = state.draft
        val definition = draft.toDefinition(id = state.saved?.id, name = dialog.input) ?: return
        localState.update { it.copy(dialog = dialog.copy(isSaving = true, error = null)) }
        scope.launch {
            simulationRepository.save(definition)
                .onSuccess { saved ->
                    localState.update {
                        it.copy(
                            saved = Saved(id = requireNotNull(saved.id) { "A saved simulation has an ID" }, name = saved.name.orEmpty(), draft = draft),
                            dialog = null,
                            message = EditorMessage.SAVED,
                            isClosed = dialog.closeAfterSave,
                        )
                    }
                }
                .onFailure { error ->
                    val saveError = when (error) {
                        is SimulationError.BlankName -> EditorSaveError.BLANK
                        is SimulationError.DuplicateName -> EditorSaveError.DUPLICATE
                        is SimulationError.NotFound -> EditorSaveError.NOT_FOUND
                        else -> EditorSaveError.STORAGE
                    }
                    localState.update {
                        it.copy(
                            saved = if (saveError == EditorSaveError.NOT_FOUND) null else it.saved,
                            dialog = dialog.copy(isSaving = false, error = saveError),
                        )
                    }
                }
        }
    }

    /**
     * Leaves the editor. With unsaved changes, the leave dialog asks whether to save or discard them
     * first.
     */
    fun onBackClick() {
        val state = localState.value
        if (state.isSaving || (state.dialog as? EditorDialog.Save)?.isSaving == true) return
        if (state.hasUnsavedChanges) {
            localState.update { it.copy(dialog = EditorDialog.Leave(canSave = it.draft.route.source != null)) }
        } else {
            localState.update { it.copy(isClosed = true) }
        }
    }

    /**
     * Saves the simulation from the leave dialog like [onSaveClick]; the editor closes once the
     * simulation is saved.
     */
    fun onLeaveSaveClick() {
        save(closeAfterSave = true)
    }

    /** Discards the unsaved changes and leaves the editor. */
    fun onLeaveDiscardClick() {
        localState.update { it.copy(dialog = null, isClosed = true) }
    }

    /** Closes the open dialog, unless the simulation is being saved. */
    fun onDismissDialog() {
        localState.update { state ->
            if ((state.dialog as? EditorDialog.Save)?.isSaving == true) state else state.copy(dialog = null)
        }
    }

    /** Clears the message after the screen has shown it. */
    fun onMessageShown() {
        localState.update { it.copy(message = null) }
    }

    /**
     * Saves a simulation that already has a name under that name, or opens the save dialog for a
     * simulation without one. If the saved simulation was deleted in the meantime, the save dialog
     * offers to save it as a new simulation; any other failure is stated in a message.
     *
     * @param closeAfterSave `true` if the editor closes once the simulation is saved. It stays open
     * if the user edited the simulation while it was saved, so those edits are not lost.
     */
    private fun save(closeAfterSave: Boolean) {
        val state = localState.value
        if (state.loadState != EditorLoadState.READY || state.isSaving) return
        val saved = state.saved?.takeIf { it.name.isNotBlank() }
        if (saved == null) {
            openSaveDialog(closeAfterSave)
            return
        }
        val draft = state.draft
        val definition = draft.toDefinition(id = saved.id, name = saved.name) ?: return
        localState.update { it.copy(isSaving = true, dialog = null) }
        scope.launch {
            simulationRepository.save(definition)
                .onSuccess { result ->
                    localState.update {
                        it.copy(
                            isSaving = false,
                            saved = Saved(id = result.id ?: saved.id, name = result.name ?: saved.name, draft = draft),
                            message = EditorMessage.SAVED,
                            // Edits made while saving are not saved, so the editor stays open for them.
                            isClosed = closeAfterSave && it.draft == draft,
                        )
                    }
                }
                .onFailure { error ->
                    Logger.w(error) { "Saving the simulation under its name failed" }
                    localState.update {
                        if (error is SimulationError.NotFound) {
                            it.copy(
                                isSaving = false,
                                saved = null,
                                dialog = EditorDialog.Save(
                                    input = saved.name,
                                    error = EditorSaveError.NOT_FOUND,
                                    closeAfterSave = closeAfterSave,
                                ),
                            )
                        } else {
                            it.copy(isSaving = false, message = EditorMessage.SAVE_FAILED)
                        }
                    }
                }
        }
    }

    private fun openSaveDialog(closeAfterSave: Boolean) {
        localState.update { state ->
            if (state.loadState != EditorLoadState.READY || state.draft.route.source == null) return@update state
            state.copy(dialog = EditorDialog.Save(input = state.saved?.name.orEmpty(), closeAfterSave = closeAfterSave))
        }
    }

    private fun showMessage(message: EditorMessage) {
        localState.update { it.copy(message = message) }
    }

    private fun nextCameraUpdate(target: CameraTarget): CameraUpdate = CameraUpdate(id = ++cameraUpdateId, target = target)

    /** The route request of this draft, or `null` while it has no target. */
    private fun Draft.toRouteRequest(): RouteRequest? =
        route.takeIf { it.target != null }?.points?.let { RouteRequest(it, travelMode) }

    private fun toUiState(local: LocalState, session: SimulationState): EditorUiState {
        val draft = local.draft
        val ownDefinition = ownDefinition(local, session)
        val run = ownDefinition?.let {
            val frame = (session as? SimulationState.Active)?.frame
            EditorRunState(
                isStarting = frame == null,
                phase = frame?.phase,
                multiplier = frame?.multiplier ?: it.speedMultiplier,
                isStaticLocation = it.isStaticLocation,
            )
        }
        val simulatedPosition = (session as? SimulationState.Active)
            ?.takeIf { ownDefinition != null }
            ?.let { SimulatedPosition(it.frame.position, it.frame.bearingDegrees) }
        return EditorUiState(
            isNewSimulation = simulationId == null,
            loadState = local.loadState,
            name = local.saved?.name,
            mapState = MapContentState(
                markers = draft.route.toMarkers(),
                route = local.routePoints?.takeIf { it.size >= 2 }?.let(::MapPolyline),
                simulatedPosition = simulatedPosition,
                cameraUpdate = local.cameraUpdate,
            ),
            hasSource = draft.route.source != null,
            isStaticLocation = draft.route.isStaticLocation,
            travelMode = draft.travelMode,
            speedMultiplier = draft.speedMultiplier,
            repeatMode = draft.repeatMode,
            route = local.route,
            run = run,
            hasUnsavedChanges = local.hasUnsavedChanges,
            isSaving = local.isSaving,
            isLocating = local.isLocating,
            currentLocation = local.currentLocation,
            maxPoints = routingRepository.maxPoints,
            dialog = local.dialog,
            message = local.message,
            isClosed = local.isClosed,
        )
    }

    /**
     * Finds the simulation of this editor in the [session]: the one last started here, or the
     * saved simulation shown here.
     *
     * @param local The state of this ViewModel.
     * @param session The state of the simulation session.
     * @return The simulation of this editor while it is being started or runs, or `null`.
     */
    private fun ownDefinition(local: LocalState, session: SimulationState): SimulationDefinition? = when (session) {
        is SimulationState.Preparing -> session.definition
        is SimulationState.Active -> session.definition
        else -> null
    }?.takeIf { it == local.startedDefinition || (local.saved != null && it.id == local.saved.id) }

    private fun RouteDraft.toMarkers(): List<MapMarker> = buildList {
        source?.let { add(MapMarker(RouteDraft.SOURCE_ID, it, MarkerType.SOURCE)) }
        waypoints.forEachIndexed { index, point -> add(MapMarker(RouteDraft.waypointId(index), point, MarkerType.WAYPOINT)) }
        target?.let { add(MapMarker(RouteDraft.TARGET_ID, it, MarkerType.TARGET)) }
    }

    private fun Route.toRouteState(): EditorRouteState =
        EditorRouteState.Ready(RouteSummary(distanceMeters = distanceMeters, durationSeconds = durationSeconds))

    private fun Throwable.toRouteError(): EditorRouteError = when (this) {
        is RoutingError.NoRoute -> EditorRouteError.NO_ROUTE
        is RoutingError.Network -> EditorRouteError.NETWORK
        is RoutingError.Unauthorized -> EditorRouteError.UNAUTHORIZED
        else -> EditorRouteError.PROVIDER
    }

    private fun SimulationFailure.toMessage(): EditorMessage = when (this) {
        is SimulationFailure.RoutingFailed -> when (this.error) {
            is RoutingError.NoRoute -> EditorMessage.START_NO_ROUTE
            is RoutingError.Network -> EditorMessage.START_NETWORK
            is RoutingError.Unauthorized -> EditorMessage.START_UNAUTHORIZED
            is RoutingError.Provider -> EditorMessage.START_ROUTING
        }
        is SimulationFailure.MockPermissionMissing -> EditorMessage.MOCK_PERMISSION_MISSING
        else -> EditorMessage.START_FAILED
    }

    /** Creates the [EditorViewModel] for the simulation an editor destination shows. */
    @AssistedFactory
    fun interface Factory {

        /**
         * Creates the ViewModel.
         *
         * @param simulationId The ID of the saved simulation to edit, or `null` for a new simulation.
         * @return The ViewModel of the editor.
         */
        fun create(simulationId: Long?): EditorViewModel
    }

    /**
     * The simulation being edited, apart from its ID and name.
     *
     * @property route The placed points.
     * @property travelMode The travel mode the route is computed for.
     * @property speedMultiplier The speed multiplier the simulation starts with.
     * @property repeatMode What happens at the end of the route.
     */
    private data class Draft(
        val route: RouteDraft = RouteDraft(),
        val travelMode: TravelMode = TravelMode.DRIVING,
        val speedMultiplier: SpeedMultiplier = SpeedMultiplier.DEFAULT,
        val repeatMode: RepeatMode = RepeatMode.NONE,
    ) {

        /**
         * Builds the simulation from the draft.
         *
         * @param id The ID of the saved simulation, or `null` for an unsaved one.
         * @param name The name of the simulation, or `null` for an unsaved one.
         * @return The simulation, or `null` while no source is placed.
         */
        fun toDefinition(id: Long?, name: String?): SimulationDefinition? = route.source?.let { source ->
            SimulationDefinition(
                id = id,
                name = name,
                source = source,
                target = route.target,
                waypoints = route.waypoints,
                travelMode = travelMode,
                speedMultiplier = speedMultiplier,
                repeatMode = repeatMode,
            )
        }

        companion object {

            /** Creates the draft of a saved [definition]. */
            fun of(definition: SimulationDefinition): Draft = Draft(
                route = RouteDraft(source = definition.source, waypoints = definition.waypoints, target = definition.target),
                travelMode = definition.travelMode,
                speedMultiplier = definition.speedMultiplier,
                repeatMode = definition.repeatMode,
            )
        }
    }

    /**
     * The simulation as it was last saved.
     *
     * @property id The ID of the saved simulation.
     * @property name The saved name.
     * @property draft The saved values, to detect unsaved changes.
     */
    private data class Saved(val id: Long, val name: String, val draft: Draft)

    /**
     * The points and travel mode a route is computed for.
     *
     * @property points The points in route order.
     * @property travelMode The travel mode.
     */
    private data class RouteRequest(val points: List<GeoPoint>, val travelMode: TravelMode)

    /**
     * The state that only this ViewModel changes.
     *
     * @property loadState Whether the saved simulation is available.
     * @property draft The simulation being edited.
     * @property saved The simulation as last saved, or `null` while it was never saved.
     * @property route The state of the route of the draft.
     * @property routePoints The geometry of the computed route, or `null`.
     * @property cameraUpdate The latest camera move, or `null`.
     * @property hasUserMovedCamera `true` once the user moved the map with a gesture.
     * @property isFittingLoadedRoute `true` while the route of the loaded simulation is computed for
     * the first time, so the map can show its whole line once it is known, unless the user moved
     * the camera in the meantime.
     * @property startedDefinition The simulation last started from this editor, or `null`.
     * @property isSaving `true` while the simulation is saved under its name without the save dialog.
     * @property isLocating `true` while the current location is determined.
     * @property currentLocation The current location offered as the source, or `null`.
     * @property dialog The open dialog, or `null`.
     * @property message The message to show, or `null`.
     * @property isClosed `true` once the user left the editor.
     */
    private data class LocalState(
        val loadState: EditorLoadState,
        val draft: Draft = Draft(),
        val saved: Saved? = null,
        val route: EditorRouteState = EditorRouteState.None,
        val routePoints: List<GeoPoint>? = null,
        val cameraUpdate: CameraUpdate? = null,
        val hasUserMovedCamera: Boolean = false,
        val isFittingLoadedRoute: Boolean = false,
        val startedDefinition: SimulationDefinition? = null,
        val isSaving: Boolean = false,
        val isLocating: Boolean = false,
        val currentLocation: GeoPoint? = null,
        val dialog: EditorDialog? = null,
        val message: EditorMessage? = null,
        val isClosed: Boolean = false,
    ) {

        /**
         * `true` if the draft differs from the saved simulation. A new simulation without a source
         * has nothing worth saving.
         */
        val hasUnsavedChanges: Boolean
            get() = loadState == EditorLoadState.READY &&
                (if (saved == null) draft.route.source != null else draft != saved.draft)
    }
}
