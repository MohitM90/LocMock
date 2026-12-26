package de.mohit.locmock.data.routing.mapbox.mappers

import de.mohit.locmock.data.routing.mapbox.models.DirectionsAnnotation
import de.mohit.locmock.data.routing.mapbox.models.DirectionsLeg
import de.mohit.locmock.data.routing.mapbox.models.DirectionsRoute
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DirectionsRouteMapperTest {

    @Test
    fun `toRoute uses the leg average for segments without a usable speed`() {
        // Prepare
        val route = directionsRoute(
            DirectionsLeg(distance = 300.0, duration = 30.0, annotation = DirectionsAnnotation(speed = listOf(12.0, null, -1.0))),
        )

        // Act
        val result = route.toRoute()

        // Assert
        assertEquals(listOf(12.0, 10.0, 10.0), result.segmentSpeeds)
    }

    @Test
    fun `toRoute uses the route average when the annotations do not match the geometry`() {
        // Prepare
        val route = directionsRoute(
            DirectionsLeg(distance = 300.0, duration = 30.0, annotation = DirectionsAnnotation(speed = listOf(12.0))),
        )

        // Act
        val result = route.toRoute()

        // Assert
        assertEquals(listOf(5.0, 5.0, 5.0), result.segmentSpeeds)
    }

    private fun directionsRoute(vararg legs: DirectionsLeg) = DirectionsRoute(
        geometry = FOUR_POINTS,
        distance = 600.0,
        duration = 120.0,
        legs = legs.toList(),
    )

    private companion object {
        const val FOUR_POINTS = "ocqdcBspdqX_}@k`Aw|Aw|Ag^g{C"
    }
}
