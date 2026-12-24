package de.mohit.locmock

import android.app.Application
import android.content.pm.ApplicationInfo
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.core.framework.logging.LogcatSink
import dagger.hilt.android.HiltAndroidApp

/**
 * Application entry point of the LocMock app.
 *
 * Triggers Hilt's dependency injection code generation and performs process-wide setup
 * such as logging configuration.
 */
@ExcludeFromJacocoGeneratedReport
@HiltAndroidApp
class App : Application() {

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