package de.mohit.locmock.app.shell.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.navigation3.runtime.NavKey
import de.mohit.locmock.app.shell.R
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.feature.settings.navigation.SettingsKey
import de.mohit.locmock.feature.simulations.navigation.SimulationListKey
import de.mohit.locmock.feature.settings.R as SettingsR
import de.mohit.locmock.feature.simulations.R as SimulationsR

/**
 * A destination shown in the app's navigation bar or rail.
 *
 * @property key The destination's navigation key.
 * @property icon The icon shown while the destination is not selected.
 * @property selectedIcon The icon shown while the destination is selected.
 * @property label The destination's label.
 */
@ExcludeFromJacocoGeneratedReport // Constant table of keys and resources without logic.
internal enum class TopLevelDestination(
    val key: NavKey,
    @param:DrawableRes val icon: Int,
    @param:DrawableRes val selectedIcon: Int,
    @param:StringRes val label: Int,
) {
    SIMULATIONS(
        key = SimulationListKey,
        icon = R.drawable.ic_nav_simulations,
        selectedIcon = R.drawable.ic_nav_simulations_selected,
        label = SimulationsR.string.simulations_title,
    ),
    SETTINGS(
        key = SettingsKey,
        icon = R.drawable.ic_nav_settings,
        selectedIcon = R.drawable.ic_nav_settings_selected,
        label = SettingsR.string.settings_title,
    ),
}
