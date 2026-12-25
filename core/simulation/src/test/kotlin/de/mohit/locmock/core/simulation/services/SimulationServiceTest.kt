package de.mohit.locmock.core.simulation.services

import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.simulation.engine.SimulationEngine
import de.mohit.locmock.core.simulation.models.SimulationCommandResult
import de.mohit.locmock.core.simulation.models.SimulationFailure
import de.mohit.locmock.core.simulation.models.SimulationPhase
import de.mohit.locmock.core.simulation.models.SimulationState
import de.mohit.locmock.data.mocklocation.models.MockLocationError
import de.mohit.locmock.data.mocklocation.models.MockPosition
import de.mohit.locmock.data.mocklocation.repositories.MockLocationRepository
import de.mohit.locmock.data.routing.api.models.Route
import de.mohit.locmock.data.routing.api.models.RoutingError
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.data.routing.api.repositories.RoutingRepository
import de.mohit.locmock.data.simulations.models.SimulationDefinition
import de.mohit.locmock.data.simulations.models.SpeedMultiplier
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coJustRun
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class SimulationServiceTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val routingRepositoryMock = mockk<RoutingRepository>()
    private val mockLocationRepositoryMock = mockk<MockLocationRepository>()

    private lateinit var sut: SimulationService

    companion object {
        private val SOURCE = GeoPoint(0.0, 0.0)
        private val TARGET = GeoPoint(0.0, 0.001)
        private val OTHER_PLACE = GeoPoint(10.0, 10.0)

        private val ROUTE_SIMULATION = SimulationDefinition(id = 1, name = "Commute", source = SOURCE, target = TARGET)
        private val STATIC_LOCATION = SimulationDefinition(name = "Office", source = OTHER_PLACE)
        private val ROUTE = Route(
            points = listOf(SOURCE, TARGET),
            segmentSpeeds = listOf(10.0),
            distanceMeters = 111.0,
            durationSeconds = 11.1,
        )
    }

    @BeforeEach
    fun setup() {
        coEvery { routingRepositoryMock.computeRoute(any(), any()) } returns Result.success(ROUTE)
        coEvery { mockLocationRepositoryMock.start() } returns Result.success(Unit)
        coEvery { mockLocationRepositoryMock.publish(any()) } returns Result.success(Unit)
        coJustRun { mockLocationRepositoryMock.stop() }
        val engine = SimulationEngine(dispatcher, dispatcher.scheduler.timeSource)
        sut = SimulationService(routingRepositoryMock, mockLocationRepositoryMock, engine, dispatcher)
    }

    @Test
    fun `start computes the route and publishes positions along it`() {
        // Act
        sut.start(ROUTE_SIMULATION)
        advanceSeconds(1)

        // Assert
        val state = assertInstanceOf(SimulationState.Active::class.java, sut.state.value)
        assertEquals(SimulationPhase.RUNNING, state.phase)
        assertEquals("Commute", state.name)
        coVerify { routingRepositoryMock.computeRoute(listOf(SOURCE, TARGET), TravelMode.DRIVING) }
        coVerifyOrder {
            mockLocationRepositoryMock.start()
            mockLocationRepositoryMock.publish(MockPosition(SOURCE, 10f, 90f))
            mockLocationRepositoryMock.publish(match { it.point != SOURCE && it.speedMetersPerSecond == 10f })
        }
    }

    @Test
    fun `a static location starts without a routing call`() {
        // Prepare
        coEvery { routingRepositoryMock.computeRoute(any(), any()) } returns Result.failure(RoutingError.Network())

        // Act
        sut.start(STATIC_LOCATION)

        // Assert
        val state = assertInstanceOf(SimulationState.Active::class.java, sut.state.value)
        assertEquals(SimulationPhase.STATIONARY, state.phase)
        coVerify(exactly = 0) { routingRepositoryMock.computeRoute(any(), any()) }
        coVerify { mockLocationRepositoryMock.publish(MockPosition(OTHER_PLACE, 0f, null)) }
    }

    @Test
    fun `a start fails with the routing error and does not register the mock providers`() {
        // Prepare
        val error = RoutingError.Network()
        coEvery { routingRepositoryMock.computeRoute(any(), any()) } returns Result.failure(error)

        // Act
        sut.start(ROUTE_SIMULATION)

        // Assert
        val state = assertInstanceOf(SimulationState.Failed::class.java, sut.state.value)
        val failure = assertInstanceOf(SimulationFailure.RoutingFailed::class.java, state.failure)
        assertSame(error, failure.error)
        assertSame(failure, sut.lastFailure)
        coVerify(exactly = 0) { mockLocationRepositoryMock.start() }
    }

    @Test
    fun `a start fails when the mock providers cannot be registered`() {
        // Prepare
        coEvery { mockLocationRepositoryMock.start() } returns Result.failure(MockLocationError.MockPermissionMissing())

        // Act
        sut.start(ROUTE_SIMULATION)

        // Assert
        val state = assertInstanceOf(SimulationState.Failed::class.java, sut.state.value)
        assertInstanceOf(SimulationFailure.MockPermissionMissing::class.java, state.failure)
        coVerify(exactly = 0) { mockLocationRepositoryMock.publish(any()) }
        coVerify { mockLocationRepositoryMock.stop() }
    }

    @Test
    fun `starting a second simulation replaces the running one`() {
        // Prepare
        sut.start(ROUTE_SIMULATION)
        advanceSeconds(1)

        // Act
        sut.start(STATIC_LOCATION)
        dispatcher.scheduler.runCurrent()
        clearMocks(mockLocationRepositoryMock, answers = false)
        advanceSeconds(3)

        // Assert
        val state = assertInstanceOf(SimulationState.Active::class.java, sut.state.value)
        assertEquals(STATIC_LOCATION, state.definition)
        coVerify(exactly = 3) { mockLocationRepositoryMock.publish(any()) }
        coVerify(exactly = 0) { mockLocationRepositoryMock.publish(match { it.point != OTHER_PLACE }) }
    }

    @Test
    fun `replacing a simulation removes the old mock providers before registering new ones`() {
        // Prepare
        sut.start(ROUTE_SIMULATION)

        // Act
        sut.start(STATIC_LOCATION)
        dispatcher.scheduler.runCurrent()

        // Assert
        coVerifyOrder {
            mockLocationRepositoryMock.start()
            mockLocationRepositoryMock.stop()
            mockLocationRepositoryMock.start()
        }
    }

    @Test
    fun `rapid replacements wait for the cleanup of every earlier run`() {
        // Prepare
        val queuedDispatcher = StandardTestDispatcher(dispatcher.scheduler)
        val engine = SimulationEngine(queuedDispatcher, dispatcher.scheduler.timeSource)
        sut = SimulationService(routingRepositoryMock, mockLocationRepositoryMock, engine, queuedDispatcher)
        val events = mutableListOf<String>()
        coEvery { mockLocationRepositoryMock.start() } coAnswers {
            events += "start"
            Result.success(Unit)
        }
        coEvery { mockLocationRepositoryMock.stop() } coAnswers {
            delay(5.seconds)
            events += "stopped"
        }
        val home = SimulationDefinition(name = "Home", source = SOURCE)
        sut.start(ROUTE_SIMULATION)
        dispatcher.scheduler.runCurrent()

        // Act
        sut.start(STATIC_LOCATION)
        sut.start(home)
        dispatcher.scheduler.runCurrent()
        advanceSeconds(6)

        // Assert
        val state = assertInstanceOf(SimulationState.Active::class.java, sut.state.value)
        assertEquals(home, state.definition)
        assertEquals(listOf("start", "stopped", "start"), events)
    }

    @Test
    fun `losing the mock permission stops the simulation`() {
        // Prepare
        sut.start(ROUTE_SIMULATION)
        coEvery { mockLocationRepositoryMock.publish(any()) } returns
            Result.failure(MockLocationError.MockPermissionMissing())

        // Act
        advanceSeconds(1)
        clearMocks(mockLocationRepositoryMock, answers = false)
        advanceSeconds(3)

        // Assert
        val state = assertInstanceOf(SimulationState.Failed::class.java, sut.state.value)
        assertInstanceOf(SimulationFailure.MockPermissionMissing::class.java, state.failure)
        assertSame(state.failure, sut.lastFailure)
        coVerify(exactly = 0) { mockLocationRepositoryMock.publish(any()) }
        assertEquals(SimulationCommandResult.NO_SIMULATION, sut.pause())
    }

    @Test
    fun `losing the mock permission removes the mock providers`() {
        // Prepare
        sut.start(ROUTE_SIMULATION)
        coEvery { mockLocationRepositoryMock.publish(any()) } returns
            Result.failure(MockLocationError.MockPermissionMissing())

        // Act
        advanceSeconds(1)

        // Assert
        coVerify { mockLocationRepositoryMock.stop() }
    }

    @Test
    fun `other publishing errors are logged and the simulation continues`() {
        // Prepare
        sut.start(ROUTE_SIMULATION)
        coEvery { mockLocationRepositoryMock.publish(any()) } returns Result.failure(IllegalStateException("busy"))

        // Act
        advanceSeconds(2)

        // Assert
        assertInstanceOf(SimulationState.Active::class.java, sut.state.value)
        coVerify(exactly = 3) { mockLocationRepositoryMock.publish(any()) }
    }

    @Test
    fun `stop returns to idle and no further positions are produced`() {
        // Prepare
        sut.start(ROUTE_SIMULATION)
        advanceSeconds(1)

        // Act
        sut.stop()
        dispatcher.scheduler.runCurrent()
        clearMocks(mockLocationRepositoryMock, answers = false)
        advanceSeconds(3)

        // Assert
        assertEquals(SimulationState.Idle, sut.state.value)
        coVerify(exactly = 0) { mockLocationRepositoryMock.publish(any()) }
    }

    @Test
    fun `stop removes the mock providers`() {
        // Prepare
        sut.start(ROUTE_SIMULATION)

        // Act
        sut.stop()
        dispatcher.scheduler.runCurrent()

        // Assert
        coVerify { mockLocationRepositoryMock.stop() }
    }

    @Test
    fun `stop after a failed start returns to idle`() {
        // Prepare
        coEvery { routingRepositoryMock.computeRoute(any(), any()) } returns Result.failure(RoutingError.NoRoute())
        sut.start(ROUTE_SIMULATION)

        // Act
        sut.stop()

        // Assert
        assertEquals(SimulationState.Idle, sut.state.value)
        assertInstanceOf(SimulationFailure.RoutingFailed::class.java, sut.lastFailure)
    }

    @Test
    fun `observers see the state change from running to paused`() {
        // Prepare
        sut.start(ROUTE_SIMULATION)
        advanceSeconds(1)
        val before = sut.state.value as SimulationState.Active

        // Act
        val result = sut.pause()

        // Assert
        assertEquals(SimulationCommandResult.SUCCESS, result)
        assertEquals(SimulationPhase.RUNNING, before.phase)
        val after = assertInstanceOf(SimulationState.Active::class.java, sut.state.value)
        assertEquals(SimulationPhase.PAUSED, after.phase)
        assertEquals(before.position, after.position)
    }

    @Test
    fun `resume continues a paused simulation`() {
        // Prepare
        sut.start(ROUTE_SIMULATION)
        sut.pause()

        // Act
        val result = sut.resume()

        // Assert
        assertEquals(SimulationCommandResult.SUCCESS, result)
        assertEquals(SimulationPhase.RUNNING, (sut.state.value as SimulationState.Active).phase)
    }

    @Test
    fun `faster and slower move the multiplier by one step`() {
        // Prepare
        sut.start(ROUTE_SIMULATION.copy(speedMultiplier = SpeedMultiplier.X2))

        // Act
        val result = sut.faster()
        val afterFaster = (sut.state.value as SimulationState.Active).multiplier
        sut.slower()
        sut.slower()

        // Assert
        assertEquals(SimulationCommandResult.SUCCESS, result)
        assertEquals(SpeedMultiplier.X4, afterFaster)
        assertEquals(SpeedMultiplier.X1, (sut.state.value as SimulationState.Active).multiplier)
    }

    @Test
    fun `faster at 16x keeps the multiplier at 16x`() {
        // Prepare
        sut.start(ROUTE_SIMULATION.copy(speedMultiplier = SpeedMultiplier.X16))

        // Act
        val result = sut.faster()

        // Assert
        assertEquals(SimulationCommandResult.SUCCESS, result)
        assertEquals(SpeedMultiplier.X16, (sut.state.value as SimulationState.Active).multiplier)
    }

    @Test
    fun `speed and pause commands do not apply to a static location`() {
        // Prepare
        sut.start(STATIC_LOCATION)
        val before = sut.state.value

        // Act
        val results = listOf(sut.faster(), sut.slower(), sut.pause(), sut.resume())

        // Assert
        assertEquals(List(4) { SimulationCommandResult.NOT_APPLICABLE }, results)
        assertEquals(before, sut.state.value)
    }

    @Test
    fun `commands without a simulation report that none is running`() {
        // Prepare
        // Act
        val results = listOf(sut.faster(), sut.slower(), sut.pause(), sut.resume())

        // Assert
        assertEquals(List(4) { SimulationCommandResult.NO_SIMULATION }, results)
        assertEquals(SimulationState.Idle, sut.state.value)
    }

    @Test
    fun `recordFailure keeps a start failure for the status command`() {
        // Prepare
        val failure = SimulationFailure.NotFound("Commute")

        // Act
        sut.recordFailure(failure)

        // Assert
        assertSame(failure, sut.lastFailure)
        assertEquals(SimulationState.Idle, sut.state.value)
    }

    @Test
    fun `lastFailure is null before any failure`() {
        // Prepare
        // Act
        val result = sut.lastFailure

        // Assert
        assertNull(result)
    }

    private fun advanceSeconds(seconds: Long) {
        dispatcher.scheduler.advanceTimeBy(seconds * 1000)
        dispatcher.scheduler.runCurrent()
    }
}
