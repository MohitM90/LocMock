package de.mohit.locmock.core.common.serialization.json.di

import de.mohit.locmock.core.common.annotations.ExcludeFromJacocoGeneratedReport
import de.mohit.locmock.core.common.serialization.json.defaultJson
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import javax.inject.Singleton

/**
 * Hilt module that provides a singleton [Json] instance for the entire application.
 *
 * Installed in [SingletonComponent] so the same [Json] configuration is shared across
 * all features and modules, ensuring consistent serialization behaviour.
 *
 * Inject [Json] wherever JSON parsing is needed:
 * ```kotlin
 * class MyRepository @Inject constructor(private val json: Json) { ... }
 * ```
 *
 * @see [defaultJson] for the specific serialization settings applied.
 */
@ExcludeFromJacocoGeneratedReport
@Module
@InstallIn(SingletonComponent::class)
object JsonModule {

    /**
     * Provides the app-wide [Json] instance configured with sensible defaults
     * for API communication and local data parsing.
     */
    @Provides
    @Singleton
    fun provideJson(): Json = defaultJson

}