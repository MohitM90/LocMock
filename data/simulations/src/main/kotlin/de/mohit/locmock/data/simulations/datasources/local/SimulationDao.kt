package de.mohit.locmock.data.simulations.datasources.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Room access to the `simulations` and `waypoints` tables. */
@Dao
internal abstract class SimulationDao {

    /** Observes all simulations, most recently modified first. */
    @Transaction
    @Query("SELECT * FROM simulations ORDER BY modified_at DESC, id DESC")
    abstract fun observeAll(): Flow<List<SimulationWithWaypoints>>

    /** Returns the simulation with [id], or `null` if none exists. */
    @Transaction
    @Query("SELECT * FROM simulations WHERE id = :id")
    abstract suspend fun findById(id: Long): SimulationWithWaypoints?

    /** Returns the simulation whose normalized name is [normalizedName], or `null` if none exists. */
    @Transaction
    @Query("SELECT * FROM simulations WHERE normalized_name = :normalizedName")
    abstract suspend fun findByNormalizedName(normalizedName: String): SimulationWithWaypoints?

    /** Returns the ID of the simulation whose normalized name is [normalizedName], or `null`. */
    @Query("SELECT id FROM simulations WHERE normalized_name = :normalizedName")
    abstract suspend fun findIdByNormalizedName(normalizedName: String): Long?

    /**
     * Renames the simulation with [id].
     *
     * @return The number of updated rows.
     */
    @Query(
        "UPDATE simulations SET name = :name, normalized_name = :normalizedName, " +
            "modified_at = :modifiedAt WHERE id = :id"
    )
    abstract suspend fun rename(id: Long, name: String, normalizedName: String, modifiedAt: Long): Int

    /**
     * Deletes the simulation with [id]; its waypoints are deleted by the cascade.
     *
     * @return The number of deleted rows.
     */
    @Query("DELETE FROM simulations WHERE id = :id")
    abstract suspend fun delete(id: Long): Int

    /**
     * Inserts [simulation] and its [waypoints] in one transaction.
     *
     * @param waypoints The waypoints; their `simulationId` is replaced by the generated ID.
     * @return The generated ID.
     */
    @Transaction
    open suspend fun insert(simulation: SimulationEntity, waypoints: List<WaypointEntity>): Long {
        val id = insertSimulation(simulation)
        insertWaypoints(waypoints.map { it.copy(simulationId = id) })
        return id
    }

    /**
     * Updates [simulation] and replaces all of its waypoints with [waypoints] in one transaction.
     *
     * @return `true` if the simulation existed and was updated.
     */
    @Transaction
    open suspend fun update(simulation: SimulationEntity, waypoints: List<WaypointEntity>): Boolean {
        if (updateSimulation(simulation) == 0) return false
        deleteWaypoints(simulation.id)
        insertWaypoints(waypoints.map { it.copy(simulationId = simulation.id) })
        return true
    }

    @Insert
    protected abstract suspend fun insertSimulation(simulation: SimulationEntity): Long

    @Update
    protected abstract suspend fun updateSimulation(simulation: SimulationEntity): Int

    @Insert
    protected abstract suspend fun insertWaypoints(waypoints: List<WaypointEntity>)

    @Query("DELETE FROM waypoints WHERE simulation_id = :simulationId")
    protected abstract suspend fun deleteWaypoints(simulationId: Long)
}
