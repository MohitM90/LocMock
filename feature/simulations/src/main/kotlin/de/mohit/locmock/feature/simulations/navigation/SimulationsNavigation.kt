@file:ExcludeFromJacocoGeneratedReport // only registers composable entries; covered by instrumented tests.

package de.mohit.locmock.feature.simulations.navigation

import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.feature.simulations.ui.compose.SimulationListRoot
import kotlinx.serialization.Serializable

/** The destination of the simulation list, the app's home screen. */
@ExcludeFromJacocoGeneratedReport
@Serializable
data object SimulationListKey : NavKey

/**
 * Registers the destinations of the simulation list. Creating a simulation is offered by
 * [de.mohit.locmock.feature.simulations.ui.compose.NewSimulationButton], which the app shell places.
 *
 * @param onOpenSimulation Called with the ID of the saved simulation the user wants to open. Taps
 * while the list is not the resumed destination, e.g. while it slides out, are dropped.
 */
fun EntryProviderScope<NavKey>.simulationsEntries(onOpenSimulation: (simulationId: Long) -> Unit) {
    entry<SimulationListKey> {
        val lifecycle = LocalLifecycleOwner.current.lifecycle
        SimulationListRoot(
            onOpenSimulation = { simulationId ->
                if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) onOpenSimulation(simulationId)
            },
        )
    }
}
