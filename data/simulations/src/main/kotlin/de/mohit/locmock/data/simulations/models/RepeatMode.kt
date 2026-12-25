package de.mohit.locmock.data.simulations.models

/** What a route simulation does when it reaches the end of its route. */
enum class RepeatMode {
    /** Holds the position at the destination until the simulation is stopped. */
    NONE,

    /** Jumps back to the source and runs the route again. */
    LOOP,

    /** Runs the route in reverse, then forward again, and so on. */
    BACK_AND_FORTH,
}
