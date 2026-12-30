package de.mohit.locmock.feature.editor.ui

import kotlin.math.ceil
import kotlin.math.roundToInt

/**
 * The distance and estimated duration of a route at 1x speed, prepared for display.
 *
 * @property distanceMeters The length of the route in meters.
 * @property durationSeconds The estimated travel time at 1x speed in seconds.
 */
data class RouteSummary(val distanceMeters: Double, val durationSeconds: Double) {

    /** `true` if the distance is shown in kilometers, `false` if in meters. */
    val isDistanceInKilometers: Boolean
        get() = distanceMeters >= METERS_PER_KILOMETER

    /** The distance in the unit given by [isDistanceInKilometers]: whole meters or kilometers. */
    val distanceValue: Double
        get() = if (isDistanceInKilometers) distanceMeters / METERS_PER_KILOMETER else distanceMeters.roundToInt().toDouble()

    /** The full hours of the duration, rounded up to whole minutes. */
    val durationHours: Int
        get() = totalMinutes / MINUTES_PER_HOUR

    /** The minutes of the duration beyond [durationHours], rounded up; at least one minute in total. */
    val durationMinutes: Int
        get() = totalMinutes % MINUTES_PER_HOUR

    private val totalMinutes: Int
        get() = ceil(durationSeconds / SECONDS_PER_MINUTE).toInt().coerceAtLeast(1)

    private companion object {
        const val METERS_PER_KILOMETER = 1_000.0
        const val SECONDS_PER_MINUTE = 60.0
        const val MINUTES_PER_HOUR = 60
    }
}
