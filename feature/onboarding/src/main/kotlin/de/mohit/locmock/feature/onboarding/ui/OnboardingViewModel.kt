package de.mohit.locmock.feature.onboarding.ui

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import de.mohit.locmock.core.common.di.ViewModelCoroutineScope
import de.mohit.locmock.data.setup.repositories.SetupRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Holds the state of the common onboarding. The step to show is always derived from a fresh setup
 * check, so granting a prerequisite advances to the next incomplete step, and a prerequisite that
 * was granted outside the app (for example through ADB) is skipped.
 *
 * The system does not notify about changed permissions or developer settings, so the screen calls
 * [refresh] whenever it resumes, for example after returning from the system settings.
 *
 * @param setupRepository Checks which common prerequisites are met.
 * @param scope The scope of this ViewModel, canceled when it is cleared.
 */
@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val setupRepository: SetupRepository,
    @param:ViewModelCoroutineScope private val scope: CoroutineScope,
) : ViewModel(scope) {

    private val _uiState = MutableStateFlow(OnboardingUiState())

    private var refreshJob: Job? = null

    /** The current state of the onboarding. */
    val uiState: StateFlow<OnboardingUiState> = _uiState.asStateFlow()

    /**
     * Checks the setup again and shows the first common prerequisite that is not met. A running
     * check is replaced, so only the latest result is shown. Once a different step is shown, the
     * permanent denial of the previous step no longer applies.
     */
    fun refresh() {
        refreshJob?.cancel()
        refreshJob = scope.launch {
            val setupState = setupRepository.getSetupState()
            val step = setupState.missingCommonPrerequisites.firstOrNull()
            _uiState.update { state ->
                state.copy(
                    step = step,
                    developerOptionsEnabled = setupState.developerOptionsEnabled,
                    isPermissionPermanentlyDenied = state.isPermissionPermanentlyDenied && state.step == step,
                    isComplete = setupState.isCommonSetupComplete,
                )
            }
        }
    }

    /**
     * Handles the result of a permission request of the current step.
     *
     * @param granted Whether the requested permission was granted.
     * @param canRequestAgain Whether the system dialog can still be shown for the permission. If it
     * was denied and cannot be requested again, the screen offers to open the app's system settings.
     */
    fun onPermissionResult(granted: Boolean, canRequestAgain: Boolean) {
        _uiState.update { it.copy(isPermissionPermanentlyDenied = !granted && !canRequestAgain) }
        refresh()
    }
}
