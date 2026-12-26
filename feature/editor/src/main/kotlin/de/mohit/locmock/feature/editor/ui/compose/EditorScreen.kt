package de.mohit.locmock.feature.editor.ui.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.mohit.locmock.core.ui.compose.theme.LocMockTheme
import de.mohit.locmock.feature.editor.R

/**
 * The map editor. Until the map and the route editing are implemented (task 10.2), it only shows
 * its top app bar with a way back.
 *
 * @param isNewSimulation `true` if a new simulation is created, `false` if a saved one is edited.
 * @param onBack Called when the user leaves the editor.
 * @param modifier The modifier for the screen.
 */
@Composable
fun EditorScreen(isNewSimulation: Boolean, onBack: () -> Unit, modifier: Modifier = Modifier) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(stringResource(if (isNewSimulation) R.string.editor_title_new else R.string.editor_title_edit))
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painter = painterResource(R.drawable.ic_arrow_back),
                            contentDescription = stringResource(R.string.editor_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding))
    }
}

@Preview(showBackground = true)
@Composable
private fun EditorScreenPreview() {
    LocMockTheme {
        EditorScreen(isNewSimulation = true, onBack = {})
    }
}