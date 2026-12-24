package de.mohit.locmock.core.common.utils

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class RetryTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Test
    suspend fun `retry returns result of first successful attempt`() {
        // Prepare
        var invocations = 0

        // Act
        val result = retry {
            invocations++
            "result"
        }

        // Assert
        assertEquals("result", result)
        assertEquals(1, invocations)
    }

    @Test
    fun `retry returns result after failed attempts`() = runTest(dispatcher) {
        // Prepare
        var invocations = 0

        // Act
        val result = retry(times = 3) {
            invocations++
            if (invocations < 3) throw IllegalStateException("failure $invocations")
            "result"
        }

        // Assert
        assertEquals("result", result)
        assertEquals(3, invocations)
    }

    @Test
    fun `retry rethrows last exception when all attempts fail`() = runTest(dispatcher) {
        // Prepare
        var invocations = 0

        // Act
        val exception = assertThrowsSuspending<IllegalStateException> {
            retry(times = 3) {
                invocations++
                throw IllegalStateException("failure $invocations")
            }
        }

        // Assert
        assertEquals("failure 3", exception.message)
        assertEquals(3, invocations)
    }

    @Test
    fun `retry calls onError for every failed attempt`() = runTest(dispatcher) {
        // Prepare
        val exceptions = List(3) { IllegalStateException("failure $it") }
        val receivedErrors = mutableListOf<Exception>()
        var invocations = 0

        // Act
        assertThrowsSuspending<IllegalStateException> {
            retry(times = 3, onError = { receivedErrors += it }) {
                throw exceptions[invocations++]
            }
        }

        // Assert
        assertEquals(exceptions, receivedErrors)
    }

    @Test
    fun `retry does not call onError when first attempt succeeds`() = runTest(dispatcher) {
        // Prepare
        val receivedErrors = mutableListOf<Exception>()

        // Act
        retry(onError = { receivedErrors += it }) { "result" }

        // Assert
        assertEquals(emptyList<Exception>(), receivedErrors)
    }

    @Test
    fun `retry waits with exponentially increasing delay between attempts`() = runTest(dispatcher) {
        // Prepare
        val attemptTimes = mutableListOf<Long>()

        // Act
        assertThrowsSuspending<IllegalStateException> {
            retry(times = 4, initialDelay = 100.milliseconds, factor = 3.0) {
                attemptTimes += currentTime
                throw IllegalStateException("failure")
            }
        }

        // Assert
        assertEquals(listOf(0L, 100L, 400L, 1300L), attemptTimes)
    }

    @Test
    fun `retry does not delay after last failed attempt`() = runTest(dispatcher) {
        // Prepare
        // Act
        assertThrowsSuspending<IllegalStateException> {
            retry(times = 2, initialDelay = 100.milliseconds) {
                throw IllegalStateException("failure")
            }
        }

        // Assert
        assertEquals(100L, currentTime)
    }

    @Test
    fun `retry with single attempt rethrows without delay`() = runTest(dispatcher) {
        // Prepare
        val expected = IllegalArgumentException("failure")

        // Act
        val exception = assertThrowsSuspending<IllegalArgumentException> {
            retry(times = 1) { throw expected }
        }

        // Assert
        assertSame(expected, exception)
        assertEquals(0L, currentTime)
    }

    @Test
    suspend fun `retry with zero attempts throws IllegalStateException without invoking block`() {
        // Prepare
        var invocations = 0

        // Act
        assertThrowsSuspending<IllegalStateException> {
            retry(times = 0) { invocations++ }
        }

        // Assert
        assertEquals(0, invocations)
    }

    private suspend inline fun <reified T : Throwable> assertThrowsSuspending(block: suspend () -> Unit): T {
        val throwable = runCatching { block() }.exceptionOrNull()
        return assertInstanceOf(T::class.java, throwable)
    }
}