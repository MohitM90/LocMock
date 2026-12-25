package de.mohit.locmock.core.simulation.engine

import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.simulation.models.SimulationFrame
import de.mohit.locmock.core.simulation.models.SimulationPhase
import de.mohit.locmock.data.routing.api.models.Route
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.data.simulations.models.RepeatMode
import de.mohit.locmock.data.simulations.models.SimulationDefinition
import de.mohit.locmock.data.simulations.models.SpeedMultiplier
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SimulationEngineTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val controls = MutableStateFlow(SimulationControls())

    private lateinit var sut: SimulationEngine

    companion object {
        private const val TOLERANCE = 1e-6
        private const val DISTANCE_TOLERANCE = 1e-3

        private val A = GeoPoint(0.0, 0.0)
        private val B = GeoPoint(0.0, 0.001)
        private val C = GeoPoint(0.0, 0.002)
        private val SEGMENT_LENGTH = GeoMath.distanceMeters(A, B)

        private val DRIVING = SimulationDefinition(source = A, target = C)
        private val TWO_SPEEDS_ROUTE = Route(
            points = listOf(A, B, C),
            segmentSpeeds = listOf(10.0, 5.0),
            distanceMeters = 2 * SEGMENT_LENGTH,
            durationSeconds = 30.0,
        )
        private val FAST_SHORT_ROUTE = Route(
            points = listOf(A, B),
            segmentSpeeds = listOf(100.0),
            distanceMeters = SEGMENT_LENGTH,
            durationSeconds = 1.0,
        )

        /** The distance from [A] along the equator, which equals the distance along the test routes. */
        private fun SimulationFrame.distance(): Double = GeoMath.distanceMeters(A, position)
    }

    @BeforeEach
    fun setup() {
        sut = SimulationEngine(dispatcher, dispatcher.scheduler.timeSource)
    }

    @Test
    fun `emits the source immediately and a new position every second`() = runTest(dispatcher) {
        // Prepare
        val frames = collectFrames(DRIVING, TWO_SPEEDS_ROUTE)
        val initial = frames.toList()

        // Act
        advanceSeconds(3.0)

        // Assert
        assertEquals(listOf(A), initial.map { it.position })
        assertEquals(4, frames.size)
    }

    @Test
    fun `each new position lies further along the route in the direction of travel`() = runTest(dispatcher) {
        // Prepare
        val frames = collectFrames(DRIVING, TWO_SPEEDS_ROUTE)

        // Act
        advanceSeconds(3.0)

        // Assert
        assertEquals(listOf(0.0, 10.0, 20.0, 30.0), frames.map { it.distance() }.map { Math.round(it * 1000) / 1000.0 })
        assertTrue(frames.all { it.position.latitude == 0.0 })
        assertTrue(frames.all { Math.abs(it.bearingDegrees!! - 90.0) < TOLERANCE })
        assertTrue(frames.all { it.phase == SimulationPhase.RUNNING })
    }

    @Test
    fun `driving speed decreases when entering a road with a lower reported speed`() = runTest(dispatcher) {
        // Prepare
        val frames = collectFrames(DRIVING, TWO_SPEEDS_ROUTE)

        // Act
        advanceSeconds(12.0)

        // Assert
        val beforeBoundary = frames[11]
        val afterBoundary = frames[12]
        assertEquals(10.0, beforeBoundary.speedMetersPerSecond, TOLERANCE)
        assertEquals(5.0, afterBoundary.speedMetersPerSecond, TOLERANCE)
        val timeOnSecondSegment = 12.0 - SEGMENT_LENGTH / 10.0
        assertEquals(SEGMENT_LENGTH + timeOnSecondSegment * 5.0, afterBoundary.distance(), DISTANCE_TOLERANCE)
    }

    @Test
    fun `driving uses the average speed of the route where no speed is reported`() = runTest(dispatcher) {
        // Prepare
        val route = TWO_SPEEDS_ROUTE.copy(segmentSpeeds = listOf(0.0, 5.0), distanceMeters = 200.0, durationSeconds = 20.0)
        val frames = collectFrames(DRIVING, route)

        // Act
        advanceSeconds(1.0)

        // Assert
        assertEquals(10.0, frames.last().speedMetersPerSecond, TOLERANCE)
        assertEquals(10.0, frames.last().distance(), DISTANCE_TOLERANCE)
    }

    @Test
    fun `walking at 1x moves at 5 km per hour regardless of the reported speeds`() = runTest(dispatcher) {
        // Prepare
        val walking = DRIVING.copy(travelMode = TravelMode.WALKING)
        val frames = collectFrames(walking, TWO_SPEEDS_ROUTE)

        // Act
        advanceSeconds(2.0)

        // Assert
        assertEquals(5.0 / 3.6, frames.last().speedMetersPerSecond, TOLERANCE)
        assertEquals(2 * 5.0 / 3.6, frames.last().distance(), DISTANCE_TOLERANCE)
    }

    @Test
    fun `faster from 2x to 4x doubles the simulated speed`() = runTest(dispatcher) {
        // Prepare
        controls.value = SimulationControls(multiplier = SpeedMultiplier.X2)
        val frames = collectFrames(DRIVING, TWO_SPEEDS_ROUTE)
        advanceSeconds(1.0)
        val before = frames.last()

        // Act
        controls.value = SimulationControls(multiplier = before.multiplier.faster())

        // Assert
        assertEquals(20.0, before.speedMetersPerSecond, TOLERANCE)
        assertEquals(SpeedMultiplier.X4, frames.last().multiplier)
        assertEquals(40.0, frames.last().speedMetersPerSecond, TOLERANCE)
    }

    @Test
    fun `changing the multiplier continues from the current position without jumping`() = runTest(dispatcher) {
        // Prepare
        val frames = collectFrames(DRIVING, TWO_SPEEDS_ROUTE)
        advanceSeconds(0.5)

        // Act
        controls.value = SimulationControls(multiplier = SpeedMultiplier.X2)
        val atChange = frames.last()
        advanceSeconds(0.5)

        // Assert
        assertEquals(5.0, atChange.distance(), DISTANCE_TOLERANCE)
        assertEquals(20.0, atChange.speedMetersPerSecond, TOLERANCE)
        assertEquals(15.0, frames.last().distance(), DISTANCE_TOLERANCE)
    }

    @Test
    fun `pausing holds the position with a speed of zero while positions continue`() = runTest(dispatcher) {
        // Prepare
        val frames = collectFrames(DRIVING, TWO_SPEEDS_ROUTE)
        advanceSeconds(2.0)

        // Act
        controls.value = SimulationControls(paused = true)
        val countAtPause = frames.size
        advanceSeconds(3.0)

        // Assert
        val paused = frames.drop(countAtPause - 1)
        assertEquals(4, paused.size)
        assertTrue(paused.all { it.phase == SimulationPhase.PAUSED && it.speedMetersPerSecond == 0.0 })
        assertTrue(paused.all { Math.abs(it.distance() - 20.0) < DISTANCE_TOLERANCE })
    }

    @Test
    fun `resuming continues from the paused location at the current multiplier`() = runTest(dispatcher) {
        // Prepare
        val frames = collectFrames(DRIVING, TWO_SPEEDS_ROUTE)
        advanceSeconds(2.0)
        controls.value = SimulationControls(paused = true)
        advanceSeconds(5.0)

        // Act
        controls.value = SimulationControls(paused = false, multiplier = SpeedMultiplier.X2)
        val atResume = frames.last()
        advanceSeconds(1.0)

        // Assert
        assertEquals(SimulationPhase.RUNNING, atResume.phase)
        assertEquals(20.0, atResume.distance(), DISTANCE_TOLERANCE)
        assertEquals(40.0, frames.last().distance(), DISTANCE_TOLERANCE)
    }

    @Test
    fun `without repeat the destination is held with a speed of zero until stopped`() = runTest(dispatcher) {
        // Prepare
        val frames = collectFrames(DRIVING.copy(target = B), FAST_SHORT_ROUTE)

        // Act
        advanceSeconds(5.0)

        // Assert
        val atDestination = frames.drop(2)
        assertEquals(4, atDestination.size)
        assertTrue(atDestination.all { it.position == B })
        assertTrue(atDestination.all { it.phase == SimulationPhase.DESTINATION_REACHED })
        assertTrue(atDestination.all { it.speedMetersPerSecond == 0.0 })
    }

    @Test
    fun `loop mode continues from the start of the route`() = runTest(dispatcher) {
        // Prepare
        val looping = DRIVING.copy(target = B, repeatMode = RepeatMode.LOOP)
        val frames = collectFrames(looping, FAST_SHORT_ROUTE)

        // Act
        advanceSeconds(3.0)

        // Assert
        assertEquals(100.0, frames[1].distance(), DISTANCE_TOLERANCE)
        assertEquals(A, frames[2].position)
        assertEquals(SimulationPhase.RUNNING, frames[2].phase)
        assertEquals(100.0, frames[3].distance(), DISTANCE_TOLERANCE)
    }

    @Test
    fun `back-and-forth mode turns around at both ends with the direction reversed`() = runTest(dispatcher) {
        // Prepare
        val backAndForth = DRIVING.copy(target = B, repeatMode = RepeatMode.BACK_AND_FORTH)
        val frames = collectFrames(backAndForth, FAST_SHORT_ROUTE)

        // Act
        advanceSeconds(3.0)

        // Assert
        val returning = frames[2]
        assertEquals(SEGMENT_LENGTH - (200.0 - SEGMENT_LENGTH), returning.distance(), DISTANCE_TOLERANCE)
        assertEquals(270.0, returning.bearingDegrees!!, TOLERANCE)
        assertEquals(SimulationPhase.RUNNING, returning.phase)
        val forwardAgain = frames[3]
        assertEquals(300.0 - 2 * SEGMENT_LENGTH, forwardAgain.distance(), DISTANCE_TOLERANCE)
        assertEquals(90.0, forwardAgain.bearingDegrees!!, TOLERANCE)
    }

    @Test
    fun `a static location produces the source every second with a speed of zero and ignores the controls`() =
        runTest(dispatcher) {
            // Prepare
            val static = SimulationDefinition(source = A)
            val frames = collectFrames(static, route = null)

            // Act
            controls.value = SimulationControls(paused = true, multiplier = SpeedMultiplier.X16)
            advanceSeconds(2.0)

            // Assert
            assertEquals(3, frames.size)
            assertTrue(frames.all { it.position == A && it.speedMetersPerSecond == 0.0 })
            assertTrue(frames.all { it.phase == SimulationPhase.STATIONARY })
            assertNull(frames.last().bearingDegrees)
            assertEquals(SpeedMultiplier.DEFAULT, frames.last().multiplier)
        }

    @Test
    fun `run rejects a definition with a target but no route`() {
        // Prepare
        // Act
        // Assert
        assertThrows<IllegalArgumentException> { sut.run(DRIVING, route = null, controls) }
    }

    private fun TestScope.collectFrames(definition: SimulationDefinition, route: Route?): MutableList<SimulationFrame> {
        val frames = mutableListOf<SimulationFrame>()
        backgroundScope.launch { sut.run(definition, route, controls).toList(frames) }
        runCurrent()
        return frames
    }

    private fun TestScope.advanceSeconds(seconds: Double) {
        advanceTimeBy(seconds.seconds)
        runCurrent()
    }
}
