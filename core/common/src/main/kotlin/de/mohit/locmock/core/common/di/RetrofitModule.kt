package de.mohit.locmock.core.common.di

import de.mohit.locmock.core.common.logging.Logger
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.StringFormat
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * Provides the shared [OkHttpClient] and [Retrofit] instance. Modules that call an API derive
 * their own Retrofit instance from the shared one with `newBuilder().baseUrl(...)`.
 *
 * The client installs no HTTP cache, so no API response is written to disk, and keeps no cookies.
 */
@Module
@InstallIn(SingletonComponent::class)
object RetrofitModule {

    internal const val CONNECT_TIMEOUT_SECONDS = 5L
    internal const val READ_TIMEOUT_SECONDS = 5L

    /**
     * Upper bound for a complete call. Keeps commands that wait for a request (e.g. the ADB set-token
     * command) within the broadcast time limit.
     */
    internal const val CALL_TIMEOUT_SECONDS = 8L

    /** Query parameters that carry credentials and are redacted from logged URLs. */
    internal val REDACTED_QUERY_PARAMETERS = listOf("access_token", "key", "token")

    private val jsonConverter: StringFormat = Json { ignoreUnknownKeys = true }

    /**
     * Provides the shared [Retrofit] instance with a placeholder base URL, a scalars converter and a
     * JSON converter that ignores unknown keys.
     *
     * @param httpClient Client that executes the calls.
     * @return The shared Retrofit instance.
     */
    @Provides
    @Singleton
    fun provideRetrofit(httpClient: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl("https://localhost/")
            .addConverterFactory(ScalarsConverterFactory.create())
            .addConverterFactory(jsonConverter.asConverterFactory("application/json; charset=UTF8".toMediaType()))
            .client(httpClient)
            .build()
    }

    /**
     * Provides the shared [OkHttpClient] with connect, read and call timeouts. In debug builds,
     * requests and responses are logged to [Logger] at the [HttpLoggingInterceptor.Level.BASIC]
     * level, with the [REDACTED_QUERY_PARAMETERS] redacted.
     *
     * @param isDebugBuild Whether the app is a debug build.
     * @return The shared HTTP client.
     */
    @Provides
    @Singleton
    fun provideHttpClient(@DebugBuild isDebugBuild: Boolean): OkHttpClient {
        val httpClient = OkHttpClient.Builder()
            .connectTimeout(CONNECT_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(READ_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)

        if (isDebugBuild) {
            httpClient.addInterceptor(createLoggingInterceptor())
        }

        return httpClient.build()
    }

    private fun createLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor { message -> Logger.d { message } }.apply {
            level = HttpLoggingInterceptor.Level.BASIC
            REDACTED_QUERY_PARAMETERS.forEach { redactQueryParams(it) }
        }

}