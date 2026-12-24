package de.mohit.locmock.core.common.logging

object Logger {

    private val loggingPackages = setOf(
        Logger::class.java.name
    )

    private val tag: String
        get() = Throwable().stackTrace
            .firstOrNull { it.className !in loggingPackages }
            ?.className?.substringAfterLast('.')
            ?: "Unknown"

    @Volatile
    private var sinks: List<LoggingSink> = emptyList()

    /**
     * Configures all active logging targets.
     * Replaces any previously configured [LoggingSink] instances.
     */
    fun setup(vararg loggingSinks: LoggingSink) {
        sinks = loggingSinks.toList()
    }

    fun v(message: () -> String) = log(
        priority = LogLevel.VERBOSE,
        message = message,
    )

    fun v(throwable: Throwable, message: () -> String) = log(
        priority = LogLevel.VERBOSE,
        message = message,
        throwable = throwable,
    )

    fun d(message: () -> String) = log(
        priority = LogLevel.DEBUG,
        message = message,
    )

    fun d(throwable: Throwable, message: () -> String) = log(
        priority = LogLevel.DEBUG,
        message = message,
        throwable = throwable,
    )

    fun i(message: () -> String) = log(
        priority = LogLevel.INFO,
        message = message,
    )

    fun i(throwable: Throwable, message: () -> String) = log(
        priority = LogLevel.INFO,
        message = message,
        throwable = throwable,
    )

    fun w(message: () -> String) = log(
        priority = LogLevel.WARN,
        message = message,
    )

    fun w(throwable: Throwable, message: () -> String) = log(
        priority = LogLevel.WARN,
        message = message,
        throwable = throwable,
    )

    fun e(message: () -> String) = log(
        priority = LogLevel.ERROR,
        message = message,
    )

    fun e(throwable: Throwable, message: () -> String) = log(
        priority = LogLevel.ERROR,
        message = message,
        throwable = throwable,
    )

    fun a(message: () -> String) = log(
        priority = LogLevel.ASSERT,
        message = message,
    )

    fun a(throwable: Throwable, message: () -> String) = log(
        priority = LogLevel.ASSERT,
        message = message,
        throwable = throwable,
    )

    private fun log(
        priority: LogLevel,
        tag: String = this.tag,
        throwable: Throwable? = null,
        message: () -> String,
    ) {
        val loggingSinks = sinks
        if (loggingSinks.isEmpty()) return

        val messageStr = message()
        loggingSinks.forEach {
            it.log(priority = priority, tag = tag, message = messageStr, throwable = throwable)
        }
    }
}