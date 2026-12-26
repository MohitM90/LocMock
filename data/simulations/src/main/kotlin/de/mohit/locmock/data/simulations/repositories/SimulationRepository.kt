package de.mohit.locmock.data.simulations.repositories

import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.data.simulations.datasources.SimulationLocalDataSource
import de.mohit.locmock.data.simulations.datasources.local.SimulationEntity
import de.mohit.locmock.data.simulations.datasources.local.SimulationWithWaypoints
import de.mohit.locmock.data.simulations.datasources.local.WaypointEntity
import de.mohit.locmock.data.simulations.models.RepeatMode
import de.mohit.locmock.data.simulations.models.SimulationDefinition
import de.mohit.locmock.data.simulations.models.SimulationError
import de.mohit.locmock.data.simulations.models.SpeedMultiplier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.Normalizer
import java.time.Clock
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/**
 * The single source of truth for saved simulations. It enforces non-blank names that are unique
 * ignoring letter case and leading or trailing whitespace, and stores only user input.
 *
 * Operations that change data return a [Result] whose failure is a [SimulationError] for rejected
 * input, or the underlying exception for storage errors.
 */
class SimulationRepository @Inject internal constructor(
    private val localDataSource: SimulationLocalDataSource,
    private val clock: Clock,
) {

    /**
     * Observes all saved simulations.
     *
     * @return A flow of the saved simulations, most recently modified first.
     */
    fun observeSimulations(): Flow<List<SimulationDefinition>> =
        localDataSource.observeAll().map { simulations -> simulations.map { it.toDefinition() } }

    /**
     * Finds a saved simulation by its ID.
     *
     * @param id The ID of the simulation.
     * @return The simulation, or `null` if none has the ID.
     */
    suspend fun findById(id: Long): SimulationDefinition? = localDataSource.findById(id)?.toDefinition()

    /**
     * Finds a saved simulation by its name, ignoring letter case and leading or trailing whitespace.
     *
     * @param name The name to look up.
     * @return The simulation, or `null` if none has the name or [name] is blank.
     */
    suspend fun findByName(name: String): SimulationDefinition? {
        if (name.isBlank()) return null
        return localDataSource.findByNormalizedName(normalize(name))?.toDefinition()
    }

    /**
     * Saves [definition]: inserts it if its ID is `null`, or updates the saved simulation with its
     * ID otherwise. The name is stored trimmed.
     *
     * @param definition The simulation to save; its name must be set.
     * @return The saved simulation with its ID and trimmed name, or a failure with
     * [SimulationError.BlankName], [SimulationError.DuplicateName], or [SimulationError.NotFound].
     */
    suspend fun save(definition: SimulationDefinition): Result<SimulationDefinition> = runCatchingLogged {
        val name = validName(definition.name)
        val normalizedName = normalize(name)
        ensureNameAvailable(name, normalizedName, definition.id)
        val now = clock.millis()
        val waypoints = definition.waypoints.toWaypointEntities()
        val id = definition.id
        val savedId = if (id == null) {
            localDataSource.insert(definition.toEntity(0, name, normalizedName, now, now), waypoints)
        } else {
            val existing = localDataSource.findById(id) ?: throw SimulationError.NotFound(id)
            val entity = definition.toEntity(id, name, normalizedName, existing.simulation.createdAt, now)
            if (!localDataSource.update(entity, waypoints)) throw SimulationError.NotFound(id)
            id
        }
        definition.copy(id = savedId, name = name)
    }

    /**
     * Renames the saved simulation with [id]. Changing only the letter case of its own name is
     * allowed.
     *
     * @param id The ID of the simulation.
     * @param name The new name; stored trimmed.
     * @return Success, or a failure with [SimulationError.BlankName],
     * [SimulationError.DuplicateName], or [SimulationError.NotFound].
     */
    suspend fun rename(id: Long, name: String): Result<Unit> = runCatchingLogged {
        val trimmedName = validName(name)
        val normalizedName = normalize(trimmedName)
        ensureNameAvailable(trimmedName, normalizedName, id)
        if (!localDataSource.rename(id, trimmedName, normalizedName, clock.millis())) {
            throw SimulationError.NotFound(id)
        }
    }

    /**
     * Saves a copy of the simulation with [id] under a new unique name derived from its name:
     * `"<name> (Copy)"`, or `"<name> (Copy <n>)"` with the lowest free `n` starting at 2.
     *
     * If a concurrent change takes the chosen name before the copy is stored, a new name is chosen,
     * up to [MAX_DUPLICATE_ATTEMPTS] times.
     *
     * @param id The ID of the simulation to duplicate.
     * @return The saved copy, or a failure with [SimulationError.NotFound], or with
     * [SimulationError.DuplicateName] if every attempt lost the race for its name.
     */
    suspend fun duplicate(id: Long): Result<SimulationDefinition> {
        val original = runCatchingLogged {
            localDataSource.findById(id)?.toDefinition() ?: throw SimulationError.NotFound(id)
        }.getOrElse { return Result.failure(it) }
        var attempt = 1
        var result = saveCopy(original)
        while (result.exceptionOrNull() is SimulationError.DuplicateName && attempt < MAX_DUPLICATE_ATTEMPTS) {
            Logger.d { "Copy name was taken concurrently, choosing another one" }
            attempt++
            result = saveCopy(original)
        }
        return result
    }

    /**
     * Deletes the saved simulation with [id] and its waypoints. A running simulation is not
     * affected.
     *
     * @param id The ID of the simulation.
     * @return Success, or a failure with [SimulationError.NotFound].
     */
    suspend fun delete(id: Long): Result<Unit> = runCatchingLogged {
        if (!localDataSource.delete(id)) throw SimulationError.NotFound(id)
    }

    private fun validName(name: String?): String {
        val trimmed = name?.trim()
        if (trimmed.isNullOrEmpty()) throw SimulationError.BlankName()
        return trimmed
    }

    private suspend fun ensureNameAvailable(name: String, normalizedName: String, ownId: Long?) {
        val existingId = localDataSource.findIdByNormalizedName(normalizedName)
        if (existingId != null && existingId != ownId) throw SimulationError.DuplicateName(name)
    }

    private suspend fun saveCopy(original: SimulationDefinition): Result<SimulationDefinition> {
        val copyName = runCatchingLogged { copyNameFor(original.name.orEmpty()) }
            .getOrElse { return Result.failure(it) }
        return save(original.copy(id = null, name = copyName))
    }

    private suspend fun copyNameFor(name: String): String {
        var candidate = "$name ($COPY_SUFFIX)"
        var number = FIRST_NUMBERED_COPY
        while (localDataSource.findIdByNormalizedName(normalize(candidate)) != null) {
            candidate = "$name ($COPY_SUFFIX $number)"
            number++
        }
        return candidate
    }

    private inline fun <T> runCatchingLogged(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (e: CancellationException) {
            throw e
        } catch (e: SimulationError) {
            Logger.i { "Simulation change rejected: ${e.message}" }
            Result.failure(e)
        } catch (e: Exception) {
            Logger.e(e) { "Accessing saved simulations failed" }
            Result.failure(e)
        }

    private fun SimulationDefinition.toEntity(
        id: Long,
        name: String,
        normalizedName: String,
        createdAt: Long,
        modifiedAt: Long,
    ) = SimulationEntity(
        id = id,
        name = name,
        normalizedName = normalizedName,
        sourceLatitude = source.latitude,
        sourceLongitude = source.longitude,
        targetLatitude = target?.latitude,
        targetLongitude = target?.longitude,
        travelMode = travelMode.name,
        speedMultiplier = speedMultiplier.factor,
        repeatMode = repeatMode.name,
        createdAt = createdAt,
        modifiedAt = modifiedAt,
    )

    private fun List<GeoPoint>.toWaypointEntities() = mapIndexed { index, point ->
        WaypointEntity(simulationId = 0, position = index, latitude = point.latitude, longitude = point.longitude)
    }

    private fun SimulationWithWaypoints.toDefinition(): SimulationDefinition {
        val targetLatitude = simulation.targetLatitude
        val targetLongitude = simulation.targetLongitude
        val target = if (targetLatitude != null && targetLongitude != null) {
            GeoPoint(targetLatitude, targetLongitude)
        } else {
            null
        }
        return SimulationDefinition(
            id = simulation.id,
            name = simulation.name,
            source = GeoPoint(simulation.sourceLatitude, simulation.sourceLongitude),
            target = target,
            waypoints = if (target == null) {
                emptyList()
            } else {
                waypoints.sortedBy { it.position }.map { GeoPoint(it.latitude, it.longitude) }
            },
            travelMode = TravelMode.entries.firstOrNull { it.name == simulation.travelMode } ?: TravelMode.DRIVING,
            speedMultiplier = SpeedMultiplier.fromFactor(simulation.speedMultiplier) ?: SpeedMultiplier.DEFAULT,
            repeatMode = RepeatMode.entries.firstOrNull { it.name == simulation.repeatMode } ?: RepeatMode.NONE,
        )
    }

    private companion object {
        const val MAX_DUPLICATE_ATTEMPTS = 3
        const val COPY_SUFFIX = "Copy"
        const val FIRST_NUMBERED_COPY = 2

        /**
         * Returns the key under which [name] must be unique: trimmed, in Unicode NFC, and case-folded
         * by uppercasing and then lowercasing. The key depends only on the uppercase form, so all
         * spellings that differ only in letter case get the same key, including variants a plain
         * lowercase keeps apart (for example `ς`, `σ`, and `Σ`, or `ß` and `SS`).
         */
        fun normalize(name: String): String =
            Normalizer.normalize(name.trim(), Normalizer.Form.NFC)
                .uppercase(Locale.ROOT)
                .lowercase(Locale.ROOT)
    }
}
