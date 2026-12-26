package de.mohit.locmock.feature.mapboxsetup.ui.onboarding

import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.feature.mapboxsetup.ui.models.TokenEntryUiState

/**
 * UI state of the token onboarding screen.
 *
 * @property entry The state of the token form.
 * @property isTokenSaved `true` once a valid token is stored and the onboarding can be left.
 */
@ExcludeFromJacocoGeneratedReport
data class MapboxTokenOnboardingUiState(
    val entry: TokenEntryUiState = TokenEntryUiState(),
    val isTokenSaved: Boolean = false,
)
