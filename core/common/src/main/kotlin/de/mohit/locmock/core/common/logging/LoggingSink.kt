package de.mohit.locmock.core.common.logging

fun interface LoggingSink {

    /**
     * Called by [Logger] for every log statement.
     *
     * @param priority Log level of the message, as defined in [LogLevel].
     * @param message  Already-formatted log message.
     * @param throwable Optional throwable attached to the log call, or `null`.
     */
    fun log(priority: LogLevel, tag: String, message: String, throwable: Throwable?)
}