package de.mohit.locmock.feature.mapboxsetup.ui.onboarding

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import de.mohit.locmock.core.common.di.ViewModelCoroutineScope
import de.mohit.locmock.data.mapboxtoken.repositories.MapboxTokenRepository
import de.mohit.locmock.feature.mapboxsetup.ui.models.toTokenEntryError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Holds the state of the token onboarding, in which the user enters the Mapbox public token that
 * completes the Mapbox setup.
 *
 * @param tokenRepository Checks and stores the entered token.
 * @param scope The scope of this ViewModel, canceled when it is cleared.
 */
@HiltViewModel
class MapboxTokenOnboardingViewModel @Inject constructor(
    private val tokenRepository: MapboxTokenRepository,
    @param:ViewModelCoroutineScope private val scope: CoroutineScope,
) : ViewModel(scope) {

    private val _uiState = MutableStateFlow(MapboxTokenOnboardingUiState())

    /** The current state of the onboarding screen. */
    val uiState: StateFlow<MapboxTokenOnboardingUiState> = _uiState.asStateFlow()

    /**
     * Updates the entered text and clears the error of the previous attempt.
     *
     * @param input The text the user entered or pasted.
     */
    fun onInputChange(input: String) {
        _uiState.update { it.copy(entry = it.entry.copy(input = input, error = null)) }
    }

    /**
     * Checks the entered token with Mapbox and stores it if it is valid. Does nothing while a
     * check is running or no text is entered. On success [MapboxTokenOnboardingUiState.isTokenSaved]
     * becomes `true`; otherwise the state shows the reason.
     */
    fun onSubmit() {
        val entry = _uiState.value.entry
        if (!entry.canSubmit) return
        _uiState.update { it.copy(entry = entry.copy(isValidating = true, error = null)) }
        scope.launch {
            val result = tokenRepository.setToken(entry.input)
            _uiState.update { state ->
                state.copy(
                    entry = state.entry.copy(isValidating = false, error = result.exceptionOrNull()?.toTokenEntryError()),
                    isTokenSaved = result.isSuccess,
                )
            }
        }
    }
}
