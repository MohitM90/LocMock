package de.mohit.locmock.data.routing.api.models

/**
 * The typed reasons why a route could not be computed. They are returned as the failure of the
 * [Result] of [de.mohit.locmock.data.routing.api.repositories.RoutingRepository.computeRoute], so
 * callers can show a specific message for each case.
 */
sealed class RoutingError(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /** The routing provider found no route between the requested points. */
    class NoRoute : RoutingError("No route found between the points")

    /**
     * The routing provider could not be reached, for example because the device is offline.
     *
     * @param cause The underlying I/O error.
     */
    class Network(cause: Throwable? = null) : RoutingError("The routing provider could not be reached", cause)

    /** The routing provider rejected the access token or no valid token is configured. */
    class Unauthorized : RoutingError("The routing provider rejected the access token")

    /**
     * Any other error reported by the routing provider.
     *
     * @param message A description of the error, suitable for logging.
     * @param cause The underlying error, if any.
     */
    class Provider(message: String, cause: Throwable? = null) : RoutingError(message, cause)
}
