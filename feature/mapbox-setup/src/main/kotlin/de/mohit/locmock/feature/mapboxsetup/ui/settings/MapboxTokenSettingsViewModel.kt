package de.mohit.locmock.feature.mapboxsetup.ui.settings

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import de.mohit.locmock.core.common.di.ViewModelCoroutineScope
import de.mohit.locmock.data.mapboxtoken.models.MapboxTokenError
import de.mohit.locmock.data.mapboxtoken.repositories.MapboxTokenRepository
import de.mohit.locmock.feature.mapboxsetup.ui.models.TokenEntryUiState
import de.mohit.locmock.feature.mapboxsetup.ui.models.toTokenEntryError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val STOP_TIMEOUT_MILLIS = 5_000L

/**
 * Holds the state of the Mapbox section in the settings, which shows the stored token in masked
 * form and lets the user replace or remove it.
 *
 * @param tokenRepository Provides, replaces and removes the stored token.
 * @param scope The scope of this ViewModel, canceled when it is cleared.
 */
@HiltViewModel
class MapboxTokenSettingsViewModel @Inject constructor(
    private val tokenRepository: MapboxTokenRepository,
    @param:ViewModelCoroutineScope private val scope: CoroutineScope,
) : ViewModel(scope) {

    private val localState = MutableStateFlow(MapboxTokenSettingsUiState())

    /**
     * The current state of the settings section, including the masked stored token. If the token
     * cannot be read, the state reports it as unreadable; the read is not retried.
     */
    val uiState: StateFlow<MapboxTokenSettingsUiState> =
        combine(storedToken(), localState) { token, state ->
            state.copy(maskedToken = token.getOrNull()?.let(::maskToken), isTokenUnreadable = token.isFailure)
        }.stateIn(scope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), MapboxTokenSettingsUiState())

    private fun storedToken(): Flow<Result<String?>> =
        tokenRepository.observeToken()
            .map { Result.success(it) }
            .catch { e ->
                if (e !is MapboxTokenError.Storage) throw e
                emit(Result.failure(e))
            }

    /** Opens the dialog in which the user enters a new token, with an empty form. */
    fun onReplaceClick() {
        localState.update { it.copy(dialog = MapboxTokenSettingsDialog.REPLACE, replacement = TokenEntryUiState()) }
    }

    /** Opens the dialog in which the user confirms removing the token. */
    fun onRemoveClick() {
        localState.update { it.copy(dialog = MapboxTokenSettingsDialog.REMOVE, removeError = null) }
    }

    /** Closes the open dialog, unless the token is being checked or removed. */
    fun onDismissDialog() {
        localState.update { state ->
            if (state.replacement.isValidating || state.isRemoving) state else state.copy(dialog = MapboxTokenSettingsDialog.NONE)
        }
    }

    /**
     * Updates the text entered in the replace dialog and clears the error of the previous attempt.
     *
     * @param input The text the user entered or pasted.
     */
    fun onInputChange(input: String) {
        localState.update { it.copy(replacement = it.replacement.copy(input = input, error = null)) }
    }

    /**
     * Checks the token entered in the replace dialog and replaces the stored token if Mapbox
     * confirms it as valid. Closes the dialog on success; otherwise the dialog shows the reason.
     */
    fun onSubmitReplacement() {
        val replacement = localState.value.replacement
        if (!replacement.canSubmit) return
        localState.update { it.copy(replacement = replacement.copy(isValidating = true, error = null)) }
        scope.launch {
            val result = tokenRepository.setToken(replacement.input)
            localState.update { state ->
                if (result.isSuccess) {
                    state.copy(dialog = MapboxTokenSettingsDialog.NONE, replacement = TokenEntryUiState())
                } else {
                    state.copy(
                        replacement = state.replacement.copy(
                            isValidating = false,
                            error = result.exceptionOrNull()?.toTokenEntryError(),
                        ),
                    )
                }
            }
        }
    }

    /** Removes the stored token. Closes the dialog on success; otherwise the dialog shows the reason. */
    fun onConfirmRemove() {
        if (localState.value.isRemoving) return
        localState.update { it.copy(isRemoving = true, removeError = null) }
        scope.launch {
            val result = tokenRepository.removeToken()
            localState.update { state ->
                if (result.isSuccess) {
                    state.copy(dialog = MapboxTokenSettingsDialog.NONE, isRemoving = false)
                } else {
                    state.copy(isRemoving = false, removeError = result.exceptionOrNull()?.toTokenEntryError())
                }
            }
        }
    }

    /**
     * Masks a token for display, so only its start and its last characters remain visible, e.g.
     * `pk.eyJ1••••abcd`. Short tokens keep only the `pk.` prefix visible.
     *
     * @param token The token to mask.
     * @return The masked token.
     */
    private fun maskToken(token: String): String =
        if (token.length <= VISIBLE_PREFIX_LENGTH + VISIBLE_SUFFIX_LENGTH) {
            token.take(3) + MASK
        } else {
            token.take(VISIBLE_PREFIX_LENGTH) + MASK + token.takeLast(VISIBLE_SUFFIX_LENGTH)
        }

    private companion object {
        private const val VISIBLE_PREFIX_LENGTH = 7
        private const val VISIBLE_SUFFIX_LENGTH = 4
        private const val MASK = "••••"
    }
}
