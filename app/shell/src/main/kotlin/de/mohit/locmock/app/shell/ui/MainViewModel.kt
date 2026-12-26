package de.mohit.locmock.app.shell.ui

import androidx.lifecycle.ViewModel
import androidx.navigation3.runtime.NavKey
import dagger.hilt.android.lifecycle.HiltViewModel
import de.mohit.locmock.app.shell.providers.ProviderInitializer
import de.mohit.locmock.app.shell.providers.ProviderOnboarding
import de.mohit.locmock.core.common.di.ViewModelCoroutineScope
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.data.setup.models.SetupState
import de.mohit.locmock.data.setup.repositories.SetupRepository
import de.mohit.locmock.feature.onboarding.navigation.CommonOnboardingKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import javax.inject.Inject

/**
 * Holds the start-up gate and decides which flow the app shows. It first prepares the provider
 * through every [ProviderInitializer]; if one fails, the app shows an error instead of opening.
 * It then follows the setup state and requires the common onboarding while a common prerequisite
 * is missing, then the provider's onboarding while a provider requirement is missing.
 *
 * Permission and developer settings changes are not observable, so the activity calls
 * [refreshSetup] whenever it resumes and whenever an onboarding step finishes.
 *
 * @param initializers The provider's initializers.
 * @param providerOnboarding The provider's onboarding.
 * @param setupRepository Checks the setup.
 * @param scope The scope of this ViewModel, canceled when it is cleared.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class MainViewModel @Inject constructor(
    private val initializers: Set<@JvmSuppressWildcards ProviderInitializer>,
    private val providerOnboarding: ProviderOnboarding,
    private val setupRepository: SetupRepository,
    @ViewModelCoroutineScope scope: CoroutineScope,
) : ViewModel(scope) {

    private val startAttempts = MutableStateFlow(0)

    private val setupChecks = MutableStateFlow(0)

    /** The current state of the start-up gate and the setup. */
    val uiState: StateFlow<MainUiState> = startAttempts
        .flatMapLatest { start() }
        .distinctUntilChanged()
        .stateIn(scope, SharingStarted.Eagerly, MainUiState.Loading)

    /** Checks the setup again, so the app returns to the onboarding step that is now required. */
    fun refreshSetup() {
        setupChecks.update { it + 1 }
    }

    /** Prepares the provider and checks the setup again after a failed start. */
    fun retry() {
        startAttempts.update { it + 1 }
    }

    private fun start() = flow {
        emit(MainUiState.Loading)
        val failure = initializers.firstNotNullOfOrNull { it.initialize().exceptionOrNull() }
        if (failure != null) {
            Logger.e(failure) { "Preparing the map provider failed" }
            emit(MainUiState.Failed)
            return@flow
        }
        emitAll(
            setupChecks
                .flatMapLatest { setupRepository.observeSetupState() }
                .map<SetupState, MainUiState> { MainUiState.Ready(requiredOnboarding(it)) }
                .catch { error ->
                    Logger.e(error) { "Checking the setup failed" }
                    emit(MainUiState.Failed)
                },
        )
    }

    private fun requiredOnboarding(setupState: SetupState): NavKey? = when {
        !setupState.isCommonSetupComplete -> CommonOnboardingKey
        !setupState.isProviderSetupComplete -> providerOnboarding.firstStep
        else -> null
    }
}
