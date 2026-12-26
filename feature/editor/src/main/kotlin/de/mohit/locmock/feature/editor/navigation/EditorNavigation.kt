// Excluded from coverage: only registers composable entries; covered by instrumented tests.
@file:ExcludeFromJacocoGeneratedReport

package de.mohit.locmock.feature.editor.navigation

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.feature.editor.ui.compose.EditorScreen
import kotlinx.serialization.Serializable

/**
 * The destination of the map editor.
 *
 * @property simulationId The ID of the saved simulation to edit, or `null` for a new simulation.
 */
@ExcludeFromJacocoGeneratedReport
@Serializable
data class EditorKey(val simulationId: Long? = null) : NavKey

/**
 * Registers the destinations of the map editor.
 *
 * @param onBack Called when the user leaves the editor. Taps while the editor is not the resumed
 * destination, e.g. while it slides out, are dropped.
 */
fun EntryProviderScope<NavKey>.editorEntries(onBack: () -> Unit) {
    entry<EditorKey> { key ->
        EditorScreen(isNewSimulation = key.simulationId == null, onBack = dropUnlessResumed(block = onBack))
    }
}