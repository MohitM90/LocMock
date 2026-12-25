package de.mohit.locmock.core.simulation.models

/** What an active simulation is currently doing. */
enum class SimulationPhase {
    /** Moving along the route. */
    RUNNING,

    /** Paused by the user; the position is held with a speed of zero. */
    PAUSED,

    /** A static location: the source is held with a speed of zero and speed commands do not apply. */
    STATIONARY,

    /** The end of a route without repeat was reached; the destination is held with a speed of zero. */
    DESTINATION_REACHED,
}
