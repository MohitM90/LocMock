package de.mohit.locmock.data.simulations.datasources.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport

/**
 * A waypoint of a saved simulation as stored in the `waypoints` table. Waypoints are deleted
 * together with their simulation.
 *
 * @property simulationId The ID of the [SimulationEntity] the waypoint belongs to.
 * @property position The zero-based position of the waypoint in the route.
 * @property latitude Latitude in degrees.
 * @property longitude Longitude in degrees.
 */
@ExcludeFromJacocoGeneratedReport
@Entity(
    tableName = "waypoints",
    primaryKeys = ["simulation_id", "position"],
    foreignKeys = [
        ForeignKey(
            entity = SimulationEntity::class,
            parentColumns = ["id"],
            childColumns = ["simulation_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
internal data class WaypointEntity(
    @ColumnInfo(name = "simulation_id")
    val simulationId: Long,
    @ColumnInfo(name = "position")
    val position: Int,
    @ColumnInfo(name = "latitude")
    val latitude: Double,
    @ColumnInfo(name = "longitude")
    val longitude: Double,
)
