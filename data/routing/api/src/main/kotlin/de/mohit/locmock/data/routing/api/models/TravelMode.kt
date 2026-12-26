package de.mohit.locmock.data.routing.api.models

/**
 * How a simulated device travels along a route. The routing provider computes the route for the
 * selected mode, and the simulation derives its speeds from it.
 */
enum class TravelMode {
    /** Travelling by car on roads, at the speeds the routing provider reports per segment. */
    DRIVING,

    /** Travelling on foot, at a constant walking speed. */
    WALKING,
}
