package de.mohit.locmock.core.common.di

import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/** Qualifies the [kotlinx.coroutines.CoroutineDispatcher] for CPU-bound work, such as the simulation tick loop. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DefaultDispatcher

/** Qualifies a `Boolean` that is `true` in debug builds of the app. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DebugBuild
