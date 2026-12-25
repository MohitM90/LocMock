package de.mohit.locmock.core.common.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import java.time.Clock

/** Provides the wall-clock [Clock], so code that records timestamps can be tested with a fixed clock. */
@ExcludeFromJacocoGeneratedReport
@Module
@InstallIn(SingletonComponent::class)
object ClockModule {

    /** Provides the system clock in UTC. */
    @Provides
    fun provideClock(): Clock = Clock.systemUTC()
}
