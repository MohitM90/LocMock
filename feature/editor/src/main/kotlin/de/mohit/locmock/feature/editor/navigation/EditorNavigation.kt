package de.mohit.locmock.feature.editor.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.mohit.locmock.feature.editor.ui.EditorScreen
import kotlinx.serialization.Serializable

/**
 * The destination of the map editor.
 *
 * @property simulationId The ID of the saved simulation to edit, or `null` for a new simulation.
 */
@Serializable
data class EditorKey(val simulationId: Long? = null) : NavKey

/**
 * Registers the destinations of the map editor.
 *
 * @param onBack Called when the user leaves the editor.
 */
fun EntryProviderScope<NavKey>.editorEntries(onBack: () -> Unit) {
    entry<EditorKey> { key ->
        EditorScreen(isNewSimulation = key.simulationId == null, onBack = onBack)
    }
}