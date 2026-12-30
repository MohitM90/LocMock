package de.mohit.locmock.feature.editor.ui

import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.map.api.models.CameraTarget
import de.mohit.locmock.core.map.api.models.MapMarker
import de.mohit.locmock.core.map.api.models.MapPolyline
import de.mohit.locmock.core.map.api.models.MarkerType
import de.mohit.locmock.core.map.api.models.SimulatedPosition
import de.mohit.locmock.core.simulation.models.SimulationCommandResult
import de.mohit.locmock.core.simulation.models.SimulationFailure
import de.mohit.locmock.core.simulation.models.SimulationFrame
import de.mohit.locmock.core.simulation.models.SimulationPhase
import de.mohit.locmock.core.simulation.models.SimulationState
import de.mohit.locmock.core.simulation.services.SimulationService
import de.mohit.locmock.data.mocklocation.models.DeviceLocationError
import de.mohit.locmock.data.mocklocation.repositories.DeviceLocationRepository
import de.mohit.locmock.data.routing.api.models.Route
import de.mohit.locmock.data.routing.api.models.RoutingError
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.data.routing.api.repositories.RoutingRepository
import de.mohit.locmock.data.simulations.models.RepeatMode
import de.mohit.locmock.data.simulations.models.SimulationDefinition
import de.mohit.locmock.data.simulations.models.SimulationError
import de.mohit.locmock.data.simulations.models.SpeedMultiplier
import de.mohit.locmock.data.simulations.repositories.SimulationRepository
import de.mohit.locmock.feature.editor.domain.models.RouteDraft
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val simulationRepositoryMock = mockk<SimulationRepository>()
    private val routingRepositoryMock = mockk<RoutingRepository>()
    private val simulationServiceMock = mockk<SimulationService>()
    private val deviceLocationRepositoryMock = mockk<DeviceLocationRepository>()

    private val scope = TestScope(dispatcher)
    private val sessionState = MutableStateFlow<SimulationState>(SimulationState.Idle)

    private lateinit var sut: EditorViewModel

    companion object {
        private const val MAX_POINTS = 4
        private const val SAVED_ID = 7L
        private val A = GeoPoint(52.50, 13.40)
        private val B = GeoPoint(52.51, 13.41)
        private val C = GeoPoint(52.52, 13.42)
        private val D = GeoPoint(52.53, 13.43)
        private val E = GeoPoint(52.54, 13.44)
        private val ROUTE = Route(
            points = listOf(A, GeoPoint(52.505, 13.405), B),
            segmentSpeeds = listOf(10.0, 10.0),
            distanceMeters = 1_500.0,
            durationSeconds = 150.0,
        )
        private val SAVED = SimulationDefinition(
            id = SAVED_ID,
            name = "Commute",
            source = A,
            target = C,
            waypoints = listOf(B),
            travelMode = TravelMode.WALKING,
            speedMultiplier = SpeedMultiplier.X2,
            repeatMode = RepeatMode.LOOP,
        )

        private fun frame(phase: SimulationPhase = SimulationPhase.RUNNING) = SimulationFrame(
            position = B,
            speedMetersPerSecond = 10.0,
            bearingDegrees = 45.0,
            phase = phase,
            multiplier = SpeedMultiplier.X4,
        )
    }

    @BeforeEach
    fun setup() {
        every { routingRepositoryMock.maxPoints } returns MAX_POINTS
        coEvery { routingRepositoryMock.computeRoute(any(), any()) } returns Result.success(ROUTE)
        coEvery { simulationRepositoryMock.findById(SAVED_ID) } returns SAVED
        every { simulationServiceMock.state } returns sessionState
        every { simulationServiceMock.start(any()) } answers { sessionState.value = SimulationState.Preparing(firstArg()) }
        every { simulationServiceMock.stop() } answers { sessionState.value = SimulationState.Idle }
        coEvery { deviceLocationRepositoryMock.currentLocation() } returns Result.failure(DeviceLocationError.Unavailable())
        sut = createViewModel(simulationId = null)
    }

    private fun createViewModel(simulationId: Long?) = EditorViewModel(
        simulationId = simulationId,
        simulationRepository = simulationRepositoryMock,
        routingRepository = routingRepositoryMock,
        simulationService = simulationServiceMock,
        deviceLocationRepository = deviceLocationRepositoryMock,
        scope = scope,
    )

    private fun TestScope.collectState() {
        backgroundScope.launch { sut.uiState.collect {} }
    }

    private fun placePoints(vararg points: GeoPoint) {
        points.forEach { sut.onMapLongPress(it) }
    }

    // Map editor

    @Test
    fun `opening a saved simulation shows its markers and fits the camera to them`() = runTest(dispatcher) {
        // Prepare
        coEvery { deviceLocationRepositoryMock.currentLocation() } returns Result.success(D)
        sut = createViewModel(SAVED_ID)
        collectState()

        // Act
        val state = sut.uiState.value

        // Assert
        assertEquals(EditorLoadState.READY, state.loadState)
        assertFalse(state.isNewSimulation)
        assertEquals("Commute", state.name)
        assertEquals(
            listOf(
                MapMarker(RouteDraft.SOURCE_ID, A, MarkerType.SOURCE),
                MapMarker(RouteDraft.waypointId(0), B, MarkerType.WAYPOINT),
                MapMarker(RouteDraft.TARGET_ID, C, MarkerType.TARGET),
            ),
            state.mapState.markers,
        )
        assertEquals(CameraTarget.Fit(listOf(A, B, C)), state.mapState.cameraUpdate?.target)
        assertEquals(TravelMode.WALKING, state.travelMode)
        assertEquals(SpeedMultiplier.X2, state.speedMultiplier)
        assertEquals(RepeatMode.LOOP, state.repeatMode)
        assertFalse(state.hasUnsavedChanges)
    }

    @Test
    fun `opening a saved simulation fits the camera to the whole route once it is computed`() = runTest(dispatcher) {
        // Prepare
        sut = createViewModel(SAVED_ID)
        collectState()

        // Act
        advanceUntilIdle()

        // Assert
        assertEquals(CameraTarget.Fit(listOf(A, B, C) + ROUTE.points), sut.uiState.value.mapState.cameraUpdate?.target)
    }

    @Test
    fun `a route computed after editing the opened simulation does not move the camera`() = runTest(dispatcher) {
        // Prepare
        sut = createViewModel(SAVED_ID)
        collectState()
        val initialUpdate = sut.uiState.value.mapState.cameraUpdate

        // Act
        sut.onTravelModeChange(TravelMode.DRIVING)
        advanceUntilIdle()

        // Assert
        assertEquals(initialUpdate, sut.uiState.value.mapState.cameraUpdate)
    }

    @Test
    fun `a route computed after the user moved the map of the opened simulation does not move the camera`() = runTest(dispatcher) {
        // Prepare
        sut = createViewModel(SAVED_ID)
        collectState()
        val initialUpdate = sut.uiState.value.mapState.cameraUpdate

        // Act
        sut.onCameraMove()
        advanceUntilIdle()

        // Assert
        assertEquals(initialUpdate, sut.uiState.value.mapState.cameraUpdate)
    }

    @Test
    fun `a route computed after centering on the current location does not move the camera`() = runTest(dispatcher) {
        // Prepare
        coEvery { deviceLocationRepositoryMock.currentLocation() } returns Result.success(D)
        sut = createViewModel(SAVED_ID)
        collectState()

        // Act
        sut.onMyLocationClick()
        advanceUntilIdle()

        // Assert
        assertEquals(CameraTarget.Center(D, CURRENT_LOCATION_ZOOM), sut.uiState.value.mapState.cameraUpdate?.target)
    }

    @Test
    fun `the route overview fits the camera to the points and the computed route`() = runTest(dispatcher) {
        // Prepare
        collectState()
        placePoints(A, C)
        advanceUntilIdle()

        // Act
        sut.onRouteOverviewClick()

        // Assert
        assertEquals(CameraTarget.Fit(listOf(A, C) + ROUTE.points), sut.uiState.value.mapState.cameraUpdate?.target)
    }

    @Test
    fun `the route overview does nothing while no point is placed`() = runTest(dispatcher) {
        // Prepare
        collectState()
        val initialUpdate = sut.uiState.value.mapState.cameraUpdate

        // Act
        sut.onRouteOverviewClick()

        // Assert
        assertEquals(initialUpdate, sut.uiState.value.mapState.cameraUpdate)
    }

    @Test
    fun `opening a deleted simulation reports that it was not found`() = runTest(dispatcher) {
        // Prepare
        coEvery { simulationRepositoryMock.findById(SAVED_ID) } returns null
        sut = createViewModel(SAVED_ID)
        collectState()

        // Act
        val state = sut.uiState.value

        // Assert
        assertEquals(EditorLoadState.NOT_FOUND, state.loadState)
    }

    @Test
    fun `opening a simulation that cannot be read reports it and can be retried`() = runTest(dispatcher) {
        // Prepare
        coEvery { simulationRepositoryMock.findById(SAVED_ID) } throws IOException("disk") andThen SAVED
        sut = createViewModel(SAVED_ID)
        collectState()
        assertEquals(EditorLoadState.READ_FAILED, sut.uiState.value.loadState)

        // Act
        sut.onRetryLoadClick()

        // Assert
        assertEquals(EditorLoadState.READY, sut.uiState.value.loadState)
    }

    @Test
    fun `long-presses are ignored while the saved simulation is loading`() = runTest(dispatcher) {
        // Prepare
        coEvery { simulationRepositoryMock.findById(SAVED_ID) } coAnswers { kotlinx.coroutines.awaitCancellation() }
        sut = createViewModel(SAVED_ID)
        collectState()

        // Act
        sut.onMapLongPress(D)

        // Assert
        assertEquals(EditorLoadState.LOADING, sut.uiState.value.loadState)
        assertTrue(sut.uiState.value.mapState.markers.isEmpty())
    }

    // Placing points by long-press

    @Test
    fun `first long-press sets the source`() = runTest(dispatcher) {
        // Prepare
        collectState()

        // Act
        sut.onMapLongPress(A)

        // Assert
        assertEquals(listOf(MapMarker(RouteDraft.SOURCE_ID, A, MarkerType.SOURCE)), sut.uiState.value.mapState.markers)
        assertTrue(sut.uiState.value.hasSource)
    }

    @Test
    fun `second long-press sets the target`() = runTest(dispatcher) {
        // Prepare
        collectState()
        sut.onMapLongPress(A)

        // Act
        sut.onMapLongPress(B)

        // Assert
        assertEquals(
            listOf(MapMarker(RouteDraft.SOURCE_ID, A, MarkerType.SOURCE), MapMarker(RouteDraft.TARGET_ID, B, MarkerType.TARGET)),
            sut.uiState.value.mapState.markers,
        )
    }

    @Test
    fun `further long-presses append the previous target as the last waypoint`() = runTest(dispatcher) {
        // Prepare
        collectState()
        placePoints(A, B)

        // Act
        sut.onMapLongPress(C)

        // Assert
        assertEquals(
            listOf(
                MapMarker(RouteDraft.SOURCE_ID, A, MarkerType.SOURCE),
                MapMarker(RouteDraft.waypointId(0), B, MarkerType.WAYPOINT),
                MapMarker(RouteDraft.TARGET_ID, C, MarkerType.TARGET),
            ),
            sut.uiState.value.mapState.markers,
        )
    }

    @Test
    fun `a long-press beyond the point limit is ignored and the limit is stated`() = runTest(dispatcher) {
        // Prepare
        collectState()
        placePoints(A, B, C, D)

        // Act
        sut.onMapLongPress(E)

        // Assert
        val state = sut.uiState.value
        assertEquals(listOf(A, B, C, D), state.mapState.markers.map { it.position })
        assertEquals(EditorMessage.POINT_LIMIT, state.message)
        assertEquals(MAX_POINTS, state.maxPoints)
    }

    // Removing points

    @Test
    fun `removing a waypoint connects its neighbors and recomputes the route`() = runTest(dispatcher) {
        // Prepare
        collectState()
        placePoints(A, B, C)
        advanceUntilIdle()

        // Act
        sut.onMarkerClick(MapMarker(RouteDraft.waypointId(0), B, MarkerType.WAYPOINT))
        advanceUntilIdle()

        // Assert
        assertEquals(listOf(A, C), sut.uiState.value.mapState.markers.map { it.position })
        coVerify { routingRepositoryMock.computeRoute(listOf(A, C), TravelMode.DRIVING) }
    }

    @Test
    fun `removing the target with waypoints makes the last waypoint the target and recomputes`() = runTest(dispatcher) {
        // Prepare
        collectState()
        placePoints(A, B, C)
        advanceUntilIdle()

        // Act
        sut.onMarkerClick(MapMarker(RouteDraft.TARGET_ID, C, MarkerType.TARGET))
        advanceUntilIdle()

        // Assert
        assertEquals(
            listOf(MapMarker(RouteDraft.SOURCE_ID, A, MarkerType.SOURCE), MapMarker(RouteDraft.TARGET_ID, B, MarkerType.TARGET)),
            sut.uiState.value.mapState.markers,
        )
        coVerify { routingRepositoryMock.computeRoute(listOf(A, B), TravelMode.DRIVING) }
    }

    @Test
    fun `removing the only target leaves a static location without a route`() = runTest(dispatcher) {
        // Prepare
        collectState()
        placePoints(A, B)
        advanceUntilIdle()

        // Act
        sut.onMarkerClick(MapMarker(RouteDraft.TARGET_ID, B, MarkerType.TARGET))
        advanceUntilIdle()

        // Assert
        val state = sut.uiState.value
        assertTrue(state.isStaticLocation)
        assertEquals(EditorRouteState.None, state.route)
        assertNull(state.mapState.route)
    }

    @Test
    fun `removing the source makes the first waypoint the source`() = runTest(dispatcher) {
        // Prepare
        collectState()
        placePoints(A, B, C)

        // Act
        sut.onMarkerClick(MapMarker(RouteDraft.SOURCE_ID, A, MarkerType.SOURCE))

        // Assert
        assertEquals(
            listOf(MapMarker(RouteDraft.SOURCE_ID, B, MarkerType.SOURCE), MapMarker(RouteDraft.TARGET_ID, C, MarkerType.TARGET)),
            sut.uiState.value.mapState.markers,
        )
    }

    @Test
    fun `removing the source without waypoints makes the target the source`() = runTest(dispatcher) {
        // Prepare
        collectState()
        placePoints(A, B)

        // Act
        sut.onMarkerClick(MapMarker(RouteDraft.SOURCE_ID, A, MarkerType.SOURCE))

        // Assert
        assertEquals(listOf(MapMarker(RouteDraft.SOURCE_ID, B, MarkerType.SOURCE)), sut.uiState.value.mapState.markers)
        assertTrue(sut.uiState.value.isStaticLocation)
    }

    // Current device location

    @Test
    fun `a new simulation centers the map on the current location`() = runTest(dispatcher) {
        // Prepare
        coEvery { deviceLocationRepositoryMock.currentLocation() } returns Result.success(D)

        // Act
        sut = createViewModel(simulationId = null)
        collectState()

        // Assert
        val state = sut.uiState.value
        assertEquals(CameraTarget.Center(D, CURRENT_LOCATION_ZOOM), state.mapState.cameraUpdate?.target)
        assertNull(state.currentLocation)
        assertTrue(state.mapState.markers.isEmpty())
    }

    @Test
    fun `a new simulation keeps the map where the user moved it while the location was determined`() = runTest(dispatcher) {
        // Prepare
        val location = CompletableDeferred<Result<GeoPoint>>()
        coEvery { deviceLocationRepositoryMock.currentLocation() } coAnswers { location.await() }
        sut = createViewModel(simulationId = null)
        collectState()

        // Act
        sut.onCameraMove()
        location.complete(Result.success(D))

        // Assert
        assertNull(sut.uiState.value.mapState.cameraUpdate)
    }

    @Test
    fun `a new simulation keeps the map where it is if the current location is not available`() = runTest(dispatcher) {
        // Prepare
        collectState()

        // Act
        val state = sut.uiState.value

        // Assert
        assertNull(state.mapState.cameraUpdate)
        assertNull(state.message)
    }

    @Test
    fun `my location centers the map and the location can be used as the source`() = runTest(dispatcher) {
        // Prepare
        coEvery { deviceLocationRepositoryMock.currentLocation() } returns Result.success(D)
        collectState()
        placePoints(A, B)

        // Act
        sut.onMyLocationClick()
        val offered = sut.uiState.value
        sut.onUseCurrentLocationClick()

        // Assert
        assertEquals(D, offered.currentLocation)
        assertEquals(CameraTarget.Center(D, CURRENT_LOCATION_ZOOM), offered.mapState.cameraUpdate?.target)
        val state = sut.uiState.value
        assertNull(state.currentLocation)
        assertEquals(listOf(D, B), state.mapState.markers.map { it.position })
        assertEquals(MarkerType.SOURCE, state.mapState.markers.first().type)
    }

    @Test
    fun `using the current location sets the source of an empty draft`() = runTest(dispatcher) {
        // Prepare
        coEvery { deviceLocationRepositoryMock.currentLocation() } returns Result.success(D)
        collectState()
        sut.onMyLocationClick()

        // Act
        sut.onUseCurrentLocationClick()

        // Assert
        assertEquals(listOf(MapMarker(RouteDraft.SOURCE_ID, D, MarkerType.SOURCE)), sut.uiState.value.mapState.markers)
    }

    @Test
    fun `my location states why the location is not available`() = runTest(dispatcher) {
        // Prepare
        coEvery { deviceLocationRepositoryMock.currentLocation() } returns
            Result.failure(DeviceLocationError.PermissionMissing()) andThen
            Result.failure(DeviceLocationError.Unavailable())
        collectState()

        // Act
        sut.onMyLocationClick()
        val first = sut.uiState.value.message
        sut.onMessageShown()
        sut.onMyLocationClick()

        // Assert
        assertEquals(EditorMessage.LOCATION_PERMISSION_MISSING, first)
        assertEquals(EditorMessage.LOCATION_UNAVAILABLE, sut.uiState.value.message)
        assertFalse(sut.uiState.value.isLocating)
    }

    // Travel mode and route computation

    @Test
    fun `switching to walking recomputes the route for walking`() = runTest(dispatcher) {
        // Prepare
        collectState()
        placePoints(A, B)
        advanceUntilIdle()

        // Act
        sut.onTravelModeChange(TravelMode.WALKING)
        advanceUntilIdle()

        // Assert
        assertEquals(TravelMode.WALKING, sut.uiState.value.travelMode)
        coVerify { routingRepositoryMock.computeRoute(listOf(A, B), TravelMode.WALKING) }
    }

    @Test
    fun `with source and target the route is drawn and summarized`() = runTest(dispatcher) {
        // Prepare
        collectState()

        // Act
        placePoints(A, B)
        val loading = sut.uiState.value.route
        advanceUntilIdle()

        // Assert
        assertEquals(EditorRouteState.Loading, loading)
        val state = sut.uiState.value
        assertEquals(EditorRouteState.Ready(RouteSummary(distanceMeters = 1_500.0, durationSeconds = 150.0)), state.route)
        assertEquals(MapPolyline(ROUTE.points), state.mapState.route)
    }

    @Test
    fun `with only the source no route is computed and the draft is a static location`() = runTest(dispatcher) {
        // Prepare
        collectState()

        // Act
        sut.onMapLongPress(A)
        advanceUntilIdle()

        // Assert
        val state = sut.uiState.value
        assertTrue(state.isStaticLocation)
        assertEquals(EditorRouteState.None, state.route)
        coVerify(exactly = 0) { routingRepositoryMock.computeRoute(any(), any()) }
    }

    @Test
    fun `route computation is debounced`() = runTest(dispatcher) {
        // Prepare
        collectState()
        placePoints(A, B)
        advanceTimeBy((ROUTE_DEBOUNCE_MILLIS - 1).milliseconds)

        // Act
        sut.onMapLongPress(C)
        advanceUntilIdle()

        // Assert
        coVerify(exactly = 0) { routingRepositoryMock.computeRoute(listOf(A, B), any()) }
        coVerify(exactly = 1) { routingRepositoryMock.computeRoute(listOf(A, B, C), TravelMode.DRIVING) }
    }

    // Routing errors

    @Test
    fun `no route keeps the points and states that no route exists`() = runTest(dispatcher) {
        // Prepare
        coEvery { routingRepositoryMock.computeRoute(any(), any()) } returns Result.failure(RoutingError.NoRoute())
        collectState()

        // Act
        placePoints(A, B)
        advanceUntilIdle()

        // Assert
        val state = sut.uiState.value
        assertEquals(EditorRouteState.Failed(EditorRouteError.NO_ROUTE), state.route)
        assertEquals(listOf(A, B), state.mapState.markers.map { it.position })
        assertNull(state.mapState.route)
    }

    @Test
    fun `a rejected token states that the token is invalid and offers the token settings`() = runTest(dispatcher) {
        // Prepare
        coEvery { routingRepositoryMock.computeRoute(any(), any()) } returns Result.failure(RoutingError.Unauthorized())
        collectState()

        // Act
        placePoints(A, B)
        advanceUntilIdle()

        // Assert
        val route = sut.uiState.value.route
        assertEquals(EditorRouteState.Failed(EditorRouteError.UNAUTHORIZED), route)
        assertTrue((route as EditorRouteState.Failed).error.offersTokenSettings)
    }

    @Test
    fun `network and provider errors are distinguished and can be retried`() = runTest(dispatcher) {
        // Prepare
        coEvery { routingRepositoryMock.computeRoute(any(), any()) } returnsMany listOf(
            Result.failure(RoutingError.Network(IOException("offline"))),
            Result.failure(RoutingError.Provider("boom")),
            Result.success(ROUTE),
        )
        collectState()
        placePoints(A, B)
        advanceUntilIdle()
        val network = sut.uiState.value.route

        // Act
        sut.onRetryRouteClick()
        advanceUntilIdle()
        val provider = sut.uiState.value.route
        sut.onRetryRouteClick()
        advanceUntilIdle()

        // Assert
        assertEquals(EditorRouteState.Failed(EditorRouteError.NETWORK), network)
        assertEquals(EditorRouteState.Failed(EditorRouteError.PROVIDER), provider)
        assertFalse(EditorRouteError.NETWORK.offersTokenSettings)
        assertInstanceOf(EditorRouteState.Ready::class.java, sut.uiState.value.route)
    }

    // Playback settings

    @Test
    fun `back-and-forth and the multiplier are used when starting from the editor`() = runTest(dispatcher) {
        // Prepare
        collectState()
        placePoints(A, B)

        // Act
        sut.onRepeatModeChange(RepeatMode.BACK_AND_FORTH)
        sut.onFasterMultiplierClick()
        sut.onFasterMultiplierClick()
        sut.onSlowerMultiplierClick()
        sut.onStartClick()

        // Assert
        verify {
            simulationServiceMock.start(
                SimulationDefinition(
                    source = A,
                    target = B,
                    repeatMode = RepeatMode.BACK_AND_FORTH,
                    speedMultiplier = SpeedMultiplier.DEFAULT.faster(),
                ),
            )
        }
    }

    @Test
    fun `back-and-forth is saved with the simulation`() = runTest(dispatcher) {
        // Prepare
        coEvery { simulationRepositoryMock.save(any()) } answers { Result.success(firstArg<SimulationDefinition>().copy(id = 1)) }
        collectState()
        placePoints(A, B)
        sut.onRepeatModeChange(RepeatMode.BACK_AND_FORTH)
        sut.onSaveClick()
        sut.onSaveInputChange("Trip")

        // Act
        sut.onConfirmSave()

        // Assert
        coVerify {
            simulationRepositoryMock.save(SimulationDefinition(name = "Trip", source = A, target = B, repeatMode = RepeatMode.BACK_AND_FORTH))
        }
    }

    @Test
    fun `a static location reports that the playback controls do not apply`() = runTest(dispatcher) {
        // Prepare
        collectState()

        // Act
        sut.onMapLongPress(A)

        // Assert
        assertTrue(sut.uiState.value.isStaticLocation)
    }

    // Saving and unsaved changes

    @Test
    fun `saving a new simulation stores it and clears the unsaved changes`() = runTest(dispatcher) {
        // Prepare
        coEvery { simulationRepositoryMock.save(any()) } answers {
            Result.success(firstArg<SimulationDefinition>().copy(id = 1, name = "Trip"))
        }
        collectState()
        placePoints(A, B)
        assertTrue(sut.uiState.value.hasUnsavedChanges)
        sut.onSaveClick()
        sut.onSaveInputChange(" Trip ")

        // Act
        sut.onConfirmSave()

        // Assert
        val state = sut.uiState.value
        assertNull(state.dialog)
        assertEquals("Trip", state.name)
        assertEquals(EditorMessage.SAVED, state.message)
        assertFalse(state.hasUnsavedChanges)
        assertFalse(state.isClosed)
    }

    @Test
    fun `saving an edited simulation saves it under its name without asking`() = runTest(dispatcher) {
        // Prepare
        coEvery { simulationRepositoryMock.save(any()) } answers { Result.success(firstArg()) }
        sut = createViewModel(SAVED_ID)
        collectState()
        sut.onMapLongPress(D)

        // Act
        sut.onSaveClick()

        // Assert
        val state = sut.uiState.value
        assertNull(state.dialog)
        coVerify { simulationRepositoryMock.save(SAVED.copy(waypoints = listOf(B, C), target = D)) }
        assertEquals(EditorMessage.SAVED, state.message)
        assertFalse(state.hasUnsavedChanges)
        assertFalse(state.isSaving)
        assertFalse(state.isClosed)
    }

    @Test
    fun `a new simulation is saved under its name without asking once it was named`() = runTest(dispatcher) {
        // Prepare
        coEvery { simulationRepositoryMock.save(any()) } answers {
            Result.success(firstArg<SimulationDefinition>().copy(id = 1, name = "Trip"))
        }
        collectState()
        sut.onMapLongPress(A)
        sut.onSaveClick()
        sut.onSaveInputChange("Trip")
        sut.onConfirmSave()
        sut.onMapLongPress(B)

        // Act
        sut.onSaveClick()

        // Assert
        assertNull(sut.uiState.value.dialog)
        coVerify { simulationRepositoryMock.save(SimulationDefinition(id = 1, name = "Trip", source = A, target = B)) }
    }

    @Test
    fun `a failed save under the name states it without the save dialog`() = runTest(dispatcher) {
        // Prepare
        coEvery { simulationRepositoryMock.save(any()) } returns Result.failure(IOException("disk"))
        sut = createViewModel(SAVED_ID)
        collectState()
        sut.onMapLongPress(D)

        // Act
        sut.onSaveClick()

        // Assert
        val state = sut.uiState.value
        assertNull(state.dialog)
        assertEquals(EditorMessage.SAVE_FAILED, state.message)
        assertTrue(state.hasUnsavedChanges)
        assertFalse(state.isSaving)
    }

    @Test
    fun `saving shows why the name was rejected`() = runTest(dispatcher) {
        // Prepare
        coEvery { simulationRepositoryMock.save(any()) } returnsMany listOf(
            Result.failure(SimulationError.BlankName()),
            Result.failure(SimulationError.DuplicateName("Trip")),
            Result.failure(IOException("disk")),
        )
        collectState()
        sut.onMapLongPress(A)
        sut.onSaveClick()
        val errors = mutableListOf<EditorSaveError?>()

        // Act
        repeat(3) {
            sut.onConfirmSave()
            errors += (sut.uiState.value.dialog as EditorDialog.Save).error
        }

        // Assert
        assertEquals(listOf(EditorSaveError.BLANK, EditorSaveError.DUPLICATE, EditorSaveError.STORAGE), errors)
        assertTrue(sut.uiState.value.hasUnsavedChanges)
    }

    @Test
    fun `saving a simulation that was deleted meanwhile saves it as a new one on the next attempt`() = runTest(dispatcher) {
        // Prepare
        coEvery { simulationRepositoryMock.save(any()) } returns Result.failure(SimulationError.NotFound(SAVED_ID)) andThen
            Result.success(SAVED.copy(id = 8))
        sut = createViewModel(SAVED_ID)
        collectState()

        // Act
        sut.onSaveClick()
        val dialog = sut.uiState.value.dialog as EditorDialog.Save
        sut.onConfirmSave()

        // Assert
        assertEquals(EditorDialog.Save(input = "Commute", error = EditorSaveError.NOT_FOUND), dialog)
        coVerify { simulationRepositoryMock.save(SAVED.copy(id = null)) }
    }

    @Test
    fun `leaving with unsaved changes asks whether to save or discard them`() = runTest(dispatcher) {
        // Prepare
        collectState()
        sut.onMapLongPress(A)

        // Act
        sut.onBackClick()

        // Assert
        assertEquals(EditorDialog.Leave(canSave = true), sut.uiState.value.dialog)
        assertFalse(sut.uiState.value.isClosed)
    }

    @Test
    fun `leaving without changes closes the editor`() = runTest(dispatcher) {
        // Prepare
        collectState()

        // Act
        sut.onBackClick()

        // Assert
        assertNull(sut.uiState.value.dialog)
        assertTrue(sut.uiState.value.isClosed)
    }

    @Test
    fun `discarding the unsaved changes closes the editor`() = runTest(dispatcher) {
        // Prepare
        collectState()
        sut.onMapLongPress(A)
        sut.onBackClick()

        // Act
        sut.onLeaveDiscardClick()

        // Assert
        assertTrue(sut.uiState.value.isClosed)
        coVerify(exactly = 0) { simulationRepositoryMock.save(any()) }
    }

    @Test
    fun `saving from the leave dialog closes the editor once saved`() = runTest(dispatcher) {
        // Prepare
        coEvery { simulationRepositoryMock.save(any()) } answers { Result.success(firstArg<SimulationDefinition>().copy(id = 1)) }
        collectState()
        sut.onMapLongPress(A)
        sut.onBackClick()

        // Act
        sut.onLeaveSaveClick()
        sut.onSaveInputChange("Home")
        sut.onConfirmSave()

        // Assert
        assertTrue(sut.uiState.value.isClosed)
    }

    @Test
    fun `saving a saved simulation from the leave dialog closes the editor without asking for the name`() = runTest(dispatcher) {
        // Prepare
        coEvery { simulationRepositoryMock.save(any()) } answers { Result.success(firstArg()) }
        sut = createViewModel(SAVED_ID)
        collectState()
        sut.onMapLongPress(D)
        sut.onBackClick()

        // Act
        sut.onLeaveSaveClick()

        // Assert
        assertNull(sut.uiState.value.dialog)
        assertTrue(sut.uiState.value.isClosed)
        coVerify { simulationRepositoryMock.save(SAVED.copy(waypoints = listOf(B, C), target = D)) }
    }

    @Test
    fun `saving from the leave dialog keeps the editor open for edits made while saving`() = runTest(dispatcher) {
        // Prepare
        val saveResult = CompletableDeferred<Result<SimulationDefinition>>()
        coEvery { simulationRepositoryMock.save(any()) } coAnswers { saveResult.await() }
        sut = createViewModel(SAVED_ID)
        collectState()
        sut.onMapLongPress(D)
        sut.onBackClick()
        sut.onLeaveSaveClick()

        // Act
        sut.onMarkerClick(MapMarker(RouteDraft.waypointId(0), B, MarkerType.WAYPOINT))
        saveResult.complete(Result.success(SAVED.copy(waypoints = listOf(B, C), target = D)))

        // Assert
        val state = sut.uiState.value
        assertFalse(state.isClosed)
        assertTrue(state.hasUnsavedChanges)
        assertTrue(state.mapState.markers.none { it.position == B })
    }

    @Test
    fun `removing every point of a saved simulation is an unsaved change that cannot be saved`() = runTest(dispatcher) {
        // Prepare
        coEvery { simulationRepositoryMock.findById(SAVED_ID) } returns SimulationDefinition(id = SAVED_ID, name = "Home", source = A)
        sut = createViewModel(SAVED_ID)
        collectState()
        sut.onMarkerClick(MapMarker(RouteDraft.SOURCE_ID, A, MarkerType.SOURCE))

        // Act
        sut.onBackClick()
        sut.onLeaveSaveClick()

        // Assert
        assertEquals(EditorDialog.Leave(canSave = false), sut.uiState.value.dialog)
    }

    // Start and control from the editor

    @Test
    fun `starting a static location mocks the source`() = runTest(dispatcher) {
        // Prepare
        collectState()
        sut.onMapLongPress(A)

        // Act
        sut.onStartClick()

        // Assert
        verify { simulationServiceMock.start(SimulationDefinition(source = A)) }
        assertEquals(EditorRunState(true, null, SpeedMultiplier.DEFAULT, isStaticLocation = true), sut.uiState.value.run)
    }

    @Test
    fun `starting an unsaved simulation uses the editor's current values`() = runTest(dispatcher) {
        // Prepare
        sut = createViewModel(SAVED_ID)
        collectState()
        sut.onTravelModeChange(TravelMode.DRIVING)

        // Act
        sut.onStartClick()

        // Assert
        verify { simulationServiceMock.start(SAVED.copy(id = null, name = null, travelMode = TravelMode.DRIVING)) }
    }

    @Test
    fun `starting an unchanged saved simulation starts it as the saved simulation`() = runTest(dispatcher) {
        // Prepare
        sut = createViewModel(SAVED_ID)
        collectState()

        // Act
        sut.onStartClick()

        // Assert
        verify { simulationServiceMock.start(SAVED) }
    }

    @Test
    fun `a failed start states why`() = runTest(dispatcher) {
        // Prepare
        collectState()
        placePoints(A, B)
        sut.onStartClick()

        // Act
        sessionState.value = SimulationState.Failed(
            SimulationDefinition(source = A, target = B),
            SimulationFailure.RoutingFailed(RoutingError.Unauthorized()),
        )

        // Assert
        assertEquals(EditorMessage.START_UNAUTHORIZED, sut.uiState.value.message)
        assertNull(sut.uiState.value.run)
    }

    @Test
    fun `the running simulation of the editor shows its simulated position and controls`() = runTest(dispatcher) {
        // Prepare
        every { simulationServiceMock.pause() } returns SimulationCommandResult.SUCCESS
        every { simulationServiceMock.faster() } returns SimulationCommandResult.SUCCESS
        collectState()
        placePoints(A, B)
        sut.onStartClick()

        // Act
        sessionState.value = SimulationState.Active(SimulationDefinition(source = A, target = B), frame())
        sut.onPauseClick()
        sut.onRunFasterClick()

        // Assert
        val state = sut.uiState.value
        assertEquals(SimulatedPosition(B, 45.0), state.mapState.simulatedPosition)
        assertEquals(EditorRunState(false, SimulationPhase.RUNNING, SpeedMultiplier.X4, isStaticLocation = false), state.run)
        verify { simulationServiceMock.pause() }
        verify { simulationServiceMock.faster() }
    }

    @Test
    fun `a saved simulation started elsewhere is shown while it runs`() = runTest(dispatcher) {
        // Prepare
        sessionState.value = SimulationState.Active(SAVED, frame(SimulationPhase.PAUSED))
        sut = createViewModel(SAVED_ID)
        collectState()

        // Act
        val state = sut.uiState.value

        // Assert
        assertEquals(SimulatedPosition(B, 45.0), state.mapState.simulatedPosition)
        assertEquals(SimulationPhase.PAUSED, state.run?.phase)
    }

    @Test
    fun `another running simulation is not shown`() = runTest(dispatcher) {
        // Prepare
        sessionState.value = SimulationState.Active(SimulationDefinition(id = 99, name = "Other", source = E), frame())
        collectState()

        // Act
        val state = sut.uiState.value

        // Assert
        assertNull(state.run)
        assertNull(state.mapState.simulatedPosition)
    }

    @Test
    fun `stop ends the running simulation`() = runTest(dispatcher) {
        // Prepare
        collectState()
        sut.onMapLongPress(A)
        sut.onStartClick()

        // Act
        sut.onStopClick()

        // Assert
        verify { simulationServiceMock.stop() }
        assertNull(sut.uiState.value.run)
    }

    @Test
    fun `the route cannot be changed while the editor's simulation runs`() = runTest(dispatcher) {
        // Prepare
        sessionState.value = SimulationState.Active(SAVED, frame())
        sut = createViewModel(SAVED_ID)
        collectState()
        val markers = sut.uiState.value.mapState.markers

        // Act
        sut.onMapLongPress(D)
        val longPressMessage = sut.uiState.value.message
        sut.onMessageShown()
        sut.onMarkerClick(markers.first())
        val markerMessage = sut.uiState.value.message
        sut.onTravelModeChange(TravelMode.DRIVING)

        // Assert
        val state = sut.uiState.value
        assertEquals(EditorMessage.ROUTE_LOCKED, longPressMessage)
        assertEquals(EditorMessage.ROUTE_LOCKED, markerMessage)
        assertEquals(markers, state.mapState.markers)
        assertEquals(TravelMode.WALKING, state.travelMode)
        assertFalse(state.hasUnsavedChanges)
    }

    @Test
    fun `my location while the simulation runs centers the map without offering the location`() = runTest(dispatcher) {
        // Prepare
        coEvery { deviceLocationRepositoryMock.currentLocation() } returns Result.success(D)
        sessionState.value = SimulationState.Active(SAVED, frame())
        sut = createViewModel(SAVED_ID)
        collectState()

        // Act
        sut.onMyLocationClick()

        // Assert
        val state = sut.uiState.value
        assertEquals(CameraTarget.Center(D, CURRENT_LOCATION_ZOOM), state.mapState.cameraUpdate?.target)
        assertNull(state.currentLocation)
    }

    @Test
    fun `the route can be changed again once the simulation stopped`() = runTest(dispatcher) {
        // Prepare
        sessionState.value = SimulationState.Active(SAVED, frame())
        sut = createViewModel(SAVED_ID)
        collectState()
        sut.onStopClick()

        // Act
        sut.onMapLongPress(D)

        // Assert
        assertEquals(listOf(A, B, C, D), sut.uiState.value.mapState.markers.map { it.position })
    }
}
