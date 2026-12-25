package de.mohit.locmock.data.simulations.models

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class SpeedMultiplierTest {

    @ParameterizedTest
    @CsvSource(
        "X0_25, X0_5",
        "X0_5, X1",
        "X1, X2",
        "X2, X4",
        "X4, X8",
        "X8, X16",
        "X16, X16",
    )
    fun `faster moves to the next higher step and stays at the highest`(
        current: SpeedMultiplier,
        expected: SpeedMultiplier,
    ) {
        // Prepare
        // Act
        val result = current.faster()

        // Assert
        assertEquals(expected, result)
    }

    @ParameterizedTest
    @CsvSource(
        "X16, X8",
        "X8, X4",
        "X4, X2",
        "X2, X1",
        "X1, X0_5",
        "X0_5, X0_25",
        "X0_25, X0_25",
    )
    fun `slower moves to the next lower step and stays at the lowest`(
        current: SpeedMultiplier,
        expected: SpeedMultiplier,
    ) {
        // Prepare
        // Act
        val result = current.slower()

        // Assert
        assertEquals(expected, result)
    }

    @ParameterizedTest
    @CsvSource("0.25, X0_25", "1.0, X1", "16.0, X16")
    fun `fromFactor finds the matching step`(factor: Double, expected: SpeedMultiplier) {
        // Prepare
        // Act
        val result = SpeedMultiplier.fromFactor(factor)

        // Assert
        assertEquals(expected, result)
    }

    @ParameterizedTest
    @CsvSource("0.0", "3.0", "32.0")
    fun `fromFactor returns null for factors that are not a step`(factor: Double) {
        // Prepare
        // Act
        val result = SpeedMultiplier.fromFactor(factor)

        // Assert
        assertNull(result)
    }
}
