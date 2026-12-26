package de.mohit.locmock.core.common.utils

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import java.io.FileNotFoundException
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class FlowRetryTest {

    private val dispatcher = UnconfinedTestDispatcher()

    @Test
    fun `retryOn emits the fallback and resumes observing after a subtype of the given exception`() = runTest(dispatcher) {
        // Prepare
        var collections = 0
        val errors = mutableListOf<Throwable>()
        val upstream = flow {
            collections++
            if (collections == 1) throw FileNotFoundException("read failed")
            emit("stored")
        }

        // Act
        val result = upstream.retryOn(IOException::class, fallback = "fallback", onError = { errors += it }).toList()

        // Assert
        assertEquals(listOf("fallback", "stored"), result)
        assertEquals(1, errors.size)
    }

    @Test
    fun `retryOn doubles the delay up to the maximum`() = runTest(dispatcher) {
        // Prepare
        val collectionTimes = mutableListOf<Long>()
        val upstream = flow {
            collectionTimes += currentTime
            if (collectionTimes.size <= 4) throw IOException("read failed")
            emit("stored")
        }

        // Act
        upstream.retryOn(
            IOException::class,
            fallback = "fallback",
            initialDelay = 100.milliseconds,
            maxDelay = 300.milliseconds,
        ).toList()

        // Assert
        assertEquals(listOf(0L, 100L, 300L, 600L, 900L), collectionTimes)
    }

    @Test
    fun `retryOn rethrows other exceptions`() = runTest(dispatcher) {
        // Prepare
        val expected = IllegalStateException("bug")
        val upstream = flow<String> { throw expected }

        // Act
        val result = runCatching { upstream.retryOn(IOException::class, fallback = "fallback").toList() }

        // Assert
        assertSame(expected, result.exceptionOrNull())
    }
}
