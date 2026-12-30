package de.mohit.locmock.feature.editor.ui

import de.mohit.locmock.data.simulations.models.SpeedMultiplier
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RouteSummaryTest {

    @Test
    fun `distance below one kilometer is shown in whole meters`() {
        // Act
        val sut = RouteSummary(distanceMeters = 812.6, durationSeconds = 60.0)

        // Assert
        assertFalse(sut.isDistanceInKilometers)
        assertEquals(813.0, sut.distanceValue)
    }

    @Test
    fun `distance from one kilometer on is shown in kilometers`() {
        // Act
        val sut = RouteSummary(distanceMeters = 12_345.0, durationSeconds = 60.0)

        // Assert
        assertTrue(sut.isDistanceInKilometers)
        assertEquals(12.345, sut.distanceValue)
    }

    @Test
    fun `duration is rounded up to whole minutes and split into hours`() {
        // Act
        val sut = RouteSummary(distanceMeters = 0.0, durationSeconds = 3_661.0)

        // Assert
        assertEquals(1, sut.durationHours)
        assertEquals(2, sut.durationMinutes)
    }

    @Test
    fun `duration is at least one minute`() {
        // Act
        val sut = RouteSummary(distanceMeters = 0.0, durationSeconds = 0.0)

        // Assert
        assertEquals(0, sut.durationHours)
        assertEquals(1, sut.durationMinutes)
    }

    @Test
    fun `toLabel shows the factor without trailing zeros`() {
        // Act
        val labels = listOf(SpeedMultiplier.X0_25, SpeedMultiplier.X1, SpeedMultiplier.X16).map { it.toLabel() }

        // Assert
        assertEquals(listOf("0.25", "1", "16"), labels)
    }
}
