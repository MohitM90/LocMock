package de.mohit.locmock.feature.editor.domain.models

import de.mohit.locmock.core.common.geo.GeoPoint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RouteDraftTest {

    companion object {
        private const val MAX_POINTS = 4
        private val A = GeoPoint(52.50, 13.40)
        private val B = GeoPoint(52.51, 13.41)
        private val C = GeoPoint(52.52, 13.42)
        private val D = GeoPoint(52.53, 13.43)
        private val E = GeoPoint(52.54, 13.44)
    }

    @Test
    fun `addPoint sets the source on the first long-press`() {
        // Act
        val result = RouteDraft().addPoint(A, MAX_POINTS)

        // Assert
        assertEquals(RouteDraft(source = A), result)
        assertTrue(result!!.isStaticLocation)
    }

    @Test
    fun `addPoint sets the target on the second long-press`() {
        // Act
        val result = RouteDraft(source = A).addPoint(B, MAX_POINTS)

        // Assert
        assertEquals(RouteDraft(source = A, target = B), result)
        assertFalse(result!!.isStaticLocation)
    }

    @Test
    fun `addPoint appends the previous target as the last waypoint and sets the new target`() {
        // Prepare
        val draft = RouteDraft(source = A, waypoints = listOf(B), target = C)

        // Act
        val result = draft.addPoint(D, MAX_POINTS)

        // Assert
        assertEquals(RouteDraft(source = A, waypoints = listOf(B, C), target = D), result)
    }

    @Test
    fun `addPoint ignores the long-press once the maximum number of points is reached`() {
        // Prepare
        val draft = RouteDraft(source = A, waypoints = listOf(B, C), target = D)

        // Act
        val result = draft.addPoint(E, MAX_POINTS)

        // Assert
        assertNull(result)
    }

    @Test
    fun `removePoint closes the gap of a removed waypoint`() {
        // Prepare
        val draft = RouteDraft(source = A, waypoints = listOf(B, C), target = D)

        // Act
        val result = draft.removePoint(RouteDraft.waypointId(0))

        // Assert
        assertEquals(RouteDraft(source = A, waypoints = listOf(C), target = D), result)
    }

    @Test
    fun `removePoint makes the last waypoint the target when the target is removed`() {
        // Prepare
        val draft = RouteDraft(source = A, waypoints = listOf(B, C), target = D)

        // Act
        val result = draft.removePoint(RouteDraft.TARGET_ID)

        // Assert
        assertEquals(RouteDraft(source = A, waypoints = listOf(B), target = C), result)
    }

    @Test
    fun `removePoint leaves a static location when the only target is removed`() {
        // Act
        val result = RouteDraft(source = A, target = B).removePoint(RouteDraft.TARGET_ID)

        // Assert
        assertEquals(RouteDraft(source = A), result)
        assertTrue(result.isStaticLocation)
    }

    @Test
    fun `removePoint makes the first waypoint the source when the source is removed`() {
        // Prepare
        val draft = RouteDraft(source = A, waypoints = listOf(B, C), target = D)

        // Act
        val result = draft.removePoint(RouteDraft.SOURCE_ID)

        // Assert
        assertEquals(RouteDraft(source = B, waypoints = listOf(C), target = D), result)
    }

    @Test
    fun `removePoint makes the target the source when the source is removed without waypoints`() {
        // Act
        val result = RouteDraft(source = A, target = B).removePoint(RouteDraft.SOURCE_ID)

        // Assert
        assertEquals(RouteDraft(source = B), result)
    }

    @Test
    fun `removePoint empties the draft when the only point is removed`() {
        // Act
        val result = RouteDraft(source = A).removePoint(RouteDraft.SOURCE_ID)

        // Assert
        assertEquals(RouteDraft(), result)
    }

    @Test
    fun `removePoint keeps the draft for unknown marker IDs`() {
        // Prepare
        val draft = RouteDraft(source = A, waypoints = listOf(B), target = C)

        // Act
        val results = listOf("waypoint-5", "waypoint-x", "unknown").map { draft.removePoint(it) }

        // Assert
        results.forEach { assertSame(draft, it) }
    }

    @Test
    fun `withSource replaces the source and keeps the other points`() {
        // Act
        val result = RouteDraft(source = A, waypoints = listOf(B), target = C).withSource(D)

        // Assert
        assertEquals(RouteDraft(source = D, waypoints = listOf(B), target = C), result)
    }

    @Test
    fun `constructor rejects waypoints without a target and a target without a source`() {
        // Act & Assert
        assertThrows(IllegalArgumentException::class.java) { RouteDraft(source = A, waypoints = listOf(B)) }
        assertThrows(IllegalArgumentException::class.java) { RouteDraft(target = A) }
    }
}
