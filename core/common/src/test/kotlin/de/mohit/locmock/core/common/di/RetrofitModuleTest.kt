package de.mohit.locmock.core.common.di

import de.mohit.locmock.core.common.logging.LogLevel
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.core.common.logging.LoggingSink
import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import okhttp3.CookieJar
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.converter.scalars.ScalarsConverterFactory

class RetrofitModuleTest {

    private val loggingSinkMock = mockk<LoggingSink>()

    private lateinit var sut: RetrofitModule

    @BeforeEach
    fun setup() {
        sut = RetrofitModule
    }

    @AfterEach
    fun teardown() {
        Logger.setup()
    }

    @Test
    fun `provideHttpClient sets connect read and call timeouts`() {
        // Prepare
        // Act
        val result = sut.provideHttpClient(isDebugBuild = false)

        // Assert
        assertEquals(5_000, result.connectTimeoutMillis)
        assertEquals(5_000, result.readTimeoutMillis)
        assertEquals(8_000, result.callTimeoutMillis)
    }

    @Test
    fun `provideHttpClient installs no cache and keeps no cookies`() {
        // Prepare
        // Act
        val result = sut.provideHttpClient(isDebugBuild = true)

        // Assert
        assertNull(result.cache)
        assertSame(CookieJar.NO_COOKIES, result.cookieJar)
    }

    @Test
    fun `provideHttpClient adds no interceptors in release builds`() {
        // Prepare
        // Act
        val result = sut.provideHttpClient(isDebugBuild = false)

        // Assert
        assertTrue(result.interceptors.isEmpty())
        assertTrue(result.networkInterceptors.isEmpty())
    }

    @Test
    fun `provideHttpClient adds HttpLoggingInterceptor with basic level in debug builds`() {
        // Prepare
        // Act
        val result = sut.provideHttpClient(isDebugBuild = true)

        // Assert
        val interceptor = assertInstanceOf(HttpLoggingInterceptor::class.java, result.interceptors.single())
        assertEquals(HttpLoggingInterceptor.Level.BASIC, interceptor.level)
        assertTrue(result.networkInterceptors.isEmpty())
    }

    @Test
    fun `provideHttpClient logs request urls without tokens in debug builds`() {
        // Prepare
        val messages = mutableListOf<String>()
        every { loggingSinkMock.log(LogLevel.DEBUG, any(), capture(messages), null) } just Runs
        Logger.setup(loggingSinkMock)
        val client = sut.provideHttpClient(isDebugBuild = true).newBuilder()
            .addInterceptor(::respondWithoutNetwork)
            .build()
        val request = Request.Builder()
            .url("https://api.mapbox.com/tokens/v2?access_token=pk.secret1&key=secret2&token=secret3&profile=walking")
            .build()

        // Act
        client.newCall(request).execute().close()

        // Assert
        val requestLine = messages.first { it.startsWith("--> GET") }
        assertTrue(requestLine.contains("profile=walking"))
        assertTrue(messages.any { it.startsWith("<-- 200") })
        messages.forEach { message ->
            listOf("pk.secret1", "secret2", "secret3").forEach { secret ->
                assertFalse(message.contains(secret), "Logged message contains a token: $message")
            }
        }
    }

    @Test
    fun `provideRetrofit uses given http client and localhost base url`() {
        // Prepare
        val httpClient = sut.provideHttpClient(isDebugBuild = false)

        // Act
        val result = sut.provideRetrofit(httpClient)

        // Assert
        assertSame(httpClient, result.callFactory())
        assertEquals("https://localhost/", result.baseUrl().toString())
    }

    @Test
    fun `provideRetrofit registers scalars converter before json converter`() {
        // Prepare
        val httpClient = sut.provideHttpClient(isDebugBuild = false)

        // Act
        val result = sut.provideRetrofit(httpClient)

        // Assert
        val customFactories = result.converterFactories().drop(1) // index 0 is Retrofit's built-in converter
        assertInstanceOf(ScalarsConverterFactory::class.java, customFactories[0])
        assertTrue(customFactories[1].javaClass.name.contains("kotlinx.serialization"))
    }

    /** Terminal interceptor that answers every request with an empty 200 response. */
    private fun respondWithoutNetwork(chain: Interceptor.Chain): Response =
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .build()
}