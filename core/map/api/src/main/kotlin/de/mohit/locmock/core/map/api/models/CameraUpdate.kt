package de.mohit.locmock.core.map.api.models

import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.geo.GeoPoint

/**
 * A one-time instruction to move the map camera.
 *
 * The map applies an instruction once, when it receives an [id] it has not applied yet, so
 * re-rendering the same state does not move the camera back after the user panned the map.
 * Callers issue a new instruction with a new [id], even for the same [target].
 *
 * @property id Distinguishes this instruction from the previous one.
 * @property target Where the camera moves.
 */
@ExcludeFromJacocoGeneratedReport
data class CameraUpdate(
    val id: Long,
    val target: CameraTarget,
)

/** Where a [CameraUpdate] moves the camera. */
sealed interface CameraTarget {

    /**
     * Shows all [points] as large as possible within the visible area. A single point is
     * centered at a street-level zoom.
     *
     * @property points The points to fit; at least one.
     * @throws IllegalArgumentException If [points] is empty.
     */
    data class Fit(val points: List<GeoPoint>) : CameraTarget {
        init {
            require(points.isNotEmpty()) { "At least one point is needed to fit the camera" }
        }
    }

    /**
     * Centers the camera on [point].
     *
     * @property point The new center of the map.
     * @property zoom The zoom level to apply, or `null` to keep the current one.
     */
    @ExcludeFromJacocoGeneratedReport
    data class Center(val point: GeoPoint, val zoom: Double? = null) : CameraTarget
}
