package de.mohit.locmock.data.simulations.datasources.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport

/**
 * A saved simulation as stored in the `simulations` table. Only user input is stored; no route data.
 *
 * @property id The auto-generated ID; `0` lets Room generate one on insert.
 * @property name The display name, trimmed.
 * @property normalizedName The trimmed, case-folded name used for uniqueness; unique among all rows.
 * @property sourceLatitude Latitude of the source in degrees.
 * @property sourceLongitude Longitude of the source in degrees.
 * @property targetLatitude Latitude of the target in degrees, or `null` for a static location.
 * @property targetLongitude Longitude of the target in degrees, or `null` for a static location.
 * @property travelMode The name of the travel mode constant.
 * @property speedMultiplier The factor of the speed multiplier.
 * @property repeatMode The name of the repeat mode constant.
 * @property createdAt Creation time in milliseconds since the epoch.
 * @property modifiedAt Last modification time in milliseconds since the epoch.
 */
@ExcludeFromJacocoGeneratedReport
@Entity(
    tableName = "simulations",
    indices = [Index(value = ["normalized_name"], unique = true)],
)
internal data class SimulationEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0,
    @ColumnInfo(name = "name")
    val name: String,
    @ColumnInfo(name = "normalized_name")
    val normalizedName: String,
    @ColumnInfo(name = "source_latitude")
    val sourceLatitude: Double,
    @ColumnInfo(name = "source_longitude")
    val sourceLongitude: Double,
    @ColumnInfo(name = "target_latitude")
    val targetLatitude: Double?,
    @ColumnInfo(name = "target_longitude")
    val targetLongitude: Double?,
    @ColumnInfo(name = "travel_mode")
    val travelMode: String,
    @ColumnInfo(name = "speed_multiplier")
    val speedMultiplier: Double,
    @ColumnInfo(name = "repeat_mode")
    val repeatMode: String,
    @ColumnInfo(name = "created_at")
    val createdAt: Long,
    @ColumnInfo(name = "modified_at")
    val modifiedAt: Long,
)
