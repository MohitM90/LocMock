package de.mohit.locmock.data.mapboxtoken.models

/**
 * The reason why a Mapbox access token was not stored, could not be changed or could not be read.
 *
 * @param message Description of the reason without the token itself.
 * @param cause Underlying exception, if any.
 */
sealed class MapboxTokenError(message: String, cause: Throwable? = null) : Exception(message, cause) {

    /** The input is a secret token (`sk.`), which must never be put into an app. */
    class SecretToken : MapboxTokenError("Secret tokens (sk.) must never be put into an app; a public token (pk.) is required")

    /** The input does not start with the public token prefix `pk.`. */
    class NotPublicToken : MapboxTokenError("The input is not a Mapbox public token (pk.)")

    /** Mapbox reported the token as invalid, malformed, expired or revoked. */
    class Invalid : MapboxTokenError("Mapbox reported the token as invalid")

    /**
     * The validation request failed because of a network error.
     *
     * @param cause The network error.
     */
    class Network(cause: Throwable) : MapboxTokenError("The token could not be validated because of a network error", cause)

    /**
     * Mapbox answered the validation request with an unexpected response.
     *
     * @param cause The error that describes the unexpected response.
     */
    class Unavailable(cause: Throwable) : MapboxTokenError("The Mapbox token service is unavailable", cause)

    /**
     * The token could not be read from, written to or removed from the device storage.
     *
     * @param cause The storage error.
     */
    class Storage(cause: Throwable) : MapboxTokenError("The token storage could not be accessed", cause)
}
