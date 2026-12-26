package de.mohit.locmock.feature.mapboxsetup.ui.compose.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.mohit.locmock.feature.mapboxsetup.R
import de.mohit.locmock.feature.mapboxsetup.ui.compose.components.TokenEntryForm
import de.mohit.locmock.feature.mapboxsetup.ui.settings.MapboxTokenSettingsDialog
import de.mohit.locmock.feature.mapboxsetup.ui.settings.MapboxTokenSettingsUiState
import de.mohit.locmock.feature.mapboxsetup.ui.settings.MapboxTokenSettingsViewModel
import de.mohit.locmock.core.ui.R as CoreUiR

/**
 * The Mapbox section of the settings bound to its ViewModel.
 *
 * @param modifier The modifier for the section.
 * @param viewModel The ViewModel of the section.
 */
@Composable
fun MapboxTokenSettingsRoot(
    modifier: Modifier = Modifier,
    viewModel: MapboxTokenSettingsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    MapboxTokenSettingsSection(
        state = uiState,
        onReplaceClick = viewModel::onReplaceClick,
        onRemoveClick = viewModel::onRemoveClick,
        onDismissDialog = viewModel::onDismissDialog,
        onInputChange = viewModel::onInputChange,
        onSubmitReplacement = viewModel::onSubmitReplacement,
        onConfirmRemove = viewModel::onConfirmRemove,
        modifier = modifier,
    )
}

/**
 * The Mapbox section of the settings: shows the stored token in masked form and offers to
 * replace or remove it, or shows an error if the stored token cannot be read.
 *
 * @param state The state of the section.
 * @param onReplaceClick Called when the user wants to enter a new token.
 * @param onRemoveClick Called when the user wants to remove the token.
 * @param onDismissDialog Called when the open dialog is dismissed.
 * @param onInputChange Called with the new text entered in the replace dialog.
 * @param onSubmitReplacement Called when the user saves the new token.
 * @param onConfirmRemove Called when the user confirms removing the token.
 * @param modifier The modifier for the section.
 */
@Composable
fun MapboxTokenSettingsSection(
    state: MapboxTokenSettingsUiState,
    onReplaceClick: () -> Unit,
    onRemoveClick: () -> Unit,
    onDismissDialog: () -> Unit,
    onInputChange: (String) -> Unit,
    onSubmitReplacement: () -> Unit,
    onConfirmRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.mapbox_token_settings_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp),
        )
        ListItem(
            leadingContent = { Icon(painter = painterResource(R.drawable.ic_key), contentDescription = null) },
            supportingContent = {
                if (state.isTokenUnreadable) {
                    Text(
                        text = stringResource(R.string.mapbox_token_settings_read_error),
                        color = MaterialTheme.colorScheme.error,
                    )
                } else {
                    Text(state.maskedToken ?: stringResource(R.string.mapbox_token_settings_no_token))
                }
            },
        ) {
            Text(stringResource(R.string.mapbox_token_settings_token_label))
        }
        if (!state.isTokenUnreadable) {
            // Aligned with the list item's text, after its 16 dp padding, 24 dp icon, and 16 dp gap.
            Row(
                modifier = Modifier.padding(start = 56.dp, end = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(onClick = onReplaceClick) {
                    Text(stringResource(R.string.mapbox_token_settings_replace))
                }
                if (state.maskedToken != null) {
                    TextButton(onClick = onRemoveClick) {
                        Text(stringResource(R.string.mapbox_token_settings_remove))
                    }
                }
            }
        }
    }

    when (state.dialog) {
        MapboxTokenSettingsDialog.NONE -> Unit
        MapboxTokenSettingsDialog.REPLACE -> AlertDialog(
            onDismissRequest = onDismissDialog,
            title = { Text(stringResource(R.string.mapbox_token_settings_replace_title)) },
            text = {
                TokenEntryForm(state = state.replacement, onInputChange = onInputChange, onSubmit = onSubmitReplacement)
            },
            confirmButton = {
                TextButton(onClick = onSubmitReplacement, enabled = state.replacement.canSubmit) {
                    Text(stringResource(R.string.mapbox_token_save))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDialog, enabled = !state.replacement.isValidating) {
                    Text(stringResource(CoreUiR.string.cancel))
                }
            },
        )
        MapboxTokenSettingsDialog.REMOVE -> AlertDialog(
            onDismissRequest = onDismissDialog,
            title = { Text(stringResource(R.string.mapbox_token_settings_remove_title)) },
            text = {
                Text(stringResource(state.removeError?.messageRes ?: R.string.mapbox_token_settings_remove_message))
            },
            confirmButton = {
                TextButton(onClick = onConfirmRemove, enabled = !state.isRemoving) {
                    Text(stringResource(R.string.mapbox_token_settings_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDialog, enabled = !state.isRemoving) {
                    Text(stringResource(CoreUiR.string.cancel))
                }
            },
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MapboxTokenSettingsSectionPreview() {
    MapboxTokenSettingsSection(
        state = MapboxTokenSettingsUiState(maskedToken = "pk.eyJ1••••abcd"),
        onReplaceClick = {},
        onRemoveClick = {},
        onDismissDialog = {},
        onInputChange = {},
        onSubmitReplacement = {},
        onConfirmRemove = {},
    )
}
