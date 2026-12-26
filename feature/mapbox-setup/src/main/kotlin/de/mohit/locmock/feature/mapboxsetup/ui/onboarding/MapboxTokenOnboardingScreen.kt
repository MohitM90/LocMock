package de.mohit.locmock.feature.mapboxsetup.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.mohit.locmock.feature.mapboxsetup.R
import de.mohit.locmock.feature.mapboxsetup.ui.components.TokenEntryForm
import de.mohit.locmock.feature.mapboxsetup.ui.models.TokenEntryError
import de.mohit.locmock.feature.mapboxsetup.ui.models.TokenEntryUiState

/** The Mapbox account page on which users create access tokens. */
const val MAPBOX_ACCESS_TOKENS_URL = "https://console.mapbox.com/account/access-tokens/"

/**
 * The token onboarding bound to its ViewModel. Calls [onTokenSaved] once a valid token is stored.
 *
 * @param onTokenSaved Called once after a valid token was stored.
 * @param viewModel The ViewModel of the screen.
 */
@Composable
fun MapboxTokenOnboardingRoot(
    onTokenSaved: () -> Unit,
    viewModel: MapboxTokenOnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnTokenSaved by rememberUpdatedState(onTokenSaved)

    LaunchedEffect(uiState.isTokenSaved) {
        if (uiState.isTokenSaved) currentOnTokenSaved()
    }

    MapboxTokenOnboardingScreen(
        state = uiState,
        onInputChange = viewModel::onInputChange,
        onSubmit = viewModel::onSubmit,
    )
}

/**
 * The screen in which the user enters a Mapbox public token, with a link to the Mapbox account
 * page where tokens are created.
 *
 * @param state The state of the screen.
 * @param onInputChange Called with the new text when the user types or pastes.
 * @param onSubmit Called when the user saves the token.
 * @param modifier The modifier for the screen.
 */
@Composable
fun MapboxTokenOnboardingScreen(
    state: MapboxTokenOnboardingUiState,
    onInputChange: (String) -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uriHandler = LocalUriHandler.current

    Scaffold(modifier = modifier) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(stringResource(R.string.mapbox_token_onboarding_title), style = MaterialTheme.typography.headlineMedium)
            Text(stringResource(R.string.mapbox_token_onboarding_description), style = MaterialTheme.typography.bodyLarge)
            OutlinedButton(onClick = { uriHandler.openUri(MAPBOX_ACCESS_TOKENS_URL) }) {
                Text(stringResource(R.string.mapbox_token_open_account))
            }
            TokenEntryForm(state = state.entry, onInputChange = onInputChange, onSubmit = onSubmit)
            Button(
                onClick = onSubmit,
                enabled = state.entry.canSubmit,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.mapbox_token_save))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun MapboxTokenOnboardingScreenPreview() {
    MapboxTokenOnboardingScreen(
        state = MapboxTokenOnboardingUiState(
            entry = TokenEntryUiState(input = "sk.abc", error = TokenEntryError.SECRET_TOKEN),
        ),
        onInputChange = {},
        onSubmit = {},
    )
}
