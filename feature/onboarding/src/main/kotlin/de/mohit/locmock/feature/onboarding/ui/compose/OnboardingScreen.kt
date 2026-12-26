package de.mohit.locmock.feature.onboarding.ui.compose

import android.Manifest
import android.os.Build
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.mohit.locmock.core.ui.compose.components.StepLayout
import de.mohit.locmock.core.ui.compose.theme.LocMockTheme
import de.mohit.locmock.data.setup.models.CommonPrerequisite
import de.mohit.locmock.feature.onboarding.R
import de.mohit.locmock.feature.onboarding.ui.OnboardingUiState
import de.mohit.locmock.feature.onboarding.ui.OnboardingViewModel
import de.mohit.locmock.feature.onboarding.ui.SystemSettings
import de.mohit.locmock.core.ui.R as UiR

/**
 * The common onboarding bound to its ViewModel. Requests the permissions, opens the system
 * settings, re-checks the setup whenever the screen resumes, and calls [onCommonSetupComplete]
 * once every common prerequisite is met.
 *
 * @param onCommonSetupComplete Called once every common prerequisite is met.
 * @param viewModel The ViewModel of the onboarding.
 */
@Composable
fun OnboardingRoot(
    onCommonSetupComplete: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentOnCommonSetupComplete by rememberUpdatedState(onCommonSetupComplete)
    val context = LocalContext.current
    val activity = LocalActivity.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    LaunchedEffect(uiState.isComplete) {
        if (uiState.isComplete) currentOnCommonSetupComplete()
    }

    // A canceled request (e.g. interrupted by a configuration change) returns no result for the
    // permission. It is ignored, because the rationale flag cannot tell it apart from a permanent
    // denial and the permission can still be requested.
    val locationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] ?: return@rememberLauncherForActivityResult
        viewModel.onPermissionResult(
            granted = granted,
            canRequestAgain = activity?.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) ?: true,
        )
    }
    // RequestPermission reports a canceled request as denied, so the result map is used instead.
    val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@rememberLauncherForActivityResult
        val granted = result[Manifest.permission.POST_NOTIFICATIONS] ?: return@rememberLauncherForActivityResult
        viewModel.onPermissionResult(
            granted = granted,
            canRequestAgain = activity?.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS) ?: true,
        )
    }

    OnboardingScreen(
        state = uiState,
        onRequestLocation = {
            // Precise location can only be requested together with approximate location.
            locationLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        },
        onRequestNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationLauncher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
            }
        },
        onOpenAppSettings = { SystemSettings.openAppDetails(context) },
        onOpenDeveloperOptions = { SystemSettings.openDeveloperOptions(context) },
        onOpenDeviceInfo = { SystemSettings.openDeviceInfo(context) },
    )
}

/**
 * The common onboarding: shows the step of the first common prerequisite that is not met, with
 * the action that resolves it pinned to the bottom of the screen.
 *
 * @param state The state of the onboarding.
 * @param onRequestLocation Called when the user wants to grant precise location.
 * @param onRequestNotifications Called when the user wants to allow notifications.
 * @param onOpenAppSettings Called when the user wants to grant a permanently denied permission in
 * the app's system settings.
 * @param onOpenDeveloperOptions Called when the user wants to open the developer options.
 * @param onOpenDeviceInfo Called when the user wants to open the device information to enable the
 * developer options.
 * @param modifier The modifier for the screen.
 */
@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onRequestLocation: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenDeveloperOptions: () -> Unit,
    onOpenDeviceInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state.step) {
        null -> CheckingSetup(modifier = modifier)
        CommonPrerequisite.PRECISE_LOCATION -> PermissionStep(
            icon = painterResource(R.drawable.ic_location_on),
            title = stringResource(R.string.onboarding_location_title),
            description = stringResource(R.string.onboarding_location_description),
            grantLabel = stringResource(R.string.onboarding_location_grant),
            deniedExplanation = stringResource(R.string.onboarding_location_denied),
            isPermanentlyDenied = state.isPermissionPermanentlyDenied,
            onGrant = onRequestLocation,
            onOpenAppSettings = onOpenAppSettings,
            modifier = modifier,
        )
        CommonPrerequisite.NOTIFICATIONS -> PermissionStep(
            icon = painterResource(R.drawable.ic_notifications),
            title = stringResource(R.string.onboarding_notifications_title),
            description = stringResource(R.string.onboarding_notifications_description),
            grantLabel = stringResource(R.string.onboarding_notifications_grant),
            deniedExplanation = stringResource(R.string.onboarding_notifications_denied),
            isPermanentlyDenied = state.isPermissionPermanentlyDenied,
            onGrant = onRequestNotifications,
            onOpenAppSettings = onOpenAppSettings,
            modifier = modifier,
        )
        CommonPrerequisite.MOCK_LOCATION_APP -> MockLocationAppStep(
            developerOptionsEnabled = state.developerOptionsEnabled,
            onOpenDeveloperOptions = onOpenDeveloperOptions,
            onOpenDeviceInfo = onOpenDeviceInfo,
            modifier = modifier,
        )
    }
}

/** Shown while the setup is checked for the first time. */
@Composable
private fun CheckingSetup(modifier: Modifier = Modifier) {
    val checking = stringResource(R.string.onboarding_checking)
    Surface(modifier = modifier.fillMaxSize()) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(modifier = Modifier.semantics { contentDescription = checking })
        }
    }
}

/**
 * A step that requests a runtime permission, or explains how to grant it in the app's system
 * settings once it can no longer be requested.
 */
@Composable
private fun PermissionStep(
    icon: Painter,
    title: String,
    description: String,
    grantLabel: String,
    deniedExplanation: String,
    isPermanentlyDenied: Boolean,
    onGrant: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StepLayout(
        icon = icon,
        title = title,
        description = description,
        modifier = modifier,
        actions = {
            if (isPermanentlyDenied) {
                Button(onClick = onOpenAppSettings, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.onboarding_open_app_settings))
                }
            } else {
                Button(onClick = onGrant, modifier = Modifier.fillMaxWidth()) {
                    Text(grantLabel)
                }
            }
        },
    ) {
        if (isPermanentlyDenied) {
            HintCard(
                icon = painterResource(UiR.drawable.ic_warning),
                text = deniedExplanation,
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
            )
        }
    }
}

/**
 * The step that guides the user to select LocMock as the mock location app. While the developer
 * options appear disabled, it also explains how to enable them. The developer options can still be
 * opened then, because Android 17 and later always report them as disabled to apps.
 */
@Composable
private fun MockLocationAppStep(
    developerOptionsEnabled: Boolean,
    onOpenDeveloperOptions: () -> Unit,
    onOpenDeviceInfo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StepLayout(
        icon = painterResource(R.drawable.ic_pin_drop),
        title = stringResource(R.string.onboarding_mock_location_title),
        description = stringResource(R.string.onboarding_mock_location_description),
        modifier = modifier,
        actions = {
            Button(onClick = onOpenDeveloperOptions, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.onboarding_mock_location_open_developer_options))
            }
            if (!developerOptionsEnabled) {
                OutlinedButton(onClick = onOpenDeviceInfo, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.onboarding_open_device_info))
                }
            }
        },
    ) {
        HintCard(icon = painterResource(UiR.drawable.ic_info), text = stringResource(R.string.onboarding_mock_location_instructions))
        if (!developerOptionsEnabled) {
            HintCard(icon = painterResource(R.drawable.ic_developer_mode), text = stringResource(R.string.onboarding_developer_options_disabled))
        }
    }
}

/** A card with an icon and a short text that guides the user through a step. */
@Composable
private fun HintCard(
    icon: Painter,
    text: String,
    colors: CardColors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    ),
) {
    Card(modifier = Modifier.fillMaxWidth(), colors = colors) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Icon(painter = icon, contentDescription = null, modifier = Modifier.size(24.dp))
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingScreenPreview() {
    LocMockTheme {
        OnboardingScreen(
            state = OnboardingUiState(step = CommonPrerequisite.MOCK_LOCATION_APP, developerOptionsEnabled = false),
            onRequestLocation = {},
            onRequestNotifications = {},
            onOpenAppSettings = {},
            onOpenDeveloperOptions = {},
            onOpenDeviceInfo = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun OnboardingScreenDeniedPreview() {
    LocMockTheme {
        OnboardingScreen(
            state = OnboardingUiState(step = CommonPrerequisite.PRECISE_LOCATION, isPermissionPermanentlyDenied = true),
            onRequestLocation = {},
            onRequestNotifications = {},
            onOpenAppSettings = {},
            onOpenDeveloperOptions = {},
            onOpenDeviceInfo = {},
        )
    }
}
