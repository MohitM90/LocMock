package de.mohit.locmock.core.simulation.engine

import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.data.simulations.models.SpeedMultiplier

/**
 * The user-controlled settings of a running simulation, applied by the [SimulationEngine] as soon as
 * they change.
 *
 * @property paused `true` while the simulation is paused.
 * @property multiplier The factor applied to the simulated speed.
 */
@ExcludeFromJacocoGeneratedReport
internal data class SimulationControls(
    val paused: Boolean = false,
    val multiplier: SpeedMultiplier = SpeedMultiplier.DEFAULT,
)
