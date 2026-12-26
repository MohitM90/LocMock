package de.mohit.locmock.app.shell.ui.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.mohit.locmock.app.shell.R
import de.mohit.locmock.core.ui.compose.components.StepLayout
import de.mohit.locmock.core.ui.compose.theme.LocMockTheme

/**
 * Shown instead of the app when the provider could not be prepared or the setup could not be
 * checked.
 *
 * @param onRetry Called when the user wants to start again.
 * @param modifier The modifier for the screen.
 */
@Composable
internal fun StartupErrorScreen(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    StepLayout(
        icon = painterResource(R.drawable.ic_error),
        title = stringResource(R.string.startup_error_title),
        description = stringResource(R.string.startup_error_description),
        actions = {
            Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.startup_error_retry))
            }
        },
        modifier = modifier,
        iconContainerColor = MaterialTheme.colorScheme.errorContainer,
        iconContentColor = MaterialTheme.colorScheme.onErrorContainer,
    )
}

/**
 * Shown while the app starts again after a failed start; the first start is covered by the splash
 * screen.
 *
 * @param modifier The modifier for the screen.
 */
@Composable
internal fun StartupProgressScreen(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}

@Preview(showBackground = true)
@Composable
private fun StartupErrorScreenPreview() {
    LocMockTheme {
        StartupErrorScreen(onRetry = {})
    }
}