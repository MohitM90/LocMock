package de.mohit.locmock.data.mapboxtoken.datasources

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class MapboxTokenLocalDataSourceTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @TempDir
    private lateinit var tempDir: File

    @Test
    fun `observeToken reports null while no token is stored`() = runTest(dispatcher) {
        // Prepare
        val sut = createSut()

        // Act
        val result = sut.observeToken().first()

        // Assert
        assertNull(result)
    }

    @Test
    fun `setToken stores the token and removeToken removes it`() = runTest(dispatcher) {
        // Prepare
        val sut = createSut()

        // Act
        sut.setToken("pk.first")
        sut.setToken("pk.second")
        val stored = sut.observeToken().first()
        sut.removeToken()
        val removed = sut.observeToken().first()

        // Assert
        assertEquals("pk.second", stored)
        assertNull(removed)
    }

    private fun TestScope.createSut() = MapboxTokenLocalDataSource(
        PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tempDir, "mapbox_token.preferences_pb") },
        ),
    )
}
