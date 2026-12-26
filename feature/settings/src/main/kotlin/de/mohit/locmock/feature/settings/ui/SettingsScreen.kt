package de.mohit.locmock.feature.settings.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import de.mohit.locmock.core.ui.compose.components.TopLevelTopAppBar
import de.mohit.locmock.core.ui.compose.theme.LocMockTheme
import de.mohit.locmock.feature.settings.R
import de.mohit.locmock.feature.settings.providers.ProviderSettingsSection

/**
 * The settings, one of the app's top-level destinations. Until the app settings are implemented
 * (task 12.1), it shows only the provider's settings section.
 *
 * @param providerSection The provider's settings section, or `null` if the provider app has none.
 * @param modifier The modifier for the screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(providerSection: ProviderSettingsSection?, modifier: Modifier = Modifier) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopLevelTopAppBar(title = stringResource(R.string.settings_title), scrollBehavior = scrollBehavior)
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState()),
        ) {
            providerSection?.Content(modifier = Modifier.fillMaxWidth())
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    LocMockTheme {
        SettingsScreen(providerSection = { modifier -> Text("Provider settings", modifier = modifier) })
    }
}