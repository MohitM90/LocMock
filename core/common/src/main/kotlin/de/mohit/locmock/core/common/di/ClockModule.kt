package de.mohit.locmock.core.common.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import java.time.Clock
import kotlin.time.TimeSource

/**
 * Provides the wall-clock [Clock] and the monotonic [TimeSource], so code that records timestamps or
 * measures elapsed time can be tested with a fixed clock or a virtual time source.
 */
@ExcludeFromJacocoGeneratedReport
@Module
@InstallIn(SingletonComponent::class)
object ClockModule {

    /** Provides the system clock in UTC. */
    @Provides
    fun provideClock(): Clock = Clock.systemUTC()

    /** Provides the monotonic time source, which is unaffected by changes to the wall clock. */
    @Provides
    fun provideTimeSource(): TimeSource.WithComparableMarks = TimeSource.Monotonic
}
