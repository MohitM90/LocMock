package de.mohit.locmock.data.mapboxtoken.models

import android.annotation.SuppressLint
import kotlinx.serialization.Serializable

/**
 * Response of the Mapbox Tokens API v2 validation request.
 *
 * @property code The validation result, e.g. `TokenValid`, `TokenInvalid`, `TokenMalformed`,
 * `TokenExpired` or `TokenRevoked`.
 */
@SuppressLint("UnsafeOptInUsageError")
@Serializable
internal data class TokenValidationResponse(
    val code: String,
) {

    /** Whether Mapbox confirmed the token as valid. */
    val isValid: Boolean
        get() = code == CODE_VALID
}

private const val CODE_VALID = "TokenValid"
