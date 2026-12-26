package de.mohit.locmock.feature.simulations.ui.compose

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.mohit.locmock.core.ui.compose.components.EmptyState
import de.mohit.locmock.core.ui.compose.components.TopLevelTopAppBar
import de.mohit.locmock.core.ui.compose.theme.LocMockTheme
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.feature.simulations.R
import de.mohit.locmock.feature.simulations.ui.SimulationListDialog
import de.mohit.locmock.feature.simulations.ui.SimulationListItem
import de.mohit.locmock.feature.simulations.ui.SimulationListUiState
import de.mohit.locmock.feature.simulations.ui.SimulationListViewModel
import de.mohit.locmock.feature.simulations.ui.SimulationRunState
import de.mohit.locmock.core.ui.R as CoreUiR

/** Test tag of the text field in the rename dialog. */
const val RENAME_INPUT_TEST_TAG = "simulations_rename_input"

/** Space below the last list item, so the new-simulation button placed by the shell does not cover it. */
private val LIST_BOTTOM_PADDING = 96.dp

/**
 * The simulation list bound to its ViewModel.
 *
 * @param onOpenSimulation Called with the ID of the saved simulation the user wants to open.
 * @param modifier The modifier for the screen.
 * @param viewModel The ViewModel of the list.
 */
@Composable
fun SimulationListRoot(
    onOpenSimulation: (simulationId: Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SimulationListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SimulationListScreen(
        state = uiState,
        actions = SimulationListActions(
            onOpen = onOpenSimulation,
            onStart = viewModel::onStartClick,
            onStop = viewModel::onStopClick,
            onRename = viewModel::onRenameClick,
            onDuplicate = viewModel::onDuplicateClick,
            onDelete = viewModel::onDeleteClick,
            onRenameInputChange = viewModel::onRenameInputChange,
            onConfirmRename = viewModel::onConfirmRename,
            onConfirmDelete = viewModel::onConfirmDelete,
            onDismissDialog = viewModel::onDismissDialog,
            onMessageShown = viewModel::onMessageShown,
        ),
        modifier = modifier,
    )
}

/**
 * The callbacks of the simulation list.
 *
 * @property onOpen Called with the ID of the simulation the user wants to open in the editor.
 * @property onStart Called with the ID of the simulation the user wants to start.
 * @property onStop Called when the user wants to stop the running simulation.
 * @property onRename Called with the simulation the user wants to rename.
 * @property onDuplicate Called with the ID of the simulation the user wants to duplicate.
 * @property onDelete Called with the simulation the user wants to delete.
 * @property onRenameInputChange Called with the name entered in the rename dialog.
 * @property onConfirmRename Called when the user saves the new name.
 * @property onConfirmDelete Called when the user confirms deleting.
 * @property onDismissDialog Called when the open dialog is dismissed.
 * @property onMessageShown Called once the message was shown.
 */
class SimulationListActions(
    val onOpen: (Long) -> Unit = {},
    val onStart: (Long) -> Unit = {},
    val onStop: () -> Unit = {},
    val onRename: (SimulationListItem) -> Unit = {},
    val onDuplicate: (Long) -> Unit = {},
    val onDelete: (SimulationListItem) -> Unit = {},
    val onRenameInputChange: (String) -> Unit = {},
    val onConfirmRename: () -> Unit = {},
    val onConfirmDelete: () -> Unit = {},
    val onDismissDialog: () -> Unit = {},
    val onMessageShown: () -> Unit = {},
)

/**
 * The simulation list, the app's home screen. It lists the saved simulations, most recently
 * modified first, marks the running one, and lets the user open, start, stop, rename, duplicate,
 * and delete them. Without saved simulations it shows an empty state. New simulations are created
 * with [NewSimulationButton], which the app shell places next to its navigation bar or in its
 * navigation rail.
 *
 * @param state The state of the list.
 * @param actions The callbacks of the list.
 * @param modifier The modifier for the screen.
 */
@Composable
fun SimulationListScreen(state: SimulationListUiState, actions: SimulationListActions, modifier: Modifier = Modifier) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val snackbarHostState = remember { SnackbarHostState() }
    val resources = LocalResources.current

    LaunchedEffect(state.message) {
        val message = state.message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(resources.getString(message.messageRes))
        actions.onMessageShown()
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopLevelTopAppBar(title = stringResource(R.string.simulations_title), scrollBehavior = scrollBehavior)
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        when {
            state.isLoading -> Unit
            state.isLoadFailed || state.items.isEmpty() -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState()),
                contentAlignment = Alignment.TopCenter,
            ) {
                if (state.isLoadFailed) {
                    EmptyState(
                        icon = painterResource(CoreUiR.drawable.ic_warning),
                        title = stringResource(R.string.simulations_load_error_title),
                        description = stringResource(R.string.simulations_load_error_description),
                    )
                } else {
                    EmptyState(
                        icon = painterResource(R.drawable.ic_route),
                        title = stringResource(R.string.simulations_empty_title),
                        description = stringResource(R.string.simulations_empty_description),
                    )
                }
            }
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding(),
                    bottom = innerPadding.calculateBottomPadding() + LIST_BOTTOM_PADDING,
                ),
            ) {
                items(state.items, key = { it.id }) { item ->
                    SimulationRow(item = item, actions = actions)
                }
            }
        }
    }

    SimulationListDialogs(dialog = state.dialog, actions = actions)
}

/**
 * One saved simulation: its name, travel mode, and run state, with the start or stop button and a
 * menu for renaming, duplicating, and deleting it. Tapping the row opens the simulation.
 *
 * @param item The simulation to show.
 * @param actions The callbacks of the list.
 */
@Composable
private fun SimulationRow(item: SimulationListItem, actions: SimulationListActions) {
    var menuExpanded by remember { mutableStateOf(false) }
    val modeIcon = when {
        item.isStaticLocation -> R.drawable.ic_location_on
        item.travelMode == TravelMode.WALKING -> R.drawable.ic_directions_walk
        else -> R.drawable.ic_directions_car
    }
    val modeLabel = when {
        item.isStaticLocation -> R.string.simulations_mode_static
        item.travelMode == TravelMode.WALKING -> R.string.simulations_mode_walking
        else -> R.string.simulations_mode_driving
    }
    val isActive = item.runState != SimulationRunState.IDLE

    ListItem(
        modifier = Modifier.fillMaxWidth(),
        onClick = { actions.onOpen(item.id) },
        leadingContent = { Icon(painter = painterResource(modeIcon), contentDescription = null) },
        supportingContent = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(stringResource(modeLabel))
                when (item.runState) {
                    SimulationRunState.IDLE -> Unit
                    SimulationRunState.STARTING -> Text(
                        text = stringResource(R.string.simulations_state_starting),
                        color = MaterialTheme.colorScheme.primary,
                    )
                    SimulationRunState.RUNNING -> Text(
                        text = stringResource(R.string.simulations_state_running),
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        trailingContent = {
            Row {
                if (isActive) {
                    IconButton(onClick = actions.onStop) {
                        Icon(
                            painter = painterResource(R.drawable.ic_stop),
                            contentDescription = stringResource(R.string.simulations_stop, item.name),
                        )
                    }
                } else {
                    IconButton(onClick = { actions.onStart(item.id) }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_play_arrow),
                            contentDescription = stringResource(R.string.simulations_start, item.name),
                        )
                    }
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_more_vert),
                            contentDescription = stringResource(R.string.simulations_more_options, item.name),
                        )
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.simulations_rename)) },
                            onClick = {
                                menuExpanded = false
                                actions.onRename(item)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.simulations_duplicate)) },
                            onClick = {
                                menuExpanded = false
                                actions.onDuplicate(item.id)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.simulations_delete)) },
                            enabled = item.runState == SimulationRunState.IDLE,
                            onClick = {
                                menuExpanded = false
                                actions.onDelete(item)
                            },
                        )
                    }
                }
            }
        },
    ) {
        Text(item.name)
    }
}

/**
 * The rename and delete dialogs of the list.
 *
 * @param dialog The dialog to show, or `null`.
 * @param actions The callbacks of the list.
 */
@Composable
private fun SimulationListDialogs(dialog: SimulationListDialog?, actions: SimulationListActions) {
    when (dialog) {
        null -> Unit
        is SimulationListDialog.Rename -> AlertDialog(
            onDismissRequest = actions.onDismissDialog,
            title = { Text(stringResource(R.string.simulations_rename_title)) },
            text = {
                OutlinedTextField(
                    value = dialog.input,
                    onValueChange = actions.onRenameInputChange,
                    modifier = Modifier.testTag(RENAME_INPUT_TEST_TAG),
                    label = { Text(stringResource(R.string.simulations_rename_label)) },
                    isError = dialog.error != null,
                    supportingText = dialog.error?.let { error -> { Text(stringResource(error.messageRes)) } },
                    singleLine = true,
                    enabled = !dialog.isSaving,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { actions.onConfirmRename() }),
                )
            },
            confirmButton = {
                TextButton(onClick = actions.onConfirmRename, enabled = !dialog.isSaving) {
                    Text(stringResource(R.string.simulations_rename_save))
                }
            },
            dismissButton = {
                TextButton(onClick = actions.onDismissDialog, enabled = !dialog.isSaving) {
                    Text(stringResource(CoreUiR.string.cancel))
                }
            },
        )
        is SimulationListDialog.Delete -> AlertDialog(
            onDismissRequest = actions.onDismissDialog,
            title = { Text(stringResource(R.string.simulations_delete_title)) },
            text = { Text(stringResource(R.string.simulations_delete_message, dialog.name)) },
            confirmButton = {
                TextButton(onClick = actions.onConfirmDelete, enabled = !dialog.isDeleting) {
                    Text(stringResource(R.string.simulations_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = actions.onDismissDialog, enabled = !dialog.isDeleting) {
                    Text(stringResource(CoreUiR.string.cancel))
                }
            },
        )
    }
}

/**
 * The primary action of the simulation list: creates a new simulation.
 *
 * @param expanded `true` to show the label next to the icon, `false` to show only the icon, e.g.
 * in a narrow navigation rail.
 * @param onClick Called when the user wants to create a new simulation.
 * @param modifier The modifier for the button.
 */
@Composable
fun NewSimulationButton(expanded: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.simulations_create)
    ExtendedFloatingActionButton(
        text = { Text(label) },
        icon = { Icon(painter = painterResource(R.drawable.ic_add), contentDescription = if (expanded) null else label) },
        onClick = onClick,
        expanded = expanded,
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
private fun SimulationListScreenEmptyPreview() {
    LocMockTheme {
        SimulationListScreen(state = SimulationListUiState(isLoading = false), actions = SimulationListActions())
    }
}

@Preview(showBackground = true)
@Composable
private fun SimulationListScreenPreview() {
    LocMockTheme {
        SimulationListScreen(
            state = SimulationListUiState(
                isLoading = false,
                items = listOf(
                    SimulationListItem(1, "Commute", TravelMode.DRIVING, isStaticLocation = false, runState = SimulationRunState.RUNNING),
                    SimulationListItem(2, "Park walk", TravelMode.WALKING, isStaticLocation = false),
                    SimulationListItem(3, "Office", TravelMode.DRIVING, isStaticLocation = true),
                ),
            ),
            actions = SimulationListActions(),
        )
    }
}

@Preview
@Composable
private fun NewSimulationButtonPreview() {
    LocMockTheme {
        NewSimulationButton(expanded = true, onClick = {})
    }
}
