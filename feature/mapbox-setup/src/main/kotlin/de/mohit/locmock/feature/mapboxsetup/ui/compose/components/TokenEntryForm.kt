package de.mohit.locmock.feature.mapboxsetup.ui.compose.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import de.mohit.locmock.feature.mapboxsetup.R
import de.mohit.locmock.feature.mapboxsetup.ui.models.TokenEntryUiState
import kotlinx.coroutines.launch

/** Test tag of the token text field. */
const val TOKEN_INPUT_TEST_TAG = "mapbox_token_input"

/**
 * A text field for a Mapbox public token with a paste button, the reason why the last token was
 * rejected, and a progress indicator while the token is checked.
 *
 * @param state The state of the form.
 * @param onInputChange Called with the new text when the user types or pastes.
 * @param onSubmit Called when the user confirms the input on the keyboard.
 * @param modifier The modifier for the form.
 */
@Composable
fun TokenEntryForm(
    state: TokenEntryUiState,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboard.current
    val coroutineScope = rememberCoroutineScope()

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = state.input,
            onValueChange = onInputChange,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(TOKEN_INPUT_TEST_TAG),
            enabled = !state.isValidating,
            label = { Text(stringResource(R.string.mapbox_token_input_label)) },
            singleLine = true,
            isError = state.error != null,
            supportingText = state.error?.let { error -> { Text(stringResource(error.messageRes)) } },
            keyboardOptions = KeyboardOptions(
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done,
            ),
            keyboardActions = KeyboardActions(onDone = { onSubmit() }),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(
                onClick = {
                    coroutineScope.launch {
                        val text = clipboard.getClipEntry()?.clipData?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text
                        if (text != null) onInputChange(text.toString().trim())
                    }
                },
                enabled = !state.isValidating,
            ) {
                Text(stringResource(R.string.mapbox_token_paste))
            }
            if (state.isValidating) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Text(stringResource(R.string.mapbox_token_validating))
                }
            }
        }
    }
}
