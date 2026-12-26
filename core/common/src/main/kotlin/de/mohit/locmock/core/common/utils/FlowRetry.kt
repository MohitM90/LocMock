package de.mohit.locmock.core.common.utils

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.retryWhen
import kotlin.math.pow
import kotlin.reflect.KClass
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

private const val MAX_BACKOFF_EXPONENT = 30

/**
 * Keeps observing this flow after recoverable failures, e.g. read errors of a DataStore file.
 *
 * When the flow fails with an instance of [exception], [fallback] is emitted so collectors see a
 * defined value, and the flow is collected again after a delay that starts at [initialDelay],
 * doubles with every failure and is capped at [maxDelay]. The backoff does not reset after a
 * successful collection, so a flow that fails repeatedly over a long time retries at most every
 * [maxDelay]. Any other exception is rethrown.
 *
 * @param exception The type of failure to recover from, including its subtypes.
 * @param fallback The value emitted after each recovered failure.
 * @param initialDelay The delay before the first retry.
 * @param maxDelay The longest delay between two retries.
 * @param onError Called with each recovered failure, e.g. to log it.
 * @return A flow that only completes when this flow completes or fails with another exception.
 */
fun <T> Flow<T>.retryOn(
    exception: KClass<out Throwable>,
    fallback: T,
    initialDelay: Duration = 1.seconds,
    maxDelay: Duration = 30.seconds,
    onError: (Throwable) -> Unit = {},
): Flow<T> = retryWhen { cause, attempt ->
    if (!exception.isInstance(cause)) return@retryWhen false
    onError(cause)
    emit(fallback)
    val exponent = attempt.coerceAtMost(MAX_BACKOFF_EXPONENT.toLong()).toInt()
    delay((initialDelay * 2.0.pow(exponent)).coerceAtMost(maxDelay))
    true
}
