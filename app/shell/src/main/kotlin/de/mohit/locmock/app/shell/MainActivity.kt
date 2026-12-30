package de.mohit.locmock.app.shell

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dagger.hilt.android.AndroidEntryPoint
import de.mohit.locmock.app.shell.providers.ProviderOnboarding
import de.mohit.locmock.app.shell.ui.MainUiState
import de.mohit.locmock.app.shell.ui.MainViewModel
import de.mohit.locmock.app.shell.ui.compose.StartupErrorScreen
import de.mohit.locmock.app.shell.ui.compose.StartupProgressScreen
import de.mohit.locmock.app.shell.ui.compose.navigation.LocMockNavigation
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.core.map.api.ui.MapContent
import de.mohit.locmock.core.ui.compose.theme.LocMockTheme
import de.mohit.locmock.feature.settings.providers.ProviderSettingsSection
import javax.inject.Inject

/**
 * The app's single activity, shared by every provider app. Keeps the splash screen on screen until
 * the start-up gate opens, then hosts the navigation, or an error if the app could not start.
 */
@ExcludeFromJacocoGeneratedReport
@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /** The provider's onboarding, whose destinations are registered in the navigation. */
    @Inject
    lateinit var providerOnboarding: ProviderOnboarding

    /** The provider's map, shown by the editor. */
    @Inject
    lateinit var mapContent: MapContent

    /** The provider's settings section, `null` if the provider app has none. */
    @set:Inject
    var providerSettingsSection: ProviderSettingsSection? = null

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        Logger.i { "MainActivity started" }
        splashScreen.setKeepOnScreenCondition { viewModel.uiState.value is MainUiState.Loading }

        // Disable dark theme
        val systemBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        enableEdgeToEdge(
            statusBarStyle = systemBarStyle,
            navigationBarStyle = systemBarStyle
        )
        setContent {
            LocMockTheme(darkTheme = false) {
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()
                // Permissions and the mock location app can change while the app is in the background.
                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refreshSetup() }
                when (val state = uiState) {
                    MainUiState.Loading -> StartupProgressScreen()
                    MainUiState.Failed -> StartupErrorScreen(onRetry = viewModel::retry)
                    is MainUiState.Ready -> LocMockNavigation(
                        requiredOnboarding = state.requiredOnboarding,
                        providerOnboarding = providerOnboarding,
                        providerSettingsSection = providerSettingsSection,
                        mapContent = mapContent,
                        onSetupStepComplete = viewModel::refreshSetup,
                        onExit = ::finish,
                    )
                }
            }
        }
    }
}
