package de.mohit.locmock.data.routing.mapbox.mappers

import de.mohit.locmock.core.common.geo.GeoPoint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class Polyline6DecoderTest {

    @Test
    fun `decode returns the points with six decimal places including negative coordinates`() {
        // Act
        val result = Polyline6Decoder.decode("f`er_A_tal_HvhA~cQ")

        // Assert
        assertEquals(result, listOf(GeoPoint(-33.86882, 151.209296), GeoPoint(-33.87, 151.2)))
    }

    @Test
    fun `decode rejects a truncated polyline`() {
        // Act & Assert
        assertThrows<IllegalArgumentException> { Polyline6Decoder.decode("f`er_A_") }
    }
}
