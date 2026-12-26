package de.mohit.locmock.core.simulation.engine

import de.mohit.locmock.core.common.di.DefaultDispatcher
import de.mohit.locmock.core.simulation.models.SimulationFrame
import de.mohit.locmock.core.simulation.models.SimulationPhase
import de.mohit.locmock.data.routing.api.models.Route
import de.mohit.locmock.data.simulations.models.SimulationDefinition
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlin.time.DurationUnit
import kotlin.time.TimeSource

/**
 * Moves a simulated position along a route over time.
 *
 * The engine ticks once per second on the injected default dispatcher. Each tick advances the
 * position by the time that actually elapsed since the previous update, measured with the injected
 * monotonic [TimeSource], so ticks that arrive late do not slow the simulation down. Control changes
 * (pause, resume, multiplier) take effect immediately: the movement up to that moment is applied with
 * the old controls and a frame is emitted, so the position never jumps.
 *
 * @param defaultDispatcher The dispatcher the tick loop runs on.
 * @param timeSource The monotonic time source used to measure elapsed time.
 */
internal class SimulationEngine @Inject constructor(
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
    private val timeSource: TimeSource.WithComparableMarks,
) {

    /**
     * Runs a simulation until the collector cancels it. The first frame is emitted immediately at
     * the source, then one frame per tick and one per control change.
     *
     * A static location (a [definition] without a target) emits its source with speed `0`, no
     * bearing, and phase [SimulationPhase.STATIONARY] on every tick and ignores the controls.
     *
     * @param definition The simulation to run.
     * @param route The computed route, or `null` for a static location.
     * @param controls The pause state and multiplier, observed for changes while running.
     * @return A cold, never-ending flow of [SimulationFrame]s.
     * @throws IllegalArgumentException If a route is missing for a definition with a target or given
     * for a static location.
     */
    fun run(
        definition: SimulationDefinition,
        route: Route?,
        controls: StateFlow<SimulationControls>,
    ): Flow<SimulationFrame> {
        require(definition.isStaticLocation == (route == null)) {
            "A route is required exactly when the simulation has a target"
        }
        return channelFlow {
            val progress = route?.let {
                RouteProgress(
                    path = RoutePath(it.points),
                    segmentSpeeds = RouteProgress.resolveSegmentSpeeds(it, definition.travelMode),
                    repeatMode = definition.repeatMode,
                )
            }
            val mutex = Mutex()
            var applied = controls.value
            var lastMark = timeSource.markNow()

            /**
             * Applies the movement since the last update with the applied controls, then adopts the
             * current controls and emits a frame. Reading the controls under the lock keeps a queued
             * update from restoring controls that a concurrent update has already replaced.
             */
            suspend fun update(onlyIfControlsChanged: Boolean) = mutex.withLock {
                val next = controls.value
                if (onlyIfControlsChanged && next == applied) return@withLock
                val now = timeSource.markNow()
                val elapsedSeconds = (now - lastMark).toDouble(DurationUnit.SECONDS)
                lastMark = now
                if (progress != null && !applied.paused) progress.advance(elapsedSeconds, applied.multiplier.factor)
                applied = next
                send(frame(definition, progress, applied))
            }

            if (progress != null) launch { controls.collect { update(onlyIfControlsChanged = true) } }
            while (true) {
                update(onlyIfControlsChanged = false)
                delay(TICK_PERIOD)
            }
        }.flowOn(defaultDispatcher)
    }

    private fun frame(
        definition: SimulationDefinition,
        progress: RouteProgress?,
        controls: SimulationControls,
    ): SimulationFrame {
        if (progress == null) {
            return SimulationFrame(
                position = definition.source,
                speedMetersPerSecond = 0.0,
                bearingDegrees = null,
                phase = SimulationPhase.STATIONARY,
                multiplier = definition.speedMultiplier,
            )
        }
        val position = progress.position()
        val phase = when {
            controls.paused -> SimulationPhase.PAUSED
            progress.destinationReached -> SimulationPhase.DESTINATION_REACHED
            else -> SimulationPhase.RUNNING
        }
        return SimulationFrame(
            position = position.point,
            speedMetersPerSecond = if (phase == SimulationPhase.RUNNING) progress.speed(controls.multiplier.factor) else 0.0,
            bearingDegrees = position.bearingDegrees,
            phase = phase,
            multiplier = controls.multiplier,
        )
    }

    companion object {
        /** The interval between two frames while nothing else changes. */
        val TICK_PERIOD = 1.seconds
    }
}
