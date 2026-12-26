package de.mohit.locmock.app.shell.navigation

import androidx.navigation3.runtime.NavKey
import de.mohit.locmock.feature.onboarding.navigation.CommonOnboardingKey
import de.mohit.locmock.feature.settings.navigation.SettingsKey
import de.mohit.locmock.feature.simulations.navigation.SimulationListKey
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class BackStackRoutingTest {

    private val onboardingKeys = setOf(CommonOnboardingKey, ProviderStepKey)

    @Test
    fun `a required onboarding replaces the whole back stack`() {
        // Prepare
        val backStack = mutableListOf<NavKey>(SimulationListKey, SettingsKey)

        // Act
        backStack.showRequiredFlow(ProviderStepKey, onboardingKeys)

        // Assert
        assertEquals(listOf(ProviderStepKey), backStack)
    }

    @Test
    fun `the next required onboarding replaces the finished one`() {
        // Prepare
        val backStack = mutableListOf<NavKey>(CommonOnboardingKey)

        // Act
        backStack.showRequiredFlow(ProviderStepKey, onboardingKeys)

        // Assert
        assertEquals(listOf(ProviderStepKey), backStack)
    }

    @Test
    fun `the shown onboarding stays when it is still required`() {
        // Prepare
        val backStack = mutableListOf<NavKey>(CommonOnboardingKey)

        // Act
        backStack.showRequiredFlow(CommonOnboardingKey, onboardingKeys)

        // Assert
        assertEquals(listOf(CommonOnboardingKey), backStack)
    }

    @Test
    fun `a finished onboarding is replaced with the simulation list`() {
        // Prepare
        val backStack = mutableListOf<NavKey>(ProviderStepKey)

        // Act
        backStack.showRequiredFlow(null, onboardingKeys)

        // Assert
        assertEquals(listOf(SimulationListKey), backStack)
    }

    @Test
    fun `a complete setup keeps the back stack of the app`() {
        // Prepare
        val backStack = mutableListOf<NavKey>(SimulationListKey, SettingsKey)

        // Act
        backStack.showRequiredFlow(null, onboardingKeys)

        // Assert
        assertEquals(listOf(SimulationListKey, SettingsKey), backStack)
    }

    @Test
    fun `navigateToTopLevel shows a destination on top of the simulation list`() {
        // Prepare
        val backStack = mutableListOf<NavKey>(SimulationListKey)

        // Act
        backStack.navigateToTopLevel(SettingsKey)

        // Assert
        assertEquals(listOf(SimulationListKey, SettingsKey), backStack)
    }

    @Test
    fun `navigateToTopLevel returns to the simulation list`() {
        // Prepare
        val backStack = mutableListOf<NavKey>(SimulationListKey, SettingsKey)

        // Act
        backStack.navigateToTopLevel(SimulationListKey)

        // Assert
        assertEquals(listOf(SimulationListKey), backStack)
    }

    @Test
    fun `navigateToTopLevel keeps the back stack when the destination is already shown`() {
        // Prepare
        val backStack = mutableListOf<NavKey>(SimulationListKey, OtherKey, SettingsKey)

        // Act
        backStack.navigateToTopLevel(SettingsKey)

        // Assert
        assertEquals(listOf(SimulationListKey, OtherKey, SettingsKey), backStack)
    }

    @Test
    fun `navigateToTopLevel removes the destinations above the start destination`() {
        // Prepare
        val backStack = mutableListOf<NavKey>(SimulationListKey, OtherKey, OtherKey)

        // Act
        backStack.navigateToTopLevel(SettingsKey)

        // Assert
        assertEquals(listOf(SimulationListKey, SettingsKey), backStack)
    }

    @Test
    fun `navigateToTopLevel puts the start destination at the bottom`() {
        // Prepare
        val backStack = mutableListOf<NavKey>(OtherKey)

        // Act
        backStack.navigateToTopLevel(SettingsKey)

        // Assert
        assertEquals(listOf(SimulationListKey, SettingsKey), backStack)
    }

    private data object ProviderStepKey : NavKey

    private data object OtherKey : NavKey
}
