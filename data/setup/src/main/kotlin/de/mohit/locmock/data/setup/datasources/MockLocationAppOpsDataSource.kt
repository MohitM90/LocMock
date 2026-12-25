package de.mohit.locmock.data.setup.datasources

import android.app.AppOpsManager
import android.content.Context
import android.os.Build
import android.os.Process
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** Reads from the system app ops whether LocMock is the selected mock location app. */
internal class MockLocationAppOpsDataSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {

    /**
     * Returns whether LocMock holds the mock location app op. This covers both selecting it in the
     * developer options and granting it through `adb shell appops set <package> android:mock_location allow`.
     */
    fun isMockLocationAppSelected(): Boolean {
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
