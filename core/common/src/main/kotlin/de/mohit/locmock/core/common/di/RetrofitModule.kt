package de.mohit.locmock.core.common.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.StringFormat
import kotlinx.serialization.json.Json
import okhttp3.Headers.Companion.toHeaders
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.converter.scalars.ScalarsConverterFactory
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RetrofitModule {

    private const val USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/138.0.0.0 Safari/537.36 Edg/138.0.0.0"
    private const val ACCEPT = "text/html,application/xhtml+xml,application/xml;q=0.9,image/avif,image/webp,image/apng,*/*;q=0.8,application/signed-exchange;v=b3;q=0.7"
    private const val ACCEPT_LANGUAGE = "en-US,en;q=0.9"
    private const val SEC_CH_UA = "\"Not)A;Brand\";v=\"8\", \"Chromium\";v=\"138\", \"Microsoft Edge\";v=\"138\""

    private val jsonConverter: StringFormat = Json { ignoreUnknownKeys = true }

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

    @Provides
    @Singleton
    fun provideHttpClient(cookieJar: okhttp3.CookieJar): OkHttpClient {
        val httpClient = OkHttpClient.Builder()
            .cookieJar(cookieJar)

        httpClient.addInterceptor {
            val originalHeaders = it.request().headers
            val interceptedHeaders = listOf(
                "User-Agent" to USER_AGENT,
                "Accept" to ACCEPT,
                "Accept-Language" to ACCEPT_LANGUAGE,
                "Dnt" to "1",
                "Priority" to "u=0, i",
                "Sec-Ch-Ua" to SEC_CH_UA,
                "Sec-Ch-Ua-Mobile" to "?0",
                "Sec-Ch-Ua-Platform" to "\"Windows\"",
                "Sec-Fetch-Dest" to "document",
                "Sec-Fetch-Mode" to "navigate",
                "Sec-Fetch-Site" to "none",
                "Sec-Fetch-User" to "?1",
                "Upgrade-Insecure-Requests" to "1",
            )
            it.request().newBuilder()
                .headers((originalHeaders + interceptedHeaders).toMap().toHeaders())
                .build().let { request ->
                    it.proceed(request)
                }
        }

        httpClient.addNetworkInterceptor(
            HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BODY)
        )

        return httpClient.build()
    }

}