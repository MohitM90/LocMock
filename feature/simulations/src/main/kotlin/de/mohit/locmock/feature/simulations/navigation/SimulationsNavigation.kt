@file:ExcludeFromJacocoGeneratedReport // only registers composable entries; covered by instrumented tests.

package de.mohit.locmock.feature.simulations.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.feature.simulations.ui.compose.SimulationListScreen
import kotlinx.serialization.Serializable

/** The destination of the simulation list, the app's home screen. */
@ExcludeFromJacocoGeneratedReport
@Serializable
data object SimulationListKey : NavKey

/**
 * Registers the destinations of the simulation list. Creating a simulation is offered by
 * [de.mohit.locmock.feature.simulations.ui.NewSimulationButton], which the app shell places.
 *
 * @param onOpenSimulation Called with the ID of the saved simulation the user wants to open.
 */
fun EntryProviderScope<NavKey>.simulationsEntries(
    @Suppress("UNUSED_PARAMETER") onOpenSimulation: (simulationId: Long) -> Unit,
) {
    entry<SimulationListKey> {
        SimulationListScreen()
    }
}