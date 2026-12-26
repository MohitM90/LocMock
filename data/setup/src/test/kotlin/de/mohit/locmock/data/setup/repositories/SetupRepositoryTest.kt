package de.mohit.locmock.data.setup.repositories

import de.mohit.locmock.data.setup.datasources.DeveloperOptionsSettingsDataSource
import de.mohit.locmock.data.setup.datasources.MockLocationAppOpsDataSource
import de.mohit.locmock.data.setup.datasources.PermissionSystemDataSource
import de.mohit.locmock.data.setup.models.CommonPrerequisite
import de.mohit.locmock.data.setup.models.SetupRequirement
import de.mohit.locmock.data.setup.models.SetupState
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SetupRepositoryTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val permissionDataSourceMock = mockk<PermissionSystemDataSource>()
    private val mockLocationAppOpsDataSourceMock = mockk<MockLocationAppOpsDataSource>()
    private val developerOptionsDataSourceMock = mockk<DeveloperOptionsSettingsDataSource>()
    private val tokenRequirementMock = mockk<SetupRequirement>()
    private val otherRequirementMock = mockk<SetupRequirement>()

    private lateinit var sut: SetupRepository

    companion object {
        private const val TOKEN_REQUIREMENT_ID = "mapbox-token"
        private const val OTHER_REQUIREMENT_ID = "other"
    }

    @BeforeEach
    fun setup() {
        every { permissionDataSourceMock.isPreciseLocationGranted() } returns true
        every { permissionDataSourceMock.isNotificationPermissionGranted() } returns true
        every { mockLocationAppOpsDataSourceMock.isMockLocationAppSelected() } returns true
        every { developerOptionsDataSourceMock.isDeveloperOptionsEnabled() } returns true
        every { tokenRequirementMock.id } returns TOKEN_REQUIREMENT_ID
        every { tokenRequirementMock.observeSatisfied() } returns flowOf(true)
        every { otherRequirementMock.id } returns OTHER_REQUIREMENT_ID
        every { otherRequirementMock.observeSatisfied() } returns flowOf(true)
        sut = createSut(setOf(tokenRequirementMock))
    }

    @Test
    suspend fun `getSetupState is complete when every prerequisite and requirement is met`() {
        // Act
        val result = sut.getSetupState()

        // Assert
        assertEquals(SetupState(emptyList(), emptyList(), developerOptionsEnabled = true), result)
        assertTrue(result.isComplete)
    }

    @Test
    suspend fun `getSetupState reports revoked prerequisites in onboarding order`() {
        // Prepare
        every { permissionDataSourceMock.isPreciseLocationGranted() } returns false
        every { permissionDataSourceMock.isNotificationPermissionGranted() } returns false
        every { mockLocationAppOpsDataSourceMock.isMockLocationAppSelected() } returns false

        // Act
        val result = sut.getSetupState()

        // Assert
        assertEquals(
            listOf(
                CommonPrerequisite.PRECISE_LOCATION,
                CommonPrerequisite.NOTIFICATIONS,
                CommonPrerequisite.MOCK_LOCATION_APP,
            ),
            result.missingCommonPrerequisites,
        )
        assertFalse(result.isCommonSetupComplete)
        assertTrue(result.isProviderSetupComplete)
        assertFalse(result.isComplete)
    }

    @Test
    suspend fun `getSetupState names a missing mock location app alone`() {
        // Prepare
        every { mockLocationAppOpsDataSourceMock.isMockLocationAppSelected() } returns false

        // Act
        val result = sut.getSetupState()

        // Assert
        assertEquals(listOf(CommonPrerequisite.MOCK_LOCATION_APP), result.missingCommonPrerequisites)
        assertFalse(result.isComplete)
    }

    @Test
    suspend fun `getSetupState does not require developer options when the mock location app is selected`() {
        // Prepare
        every { developerOptionsDataSourceMock.isDeveloperOptionsEnabled() } returns false

        // Act
        val result = sut.getSetupState()

        // Assert
        assertFalse(result.developerOptionsEnabled)
        assertTrue(result.isComplete)
    }

    @Test
    suspend fun `getSetupState treats an empty provider set as provider setup complete`() {
        // Prepare
        sut = createSut(emptySet())

        // Act
        val result = sut.getSetupState()

        // Assert
        assertTrue(result.missingProviderRequirements.isEmpty())
        assertTrue(result.isProviderSetupComplete)
        assertTrue(result.isComplete)
    }

    @Test
    suspend fun `getSetupState names the missing provider requirement`() {
        // Prepare
        every { tokenRequirementMock.observeSatisfied() } returns flowOf(false)
        sut = createSut(setOf(otherRequirementMock, tokenRequirementMock))

        // Act
        val result = sut.getSetupState()

        // Assert
        assertEquals(listOf(TOKEN_REQUIREMENT_ID), result.missingProviderRequirements)
        assertTrue(result.isCommonSetupComplete)
        assertFalse(result.isProviderSetupComplete)
        assertFalse(result.isComplete)
    }

    @Test
    suspend fun `getSetupState treats a failing provider requirement as missing`() {
        // Prepare
        every { tokenRequirementMock.observeSatisfied() } returns flow { throw IllegalStateException("broken") }

        // Act
        val result = sut.getSetupState()

        // Assert
        assertEquals(listOf(TOKEN_REQUIREMENT_ID), result.missingProviderRequirements)
    }

    @Test
    suspend fun `getSetupState treats a failing device check as not met`() {
        // Prepare
        every { mockLocationAppOpsDataSourceMock.isMockLocationAppSelected() } throws SecurityException("denied")

        // Act
        val result = sut.getSetupState()

        // Assert
        assertEquals(listOf(CommonPrerequisite.MOCK_LOCATION_APP), result.missingCommonPrerequisites)
    }

    @Test
    fun `observeSetupState emits again when a provider requirement becomes satisfied`() = runTest(dispatcher) {
        // Prepare
        val tokenStored = MutableStateFlow(false)
        every { tokenRequirementMock.observeSatisfied() } returns tokenStored
        val states = mutableListOf<SetupState>()
        sut.observeSetupState().onEach { states += it }.launchIn(backgroundScope)

        // Act
        tokenStored.value = true

        // Assert
        assertEquals(listOf(listOf(TOKEN_REQUIREMENT_ID), emptyList()), states.map { it.missingProviderRequirements })
        assertTrue(states.last().isComplete)
    }

    private fun createSut(requirements: Set<SetupRequirement>) = SetupRepository(
        permissionDataSourceMock,
        mockLocationAppOpsDataSourceMock,
        developerOptionsDataSourceMock,
        requirements,
        dispatcher,
    )
}
