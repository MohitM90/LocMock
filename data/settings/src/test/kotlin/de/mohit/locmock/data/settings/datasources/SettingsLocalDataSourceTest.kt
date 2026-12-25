package de.mohit.locmock.data.settings.datasources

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
class SettingsLocalDataSourceTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @TempDir
    private lateinit var tempDir: File

    @Test
    fun `observeAdbInterfaceEnabled reports null while the setting was never written`() = runTest(dispatcher) {
        // Prepare
        val sut = createSut()

        // Act
        val result = sut.observeAdbInterfaceEnabled().first()

        // Assert
        assertNull(result)
    }

    @Test
    fun `setAdbInterfaceEnabled stores the toggle`() = runTest(dispatcher) {
        // Prepare
        val sut = createSut()

        // Act
        sut.setAdbInterfaceEnabled(false)
        val disabled = sut.observeAdbInterfaceEnabled().first()
        sut.setAdbInterfaceEnabled(true)
        val enabled = sut.observeAdbInterfaceEnabled().first()

        // Assert
        assertEquals(false, disabled)
        assertEquals(true, enabled)
    }

    private fun TestScope.createSut() = SettingsLocalDataSource(
        PreferenceDataStoreFactory.create(
            scope = backgroundScope,
            produceFile = { File(tempDir, "settings.preferences_pb") },
        ),
    )
}
