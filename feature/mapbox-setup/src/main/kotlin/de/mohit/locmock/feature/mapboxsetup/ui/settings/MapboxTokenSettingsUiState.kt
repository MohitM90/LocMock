package de.mohit.locmock.feature.mapboxsetup.ui.settings

import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.feature.mapboxsetup.ui.models.TokenEntryError
import de.mohit.locmock.feature.mapboxsetup.ui.models.TokenEntryUiState

/**
 * UI state of the Mapbox section in the settings.
 *
 * @property maskedToken The stored token in masked form, or `null` while no token is stored.
 * @property isTokenUnreadable `true` if the stored token cannot be read; the section then shows
 * an error instead of the token and its actions.
 * @property dialog The dialog that is currently shown.
 * @property replacement The state of the form in which a new token is entered.
 * @property isRemoving `true` while the stored token is removed.
 * @property removeError The reason why the token could not be removed, or `null`.
 */
@ExcludeFromJacocoGeneratedReport
data class MapboxTokenSettingsUiState(
    val maskedToken: String? = null,
    val isTokenUnreadable: Boolean = false,
    val dialog: MapboxTokenSettingsDialog = MapboxTokenSettingsDialog.NONE,
    val replacement: TokenEntryUiState = TokenEntryUiState(),
    val isRemoving: Boolean = false,
    val removeError: TokenEntryError? = null,
)

/** The dialogs of the Mapbox settings section. */
enum class MapboxTokenSettingsDialog {

    /** No dialog is shown. */
    NONE,

    /** The dialog in which the user enters a new token. */
    REPLACE,

    /** The dialog in which the user confirms removing the token. */
    REMOVE,
}
