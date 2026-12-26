package de.mohit.locmock.feature.mapboxsetup.ui.models

import androidx.annotation.StringRes
import de.mohit.locmock.data.mapboxtoken.models.MapboxTokenError
import de.mohit.locmock.feature.mapboxsetup.R

/**
 * The reason, shown to the user, why a token was not stored or removed.
 *
 * @property messageRes The message that explains the reason.
 */
enum class TokenEntryError(@param:StringRes val messageRes: Int) {

    /** A secret token (`sk.`) was entered. */
    SECRET_TOKEN(R.string.mapbox_token_error_secret),

    /** The input is not a public token (`pk.`). */
    NOT_PUBLIC_TOKEN(R.string.mapbox_token_error_not_public),

    /** Mapbox reported the token as invalid. */
    INVALID(R.string.mapbox_token_error_invalid),

    /** The token could not be checked because of a network error; the user can retry. */
    NETWORK(R.string.mapbox_token_error_network),

    /** The Mapbox token service answered unexpectedly; the user can retry. */
    UNAVAILABLE(R.string.mapbox_token_error_unavailable),

    /** The token could not be written to or removed from the device. */
    STORAGE(R.string.mapbox_token_error_storage),
}

/**
 * Maps a failure of the token repository to the error shown to the user.
 *
 * @return The matching [TokenEntryError]; unexpected exceptions map to [TokenEntryError.UNAVAILABLE].
 */
fun Throwable.toTokenEntryError(): TokenEntryError = when (this) {
    is MapboxTokenError.SecretToken -> TokenEntryError.SECRET_TOKEN
    is MapboxTokenError.NotPublicToken -> TokenEntryError.NOT_PUBLIC_TOKEN
    is MapboxTokenError.Invalid -> TokenEntryError.INVALID
    is MapboxTokenError.Network -> TokenEntryError.NETWORK
    is MapboxTokenError.Unavailable -> TokenEntryError.UNAVAILABLE
    is MapboxTokenError.Storage -> TokenEntryError.STORAGE
    else -> TokenEntryError.UNAVAILABLE
}
