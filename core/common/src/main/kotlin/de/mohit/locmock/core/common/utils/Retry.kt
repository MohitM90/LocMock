package de.mohit.locmock.core.common.utils

import kotlinx.coroutines.delay
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

suspend fun <T> retry(
    times: Int = 3,
    initialDelay: Duration = 1000.milliseconds,
    factor: Double = 2.0,
    onError: (Exception) -> Unit = {},
    block: suspend () -> T
): T {
    var currentDelay = initialDelay
    repeat(times) {
        try {
            return block()
        } catch (e: Exception) {
            onError(e)
            if (it == times - 1) {
                throw e // Rethrow the exception if we've exhausted all retries
            }
            delay(currentDelay)
            currentDelay = (currentDelay * factor)
        }
    }

    throw IllegalStateException("This should never be reached")
}