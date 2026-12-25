package de.mohit.locmock.data.mocklocation.datasources

import android.app.AppOpsManager
import android.content.Context
import android.os.Build
import android.os.Process
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Reads from the system app ops whether LocMock may publish mock locations.
 *
 * Since Android 10 the platform silently ignores test provider calls from an app that is not the
 * selected mock location app instead of throwing a `SecurityException`, so the permission has to be
 * checked explicitly.
 */
internal class MockLocationAppOpsDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {

    /**
     * Returns whether LocMock holds the mock location app op, either because it is selected in the
     * developer options or because it was granted through
     * `adb shell appops set <package> android:mock_location allow`.
     */
    fun isMockLocationAllowed(): Boolean {
        val appOps = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_MOCK_LOCATION, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_MOCK_LOCATION, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }
}
