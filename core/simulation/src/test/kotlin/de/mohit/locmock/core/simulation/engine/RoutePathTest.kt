package de.mohit.locmock.core.simulation.engine

import de.mohit.locmock.core.common.geo.GeoPoint
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class RoutePathTest {

    companion object {
        /** The length of 0.001 degrees on the equator or a meridian with the mean earth radius. */
        private const val MILLI_DEGREE_METERS = 111.19508
        private const val TOLERANCE_METERS = 0.01
        private const val TOLERANCE_DEGREES = 1e-6

        private val ORIGIN = GeoPoint(0.0, 0.0)
        private val EAST = GeoPoint(0.0, 0.001)
        private val NORTH_EAST = GeoPoint(0.001, 0.001)
    }

    @Nested
    inner class Construction {

        @Test
        fun `builds the cumulative distance table along the polyline`() {
            // Prepare
            val points = listOf(ORIGIN, EAST, NORTH_EAST)

            // Act
            val sut = RoutePath(points)

            // Assert
            assertEquals(0.0, sut.distanceToPoint(0))
            assertEquals(MILLI_DEGREE_METERS, sut.distanceToPoint(1), TOLERANCE_METERS)
            assertEquals(2 * MILLI_DEGREE_METERS, sut.distanceToPoint(2), TOLERANCE_METERS)
            assertEquals(sut.distanceToPoint(2), sut.length)
        }

        @Test
        fun `rejects a single point`() {
            // Prepare
            val points = listOf(ORIGIN)

            // Act
            // Assert
            assertThrows<IllegalArgumentException> { RoutePath(points) }
        }
    }

    @Nested
    inner class Interpolation {

        private val sut = RoutePath(listOf(ORIGIN, EAST, NORTH_EAST))

        @Test
        fun `interpolates within a segment`() {
            // Prepare
            val distance = MILLI_DEGREE_METERS / 4

            // Act
            val result = sut.positionAt(distance)

            // Assert
            assertEquals(0.0, result.point.latitude, TOLERANCE_DEGREES)
            assertEquals(0.00025, result.point.longitude, TOLERANCE_DEGREES)
            assertEquals(0, result.segmentIndex)
        }

        @Test
        fun `returns the exact shared point at a segment boundary in both directions`() {
            // Prepare
            val boundary = sut.distanceToPoint(1)

            // Act
            val forward = sut.positionAt(boundary, forward = true)
            val backward = sut.positionAt(boundary, forward = false)

            // Assert
            assertEquals(EAST, forward.point)
            assertEquals(1, forward.segmentIndex)
            assertEquals(EAST, backward.point)
            assertEquals(0, backward.segmentIndex)
        }

        @Test
        fun `returns the first and last points at the ends`() {
            // Prepare
            // Act
            val start = sut.positionAt(0.0)
            val end = sut.positionAt(sut.length)

            // Assert
            assertEquals(ORIGIN, start.point)
            assertEquals(NORTH_EAST, end.point)
            assertEquals(1, end.segmentIndex)
        }

        @Test
        fun `clamps distances outside the path`() {
            // Prepare
            // Act
            val before = sut.positionAt(-10.0)
            val after = sut.positionAt(sut.length + 10.0)

            // Assert
            assertEquals(ORIGIN, before.point)
            assertEquals(NORTH_EAST, after.point)
        }

        @Test
        fun `takes the short way across the antimeridian in both directions`() {
            // Prepare
            val west = GeoPoint(0.0, 179.999)
            val east = GeoPoint(0.0, -179.999)
            val eastward = RoutePath(listOf(west, east))
            val westward = RoutePath(listOf(east, west))

            // Act
            val eastwardMid = eastward.positionAt(eastward.length / 2)
            val westwardMid = westward.positionAt(westward.length / 2)

            // Assert
            assertEquals(2 * MILLI_DEGREE_METERS, eastward.length, TOLERANCE_METERS)
            assertEquals(180.0, Math.abs(eastwardMid.point.longitude), TOLERANCE_DEGREES)
            assertEquals(180.0, Math.abs(westwardMid.point.longitude), TOLERANCE_DEGREES)
        }

        @Test
        fun `wraps positions past the antimeridian into the longitude range`() {
            // Prepare
            val path = RoutePath(listOf(GeoPoint(0.0, 179.9995), GeoPoint(0.0, -179.9985)))

            // Act
            val result = path.positionAt(path.length / 2)

            // Assert
            assertEquals(-179.9995, result.point.longitude, TOLERANCE_DEGREES)
        }
    }

    @Nested
    inner class Bearings {

        private val sut = RoutePath(listOf(ORIGIN, EAST, NORTH_EAST))

        @Test
        fun `uses the bearing of the current segment`() {
            // Prepare
            // Act
            val first = sut.positionAt(MILLI_DEGREE_METERS / 2)
            val second = sut.positionAt(MILLI_DEGREE_METERS * 1.5)

            // Assert
            assertEquals(90.0, first.bearingDegrees!!, TOLERANCE_DEGREES)
            assertEquals(0.0, second.bearingDegrees!!, 1e-3)
        }

        @Test
        fun `reverses the bearing when travelling backward`() {
            // Prepare
            // Act
            val first = sut.positionAt(MILLI_DEGREE_METERS / 2, forward = false)
            val second = sut.positionAt(MILLI_DEGREE_METERS * 1.5, forward = false)

            // Assert
            assertEquals(270.0, first.bearingDegrees!!, TOLERANCE_DEGREES)
            assertEquals(180.0, second.bearingDegrees!!, 1e-3)
        }

        @Test
        fun `computes initial bearings in all quadrants`() {
            // Prepare
            // Act
            // Assert
            assertEquals(0.0, GeoMath.initialBearingDegrees(ORIGIN, GeoPoint(1.0, 0.0)), TOLERANCE_DEGREES)
            assertEquals(90.0, GeoMath.initialBearingDegrees(ORIGIN, GeoPoint(0.0, 1.0)), TOLERANCE_DEGREES)
            assertEquals(180.0, GeoMath.initialBearingDegrees(ORIGIN, GeoPoint(-1.0, 0.0)), TOLERANCE_DEGREES)
            assertEquals(270.0, GeoMath.initialBearingDegrees(ORIGIN, GeoPoint(0.0, -1.0)), TOLERANCE_DEGREES)
        }

        @Test
        fun `normalizes bearings to the range from 0 inclusive to 360 exclusive`() {
            // Prepare
            // Act
            // Assert
            assertEquals(0.0, GeoMath.normalizeBearing(360.0))
            assertEquals(350.0, GeoMath.normalizeBearing(-10.0))
            assertEquals(0.0, GeoMath.normalizeBearing(-1e-15))
            assertEquals(90.0, GeoMath.reverseBearing(270.0))
        }
    }

    @Nested
    inner class ZeroLengthSegments {

        @Test
        fun `skips a zero-length segment in the middle`() {
            // Prepare
            val sut = RoutePath(listOf(ORIGIN, EAST, EAST, NORTH_EAST))
            val boundary = sut.distanceToPoint(1)

            // Act
            val forward = sut.positionAt(boundary, forward = true)
            val backward = sut.positionAt(boundary, forward = false)

            // Assert
            assertEquals(2, forward.segmentIndex)
            assertEquals(0.0, forward.bearingDegrees!!, 1e-3)
            assertEquals(0, backward.segmentIndex)
            assertEquals(270.0, backward.bearingDegrees!!, TOLERANCE_DEGREES)
        }

        @Test
        fun `skips zero-length segments at the ends`() {
            // Prepare
            val sut = RoutePath(listOf(ORIGIN, ORIGIN, EAST, EAST))

            // Act
            val start = sut.positionAt(0.0, forward = true)
            val end = sut.positionAt(sut.length, forward = true)
            val backwardAtEnd = sut.positionAt(sut.length, forward = false)
            val backwardAtStart = sut.positionAt(0.0, forward = false)

            // Assert
            assertEquals(1, start.segmentIndex)
            assertEquals(1, end.segmentIndex)
            assertEquals(1, backwardAtEnd.segmentIndex)
            assertEquals(1, backwardAtStart.segmentIndex)
            assertEquals(EAST, end.point)
            assertEquals(90.0, start.bearingDegrees!!, TOLERANCE_DEGREES)
        }

        @Test
        fun `has no bearing when the whole path has zero length`() {
            // Prepare
            val sut = RoutePath(listOf(ORIGIN, ORIGIN))

            // Act
            val result = sut.positionAt(5.0)

            // Assert
            assertEquals(0.0, sut.length)
            assertEquals(ORIGIN, result.point)
            assertNull(result.bearingDegrees)
        }
    }
}
