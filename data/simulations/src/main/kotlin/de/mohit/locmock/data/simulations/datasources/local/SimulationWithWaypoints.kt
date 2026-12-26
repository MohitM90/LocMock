package de.mohit.locmock.data.simulations.datasources.local

import androidx.room.Embedded
import androidx.room.Relation
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport

/**
 * A [SimulationEntity] together with its waypoints, as loaded by Room.
 *
 * @property simulation The simulation row.
 * @property waypoints The waypoint rows of the simulation, in no particular order.
 */
@ExcludeFromJacocoGeneratedReport
internal data class SimulationWithWaypoints(
    @Embedded
    val simulation: SimulationEntity,
    @Relation(parentColumn = "id", entityColumn = "simulation_id")
    val waypoints: List<WaypointEntity>,
)
