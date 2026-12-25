package de.mohit.locmock.data.simulations.datasources

import android.database.sqlite.SQLiteConstraintException
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.data.simulations.datasources.local.SimulationDao
import de.mohit.locmock.data.simulations.datasources.local.SimulationEntity
import de.mohit.locmock.data.simulations.datasources.local.SimulationWithWaypoints
import de.mohit.locmock.data.simulations.datasources.local.WaypointEntity
import de.mohit.locmock.data.simulations.models.SimulationError
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Reads and writes saved simulations in the local Room database. Name rules are enforced by the
 * repository; the unique index on the normalized name is the last line of defense, and its
 * violation is reported as [SimulationError.DuplicateName].
 */
internal class SimulationLocalDataSource @Inject constructor(
    private val dao: SimulationDao,
) {

    /** Observes all simulations with their waypoints, most recently modified first. */
    fun observeAll(): Flow<List<SimulationWithWaypoints>> = dao.observeAll()

    /** Returns the simulation with [id], or `null` if none exists. */
    suspend fun findById(id: Long): SimulationWithWaypoints? = dao.findById(id)

    /** Returns the simulation whose normalized name is [normalizedName], or `null` if none exists. */
    suspend fun findByNormalizedName(normalizedName: String): SimulationWithWaypoints? =
        dao.findByNormalizedName(normalizedName)

    /** Returns the ID of the simulation whose normalized name is [normalizedName], or `null`. */
    suspend fun findIdByNormalizedName(normalizedName: String): Long? = dao.findIdByNormalizedName(normalizedName)

    /**
     * Inserts a new simulation with its waypoints.
     *
     * @return The generated ID.
     * @throws SimulationError.DuplicateName If the normalized name is already used.
     */
    suspend fun insert(simulation: SimulationEntity, waypoints: List<WaypointEntity>): Long =
        withNameConflictMapped(simulation.name) { dao.insert(simulation, waypoints) }

    /**
     * Updates an existing simulation and replaces its waypoints.
     *
     * @return `true` if the simulation existed.
     * @throws SimulationError.DuplicateName If the normalized name is used by another simulation.
     */
    suspend fun update(simulation: SimulationEntity, waypoints: List<WaypointEntity>): Boolean =
        withNameConflictMapped(simulation.name) { dao.update(simulation, waypoints) }

    /**
     * Renames the simulation with [id].
     *
     * @return `true` if the simulation existed.
     * @throws SimulationError.DuplicateName If the normalized name is used by another simulation.
     */
    suspend fun rename(id: Long, name: String, normalizedName: String, modifiedAt: Long): Boolean =
        withNameConflictMapped(name) { dao.rename(id, name, normalizedName, modifiedAt) > 0 }

    /**
     * Deletes the simulation with [id] and its waypoints.
     *
     * @return `true` if the simulation existed.
     */
    suspend fun delete(id: Long): Boolean = dao.delete(id) > 0

    private inline fun <T> withNameConflictMapped(name: String, block: () -> T): T =
        try {
            block()
        } catch (e: SQLiteConstraintException) {
            Logger.w(e) { "Unique name constraint violated for \"$name\"" }
            throw SimulationError.DuplicateName(name)
        }
}
