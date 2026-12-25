package de.mohit.locmock.data.simulations.repositories

import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.data.simulations.datasources.SimulationLocalDataSource
import de.mohit.locmock.data.simulations.datasources.local.SimulationEntity
import de.mohit.locmock.data.simulations.datasources.local.SimulationWithWaypoints
import de.mohit.locmock.data.simulations.datasources.local.WaypointEntity
import de.mohit.locmock.data.simulations.models.RepeatMode
import de.mohit.locmock.data.simulations.models.SimulationDefinition
import de.mohit.locmock.data.simulations.models.SimulationError
import de.mohit.locmock.data.simulations.models.SpeedMultiplier
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.NullSource
import org.junit.jupiter.params.provider.ValueSource
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

class SimulationRepositoryTest {

    private val clock = Clock.fixed(Instant.ofEpochMilli(NOW), ZoneOffset.UTC)

    private val localDataSourceMock = mockk<SimulationLocalDataSource>()

    private lateinit var sut: SimulationRepository

    companion object {
        private const val NOW = 1_000_000L
        private const val CREATED_AT = 500L

        private val SOURCE = GeoPoint(52.52, 13.405)
        private val WAYPOINT_1 = GeoPoint(52.53, 13.41)
        private val WAYPOINT_2 = GeoPoint(52.54, 13.42)
        private val TARGET = GeoPoint(52.55, 13.43)
    }

    @BeforeEach
    fun setup() {
        sut = SimulationRepository(localDataSourceMock, clock)
    }

    @Test
    suspend fun `save inserts a new simulation with the trimmed name and returns its id`() {
        // Prepare
        val definition = SimulationDefinition(name = "  Commute ", source = SOURCE, target = TARGET)
        val entity = slot<SimulationEntity>()
        coEvery { localDataSourceMock.findIdByNormalizedName("commute") } returns null
        coEvery { localDataSourceMock.insert(capture(entity), emptyList()) } returns 7L

        // Act
        val result = sut.save(definition)

        // Assert
        assertEquals(definition.copy(id = 7L, name = "Commute"), result.getOrThrow())
        assertEquals("Commute", entity.captured.name)
        assertEquals("commute", entity.captured.normalizedName)
        assertEquals(NOW, entity.captured.createdAt)
        assertEquals(NOW, entity.captured.modifiedAt)
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = ["", "   ", "\t\n"])
    suspend fun `save rejects a blank name`(name: String?) {
        // Prepare
        val definition = SimulationDefinition(name = name, source = SOURCE)

        // Act
        val result = sut.save(definition)

        // Assert
        assertInstanceOf(SimulationError.BlankName::class.java, result.exceptionOrNull())
        coVerify(exactly = 0) { localDataSourceMock.insert(any(), any()) }
    }

    @ParameterizedTest
    @ValueSource(strings = ["commute", "COMMUTE", "  Commute  ", "cOmMuTe\t"])
    suspend fun `save rejects a name used by another simulation ignoring case and whitespace`(name: String) {
        // Prepare
        val definition = SimulationDefinition(name = name, source = SOURCE)
        coEvery { localDataSourceMock.findIdByNormalizedName("commute") } returns 3L

        // Act
        val result = sut.save(definition)

        // Assert
        assertInstanceOf(SimulationError.DuplicateName::class.java, result.exceptionOrNull())
        coVerify(exactly = 0) { localDataSourceMock.insert(any(), any()) }
    }

    @ParameterizedTest
    @CsvSource(
        "οδος, ΟΔΟΣ",
        "οδος, οδοσ",
        "Σ, ς",
        "ς, σ",
        "Straße, STRASSE",
        "Café, Cafe\u0301",
    )
    suspend fun `save rejects a name that differs from a saved name only in Unicode case or composition`(
        savedName: String,
        otherName: String,
    ) {
        // Prepare
        val entity = slot<SimulationEntity>()
        coEvery { localDataSourceMock.findIdByNormalizedName(any()) } returns null
        coEvery { localDataSourceMock.insert(capture(entity), any()) } returns 3L
        sut.save(SimulationDefinition(name = savedName, source = SOURCE)).getOrThrow()
        coEvery { localDataSourceMock.findIdByNormalizedName(entity.captured.normalizedName) } returns 3L

        // Act
        val result = sut.save(SimulationDefinition(name = otherName, source = SOURCE))

        // Assert
        assertInstanceOf(SimulationError.DuplicateName::class.java, result.exceptionOrNull())
        coVerify(exactly = 1) { localDataSourceMock.insert(any(), any()) }
    }

    @Test
    suspend fun `findByName uses the same key as save for Unicode case variants`() {
        // Prepare
        val entity = slot<SimulationEntity>()
        val lookupKey = slot<String>()
        coEvery { localDataSourceMock.findIdByNormalizedName(any()) } returns null
        coEvery { localDataSourceMock.insert(capture(entity), any()) } returns 3L
        coEvery { localDataSourceMock.findByNormalizedName(capture(lookupKey)) } returns null
        sut.save(SimulationDefinition(name = "ς", source = SOURCE)).getOrThrow()

        // Act
        sut.findByName("Σ")

        // Assert
        assertEquals(entity.captured.normalizedName, lookupKey.captured)
    }

    @Test
    suspend fun `save updates an existing simulation that keeps its own name`() {
        // Prepare
        val definition = SimulationDefinition(id = 3L, name = "Commute", source = SOURCE)
        val entity = slot<SimulationEntity>()
        coEvery { localDataSourceMock.findIdByNormalizedName("commute") } returns 3L
        coEvery { localDataSourceMock.findById(3L) } returns stored(id = 3L, name = "Commute")
        coEvery { localDataSourceMock.update(capture(entity), emptyList()) } returns true

        // Act
        val result = sut.save(definition)

        // Assert
        assertEquals(definition, result.getOrThrow())
        assertEquals(CREATED_AT, entity.captured.createdAt)
        assertEquals(NOW, entity.captured.modifiedAt)
    }

    @Test
    suspend fun `save fails with NotFound when updating an unknown simulation`() {
        // Prepare
        val definition = SimulationDefinition(id = 9L, name = "Commute", source = SOURCE)
        coEvery { localDataSourceMock.findIdByNormalizedName("commute") } returns null
        coEvery { localDataSourceMock.findById(9L) } returns null

        // Act
        val result = sut.save(definition)

        // Assert
        assertInstanceOf(SimulationError.NotFound::class.java, result.exceptionOrNull())
    }

    @Test
    suspend fun `save returns DuplicateName when the data source detects a name conflict`() {
        // Prepare
        val definition = SimulationDefinition(name = "Commute", source = SOURCE)
        coEvery { localDataSourceMock.findIdByNormalizedName("commute") } returns null
        coEvery { localDataSourceMock.insert(any(), any()) } throws SimulationError.DuplicateName("Commute")

        // Act
        val result = sut.save(definition)

        // Assert
        assertInstanceOf(SimulationError.DuplicateName::class.java, result.exceptionOrNull())
    }

    @Test
    suspend fun `a saved static location is restored without a target`() {
        // Prepare
        val definition = SimulationDefinition(name = "Office", source = SOURCE)
        val entity = slot<SimulationEntity>()
        val waypoints = slot<List<WaypointEntity>>()
        coEvery { localDataSourceMock.findIdByNormalizedName("office") } returns null
        coEvery { localDataSourceMock.insert(capture(entity), capture(waypoints)) } returns 4L
        val savedId = sut.save(definition).getOrThrow().id!!
        coEvery { localDataSourceMock.findById(savedId) } returns
            SimulationWithWaypoints(entity.captured.copy(id = savedId), waypoints.captured)

        // Act
        val result = sut.findById(savedId)

        // Assert
        assertEquals(definition.copy(id = 4L), result)
        assertNull(result?.target)
        assertNull(entity.captured.targetLatitude)
        assertNull(entity.captured.targetLongitude)
    }

    @Test
    suspend fun `a saved route is restored with all values and waypoints in order`() {
        // Prepare
        val definition = SimulationDefinition(
            name = "Tour",
            source = SOURCE,
            target = TARGET,
            waypoints = listOf(WAYPOINT_1, WAYPOINT_2),
            travelMode = TravelMode.WALKING,
            speedMultiplier = SpeedMultiplier.X4,
            repeatMode = RepeatMode.BACK_AND_FORTH,
        )
        val entity = slot<SimulationEntity>()
        val waypoints = slot<List<WaypointEntity>>()
        coEvery { localDataSourceMock.findIdByNormalizedName("tour") } returns null
        coEvery { localDataSourceMock.insert(capture(entity), capture(waypoints)) } returns 5L
        sut.save(definition).getOrThrow()
        coEvery { localDataSourceMock.findById(5L) } returns
            SimulationWithWaypoints(entity.captured.copy(id = 5L), waypoints.captured.reversed())

        // Act
        val result = sut.findById(5L)

        // Assert
        assertEquals(definition.copy(id = 5L), result)
    }

    @Test
    suspend fun `findByName looks up the normalized name`() {
        // Prepare
        coEvery { localDataSourceMock.findByNormalizedName("commute") } returns stored(id = 3L, name = "Commute")

        // Act
        val result = sut.findByName("  COMMUTE ")

        // Assert
        assertEquals(3L, result?.id)
    }

    @Test
    suspend fun `findByName returns null for a blank name`() {
        // Prepare
        // Act
        val result = sut.findByName("  ")

        // Assert
        assertNull(result)
        coVerify(exactly = 0) { localDataSourceMock.findByNormalizedName(any()) }
    }

    @Test
    suspend fun `observeSimulations keeps the order of the data source`() {
        // Prepare
        every { localDataSourceMock.observeAll() } returns flowOf(
            listOf(stored(id = 2L, name = "Newer"), stored(id = 1L, name = "Older")),
        )

        // Act
        val result = sut.observeSimulations().first()

        // Assert
        assertEquals(listOf("Newer", "Older"), result.map { it.name })
    }

    @Test
    suspend fun `rename stores the trimmed name`() {
        // Prepare
        coEvery { localDataSourceMock.findIdByNormalizedName("work") } returns null
        coEvery { localDataSourceMock.rename(3L, "Work", "work", NOW) } returns true

        // Act
        val result = sut.rename(3L, " Work ")

        // Assert
        assertEquals(Unit, result.getOrThrow())
    }

    @Test
    suspend fun `rename allows changing the letter case of the own name`() {
        // Prepare
        coEvery { localDataSourceMock.findIdByNormalizedName("commute") } returns 3L
        coEvery { localDataSourceMock.rename(3L, "COMMUTE", "commute", NOW) } returns true

        // Act
        val result = sut.rename(3L, "COMMUTE")

        // Assert
        assertEquals(Unit, result.getOrThrow())
    }

    @Test
    suspend fun `rename rejects a name used by another simulation ignoring case and whitespace`() {
        // Prepare
        coEvery { localDataSourceMock.findIdByNormalizedName("commute") } returns 8L

        // Act
        val result = sut.rename(3L, " Commute ")

        // Assert
        assertInstanceOf(SimulationError.DuplicateName::class.java, result.exceptionOrNull())
        coVerify(exactly = 0) { localDataSourceMock.rename(any(), any(), any(), any()) }
    }

    @Test
    suspend fun `rename rejects a blank name`() {
        // Prepare
        // Act
        val result = sut.rename(3L, " ")

        // Assert
        assertInstanceOf(SimulationError.BlankName::class.java, result.exceptionOrNull())
    }

    @Test
    suspend fun `rename fails with NotFound for an unknown simulation`() {
        // Prepare
        coEvery { localDataSourceMock.findIdByNormalizedName("work") } returns null
        coEvery { localDataSourceMock.rename(9L, "Work", "work", NOW) } returns false

        // Act
        val result = sut.rename(9L, "Work")

        // Assert
        assertInstanceOf(SimulationError.NotFound::class.java, result.exceptionOrNull())
    }

    @Test
    suspend fun `duplicate saves a copy named after the original`() {
        // Prepare
        val entity = slot<SimulationEntity>()
        coEvery { localDataSourceMock.findById(3L) } returns stored(id = 3L, name = "Commute")
        coEvery { localDataSourceMock.findIdByNormalizedName("commute (copy)") } returns null
        coEvery { localDataSourceMock.insert(capture(entity), emptyList()) } returns 4L

        // Act
        val result = sut.duplicate(3L)

        // Assert
        assertEquals(4L, result.getOrThrow().id)
        assertEquals("Commute (Copy)", result.getOrThrow().name)
        assertEquals("Commute (Copy)", entity.captured.name)
    }

    @Test
    suspend fun `duplicate numbers the copy when the copy name is taken`() {
        // Prepare
        coEvery { localDataSourceMock.findById(3L) } returns stored(id = 3L, name = "Commute")
        coEvery { localDataSourceMock.findIdByNormalizedName("commute (copy)") } returns 4L
        coEvery { localDataSourceMock.findIdByNormalizedName("commute (copy 2)") } returns 5L
        coEvery { localDataSourceMock.findIdByNormalizedName("commute (copy 3)") } returns null
        coEvery { localDataSourceMock.insert(any(), any()) } returns 6L

        // Act
        val result = sut.duplicate(3L)

        // Assert
        assertEquals("Commute (Copy 3)", result.getOrThrow().name)
    }

    @Test
    suspend fun `duplicate chooses another name when the copy name is taken concurrently`() {
        // Prepare
        coEvery { localDataSourceMock.findById(3L) } returns stored(id = 3L, name = "Commute")
        coEvery { localDataSourceMock.findIdByNormalizedName("commute (copy)") } returnsMany listOf(null, null, 4L)
        coEvery { localDataSourceMock.findIdByNormalizedName("commute (copy 2)") } returns null
        coEvery { localDataSourceMock.insert(match { it.name == "Commute (Copy)" }, any()) } throws
            SimulationError.DuplicateName("Commute (Copy)")
        coEvery { localDataSourceMock.insert(match { it.name == "Commute (Copy 2)" }, any()) } returns 6L

        // Act
        val result = sut.duplicate(3L)

        // Assert
        assertEquals("Commute (Copy 2)", result.getOrThrow().name)
        assertEquals(6L, result.getOrThrow().id)
    }

    @Test
    suspend fun `duplicate gives up after repeatedly losing the race for the copy name`() {
        // Prepare
        coEvery { localDataSourceMock.findById(3L) } returns stored(id = 3L, name = "Commute")
        coEvery { localDataSourceMock.findIdByNormalizedName(any()) } returns null
        coEvery { localDataSourceMock.insert(any(), any()) } throws SimulationError.DuplicateName("Commute (Copy)")

        // Act
        val result = sut.duplicate(3L)

        // Assert
        assertInstanceOf(SimulationError.DuplicateName::class.java, result.exceptionOrNull())
        coVerify(exactly = 3) { localDataSourceMock.insert(any(), any()) }
    }

    @Test
    suspend fun `duplicate fails with NotFound for an unknown simulation`() {
        // Prepare
        coEvery { localDataSourceMock.findById(9L) } returns null

        // Act
        val result = sut.duplicate(9L)

        // Assert
        assertInstanceOf(SimulationError.NotFound::class.java, result.exceptionOrNull())
    }

    @Test
    suspend fun `delete removes the simulation`() {
        // Prepare
        coEvery { localDataSourceMock.delete(3L) } returns true

        // Act
        val result = sut.delete(3L)

        // Assert
        assertEquals(Unit, result.getOrThrow())
        coVerify { localDataSourceMock.delete(3L) }
    }

    @Test
    suspend fun `delete fails with NotFound for an unknown simulation`() {
        // Prepare
        coEvery { localDataSourceMock.delete(9L) } returns false

        // Act
        val result = sut.delete(9L)

        // Assert
        assertInstanceOf(SimulationError.NotFound::class.java, result.exceptionOrNull())
    }

    @Test
    suspend fun `storage errors are returned as failures`() {
        // Prepare
        val error = IllegalStateException("disk full")
        coEvery { localDataSourceMock.delete(3L) } throws error

        // Act
        val result = sut.delete(3L)

        // Assert
        assertEquals(error, result.exceptionOrNull())
    }

    private fun stored(id: Long, name: String) = SimulationWithWaypoints(
        simulation = SimulationEntity(
            id = id,
            name = name,
            normalizedName = name.lowercase(),
            sourceLatitude = SOURCE.latitude,
            sourceLongitude = SOURCE.longitude,
            targetLatitude = null,
            targetLongitude = null,
            travelMode = TravelMode.DRIVING.name,
            speedMultiplier = SpeedMultiplier.X1.factor,
            repeatMode = RepeatMode.NONE.name,
            createdAt = CREATED_AT,
            modifiedAt = CREATED_AT,
        ),
        waypoints = emptyList(),
    )
}
