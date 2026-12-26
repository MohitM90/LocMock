package de.mohit.locmock.data.routing.mapbox.models

import android.annotation.SuppressLint
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import kotlinx.serialization.Serializable

/**
 * Response of the Mapbox Directions API v5. Only the fields the app uses are declared.
 *
 * @property code The result code, e.g. `Ok`, `NoRoute` or `NoSegment`.
 * @property message A description of the error, if the request failed.
 * @property routes The computed routes, the best first; empty unless [code] is `Ok`.
 */
@ExcludeFromJacocoGeneratedReport
@SuppressLint("UnsafeOptInUsageError")
@Serializable
internal data class DirectionsResponse(
    val code: String? = null,
    val message: String? = null,
    val routes: List<DirectionsRoute> = emptyList(),
)

/**
 * A route of a [DirectionsResponse].
 *
 * @property geometry The route geometry of all legs, encoded as polyline with six decimal places.
 * @property distance The length of the route in meters.
 * @property duration The estimated travel time in seconds.
 * @property legs The legs between consecutive requested coordinates.
 */
@ExcludeFromJacocoGeneratedReport
@SuppressLint("UnsafeOptInUsageError")
@Serializable
internal data class DirectionsRoute(
    val geometry: String,
    val distance: Double,
    val duration: Double,
    val legs: List<DirectionsLeg> = emptyList(),
)

/**
 * A leg of a [DirectionsRoute] between two consecutive requested coordinates.
 *
 * @property distance The length of the leg in meters.
 * @property duration The estimated travel time of the leg in seconds.
 * @property annotation The per-segment annotations of the leg's geometry, if requested.
 */
@ExcludeFromJacocoGeneratedReport
@SuppressLint("UnsafeOptInUsageError")
@Serializable
internal data class DirectionsLeg(
    val distance: Double,
    val duration: Double,
    val annotation: DirectionsAnnotation? = null,
)

/**
 * Per-segment annotations of a [DirectionsLeg]. The entry at index `i` describes the segment
 * between the points `i` and `i + 1` of the leg's geometry.
 *
 * @property speed The speed of each segment in meters per second, if available.
 * @property distance The length of each segment in meters, if available.
 */
@ExcludeFromJacocoGeneratedReport
@SuppressLint("UnsafeOptInUsageError")
@Serializable
internal data class DirectionsAnnotation(
    val speed: List<Double?>? = null,
    val distance: List<Double?>? = null,
)
