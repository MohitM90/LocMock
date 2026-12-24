package de.mohit.locmock.core.common.di

import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.net.URI

class CookieJarTest {

    private val uri = URI("https://example.com/path")
    private val httpUrl = "https://example.com/other".toHttpUrl()

    private lateinit var sut: CookieJar

    @BeforeEach
    fun setup() {
        sut = CookieJar()
    }

    @Test
    fun `loadForRequest returns empty list for unknown host`() {
        // Prepare
        // Act
        val result = sut.loadForRequest(httpUrl)

        // Assert
        assertTrue(result.isEmpty())
    }

    @Test
    fun `addCookies parses cookie string and stores cookies for host`() {
        // Prepare
        // Act
        sut.addCookies(uri, "session=abc; token=xyz")

        // Assert
        val result = sut.loadForRequest(httpUrl).associate { it.name to it.value }
        assertEquals(mapOf("session" to "abc", "token" to "xyz"), result)
    }

    @Test
    fun `addCookies keeps value containing equals sign`() {
        // Prepare
        // Act
        sut.addCookies(uri, "data=a=b")

        // Assert
        val result = sut.loadForRequest(httpUrl).single()
        assertEquals("data", result.name)
        assertEquals("a=b", result.value)
    }

    @Test
    fun `addCookies ignores entries without equals sign`() {
        // Prepare
        // Act
        sut.addCookies(uri, "invalid; session=abc")

        // Assert
        val result = sut.loadForRequest(httpUrl)
        assertEquals(listOf("session"), result.map { it.name })
    }

    @Test
    fun `addCookies replaces existing cookie with same name and keeps others`() {
        // Prepare
        sut.addCookies(uri, "session=old; token=xyz")

        // Act
        sut.addCookies(uri, "session=new")

        // Assert
        val result = sut.loadForRequest(httpUrl).associate { it.name to it.value }
        assertEquals(mapOf("session" to "new", "token" to "xyz"), result)
    }

    @Test
    fun `addCookies stores cookies separately per host`() {
        // Prepare
        val otherUri = URI("https://other.com/")

        // Act
        sut.addCookies(uri, "session=abc")
        sut.addCookies(otherUri, "session=def")

        // Assert
        assertEquals("abc", sut.loadForRequest(httpUrl).single().value)
        assertEquals("def", sut.loadForRequest("https://other.com/".toHttpUrl()).single().value)
    }

    @Test
    fun `addCookies ignores cookies for non http uri`() {
        // Prepare
        val ftpUri = URI("ftp://example.com/")

        // Act
        sut.addCookies(ftpUri, "session=abc")

        // Assert
        assertTrue(sut.loadForRequest(httpUrl).isEmpty())
    }

    @Test
    fun `removeCookies removes all cookies of host`() {
        // Prepare
        sut.addCookies(uri, "session=abc")

        // Act
        sut.removeCookies(uri)

        // Assert
        assertTrue(sut.loadForRequest(httpUrl).isEmpty())
    }

    @Test
    fun `removeCookies does not affect other hosts`() {
        // Prepare
        val otherUri = URI("https://other.com/")
        sut.addCookies(uri, "session=abc")
        sut.addCookies(otherUri, "session=def")

        // Act
        sut.removeCookies(otherUri)

        // Assert
        assertEquals("abc", sut.loadForRequest(httpUrl).single().value)
    }

    @Test
    fun `saveFromResponse replaces stored cookies of host`() {
        // Prepare
        sut.addCookies(uri, "session=abc; token=xyz")
        val responseCookie = Cookie.Builder().name("fresh").value("123").domain("example.com").build()

        // Act
        sut.saveFromResponse(httpUrl, listOf(responseCookie))

        // Assert
        assertEquals(listOf(responseCookie), sut.loadForRequest(httpUrl))
    }
}
