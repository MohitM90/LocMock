package de.mohit.locmock.app.shell.di

import de.mohit.locmock.app.shell.BuildConfig
import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.di.DebugBuild
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** Provides values of the app's build configuration to modules that cannot read `BuildConfig`. */
@ExcludeFromJacocoGeneratedReport
@Module
@InstallIn(SingletonComponent::class)
object BuildConfigModule {

    /** Provides whether the app is a debug build. */
    @DebugBuild
    @Provides
    fun provideIsDebugBuild(): Boolean = BuildConfig.DEBUG

}