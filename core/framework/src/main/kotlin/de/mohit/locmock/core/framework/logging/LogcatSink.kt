package de.mohit.locmock.core.framework.logging

import android.util.Log
import de.mohit.locmock.core.common.logging.LogLevel
import de.mohit.locmock.core.common.logging.LoggingSink

class LogcatSink : LoggingSink {

    override fun log(priority: LogLevel, tag: String, message: String, throwable: Throwable?) {
        when (priority) {
            LogLevel.VERBOSE -> Log.v(tag, message, throwable)
            LogLevel.DEBUG -> Log.d(tag, message, throwable)
            LogLevel.INFO -> Log.i(tag, message, throwable)
            LogLevel.WARN -> Log.w(tag, message, throwable)
            LogLevel.ERROR -> Log.e(tag, message, throwable)
            LogLevel.ASSERT -> Log.wtf(tag, message, throwable)
        }
    }

}