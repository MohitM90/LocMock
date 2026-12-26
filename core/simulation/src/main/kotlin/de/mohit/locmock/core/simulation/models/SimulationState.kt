package de.mohit.locmock.core.simulation.models

import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.data.simulations.models.RepeatMode
import de.mohit.locmock.data.simulations.models.SimulationDefinition
import de.mohit.locmock.data.simulations.models.SpeedMultiplier

/** The observable state of the single simulation session. */
sealed interface SimulationState {

    /** No simulation is active. */
    @ExcludeFromJacocoGeneratedReport
    data object Idle : SimulationState

    /**
     * A simulation was started and its route is being computed; no positions are produced yet.
     *
     * @property definition The simulation being started.
     */
    @ExcludeFromJacocoGeneratedReport
    data class Preparing(val definition: SimulationDefinition) : SimulationState

    /**
     * A simulation is producing positions.
     *
     * @property definition The running simulation.
     * @property frame The latest simulated position, including the phase and multiplier.
     */
    data class Active(val definition: SimulationDefinition, val frame: SimulationFrame) : SimulationState {

        /** The name of the running simulation if it is saved, otherwise `null`. */
        val name: String?
            get() = definition.name

        /** What the simulation is currently doing: running, paused, stationary, or at the destination. */
        val phase: SimulationPhase
            get() = frame.phase

        /** The speed multiplier in effect. */
        val multiplier: SpeedMultiplier
            get() = frame.multiplier

        /** What happens at the end of the route. */
        val repeatMode: RepeatMode
            get() = definition.repeatMode

        /** The latest simulated coordinates. */
        val position: GeoPoint
            get() = frame.position
    }

    /**
     * The simulation could not start or had to end. It stays in this state until another simulation
     * is started or stop is requested.
     *
     * @property definition The simulation that failed.
     * @property failure The reason.
     */
    @ExcludeFromJacocoGeneratedReport
    data class Failed(val definition: SimulationDefinition, val failure: SimulationFailure) : SimulationState
}
