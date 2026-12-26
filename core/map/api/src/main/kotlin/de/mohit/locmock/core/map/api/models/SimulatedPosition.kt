package de.mohit.locmock.core.map.api.models

import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.geo.GeoPoint

/**
 * The current position of a running simulation, shown on the map.
 *
 * @property position Where the simulated device currently is.
 * @property bearingDegrees The direction of travel in degrees clockwise from north, from 0 to
 * 360, or `null` when the device is not moving in a direction, for example at a static location.
 */
@ExcludeFromJacocoGeneratedReport
data class SimulatedPosition(
    val position: GeoPoint,
    val bearingDegrees: Double? = null,
)
