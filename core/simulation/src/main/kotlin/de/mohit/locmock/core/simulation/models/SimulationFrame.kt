package de.mohit.locmock.core.simulation.models

import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.data.simulations.models.SpeedMultiplier

/**
 * One simulated position, produced at least once per second while a simulation is active.
 *
 * @property position The simulated coordinates, always on the route or at the static location.
 * @property speedMetersPerSecond The simulated speed over ground in meters per second, including the
 * multiplier; `0` unless [phase] is [SimulationPhase.RUNNING].
 * @property bearingDegrees The direction of travel in degrees clockwise from true north in
 * `[0, 360)`, or `null` when there is none, as for a static location.
 * @property phase What the simulation is doing at this position.
 * @property multiplier The speed multiplier in effect.
 */
@ExcludeFromJacocoGeneratedReport
data class SimulationFrame(
    val position: GeoPoint,
    val speedMetersPerSecond: Double,
    val bearingDegrees: Double?,
    val phase: SimulationPhase,
    val multiplier: SpeedMultiplier,
)
