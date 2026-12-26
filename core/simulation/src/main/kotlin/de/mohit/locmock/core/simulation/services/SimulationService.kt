package de.mohit.locmock.core.simulation.services

import de.mohit.locmock.core.common.di.DefaultDispatcher
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.core.simulation.engine.GeoMath
import de.mohit.locmock.core.simulation.engine.SimulationControls
import de.mohit.locmock.core.simulation.engine.SimulationEngine
import de.mohit.locmock.core.simulation.models.SimulationCommandResult
import de.mohit.locmock.core.simulation.models.SimulationFailure
import de.mohit.locmock.core.simulation.models.SimulationFrame
import de.mohit.locmock.core.simulation.models.SimulationState
import de.mohit.locmock.data.mocklocation.models.MockLocationError
import de.mohit.locmock.data.mocklocation.models.MockPosition
import de.mohit.locmock.data.mocklocation.repositories.MockLocationRepository
import de.mohit.locmock.data.routing.api.models.RoutingError
import de.mohit.locmock.data.routing.api.repositories.RoutingRepository
import de.mohit.locmock.data.simulations.models.SimulationDefinition
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.takeWhile
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Domain service that owns the single simulation session of the app process. It is the entry point for starting, stopping,
 * and controlling a simulation from the UI, the notification, and the ADB interface.
 *
 * Starting a simulation computes its route through [RoutingRepository] when it has a target, then
 * registers the mock providers and publishes every position of the [SimulationEngine] through
 * [MockLocationRepository]. At most one simulation is active: starting another one replaces it, and
 * the previous run has removed its mock providers before the new one registers them.
 *
 * A singleton, because exactly one session exists for the whole process. All methods are
 * thread-safe and return immediately; progress is observed through [state].
 *
 * @param routingRepository Computes the route of a simulation with a target.
 * @param mockLocationRepository Publishes the simulated positions as mock locations.
 * @param engine Produces the simulated positions.
 * @param defaultDispatcher The dispatcher the session's coroutines run on.
 */
@Singleton
class SimulationService @Inject internal constructor(
    private val routingRepository: RoutingRepository,
    private val mockLocationRepository: MockLocationRepository,
    private val engine: SimulationEngine,
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) {

    private val scope = CoroutineScope(SupervisorJob() + defaultDispatcher)
    private val lock = Any()
    private val mutableState = MutableStateFlow<SimulationState>(SimulationState.Idle)

    /** The job of the latest run; a new run waits for it to finish its cleanup. Guarded by [lock]. */
    private var lastJob: Job? = null

    /** The run that may update [state] and receive commands, or `null`. Guarded by [lock]. */
    private var activeRun: ActiveRun? = null

    @Volatile
    private var recordedFailure: SimulationFailure? = null

    /** The current state of the session. */
    val state: StateFlow<SimulationState> = mutableState.asStateFlow()

    /**
     * The most recent failure of a start or a running simulation, kept in memory while the process
     * lives, or `null` if none occurred.
     */
    val lastFailure: SimulationFailure?
        get() = recordedFailure

    /**
     * Starts [definition], replacing any simulation that is starting or active. The state changes to
     * [SimulationState.Preparing] immediately, then to [SimulationState.Active] once positions are
     * produced, or to [SimulationState.Failed] if the route or the mock providers are unavailable.
     * A static location is started without computing a route.
     *
     * @param definition The complete simulation to run; saved simulations must be resolved first.
     */
    fun start(definition: SimulationDefinition) {
        synchronized(lock) {
            val previous = lastJob
            previous?.cancel()
            val run = ActiveRun(definition, MutableStateFlow(SimulationControls(multiplier = definition.speedMultiplier)))
            activeRun = run
            mutableState.value = SimulationState.Preparing(definition)
            Logger.i { "Starting simulation ${definition.name ?: "(unsaved)"}" }
            // ATOMIC: a run cancelled before dispatch must still wait for its predecessor, otherwise
            // the next run would only wait for this one and could overlap with the earlier cleanup.
            lastJob = scope.launch(start = CoroutineStart.ATOMIC) {
                withContext(NonCancellable) { previous?.join() }
                ensureActive()
                execute(run)
            }
        }
    }

    /**
     * Stops the starting, active, or failed simulation and returns to [SimulationState.Idle]. No
     * further positions are published, and the mock providers are removed in the background.
     */
    fun stop() {
        synchronized(lock) {
            lastJob?.cancel()
            activeRun = null
            mutableState.value = SimulationState.Idle
        }
    }

    /**
     * Pauses the active simulation at its current position.
     *
     * @return The outcome; [SimulationCommandResult.NOT_APPLICABLE] for a static location.
     */
    fun pause(): SimulationCommandResult = updateControls { it.copy(paused = true) }

    /**
     * Resumes the paused simulation from its current position at the current multiplier.
     *
     * @return The outcome; [SimulationCommandResult.NOT_APPLICABLE] for a static location.
     */
    fun resume(): SimulationCommandResult = updateControls { it.copy(paused = false) }

    /**
     * Moves the multiplier to the next higher step, staying at the highest step.
     *
     * @return The outcome; [SimulationCommandResult.NOT_APPLICABLE] for a static location.
     */
    fun faster(): SimulationCommandResult = updateControls { it.copy(multiplier = it.multiplier.faster()) }

    /**
     * Moves the multiplier to the next lower step, staying at the lowest step.
     *
     * @return The outcome; [SimulationCommandResult.NOT_APPLICABLE] for a static location.
     */
    fun slower(): SimulationCommandResult = updateControls { it.copy(multiplier = it.multiplier.slower()) }

    /**
     * Records a failure that prevented a simulation from starting before the session was involved,
     * for example an unknown simulation name, so the status command can report it.
     *
     * @param failure The reason the start failed.
     */
    fun recordFailure(failure: SimulationFailure) {
        Logger.w(failure) { "Simulation start failed" }
        recordedFailure = failure
    }

    private inline fun updateControls(transform: (SimulationControls) -> SimulationControls): SimulationCommandResult =
        synchronized(lock) {
            val run = activeRun ?: return SimulationCommandResult.NO_SIMULATION
            if (run.definition.isStaticLocation) return SimulationCommandResult.NOT_APPLICABLE
            run.controls.update(transform)
            SimulationCommandResult.SUCCESS
        }

    private suspend fun execute(run: ActiveRun) {
        val definition = run.definition
        var providersRequested = false
        try {
            val route = if (definition.isStaticLocation) {
                null
            } else {
                routingRepository.computeRoute(definition.points, definition.travelMode).getOrElse { error ->
                    fail(run, SimulationFailure.RoutingFailed(error.asRoutingError()))
                    return
                }
            }
            providersRequested = true
            mockLocationRepository.start().onFailure { error ->
                fail(run, error.asMockFailure())
                return
            }
            engine.run(definition, route, run.controls)
                .takeWhile { frame -> publish(run, frame) }
                .collect()
        } finally {
            if (providersRequested) withContext(NonCancellable) { mockLocationRepository.stop() }
        }
    }

    /** Publishes [frame] and returns whether the run should continue. */
    private suspend fun publish(run: ActiveRun, frame: SimulationFrame): Boolean {
        val error = mockLocationRepository.publish(frame.toMockPosition()).exceptionOrNull()
        if (error is MockLocationError.MockPermissionMissing) {
            fail(run, SimulationFailure.MockPermissionMissing(error))
            return false
        }
        if (error != null) Logger.w(error) { "Publishing a simulated position failed" }
        synchronized(lock) {
            if (activeRun === run) mutableState.value = SimulationState.Active(run.definition, frame)
        }
        return true
    }

    private fun fail(run: ActiveRun, failure: SimulationFailure) {
        synchronized(lock) {
            if (activeRun !== run) return
            Logger.w(failure) { "Simulation failed" }
            recordedFailure = failure
            activeRun = null
            mutableState.value = SimulationState.Failed(run.definition, failure)
        }
    }

    private fun Throwable.asRoutingError(): RoutingError =
        this as? RoutingError ?: RoutingError.Provider(message ?: "Unknown routing error", this)

    private fun Throwable.asMockFailure(): SimulationFailure =
        if (this is MockLocationError.MockPermissionMissing) {
            SimulationFailure.MockPermissionMissing(this)
        } else {
            SimulationFailure.MockLocationFailed(this)
        }

    private fun SimulationFrame.toMockPosition(): MockPosition = MockPosition(
        point = position,
        speedMetersPerSecond = speedMetersPerSecond.toFloat(),
        bearingDegrees = bearingDegrees?.let { bearing ->
            GeoMath.normalizeBearing(bearing).toFloat().takeIf { it < FULL_CIRCLE_DEGREES } ?: 0f
        },
    )

    /**
     * One started simulation together with its controls.
     *
     * @property definition The simulation being run.
     * @property controls The pause state and multiplier observed by the engine.
     */
    private class ActiveRun(
        val definition: SimulationDefinition,
        val controls: MutableStateFlow<SimulationControls>,
    )

    private companion object {
        const val FULL_CIRCLE_DEGREES = 360f
    }
}
