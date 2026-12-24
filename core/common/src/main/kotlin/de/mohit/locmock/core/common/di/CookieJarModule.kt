package de.mohit.locmock.core.common.di

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
internal fun interface CookieJarModule {

    /**
     * Provides [cookieJar] whenever an [okhttp3.CookieJar] is requested.
     *
     * @param cookieJar The in-memory cookie jar implementation.
     * @return The same instance typed as [okhttp3.CookieJar].
     */
    @Binds
    fun bindCookieJar(cookieJar: CookieJar): okhttp3.CookieJar
}