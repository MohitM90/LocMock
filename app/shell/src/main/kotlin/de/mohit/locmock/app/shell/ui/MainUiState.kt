package de.mohit.locmock.app.shell.ui

import androidx.navigation3.runtime.NavKey

/** The state of the start-up gate and of the setup that decides which flow the app shows. */
sealed interface MainUiState {

    /** The provider is being prepared or the setup has not been checked yet; the splash screen stays. */
    data object Loading : MainUiState

    /** The provider could not be prepared or the setup could not be checked; the app shows an error. */
    data object Failed : MainUiState

    /**
     * The setup was checked and the app can be shown.
     *
     * @property requiredOnboarding The onboarding destination the setup requires, or `null` if
     * the setup is complete.
     */
    data class Ready(val requiredOnboarding: NavKey?) : MainUiState
}
