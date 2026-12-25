package de.mohit.locmock.data.mocklocation.models

import de.mohit.locmock.core.common.geo.GeoPoint

/**
 * A simulated position to publish as the device's mock location.
 *
 * @property point The coordinates of the position.
 * @property speedMetersPerSecond The speed over ground in meters per second; `0` while stationary.
 * @property bearingDegrees The direction of travel in degrees clockwise from true north in
 * `[0, 360)`, or `null` when there is no direction, for example at a static location.
 * @throws IllegalArgumentException If the speed is negative or not a number, or the bearing is
 * outside `[0, 360)`.
 */
data class MockPosition(
    val point: GeoPoint,
    val speedMetersPerSecond: Float,
    val bearingDegrees: Float? = null,
) {

    init {
        require(speedMetersPerSecond >= 0f) { "Speed must not be negative but was $speedMetersPerSecond" }
        require(bearingDegrees == null || (bearingDegrees >= 0f && bearingDegrees < FULL_CIRCLE_DEGREES)) {
            "Bearing must be in [0, $FULL_CIRCLE_DEGREES) but was $bearingDegrees"
        }
    }

    private companion object {
        const val FULL_CIRCLE_DEGREES = 360f
    }
}
