package de.mohit.locmock.core.map.api.models

/**
 * Everything a [de.mohit.locmock.core.map.api.ui.MapContent] renders.
 *
 * @property markers The markers to show, for example the source, waypoints, and target.
 * @property route The route line to draw, or `null` for none.
 * @property simulatedPosition The current position of a running simulation, or `null` for none.
 * @property cameraUpdate The latest camera instruction, or `null` to leave the camera where the
 * user moved it. An instruction is applied once, when its [CameraUpdate.id] changes.
 */
data class MapContentState(
    val markers: List<MapMarker> = emptyList(),
    val route: MapPolyline? = null,
    val simulatedPosition: SimulatedPosition? = null,
    val cameraUpdate: CameraUpdate? = null,
)
