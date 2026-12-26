package de.mohit.locmock.feature.onboarding.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.logging.Logger

/**
 * Opens the system settings screens that the onboarding sends the user to. A screen that is not
 * available on the device falls back to the main settings screen.
 */
@ExcludeFromJacocoGeneratedReport // Only launches intents; covered by instrumented tests.
internal object SystemSettings {

    private const val EXTRA_FRAGMENT_ARG_KEY = ":settings:fragment_args_key"
    private const val EXTRA_SHOW_FRAGMENT_ARGUMENTS = ":settings:show_fragment_args"
    private const val MOCK_LOCATION_APP_PREFERENCE_KEY = "mock_location_app"

    /**
     * Opens the system settings of this app, where permissions that can no longer be requested
     * through the system dialog can be granted.
     *
     * @param context The context used to start the settings screen.
     */
    fun openAppDetails(context: Context) {
        open(context, Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        ))
    }

    /**
     * Opens the developer options, where the mock location app is selected. On devices whose
     * settings app supports it, the screen scrolls to and highlights the mock location app entry.
     *
     * @param context The context used to start the settings screen.
     */
    fun openDeveloperOptions(context: Context) {
        // Undocumented AOSP Settings extras; settings apps that do not support them ignore them.
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
            .putExtra(EXTRA_FRAGMENT_ARG_KEY, MOCK_LOCATION_APP_PREFERENCE_KEY)
            .putExtra(EXTRA_SHOW_FRAGMENT_ARGUMENTS, Bundle().apply {
                putString(EXTRA_FRAGMENT_ARG_KEY, MOCK_LOCATION_APP_PREFERENCE_KEY)
            })
        open(context, intent)
    }

    /**
     * Opens the device information, where tapping the build number enables the developer options.
     *
     * @param context The context used to start the settings screen.
     */
    fun openDeviceInfo(context: Context) {
        open(context, Intent(Settings.ACTION_DEVICE_INFO_SETTINGS))
    }

    private fun open(context: Context, intent: Intent) {
        try {
            context.startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Logger.e(e) { "Opening ${intent.action} failed, opening the main settings instead" }
            try {
                context.startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (fallbackError: ActivityNotFoundException) {
                Logger.e(fallbackError) { "Opening the main settings failed" }
            }
        }
    }
}
