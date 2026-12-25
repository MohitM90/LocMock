package de.mohit.locmock.data.routing.api.models

import de.mohit.locmock.core.common.geo.GeoPoint
import org.junit.jupiter.api.Assertions.assertAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class RouteTest {

    private val start = GeoPoint(52.0, 13.0)
    private val middle = GeoPoint(52.1, 13.1)
    private val end = GeoPoint(52.2, 13.2)

    @Test
    fun `constructor accepts one speed per segment`() {
        // Prepare
        val points = listOf(start, middle, end)

        // Act
        val result = Route(points, listOf(10.0, 0.0), distanceMeters = 100.0, durationSeconds = 10.0)

        // Assert
        assertEquals(points, result.points)
    }

    @Test
    fun `constructor rejects a single point`() {
        // Prepare
        // Act
        // Assert
        assertThrows<IllegalArgumentException> {
            Route(listOf(start), emptyList(), distanceMeters = 0.0, durationSeconds = 0.0)
        }
    }

    @Test
    fun `constructor rejects a speed count that does not match the segments`() {
        // Prepare
        // Act
        // Assert
        assertThrows<IllegalArgumentException> {
            Route(listOf(start, middle, end), listOf(10.0), distanceMeters = 100.0, durationSeconds = 10.0)
        }
    }

    @Test
    fun `constructor rejects negative speeds`() {
        // Prepare
        // Act
        // Assert
        assertThrows<IllegalArgumentException> {
            Route(listOf(start, end), listOf(-1.0), distanceMeters = 100.0, durationSeconds = 10.0)
        }
    }

    @Test
    fun `constructor rejects non-finite speeds, distances, and durations`() {
        // Prepare
        val points = listOf(start, end)

        // Act
        // Assert
        assertAll(
            { assertThrows<IllegalArgumentException> { Route(points, listOf(Double.POSITIVE_INFINITY), 100.0, 10.0) } },
            { assertThrows<IllegalArgumentException> { Route(points, listOf(Double.NaN), 100.0, 10.0) } },
            { assertThrows<IllegalArgumentException> { Route(points, listOf(10.0), Double.POSITIVE_INFINITY, 10.0) } },
            { assertThrows<IllegalArgumentException> { Route(points, listOf(10.0), 100.0, Double.POSITIVE_INFINITY) } },
        )
    }
}
