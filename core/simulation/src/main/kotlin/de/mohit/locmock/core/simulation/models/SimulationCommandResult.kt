package de.mohit.locmock.core.simulation.models

/** The outcome of a pause, resume, faster, or slower command. */
enum class SimulationCommandResult {
    /** The command was applied; at a multiplier bound the multiplier stays unchanged. */
    SUCCESS,

    /** No simulation is starting or active. */
    NO_SIMULATION,

    /** The active simulation is a static location, to which speed and pause commands do not apply. */
    NOT_APPLICABLE,
}
