package de.mohit.locmock.core.common.di

import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import java.net.URI
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class CookieJar @Inject constructor() : CookieJar {

    private val cookieStore = mutableMapOf<String, MutableList<Cookie>>()

    fun addCookies(url: URI, cookies: String) {
        val cookieList = cookies.split("; ").mapNotNull { cookieString ->
            val parts = cookieString.split("=", limit = 2)
            if (parts.size < 2) return@mapNotNull null

            url.toHttpUrlOrNull()?.let {
                Cookie.parse(it, cookieString)
            } ?: return@mapNotNull null
        }

        val existing = cookieStore[url.host] ?: mutableListOf()
        cookieList.forEach { cookie ->
            existing.firstOrNull { it.name == cookie.name }?.let {
                // If a cookie with the same name exists, remove it
                existing.remove(it)
            }

            // Add the new cookie
            existing.add(cookie)
        }

        cookieStore[url.host] = existing
    }

    fun removeCookies(url: URI) {
        cookieStore.remove(url.host)
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        return cookieStore[url.host] ?: emptyList()
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        cookieStore[url.host] = cookies.toMutableList()
    }

}