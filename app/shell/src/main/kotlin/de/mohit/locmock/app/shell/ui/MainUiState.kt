package de.mohit.locmock.app.shell.ui

import androidx.navigation3.runtime.NavKey
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport

/** The state of the start-up gate and of the setup that decides which flow the app shows. */
sealed interface MainUiState {

    /** The provider is being prepared or the setup has not been checked yet; the splash screen stays. */
    @ExcludeFromJacocoGeneratedReport
    data object Loading : MainUiState

    /** The provider could not be prepared or the setup could not be checked; the app shows an error. */
    @ExcludeFromJacocoGeneratedReport
    data object Failed : MainUiState

    /**
     * The setup was checked and the app can be shown.
     *
     * @property requiredOnboarding The onboarding destination the setup requires, or `null` if
     * the setup is complete.
     */
    @ExcludeFromJacocoGeneratedReport
    data class Ready(val requiredOnboarding: NavKey?) : MainUiState
}
