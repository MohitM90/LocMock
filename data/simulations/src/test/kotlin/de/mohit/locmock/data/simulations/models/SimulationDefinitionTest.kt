package de.mohit.locmock.data.simulations.models

import de.mohit.locmock.core.common.geo.GeoPoint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class SimulationDefinitionTest {

    private val source = GeoPoint(52.0, 13.0)
    private val waypoint = GeoPoint(52.1, 13.1)
    private val target = GeoPoint(52.2, 13.2)

    @Test
    fun `constructor rejects waypoints without a target`() {
        // Prepare
        // Act
        val result = assertThrows<IllegalArgumentException> {
            SimulationDefinition(source = source, waypoints = listOf(waypoint))
        }

        // Assert
        assertEquals("Waypoints require a target", result.message)
    }

    @Test
    fun `definition without a target is a static location`() {
        // Prepare
        // Act
        val result = SimulationDefinition(source = source)

        // Assert
        assertTrue(result.isStaticLocation)
        assertEquals(listOf(source), result.points)
    }

    @Test
    fun `points lists source, waypoints, and target in order`() {
        // Prepare
        // Act
        val result = SimulationDefinition(source = source, target = target, waypoints = listOf(waypoint))

        // Assert
        assertFalse(result.isStaticLocation)
        assertEquals(listOf(source, waypoint, target), result.points)
    }
}
