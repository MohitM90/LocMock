package de.mohit.locmock.app.shell.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteItem
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import de.mohit.locmock.app.shell.providers.ProviderOnboarding
import de.mohit.locmock.feature.editor.navigation.EditorKey
import de.mohit.locmock.feature.editor.navigation.editorEntries
import de.mohit.locmock.feature.onboarding.navigation.CommonOnboardingKey
import de.mohit.locmock.feature.onboarding.navigation.onboardingEntries
import de.mohit.locmock.feature.settings.navigation.settingsEntries
import de.mohit.locmock.feature.settings.providers.ProviderSettingsSection
import de.mohit.locmock.feature.simulations.navigation.SimulationListKey
import de.mohit.locmock.feature.simulations.navigation.simulationsEntries
import de.mohit.locmock.feature.simulations.ui.NewSimulationButton

/**
 * The app's navigation. Owns the back stack, registers the destinations of every feature and of
 * the provider's onboarding, and connects them through navigation callbacks. The initial back
 * stack is built from the setup state, and the back stack follows it whenever the required
 * onboarding changes.
 *
 * The [TopLevelDestination]s are shown in a navigation bar or rail that adapts to the window size,
 * together with the button that creates a new simulation while the simulation list is shown. Other
 * destinations, such as the onboarding and the editor, are shown without it.
 *
 * @param requiredOnboarding The onboarding destination the setup requires, or `null` if the setup
 * is complete.
 * @param providerOnboarding The provider's onboarding.
 * @param providerSettingsSection The provider's settings section, or `null` if it has none.
 * @param onSetupStepComplete Called when an onboarding step finished, so the setup is checked again.
 * @param onExit Called when the user navigates back from the last destination.
 * @param modifier The modifier for the navigation.
 */
@Composable
internal fun LocMockNavigation(
    requiredOnboarding: NavKey?,
    providerOnboarding: ProviderOnboarding,
    providerSettingsSection: ProviderSettingsSection?,
    onSetupStepComplete: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backStack = rememberNavBackStack(requiredOnboarding ?: SimulationListKey)
    val onboardingKeys = remember(providerOnboarding) { setOfNotNull(CommonOnboardingKey, providerOnboarding.firstStep) }

    LaunchedEffect(requiredOnboarding) {
        backStack.showRequiredFlow(requiredOnboarding, onboardingKeys)
    }

    val navigateBack: () -> Unit = {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) else onExit()
    }

    val currentKey = backStack.lastOrNull()
    val adaptiveSuiteType = NavigationSuiteScaffoldDefaults.navigationSuiteType(
        currentWindowAdaptiveInfoV2(),
    )
    val suiteType = if (TopLevelDestination.entries.any { it.key == currentKey }) adaptiveSuiteType else NavigationSuiteType.None

    NavigationSuiteScaffold(
        navigationItems = {
            TopLevelDestination.entries.forEach { destination ->
                val selected = destination.key == currentKey
                NavigationSuiteItem(
                    selected = selected,
                    onClick = { backStack.navigateToTopLevel(destination.key) },
                    icon = {
                        Icon(
                            painter = painterResource(if (selected) destination.selectedIcon else destination.icon),
                            contentDescription = null,
                        )
                    },
                    label = { Text(stringResource(destination.label)) },
                    navigationSuiteType = suiteType,
                )
            }
        },
        modifier = modifier,
        navigationSuiteType = suiteType,
        primaryActionContent = {
            AnimatedVisibility(
                visible = currentKey == SimulationListKey,
                enter = scaleIn() + fadeIn(),
                exit = scaleOut() + fadeOut(),
            ) {
                NewSimulationButton(
                    expanded = suiteType != NavigationSuiteType.NavigationRail && suiteType != NavigationSuiteType.WideNavigationRailCollapsed,
                    onClick = { backStack.add(EditorKey()) },
                    // The wide navigation rail places its header without padding.
                    modifier = if (suiteType in WIDE_RAIL_TYPES) Modifier.padding(start = WIDE_RAIL_HEADER_PADDING) else Modifier,
                )
            }
        },
    ) {
        NavDisplay(
            backStack = backStack,
            onBack = navigateBack,
            entryDecorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
            entryProvider = entryProvider {
                onboardingEntries(onCommonSetupComplete = onSetupStepComplete)
                providerOnboarding.registerEntries(scope = this, onComplete = onSetupStepComplete)
                simulationsEntries(onOpenSimulation = { simulationId -> backStack.add(EditorKey(simulationId)) })
                editorEntries(onBack = navigateBack)
                settingsEntries(providerSection = providerSettingsSection)
            },
            transitionSpec = { slideForward() },
            popTransitionSpec = { slideBack() },
            predictivePopTransitionSpec = { slideBack() },
        )
    }
}

/**
 * Transition for navigating forward: the new destination slides in from the right while the
 * previous one slides out to the left.
 *
 * @return The content transform of the forward navigation.
 */
private fun slideForward(): ContentTransform =
    slideInHorizontally(initialOffsetX = { it }) togetherWith slideOutHorizontally(targetOffsetX = { -it })

/**
 * Transition for navigating back: the current destination slides out to the right while the
 * previous one slides in from the left.
 *
 * @return The content transform of the back navigation.
 */
private fun slideBack(): ContentTransform =
    slideInHorizontally(initialOffsetX = { -it }) togetherWith slideOutHorizontally(targetOffsetX = { it })

/** Navigation suite types that show a wide navigation rail. */
private val WIDE_RAIL_TYPES = setOf(NavigationSuiteType.WideNavigationRailCollapsed, NavigationSuiteType.WideNavigationRailExpanded)

/** Start padding of the wide navigation rail's header, which centers a FAB in the collapsed rail. */
private val WIDE_RAIL_HEADER_PADDING = 20.dp