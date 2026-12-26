package de.mohit.locmock.data.mapboxtoken.datasources

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MapboxTokenLocalDataSourceTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val dataStoreMock = mockk<DataStore<Preferences>>()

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

    @Test
    fun `observeToken keeps observing after a read error and reports a later token`() = runTest(dispatcher) {
        // Prepare
        var collections = 0
        every { dataStoreMock.data } returns flow {
            collections++
            if (collections == 1) throw IOException("read failed")
            emit(preferencesOf(stringPreferencesKey("access_token") to "pk.saved"))
        }
        val sut = MapboxTokenLocalDataSource(dataStoreMock)

        // Act
        val result = sut.observeToken().take(2).toList()

        // Assert
        assertEquals(listOf(null, "pk.saved"), result)
    }

    private fun TestScope.createSut() = MapboxTokenLocalDataSource(
        PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tempDir, "mapbox_token.preferences_pb") },
        ),
    )
}
