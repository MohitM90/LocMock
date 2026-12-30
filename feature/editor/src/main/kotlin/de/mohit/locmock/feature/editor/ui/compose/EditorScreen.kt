package de.mohit.locmock.feature.editor.ui.compose

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.withResumed
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.map.api.models.MapContentState
import de.mohit.locmock.core.map.api.models.MapMarker
import de.mohit.locmock.core.map.api.ui.MapContent
import de.mohit.locmock.core.simulation.models.SimulationPhase
import de.mohit.locmock.core.ui.compose.components.EmptyState
import de.mohit.locmock.core.ui.compose.theme.LocMockTheme
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.data.simulations.models.RepeatMode
import de.mohit.locmock.data.simulations.models.SpeedMultiplier
import de.mohit.locmock.feature.editor.R
import de.mohit.locmock.feature.editor.ui.EditorDialog
import de.mohit.locmock.feature.editor.ui.EditorLoadState
import de.mohit.locmock.feature.editor.ui.EditorRouteState
import de.mohit.locmock.feature.editor.ui.EditorRunState
import de.mohit.locmock.feature.editor.ui.EditorUiState
import de.mohit.locmock.feature.editor.ui.EditorViewModel
import de.mohit.locmock.feature.editor.ui.RouteSummary
import de.mohit.locmock.feature.editor.ui.toLabel
import de.mohit.locmock.core.ui.R as CoreUiR

/** Test tag of the text field in the save dialog. */
const val SAVE_INPUT_TEST_TAG = "editor_save_input"

/** The distance of the map controls from the screen edge, the panel, and each other. */
private val MAP_CONTROLS_MARGIN = 16.dp

/** The width of the panel beside the map in landscape, without the space for system bars. */
private val SIDE_PANEL_WIDTH = 420.dp

/** The largest share of the screen width the panel beside the map takes. */
private const val MAX_SIDE_PANEL_FRACTION = 0.5f

/** The largest share of the screen height the panel below the map takes. */
private const val MAX_BOTTOM_PANEL_FRACTION = 0.6f

/**
 * The map editor bound to its ViewModel.
 *
 * @param simulationId The ID of the saved simulation to edit, or `null` for a new simulation.
 * @param mapContent The map of the installed app's map provider.
 * @param onBack Called once the user left the editor.
 * @param onOpenTokenSettings Called when the user wants to fix a rejected access token.
 * @param modifier The modifier for the screen.
 * @param viewModel The ViewModel of the editor.
 */
@Composable
fun EditorRoot(
    simulationId: Long?,
    mapContent: MapContent,
    onBack: () -> Unit,
    onOpenTokenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditorViewModel = hiltViewModel<EditorViewModel, EditorViewModel.Factory>(
        creationCallback = { factory -> factory.create(simulationId) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    // A save can finish while the editor is not resumed; leaving then would be dropped.
    LaunchedEffect(uiState.isClosed) {
        if (uiState.isClosed) lifecycle.withResumed { onBack() }
    }

    EditorScreen(
        state = uiState,
        mapContent = mapContent,
        actions = EditorActions(
            onBack = viewModel::onBackClick,
            onMapLongPress = viewModel::onMapLongPress,
            onMarkerClick = viewModel::onMarkerClick,
            onCameraMove = viewModel::onCameraMove,
            onMyLocation = viewModel::onMyLocationClick,
            onRouteOverview = viewModel::onRouteOverviewClick,
            onUseCurrentLocation = viewModel::onUseCurrentLocationClick,
            onCurrentLocationDismissed = viewModel::onCurrentLocationDismissed,
            onTravelModeChange = viewModel::onTravelModeChange,
            onSlowerMultiplier = viewModel::onSlowerMultiplierClick,
            onFasterMultiplier = viewModel::onFasterMultiplierClick,
            onRepeatModeChange = viewModel::onRepeatModeChange,
            onRetryRoute = viewModel::onRetryRouteClick,
            onOpenTokenSettings = onOpenTokenSettings,
            onRetryLoad = viewModel::onRetryLoadClick,
            onStart = viewModel::onStartClick,
            onPause = viewModel::onPauseClick,
            onResume = viewModel::onResumeClick,
            onRunSlower = viewModel::onRunSlowerClick,
            onRunFaster = viewModel::onRunFasterClick,
            onStop = viewModel::onStopClick,
            onSave = viewModel::onSaveClick,
            onSaveInputChange = viewModel::onSaveInputChange,
            onConfirmSave = viewModel::onConfirmSave,
            onLeaveSave = viewModel::onLeaveSaveClick,
            onLeaveDiscard = viewModel::onLeaveDiscardClick,
            onDismissDialog = viewModel::onDismissDialog,
            onMessageShown = viewModel::onMessageShown,
        ),
        modifier = modifier,
    )
}

/**
 * The callbacks of the map editor.
 *
 * @property onBack Called when the user wants to leave the editor.
 * @property onMapLongPress Called with the location the user long-pressed.
 * @property onMarkerClick Called with the marker the user tapped to remove its point.
 * @property onCameraMove Called when the user starts to move the map with a gesture.
 * @property onMyLocation Called when the user wants to see the device's current location.
 * @property onRouteOverview Called when the user wants to see the whole route.
 * @property onUseCurrentLocation Called when the user uses the current location as the start.
 * @property onCurrentLocationDismissed Called when the offer to use the current location is dismissed.
 * @property onTravelModeChange Called with the selected travel mode.
 * @property onSlowerMultiplier Called when the user lowers the speed multiplier.
 * @property onFasterMultiplier Called when the user raises the speed multiplier.
 * @property onRepeatModeChange Called with the selected repeat mode.
 * @property onRetryRoute Called when the user wants to compute the route again.
 * @property onOpenTokenSettings Called when the user wants to fix a rejected access token.
 * @property onRetryLoad Called when the user wants to read the saved simulation again.
 * @property onStart Called when the user starts the simulation.
 * @property onPause Called when the user pauses the running simulation.
 * @property onResume Called when the user resumes the paused simulation.
 * @property onRunSlower Called when the user slows the running simulation down.
 * @property onRunFaster Called when the user speeds the running simulation up.
 * @property onStop Called when the user stops the running simulation.
 * @property onSave Called when the user wants to save the simulation.
 * @property onSaveInputChange Called with the name entered in the save dialog.
 * @property onConfirmSave Called when the user confirms the save dialog.
 * @property onLeaveSave Called when the user chooses to save in the leave dialog.
 * @property onLeaveDiscard Called when the user discards the changes in the leave dialog.
 * @property onDismissDialog Called when the open dialog is dismissed.
 * @property onMessageShown Called once the message was shown.
 */
class EditorActions(
    val onBack: () -> Unit = {},
    val onMapLongPress: (GeoPoint) -> Unit = {},
    val onMarkerClick: (MapMarker) -> Unit = {},
    val onCameraMove: () -> Unit = {},
    val onMyLocation: () -> Unit = {},
    val onRouteOverview: () -> Unit = {},
    val onUseCurrentLocation: () -> Unit = {},
    val onCurrentLocationDismissed: () -> Unit = {},
    val onTravelModeChange: (TravelMode) -> Unit = {},
    val onSlowerMultiplier: () -> Unit = {},
    val onFasterMultiplier: () -> Unit = {},
    val onRepeatModeChange: (RepeatMode) -> Unit = {},
    val onRetryRoute: () -> Unit = {},
    val onOpenTokenSettings: () -> Unit = {},
    val onRetryLoad: () -> Unit = {},
    val onStart: () -> Unit = {},
    val onPause: () -> Unit = {},
    val onResume: () -> Unit = {},
    val onRunSlower: () -> Unit = {},
    val onRunFaster: () -> Unit = {},
    val onStop: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onSaveInputChange: (String) -> Unit = {},
    val onConfirmSave: () -> Unit = {},
    val onLeaveSave: () -> Unit = {},
    val onLeaveDiscard: () -> Unit = {},
    val onDismissDialog: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

/**
 * The map editor. The map fills the screen; long-pressing it places the start, the destination, and
 * further points, and tapping a marker removes its point. A panel below the map, or beside it in
 * landscape, shows the route summary or a hint, the playback settings unless the simulation is a
 * static location, and the start button, or the controls of the simulation while it runs. Buttons
 * floating on the map show the whole route and the device's current location. The map keeps its
 * logo and attribution clear of the panel and of messages through its ornament padding.
 *
 * Navigating back with unsaved changes asks whether to save or discard them.
 *
 * @param state The state of the editor.
 * @param mapContent The map of the installed app's map provider.
 * @param actions The callbacks of the editor.
 * @param modifier The modifier for the screen.
 */
@Composable
fun EditorScreen(state: EditorUiState, mapContent: MapContent, actions: EditorActions, modifier: Modifier = Modifier) {
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val density = LocalDensity.current
    var panelHeight by remember { mutableStateOf(0.dp) }
    var snackbarHeight by remember { mutableStateOf(0.dp) }
    val mapControlsLift by animateDpAsState(targetValue = snackbarHeight, label = "mapControlsLift")

    BackHandler(enabled = state.hasUnsavedChanges, onBack = actions.onBack)

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(resources.getString(message.messageRes, state.maxPoints))
        actions.onMessageShown()
    }
    LaunchedEffect(state.currentLocation) {
        if (state.currentLocation == null) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = resources.getString(R.string.editor_current_location_found),
            actionLabel = resources.getString(R.string.editor_use_as_source),
            withDismissAction = true,
            duration = SnackbarDuration.Long,
        )
        if (result == SnackbarResult.ActionPerformed) {
            actions.onUseCurrentLocation()
        } else {
            actions.onCurrentLocationDismissed()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = { EditorTopAppBar(state = state, actions = actions) },
    ) { innerPadding ->
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val layoutDirection = LocalLayoutDirection.current
            val isReady = state.loadState == EditorLoadState.READY
            val isSideBySide = maxWidth > maxHeight
            val topInset = innerPadding.calculateTopPadding()
            val bottomInset = innerPadding.calculateBottomPadding()
            val startInset = innerPadding.calculateStartPadding(layoutDirection)
            val sidePanelWidth = SIDE_PANEL_WIDTH.coerceAtMost(maxWidth * MAX_SIDE_PANEL_FRACTION) + startInset
            // The area of the map that no panel or system bar covers.
            val mapStart = if (isReady && isSideBySide) sidePanelWidth else 0.dp
            val mapEnd = if (isSideBySide) innerPadding.calculateEndPadding(layoutDirection) else 0.dp
            val mapBottom = if (isReady && !isSideBySide) panelHeight else bottomInset
            when (state.loadState) {
                EditorLoadState.LOADING -> Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator()
                }
                EditorLoadState.NOT_FOUND, EditorLoadState.READ_FAILED -> LoadError(
                    loadState = state.loadState,
                    onRetry = actions.onRetryLoad,
                    modifier = Modifier.padding(innerPadding),
                )
                EditorLoadState.READY -> {
                    mapContent.Map(
                        state = state.mapState,
                        onLongPress = actions.onMapLongPress,
                        onMarkerClick = actions.onMarkerClick,
                        onCameraMove = actions.onCameraMove,
                        contentPadding = PaddingValues(start = mapStart, top = topInset, end = mapEnd, bottom = mapBottom),
                        ornamentPadding = PaddingValues(
                            start = mapStart,
                            top = topInset,
                            end = mapEnd,
                            bottom = mapBottom + mapControlsLift,
                        ),
                        modifier = Modifier.fillMaxSize(),
                    )
                    MapControls(
                        state = state,
                        actions = actions,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = mapEnd + MAP_CONTROLS_MARGIN, bottom = mapBottom + mapControlsLift + MAP_CONTROLS_MARGIN),
                    )
                    if (isSideBySide) {
                        EditorPanel(
                            state = state,
                            actions = actions,
                            insets = PaddingValues(start = startInset, bottom = bottomInset),
                            shape = RectangleShape,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(top = topInset)
                                .width(sidePanelWidth)
                                .fillMaxHeight(),
                        )
                    } else {
                        EditorPanel(
                            state = state,
                            actions = actions,
                            insets = PaddingValues(bottom = bottomInset),
                            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .heightIn(max = maxHeight * MAX_BOTTOM_PANEL_FRACTION)
                                .onSizeChanged { size -> panelHeight = with(density) { size.height.toDp() } },
                        )
                    }
                }
            }
            Box(modifier = Modifier.fillMaxSize().padding(start = mapStart, end = mapEnd, bottom = mapBottom)) {
                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .onSizeChanged { size -> snackbarHeight = with(density) { size.height.toDp() } },
                )
            }
        }
    }

    EditorDialogs(dialog = state.dialog, actions = actions)
}

/**
 * The top app bar of the editor with the way back and saving.
 *
 * @param state The state of the editor.
 * @param actions The callbacks of the editor.
 */
@Composable
private fun EditorTopAppBar(state: EditorUiState, actions: EditorActions) {
    TopAppBar(
        title = {
            Text(
                text = state.name
                    ?: stringResource(if (state.isNewSimulation) R.string.editor_title_new else R.string.editor_title_edit),
                maxLines = 1,
            )
        },
        navigationIcon = {
            IconButton(onClick = actions.onBack) {
                Icon(painter = painterResource(R.drawable.ic_arrow_back), contentDescription = stringResource(R.string.editor_back))
            }
        },
        actions = {
            if (state.loadState == EditorLoadState.READY) {
                IconButton(onClick = actions.onSave, enabled = state.hasSource && !state.isSaving) {
                    Icon(painter = painterResource(R.drawable.ic_save), contentDescription = stringResource(R.string.editor_save))
                }
            }
        },
    )
}

/**
 * The camera controls floating on the map above the panel: the route overview, shown once a point
 * is placed, and the device's current location, with a progress indicator while it is determined.
 *
 * @param state The state of the editor.
 * @param actions The callbacks of the editor.
 * @param modifier The modifier for the controls.
 */
@Composable
private fun MapControls(state: EditorUiState, actions: EditorActions, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(MAP_CONTROLS_MARGIN)) {
        if (state.hasSource) {
            SmallFloatingActionButton(onClick = actions.onRouteOverview) {
                Icon(
                    painter = painterResource(R.drawable.ic_route),
                    contentDescription = stringResource(R.string.editor_route_overview),
                )
            }
        }
        SmallFloatingActionButton(onClick = { if (!state.isLocating) actions.onMyLocation() }) {
            if (state.isLocating) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    painter = painterResource(R.drawable.ic_my_location),
                    contentDescription = stringResource(R.string.editor_my_location),
                )
            }
        }
    }
}

/**
 * Explains that the saved simulation cannot be shown, with a retry if reading it failed.
 *
 * @param loadState [EditorLoadState.NOT_FOUND] or [EditorLoadState.READ_FAILED].
 * @param onRetry Called when the user wants to read the simulation again.
 * @param modifier The modifier for the content.
 */
@Composable
private fun LoadError(loadState: EditorLoadState, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    val isNotFound = loadState == EditorLoadState.NOT_FOUND
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyState(
            icon = painterResource(CoreUiR.drawable.ic_warning),
            title = stringResource(if (isNotFound) R.string.editor_load_not_found_title else R.string.editor_load_failed_title),
            description = stringResource(
                if (isNotFound) R.string.editor_load_not_found_description else R.string.editor_load_failed_description,
            ),
        )
        if (!isNotFound) {
            Button(onClick = onRetry) { Text(stringResource(R.string.editor_load_retry)) }
        }
    }
}

/**
 * The panel of the editor: the route status, the playback settings, and the start or run controls.
 * Its content scrolls if it does not fit.
 *
 * @param state The state of the editor.
 * @param actions The callbacks of the editor.
 * @param insets The space for the system bars that the panel extends under.
 * @param shape The shape of the panel.
 * @param modifier The modifier for the panel, which sets its size and position.
 */
@Composable
private fun EditorPanel(
    state: EditorUiState,
    actions: EditorActions,
    insets: PaddingValues,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = shape,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(insets)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RouteStatus(state = state, actions = actions)
            val run = state.run
            if (run == null) {
                if (state.hasSource && !state.isStaticLocation) PlaybackSettings(state = state, actions = actions)
                Button(onClick = actions.onStart, enabled = state.hasSource, modifier = Modifier.fillMaxWidth()) {
                    Icon(painter = painterResource(R.drawable.ic_play_arrow), contentDescription = null)
                    Text(text = stringResource(R.string.editor_start), modifier = Modifier.padding(start = 8.dp))
                }
            } else {
                RunControls(run = run, actions = actions)
            }
        }
    }
}

/**
 * The status of the panel: a hint while no route applies, the progress of the route computation,
 * the route summary, or why the route failed with the ways to fix it; while the simulation runs,
 * what it does.
 *
 * @param state The state of the editor.
 * @param actions The callbacks of the editor.
 */
@Composable
private fun RouteStatus(state: EditorUiState, actions: EditorActions) {
    val run = state.run
    val route = state.route
    when {
        run != null -> StatusText(runStatus(run))
        !state.hasSource -> StatusText(stringResource(R.string.editor_hint_empty))
        state.isStaticLocation -> StatusText(stringResource(R.string.editor_hint_static))
        route is EditorRouteState.Loading -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            StatusText(stringResource(R.string.editor_route_loading))
        }
        route is EditorRouteState.Ready -> StatusText(routeSummaryText(route.summary))
        route is EditorRouteState.Failed -> Column {
            Text(
                text = stringResource(route.error.messageRes),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = actions.onRetryRoute) { Text(stringResource(R.string.editor_route_retry)) }
                if (route.error.offersTokenSettings) {
                    TextButton(onClick = actions.onOpenTokenSettings) { Text(stringResource(R.string.editor_token_settings)) }
                }
            }
        }
        else -> Unit
    }
    if (state.hasSource && run == null) {
        Text(
            text = stringResource(R.string.editor_hint_remove),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * A line of the panel's status.
 *
 * @param text The text of the line.
 */
@Composable
private fun StatusText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyLarge)
}

/**
 * Formats the distance and duration of a route.
 *
 * @param summary The route summary.
 * @return The text, e.g. "12.4 km · 17 min at 1x".
 */
@Composable
private fun routeSummaryText(summary: RouteSummary): String {
    val distance = if (summary.isDistanceInKilometers) {
        stringResource(R.string.editor_distance_km, summary.distanceValue)
    } else {
        stringResource(R.string.editor_distance_m, summary.distanceValue)
    }
    val duration = if (summary.durationHours > 0) {
        stringResource(R.string.editor_duration_h_min, summary.durationHours, summary.durationMinutes)
    } else {
        stringResource(R.string.editor_duration_min, summary.durationMinutes)
    }
    return stringResource(R.string.editor_route_summary, distance, duration)
}

/**
 * Describes what the simulation started from the editor does.
 *
 * @param run The state of the simulation.
 * @return The text of the status.
 */
@Composable
private fun runStatus(run: EditorRunState): String = when (run.phase) {
    null -> stringResource(R.string.editor_run_starting)
    SimulationPhase.RUNNING -> stringResource(
        R.string.editor_run_running,
        stringResource(R.string.editor_multiplier, run.multiplier.toLabel()),
    )
    SimulationPhase.PAUSED -> stringResource(R.string.editor_run_paused)
    SimulationPhase.STATIONARY -> stringResource(R.string.editor_run_stationary)
    SimulationPhase.DESTINATION_REACHED -> stringResource(R.string.editor_run_destination_reached)
}

/**
 * The travel mode, speed multiplier, and repeat mode of a simulation with a route.
 *
 * @param state The state of the editor.
 * @param actions The callbacks of the editor.
 */
@Composable
private fun PlaybackSettings(state: EditorUiState, actions: EditorActions) {
    val travelModes = listOf(
        Triple(TravelMode.DRIVING, R.string.editor_mode_driving, R.drawable.ic_directions_car),
        Triple(TravelMode.WALKING, R.string.editor_mode_walking, R.drawable.ic_directions_walk),
    )
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        travelModes.forEachIndexed { index, (mode, label, icon) ->
            SegmentedButton(
                selected = state.travelMode == mode,
                onClick = { actions.onTravelModeChange(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = travelModes.size),
                icon = { Icon(painter = painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp)) },
                label = { Text(stringResource(label)) },
            )
        }
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = stringResource(R.string.editor_speed),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f),
        )
        IconButton(onClick = actions.onSlowerMultiplier, enabled = state.speedMultiplier != SpeedMultiplier.entries.first()) {
            Icon(painter = painterResource(R.drawable.ic_remove), contentDescription = stringResource(R.string.editor_slower))
        }
        Text(
            text = stringResource(R.string.editor_multiplier, state.speedMultiplier.toLabel()),
            style = MaterialTheme.typography.titleMedium,
        )
        IconButton(onClick = actions.onFasterMultiplier, enabled = state.speedMultiplier != SpeedMultiplier.entries.last()) {
            Icon(painter = painterResource(R.drawable.ic_add), contentDescription = stringResource(R.string.editor_faster))
        }
    }
    val repeatModes = listOf(
        RepeatMode.NONE to R.string.editor_repeat_none,
        RepeatMode.LOOP to R.string.editor_repeat_loop,
        RepeatMode.BACK_AND_FORTH to R.string.editor_repeat_back_and_forth,
    )
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
        repeatModes.forEachIndexed { index, (mode, label) ->
            SegmentedButton(
                selected = state.repeatMode == mode,
                onClick = { actions.onRepeatModeChange(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = repeatModes.size),
                label = { Text(text = stringResource(label), maxLines = 1) },
            )
        }
    }
}

/**
 * The controls of the simulation started from the editor: slower, pause or resume, and faster
 * along a route, and stop. A static location and a simulation that is still starting can only
 * be stopped.
 *
 * @param run The state of the simulation.
 * @param actions The callbacks of the editor.
 */
@Composable
private fun RunControls(run: EditorRunState, actions: EditorActions) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (run.isStarting) {
            CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
        } else if (!run.isStaticLocation) {
            FilledTonalIconButton(onClick = actions.onRunSlower, enabled = run.multiplier != SpeedMultiplier.entries.first()) {
                Icon(painter = painterResource(R.drawable.ic_fast_rewind), contentDescription = stringResource(R.string.editor_slower))
            }
            if (run.phase == SimulationPhase.PAUSED) {
                FilledTonalIconButton(onClick = actions.onResume) {
                    Icon(painter = painterResource(R.drawable.ic_play_arrow), contentDescription = stringResource(R.string.editor_resume))
                }
            } else {
                FilledTonalIconButton(onClick = actions.onPause) {
                    Icon(painter = painterResource(R.drawable.ic_pause), contentDescription = stringResource(R.string.editor_pause))
                }
            }
            FilledTonalIconButton(onClick = actions.onRunFaster, enabled = run.multiplier != SpeedMultiplier.entries.last()) {
                Icon(painter = painterResource(R.drawable.ic_fast_forward), contentDescription = stringResource(R.string.editor_faster))
            }
        }
        FilledTonalButton(onClick = actions.onStop, modifier = Modifier.weight(1f)) {
            Icon(painter = painterResource(R.drawable.ic_stop), contentDescription = null)
            Text(text = stringResource(R.string.editor_stop), modifier = Modifier.padding(start = 8.dp))
        }
    }
}

/**
 * Shows the open dialog of the editor, if any.
 *
 * @param dialog The open dialog, or `null`.
 * @param actions The callbacks of the editor.
 */
@Composable
private fun EditorDialogs(dialog: EditorDialog?, actions: EditorActions) {
    when (dialog) {
        is EditorDialog.Save -> SaveDialog(dialog = dialog, actions = actions)
        is EditorDialog.Leave -> LeaveDialog(dialog = dialog, actions = actions)
        null -> Unit
    }
}

/**
 * Asks for the name to save the simulation under.
 *
 * @param dialog The state of the dialog.
 * @param actions The callbacks of the editor.
 */
@Composable
private fun SaveDialog(dialog: EditorDialog.Save, actions: EditorActions) {
    AlertDialog(
        onDismissRequest = { if (!dialog.isSaving) actions.onDismissDialog() },
        title = { Text(stringResource(R.string.editor_save_title)) },
        text = {
            OutlinedTextField(
                value = dialog.input,
                onValueChange = actions.onSaveInputChange,
                modifier = Modifier.testTag(SAVE_INPUT_TEST_TAG),
                enabled = !dialog.isSaving,
                label = { Text(stringResource(R.string.editor_save_label)) },
                supportingText = dialog.error?.let { error -> { Text(stringResource(error.messageRes)) } },
                isError = dialog.error != null,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { actions.onConfirmSave() }),
            )
        },
        confirmButton = {
            TextButton(onClick = actions.onConfirmSave, enabled = !dialog.isSaving) {
                Text(stringResource(R.string.editor_save))
            }
        },
        dismissButton = {
            TextButton(onClick = actions.onDismissDialog, enabled = !dialog.isSaving) {
                Text(stringResource(R.string.editor_leave_cancel))
            }
        },
    )
}

/**
 * Asks whether to save or discard the unsaved changes before leaving the editor.
 *
 * @param dialog The state of the dialog.
 * @param actions The callbacks of the editor.
 */
@Composable
private fun LeaveDialog(dialog: EditorDialog.Leave, actions: EditorActions) {
    AlertDialog(
        onDismissRequest = actions.onDismissDialog,
        title = { Text(stringResource(R.string.editor_leave_title)) },
        text = {
            Text(stringResource(if (dialog.canSave) R.string.editor_leave_message else R.string.editor_leave_message_no_source))
        },
        confirmButton = {
            Row {
                TextButton(onClick = actions.onDismissDialog) { Text(stringResource(R.string.editor_leave_cancel)) }
                TextButton(onClick = actions.onLeaveDiscard) { Text(stringResource(R.string.editor_leave_discard)) }
                if (dialog.canSave) {
                    TextButton(onClick = actions.onLeaveSave) { Text(stringResource(R.string.editor_save)) }
                }
            }
        },
    )
}

/** A stand-in for the provider's map in previews. */
private object PreviewMapContent : MapContent {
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
        Box(modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant))
    }
}

@Preview(showBackground = true)
@Composable
private fun EditorScreenRoutePreview() {
    LocMockTheme {
        EditorScreen(
            state = EditorUiState(
                hasSource = true,
                route = EditorRouteState.Ready(RouteSummary(distanceMeters = 12_400.0, durationSeconds = 1_020.0)),
            ),
            mapContent = PreviewMapContent,
            actions = EditorActions(),
        )
    }
}

@Preview(showBackground = true, widthDp = 800, heightDp = 380)
@Composable
private fun EditorScreenLandscapePreview() {
    LocMockTheme {
        EditorScreen(
            state = EditorUiState(
                hasSource = true,
                route = EditorRouteState.Ready(RouteSummary(distanceMeters = 12_400.0, durationSeconds = 1_020.0)),
            ),
            mapContent = PreviewMapContent,
            actions = EditorActions(),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun EditorScreenRunningPreview() {
    LocMockTheme {
        EditorScreen(
            state = EditorUiState(
                name = "Commute",
                hasSource = true,
                run = EditorRunState(
                    isStarting = false,
                    phase = SimulationPhase.RUNNING,
                    multiplier = SpeedMultiplier.X2,
                    isStaticLocation = false,
                ),
            ),
            mapContent = PreviewMapContent,
            actions = EditorActions(),
        )
    }
}
