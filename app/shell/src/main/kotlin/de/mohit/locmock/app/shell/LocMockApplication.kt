package de.mohit.locmock.app.shell

import android.app.Application
import android.content.pm.ApplicationInfo
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.core.framework.logging.LogcatSink

/**
 * Base application class shared by every provider app.
 *
 * Performs process-wide setup such as logging configuration. Each application module extends it
 * with its own `@HiltAndroidApp` class, which triggers Hilt's code generation for that app.
 */
@ExcludeFromJacocoGeneratedReport
abstract class LocMockApplication : Application() {

    override fun onCreate() {
        super.onCreate()
        setupLogging()
    }

    /**
     * Routes log output to Logcat, but only in debuggable builds so that release builds
     * do not log.
     */
    private fun setupLogging() {
        if (isDebuggable()) {
            Logger.setup(LogcatSink())
        }
    }

    /**
     * Return true if the application is debuggable.
     */
    private fun isDebuggable(): Boolean {
        return 0 != applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE
    }
}
