package de.mohit.locmock.feature.simulations.ui.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.mohit.locmock.core.ui.compose.components.EmptyState
import de.mohit.locmock.core.ui.compose.components.TopLevelTopAppBar
import de.mohit.locmock.core.ui.compose.theme.LocMockTheme
import de.mohit.locmock.feature.simulations.R

/**
 * The simulation list, the app's home screen. Until the saved simulations are listed (task 9.1),
 * it shows the empty state. New simulations are created with [NewSimulationButton], which the app
 * shell places next to its navigation bar or in its navigation rail.
 *
 * @param modifier The modifier for the screen.
 */
@Composable
fun SimulationListScreen(modifier: Modifier = Modifier) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopLevelTopAppBar(title = stringResource(R.string.simulations_title), scrollBehavior = scrollBehavior)
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            EmptyState(
                icon = painterResource(R.drawable.ic_route),
                title = stringResource(R.string.simulations_empty_title),
                description = stringResource(R.string.simulations_empty_description),
            )
        }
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
private fun SimulationListScreenPreview() {
    LocMockTheme {
        SimulationListScreen()
    }
}

@Preview
@Composable
private fun NewSimulationButtonPreview() {
    LocMockTheme {
        NewSimulationButton(expanded = true, onClick = {})
    }
}