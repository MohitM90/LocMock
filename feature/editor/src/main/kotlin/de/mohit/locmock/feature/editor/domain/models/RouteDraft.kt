package de.mohit.locmock.feature.editor.domain.models

import de.mohit.locmock.core.common.geo.GeoPoint

/**
 * The points of the simulation being edited: an optional source, the waypoints in order, and an
 * optional target. Holds the rules for placing points by long-press and removing them by their
 * marker, as pure functions that return a new draft.
 *
 * Every point has a stable marker ID: [SOURCE_ID], [TARGET_ID], or [waypointId] with the index of
 * the waypoint.
 *
 * @property source The start of the simulation, or `null` while no point is placed.
 * @property waypoints The points the route passes through between source and target, in order.
 * @property target The end of the route, or `null` for a static location.
 * @throws IllegalArgumentException If a target or waypoints are set without a source, or waypoints
 * without a target.
 */
data class RouteDraft(
    val source: GeoPoint? = null,
    val waypoints: List<GeoPoint> = emptyList(),
    val target: GeoPoint? = null,
) {

    init {
        require(source != null || target == null) { "A target requires a source" }
        require(target != null || waypoints.isEmpty()) { "Waypoints require a target" }
    }

    /** All placed points in route order: source, waypoints, target. */
    val points: List<GeoPoint>
        get() = listOfNotNull(source) + waypoints + listOfNotNull(target)

    /** `true` if only the source is placed, so the simulation stays at a single position. */
    val isStaticLocation: Boolean
        get() = source != null && target == null

    /**
     * Adds [point] as the next point of the long-press sequence: the first sets the source, the
     * second the target, and every further one makes [point] the new target while the previous
     * target becomes the last waypoint.
     *
     * @param point The pressed location.
     * @param maxPoints The maximum number of points the routing provider accepts in one route.
     * @return The draft with the point added, or `null` if the draft already holds [maxPoints] points.
     */
    fun addPoint(point: GeoPoint, maxPoints: Int): RouteDraft? = when {
        points.size >= maxPoints -> null
        source == null -> copy(source = point)
        target == null -> copy(target = point)
        else -> copy(waypoints = waypoints + target, target = point)
    }

    /**
     * Replaces the source with [point], keeping the waypoints and the target.
     *
     * @param point The new source.
     * @return The draft with the new source.
     */
    fun withSource(point: GeoPoint): RouteDraft = copy(source = point)

    /**
     * Removes the point with the marker [id]. Removing a waypoint closes the gap between its
     * neighbors. Removing the target makes the last waypoint the target, or with no waypoints leaves
     * a static location. Removing the source makes the first waypoint the source, or with no
     * waypoints the target.
     *
     * @param id The marker ID of the point to remove.
     * @return The draft without the point; unchanged if no point has the ID.
     */
    fun removePoint(id: String): RouteDraft = when (id) {
        SOURCE_ID -> when {
            waypoints.isNotEmpty() -> copy(source = waypoints.first(), waypoints = waypoints.drop(1))
            else -> RouteDraft(source = target)
        }
        TARGET_ID -> when {
            waypoints.isNotEmpty() -> copy(waypoints = waypoints.dropLast(1), target = waypoints.last())
            else -> copy(target = null)
        }
        else -> {
            val index = waypointIndex(id)
            if (index == null || index !in waypoints.indices) {
                this
            } else {
                copy(waypoints = waypoints.filterIndexed { i, _ -> i != index })
            }
        }
    }

    companion object {

        /** The marker ID of the source. */
        const val SOURCE_ID = "source"

        /** The marker ID of the target. */
        const val TARGET_ID = "target"

        private const val WAYPOINT_ID_PREFIX = "waypoint-"

        /**
         * Returns the marker ID of the waypoint at [index].
         *
         * @param index The position of the waypoint in [waypoints].
         * @return The marker ID.
         */
        fun waypointId(index: Int): String = "$WAYPOINT_ID_PREFIX$index"

        private fun waypointIndex(id: String): Int? = id.removePrefix(WAYPOINT_ID_PREFIX)
            .takeIf { id.startsWith(WAYPOINT_ID_PREFIX) }
            ?.toIntOrNull()
    }
}
