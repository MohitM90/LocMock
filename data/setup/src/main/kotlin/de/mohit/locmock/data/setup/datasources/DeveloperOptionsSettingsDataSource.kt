package de.mohit.locmock.data.setup.datasources

import android.content.Context
import android.provider.Settings
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Reads from the global system settings whether the developer options are enabled. */
internal class DeveloperOptionsSettingsDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {

    /** Returns whether the developer options are enabled on the device. */
    fun isDeveloperOptionsEnabled(): Boolean =
        Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) != 0
}
