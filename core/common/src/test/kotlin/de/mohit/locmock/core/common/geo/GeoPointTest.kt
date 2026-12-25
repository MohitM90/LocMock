package de.mohit.locmock.core.common.geo

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource

class GeoPointTest {

    @ParameterizedTest
    @CsvSource(
        "-90.0, -180.0",
        "90.0, 180.0",
        "0.0, 0.0",
        "52.520008, 13.404954",
    )
    fun `constructor accepts coordinates within range`(latitude: Double, longitude: Double) {
        // Prepare
        // Act
        val result = GeoPoint(latitude, longitude)

        // Assert
        assertEquals(latitude, result.latitude)
        assertEquals(longitude, result.longitude)
    }

    @ParameterizedTest
    @ValueSource(doubles = [-90.000001, 90.000001, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY])
    fun `constructor rejects latitude out of range`(latitude: Double) {
        // Prepare
        // Act
        val result = assertThrows<IllegalArgumentException> { GeoPoint(latitude, 0.0) }

        // Assert
        assertEquals("Latitude must be in [-90.0, 90.0] but was $latitude", result.message)
    }

    @ParameterizedTest
    @ValueSource(doubles = [-180.000001, 180.000001, Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY])
    fun `constructor rejects longitude out of range`(longitude: Double) {
        // Prepare
        // Act
        val result = assertThrows<IllegalArgumentException> { GeoPoint(0.0, longitude) }

        // Assert
        assertEquals("Longitude must be in [-180.0, 180.0] but was $longitude", result.message)
    }
}
