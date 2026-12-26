package de.mohit.locmock.core.simulation.models

import de.mohit.locmock.data.routing.api.models.RoutingError

/**
 * The typed reasons why a simulation could not be started or had to end.
 * [de.mohit.locmock.core.simulation.services.SimulationService] keeps the most recent one for the
 * status command.
 */
sealed class SimulationFailure(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /** The ADB interface is disabled in the settings, so an external request was rejected. */
    class InterfaceDisabled : SimulationFailure("The ADB interface is disabled")

    /** A required setup step, such as a permission or the provider setup, is not complete. */
    class SetupIncomplete(cause: Throwable? = null) : SimulationFailure("The app setup is incomplete", cause)

    /**
     * No saved simulation matches the request.
     *
     * @property query The requested name or ID.
     */
    class NotFound(val query: String) : SimulationFailure("No simulation \"$query\" exists")

    /**
     * The start request had missing or invalid parameters.
     *
     * @property details What was wrong with the parameters.
     */
    class InvalidParameters(val details: String) : SimulationFailure("Invalid parameters: $details")

    /**
     * The route could not be computed when the simulation was started.
     *
     * @property error The typed routing error.
     */
    class RoutingFailed(val error: RoutingError) :
        SimulationFailure("The route could not be computed: ${error.message}", error)

    /**
     * LocMock is not, or no longer, the selected mock location app.
     *
     * @param cause The error reported by the mock location injection.
     */
    class MockPermissionMissing(cause: Throwable? = null) :
        SimulationFailure("LocMock is not selected as the mock location app", cause)

    /**
     * The mock providers could not be registered for another reason.
     *
     * @param cause The error reported by the mock location injection.
     */
    class MockLocationFailed(cause: Throwable) :
        SimulationFailure("The mock providers could not be registered: ${cause.message}", cause)
}
