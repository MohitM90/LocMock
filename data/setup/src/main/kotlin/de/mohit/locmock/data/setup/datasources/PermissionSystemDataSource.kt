package de.mohit.locmock.data.setup.datasources

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Reads the runtime permissions that LocMock currently holds from the system. */
internal class PermissionSystemDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {

    /**
     * Returns whether the precise location permission is granted. Holding only the approximate
     * location permission counts as not granted.
     */
    fun isPreciseLocationGranted(): Boolean = isGranted(Manifest.permission.ACCESS_FINE_LOCATION)

    /**
     * Returns whether notifications may be posted as far as runtime permissions are concerned.
     * Below Android 13 there is no runtime notification permission, so it is always `true` there.
     */
    fun isNotificationPermissionGranted(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || isGranted(Manifest.permission.POST_NOTIFICATIONS)

    private fun isGranted(permission: String): Boolean =
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED
}
