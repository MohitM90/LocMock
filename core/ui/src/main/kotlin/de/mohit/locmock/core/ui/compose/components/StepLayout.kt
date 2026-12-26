package de.mohit.locmock.core.ui.compose.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import de.mohit.locmock.core.ui.R
import de.mohit.locmock.core.ui.compose.theme.LocMockTheme

/** The maximum width of the step's content, so it stays readable on wide windows. */
private val MAX_CONTENT_WIDTH = 560.dp

/**
 * A full-screen step that asks the user to do one thing, such as granting a permission or entering
 * a token. Shows an icon, a title, and a description centered at the top, optional [content] below
 * them, and the step's [actions] pinned to the bottom of the screen, above the keyboard.
 *
 * @param icon The icon that illustrates the step.
 * @param title The title of the step.
 * @param description What the step is about and why it is needed.
 * @param actions The buttons of the step, from the most to the least important. They fill the
 * width of the screen.
 * @param modifier The modifier for the step.
 * @param iconContainerColor The color of the circle behind the icon.
 * @param iconContentColor The color of the icon.
 * @param content Additional content shown below the description, e.g. a form or instructions.
 */
@Composable
fun StepLayout(
    icon: Painter,
    title: String,
    description: String,
    actions: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    iconContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    iconContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    content: @Composable ColumnScope.() -> Unit = {},
) {
    Scaffold(
        modifier = modifier,
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                contentAlignment = Alignment.Center,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = MAX_CONTENT_WIDTH).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    content = actions,
                )
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = MAX_CONTENT_WIDTH)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(shape = CircleShape, color = iconContainerColor, contentColor = iconContentColor) {
                    Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                        Icon(painter = icon, contentDescription = null, modifier = Modifier.size(44.dp))
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                content()
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun StepLayoutPreview() {
    LocMockTheme {
        StepLayout(
            icon = painterResource(R.drawable.ic_info),
            title = "Allow precise location",
            description = "LocMock needs precise location to replace your device's location.",
            actions = {
                Button(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Allow precise location") }
                TextButton(onClick = {}, modifier = Modifier.fillMaxWidth()) { Text("Not now") }
            },
        )
    }
}
