package de.mohit.locmock.core.common.logging

import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource

class LoggerTest {

    private val loggingSinkMock = mockk<LoggingSink>()
    private val otherLoggingSinkMock = mockk<LoggingSink>()

    private lateinit var sut: Logger

    @BeforeEach
    fun setup() {
        sut = Logger
    }

    @AfterEach
    fun teardown() {
        sut.setup()
    }

    @ParameterizedTest
    @EnumSource(LogLevel::class)
    fun `log methods forward message with matching level to sink`(level: LogLevel) {
        // Prepare
        every { loggingSinkMock.log(any(), any(), any(), any()) } just Runs
        sut.setup(loggingSinkMock)

        // Act
        logWithLevel(level) { "message" }

        // Assert
        verify(exactly = 1) { loggingSinkMock.log(level, any(), "message", null) }
    }

    @ParameterizedTest
    @EnumSource(LogLevel::class)
    fun `log methods with throwable forward throwable with matching level to sink`(level: LogLevel) {
        // Prepare
        val throwable = IllegalStateException("error")
        every { loggingSinkMock.log(any(), any(), any(), any()) } just Runs
        sut.setup(loggingSinkMock)

        // Act
        logWithLevel(level, throwable) { "message" }

        // Assert
        verify(exactly = 1) { loggingSinkMock.log(level, any(), "message", throwable) }
    }

    @Test
    fun `log uses simple class name of caller as tag`() {
        // Prepare
        every { loggingSinkMock.log(any(), any(), any(), any()) } just Runs
        sut.setup(loggingSinkMock)

        // Act
        sut.i { "message" }

        // Assert
        verify(exactly = 1) { loggingSinkMock.log(LogLevel.INFO, "LoggerTest", "message", null) }
    }

    @Test
    fun `log forwards message to all configured sinks`() {
        // Prepare
        every { loggingSinkMock.log(any(), any(), any(), any()) } just Runs
        every { otherLoggingSinkMock.log(any(), any(), any(), any()) } just Runs
        sut.setup(loggingSinkMock, otherLoggingSinkMock)

        // Act
        sut.d { "message" }

        // Assert
        verify(exactly = 1) { loggingSinkMock.log(LogLevel.DEBUG, any(), "message", null) }
        verify(exactly = 1) { otherLoggingSinkMock.log(LogLevel.DEBUG, any(), "message", null) }
    }

    @Test
    fun `log evaluates message lambda only once for multiple sinks`() {
        // Prepare
        var evaluations = 0
        every { loggingSinkMock.log(any(), any(), any(), any()) } just Runs
        every { otherLoggingSinkMock.log(any(), any(), any(), any()) } just Runs
        sut.setup(loggingSinkMock, otherLoggingSinkMock)

        // Act
        sut.d { evaluations++; "message" }

        // Assert
        assertEquals(1, evaluations)
    }

    @Test
    fun `log does not evaluate message when no sink is configured`() {
        // Prepare
        var evaluated = false
        sut.setup()

        // Act
        sut.e { evaluated = true; "message" }

        // Assert
        assertFalse(evaluated)
    }

    @Test
    fun `setup replaces previously configured sinks`() {
        // Prepare
        every { otherLoggingSinkMock.log(any(), any(), any(), any()) } just Runs
        sut.setup(loggingSinkMock)

        // Act
        sut.setup(otherLoggingSinkMock)
        sut.w { "message" }

        // Assert
        verify(exactly = 0) { loggingSinkMock.log(any(), any(), any(), any()) }
        verify(exactly = 1) { otherLoggingSinkMock.log(LogLevel.WARN, any(), "message", null) }
    }

    private fun logWithLevel(level: LogLevel, throwable: Throwable? = null, message: () -> String) {
        when (level) {
            LogLevel.VERBOSE -> throwable?.let { sut.v(it, message) } ?: sut.v(message)
            LogLevel.DEBUG -> throwable?.let { sut.d(it, message) } ?: sut.d(message)
            LogLevel.INFO -> throwable?.let { sut.i(it, message) } ?: sut.i(message)
            LogLevel.WARN -> throwable?.let { sut.w(it, message) } ?: sut.w(message)
            LogLevel.ERROR -> throwable?.let { sut.e(it, message) } ?: sut.e(message)
            LogLevel.ASSERT -> throwable?.let { sut.a(it, message) } ?: sut.a(message)
        }
    }
}
