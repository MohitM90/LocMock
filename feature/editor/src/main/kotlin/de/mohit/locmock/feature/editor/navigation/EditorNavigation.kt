// Excluded from coverage: only registers composable entries; covered by instrumented tests.
@file:ExcludeFromJacocoGeneratedReport

package de.mohit.locmock.feature.editor.navigation

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.map.api.ui.MapContent
import de.mohit.locmock.feature.editor.ui.compose.EditorRoot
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
 * @param mapContent The map of the installed app's map provider.
 * @param onBack Called once the user left the editor. Taps while the editor is not the resumed
 * destination, e.g. while it slides out, are dropped.
 * @param onOpenTokenSettings Called when the user wants to fix a rejected access token.
 */
fun EntryProviderScope<NavKey>.editorEntries(mapContent: MapContent, onBack: () -> Unit, onOpenTokenSettings: () -> Unit) {
    entry<EditorKey> { key ->
        EditorRoot(
            simulationId = key.simulationId,
            mapContent = mapContent,
            onBack = dropUnlessResumed(block = onBack),
            onOpenTokenSettings = dropUnlessResumed(block = onOpenTokenSettings),
        )
    }
}
