package de.mohit.locmock.core.common.di

import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class IoDispatcher

/** Qualifies a `Boolean` that is `true` in debug builds of the app. */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class DebugBuild
