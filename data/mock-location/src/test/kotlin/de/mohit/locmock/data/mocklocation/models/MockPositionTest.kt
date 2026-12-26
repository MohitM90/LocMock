package de.mohit.locmock.data.mocklocation.models

import de.mohit.locmock.core.common.geo.GeoPoint
import org.junit.jupiter.api.Assertions.assertDoesNotThrow
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

class MockPositionTest {

    private val point = GeoPoint(52.5, 13.4)

    @Test
    fun `accepts a stationary position without bearing and the bearing bounds`() {
        // Act & Assert
        assertDoesNotThrow { MockPosition(point, 0f) }
        assertDoesNotThrow { MockPosition(point, 10f, 0f) }
        assertDoesNotThrow { MockPosition(point, 10f, 359.9f) }
    }

    @Test
    fun `rejects a negative or undefined speed`() {
        // Act & Assert
        assertThrows(IllegalArgumentException::class.java) { MockPosition(point, -0.1f) }
        assertThrows(IllegalArgumentException::class.java) { MockPosition(point, Float.NaN) }
    }

    @Test
    fun `rejects a bearing outside zero to 360 degrees`() {
        // Act & Assert
        assertThrows(IllegalArgumentException::class.java) { MockPosition(point, 1f, -1f) }
        assertThrows(IllegalArgumentException::class.java) { MockPosition(point, 1f, 360f) }
        assertThrows(IllegalArgumentException::class.java) { MockPosition(point, 1f, Float.NaN) }
    }
}
