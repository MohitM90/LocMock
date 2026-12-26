package de.mohit.locmock.feature.mapboxsetup.ui.models

/**
 * UI state of a form in which the user enters a Mapbox public access token.
 *
 * @property input The text the user entered.
 * @property isValidating `true` while the token is checked with Mapbox.
 * @property error The reason why the last entered token was not stored, or `null`.
 */
data class TokenEntryUiState(
    val input: String = "",
    val isValidating: Boolean = false,
    val error: TokenEntryError? = null,
) {

    /** `true` if the form may be submitted: there is input and no check is running. */
    val canSubmit: Boolean
        get() = input.isNotBlank() && !isValidating
}
