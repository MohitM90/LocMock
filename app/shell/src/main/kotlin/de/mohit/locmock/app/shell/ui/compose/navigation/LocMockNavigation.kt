package de.mohit.locmock.app.shell.ui.compose.navigation

import androidx.compose.animation.ContentTransform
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
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldValue
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.material3.adaptive.navigationsuite.rememberNavigationSuiteScaffoldState
import androidx.compose.material3.animateFloatingActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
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
import de.mohit.locmock.app.shell.navigation.TopLevelDestination
import de.mohit.locmock.app.shell.navigation.navigateToTopLevel
import de.mohit.locmock.app.shell.navigation.showRequiredFlow
import de.mohit.locmock.app.shell.providers.ProviderOnboarding
import de.mohit.locmock.core.map.api.ui.MapContent
import de.mohit.locmock.feature.editor.navigation.EditorKey
import de.mohit.locmock.feature.editor.navigation.editorEntries
import de.mohit.locmock.feature.onboarding.navigation.CommonOnboardingKey
import de.mohit.locmock.feature.onboarding.navigation.onboardingEntries
import de.mohit.locmock.feature.settings.navigation.SettingsKey
import de.mohit.locmock.feature.settings.navigation.settingsEntries
import de.mohit.locmock.feature.settings.providers.ProviderSettingsSection
import de.mohit.locmock.feature.simulations.navigation.SimulationListKey
import de.mohit.locmock.feature.simulations.navigation.simulationsEntries
import de.mohit.locmock.feature.simulations.ui.compose.NewSimulationButton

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
 * @param mapContent The provider's map, shown by the editor.
 * @param onSetupStepComplete Called when an onboarding step finished, so the setup is checked again.
 * @param onExit Called when the user navigates back from the last destination.
 * @param modifier The modifier for the navigation.
 */
@Composable
internal fun LocMockNavigation(
    requiredOnboarding: NavKey?,
    providerOnboarding: ProviderOnboarding,
    providerSettingsSection: ProviderSettingsSection?,
    mapContent: MapContent,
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
    val suiteType = NavigationSuiteScaffoldDefaults.navigationSuiteType(
        currentWindowAdaptiveInfoV2(),
    )
    // Settings opened from the editor (e.g. to fix the access token) stay on top of it without the
    // navigation, whose destinations would replace the editor.
    val isTopLevel = backStack.all { key -> TopLevelDestination.entries.any { it.key == key } }
    val suiteState = rememberNavigationSuiteScaffoldState(
        initialValue = if (isTopLevel) NavigationSuiteScaffoldValue.Visible else NavigationSuiteScaffoldValue.Hidden,
    )
    // The scaffold animates the navigation itself whenever the state's value changes. show() only
    // changes the value at the end of its own animation, so snapping keeps the navigation in sync
    // with the screen transition in both directions.
    LaunchedEffect(isTopLevel) {
        suiteState.snapTo(if (isTopLevel) NavigationSuiteScaffoldValue.Visible else NavigationSuiteScaffoldValue.Hidden)
    }

    NavigationSuiteScaffold(
        navigationItems = {
            TopLevelDestination.entries.forEach { destination ->
                val selected = destination.key == currentKey
                NavigationSuiteItem(
                    selected = selected,
                    // The navigation stays clickable while it slides out. Taps that arrive after the
                    // screen left the top level (e.g. for a required onboarding) must not replace it.
                    onClick = {
                        if (backStack.all { key -> TopLevelDestination.entries.any { it.key == key } }) {
                            backStack.navigateToTopLevel(destination.key)
                        }
                    },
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
        state = suiteState,
        primaryActionContent = {
            // animateFloatingActionButton scales and fades only while drawing, so the FAB's shadow
            // is not clipped and taps during the animation are still hit-tested against its real bounds.
            val visibilityModifier = Modifier.animateFloatingActionButton(
                visible = currentKey == SimulationListKey,
                alignment = Alignment.BottomEnd,
            )
            NewSimulationButton(
                expanded = suiteType != NavigationSuiteType.NavigationRail && suiteType != NavigationSuiteType.WideNavigationRailCollapsed,
                // Taps that arrive before the button disappears must not open a second editor.
                onClick = { if (backStack.lastOrNull() == SimulationListKey) backStack.add(EditorKey()) },
                // The wide navigation rail places its header without padding.
                modifier = if (suiteType in WIDE_RAIL_TYPES) visibilityModifier.padding(start = WIDE_RAIL_HEADER_PADDING) else visibilityModifier,
            )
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
                editorEntries(
                    mapContent = mapContent,
                    onBack = navigateBack,
                    onOpenTokenSettings = { backStack.add(SettingsKey) },
                )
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