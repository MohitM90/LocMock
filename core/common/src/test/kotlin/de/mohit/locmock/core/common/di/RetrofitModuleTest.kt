package de.mohit.locmock.core.common.di

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import okhttp3.CookieJar
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okhttp3.logging.HttpLoggingInterceptor
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.converter.scalars.ScalarsConverterFactory

class RetrofitModuleTest {

    private val cookieJarMock = mockk<CookieJar>()
    private val chainMock = mockk<Interceptor.Chain>()
    private val responseMock = mockk<Response>()

    private lateinit var sut: RetrofitModule

    @BeforeEach
    fun setup() {
        sut = RetrofitModule
    }

    @Test
    fun `provideHttpClient uses given cookie jar`() {
        // Prepare
        // Act
        val result = sut.provideHttpClient(cookieJarMock)

        // Assert
        assertSame(cookieJarMock, result.cookieJar)
    }

    @Test
    fun `provideHttpClient adds HttpLoggingInterceptor with body level as network interceptor`() {
        // Prepare
        // Act
        val result = sut.provideHttpClient(cookieJarMock)

        // Assert
        val interceptor = assertInstanceOf(HttpLoggingInterceptor::class.java, result.networkInterceptors.single())
        assertEquals(HttpLoggingInterceptor.Level.BODY, interceptor.level)
    }

    @Test
    fun `provideHttpClient interceptor adds browser headers to request`() {
        // Prepare
        val interceptor = sut.provideHttpClient(cookieJarMock).interceptors.single()
        val proceededRequest = slot<Request>()
        every { chainMock.request() } returns Request.Builder().url("https://example.com/").build()
        every { chainMock.proceed(capture(proceededRequest)) } returns responseMock

        // Act
        val result = interceptor.intercept(chainMock)

        // Assert
        assertSame(responseMock, result)
        val headers = proceededRequest.captured.headers
        assertTrue(headers["User-Agent"].orEmpty().startsWith("Mozilla/5.0"))
        assertTrue(headers["Accept"].orEmpty().startsWith("text/html"))
        assertEquals("en-US,en;q=0.9", headers["Accept-Language"])
        assertEquals("1", headers["Dnt"])
        assertEquals("u=0, i", headers["Priority"])
        assertEquals("?0", headers["Sec-Ch-Ua-Mobile"])
        assertEquals("\"Windows\"", headers["Sec-Ch-Ua-Platform"])
        assertEquals("document", headers["Sec-Fetch-Dest"])
        assertEquals("navigate", headers["Sec-Fetch-Mode"])
        assertEquals("none", headers["Sec-Fetch-Site"])
        assertEquals("?1", headers["Sec-Fetch-User"])
        assertEquals("1", headers["Upgrade-Insecure-Requests"])
    }

    @Test
    fun `provideHttpClient interceptor keeps original headers and request url`() {
        // Prepare
        val interceptor = sut.provideHttpClient(cookieJarMock).interceptors.single()
        val proceededRequest = slot<Request>()
        val originalRequest = Request.Builder()
            .url("https://example.com/rates")
            .header("X-Custom", "value")
            .build()
        every { chainMock.request() } returns originalRequest
        every { chainMock.proceed(capture(proceededRequest)) } returns responseMock

        // Act
        interceptor.intercept(chainMock)

        // Assert
        assertEquals(originalRequest.url, proceededRequest.captured.url)
        assertEquals("value", proceededRequest.captured.header("X-Custom"))
    }

    @Test
    fun `provideHttpClient interceptor overrides original header with browser header`() {
        // Prepare
        val interceptor = sut.provideHttpClient(cookieJarMock).interceptors.single()
        val proceededRequest = slot<Request>()
        val originalRequest = Request.Builder()
            .url("https://example.com/")
            .header("Accept-Language", "de-DE")
            .build()
        every { chainMock.request() } returns originalRequest
        every { chainMock.proceed(capture(proceededRequest)) } returns responseMock

        // Act
        interceptor.intercept(chainMock)

        // Assert
        assertEquals(listOf("en-US,en;q=0.9"), proceededRequest.captured.headers("Accept-Language"))
    }

    @Test
    fun `provideRetrofit uses given http client and localhost base url`() {
        // Prepare
        val httpClient = sut.provideHttpClient(cookieJarMock)

        // Act
        val result = sut.provideRetrofit(httpClient)

        // Assert
        assertSame(httpClient, result.callFactory())
        assertEquals("https://localhost/", result.baseUrl().toString())
    }

    @Test
    fun `provideRetrofit registers scalars converter before json converter`() {
        // Prepare
        val httpClient = sut.provideHttpClient(cookieJarMock)

        // Act
        val result = sut.provideRetrofit(httpClient)

        // Assert
        val customFactories = result.converterFactories().drop(1) // index 0 is Retrofit's built-in converter
        assertInstanceOf(ScalarsConverterFactory::class.java, customFactories[0])
        assertTrue(customFactories[1].javaClass.name.contains("kotlinx.serialization"))
    }
}
