package de.mohit.locmock.data.mapboxtoken.repositories

import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.data.mapboxtoken.datasources.MapboxTokenLocalDataSource
import de.mohit.locmock.data.mapboxtoken.datasources.MapboxTokenRemoteDataSource
import de.mohit.locmock.data.mapboxtoken.datasources.MapboxTokenSdkDataSource
import de.mohit.locmock.data.mapboxtoken.models.MapboxTokenError
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

private const val PUBLIC_TOKEN_PREFIX = "pk."
private const val SECRET_TOKEN_PREFIX = "sk."

/**
 * The single source of truth for the Mapbox access token the user provided. It stores the token
 * on the device, validates new tokens with the Mapbox Tokens API before storing them, and keeps
 * the token used by the Mapbox SDKs in sync with the stored one.
 *
 * The SDK token is process-wide state, so it is changed only on one serialized path: [initialize]
 * and every change of the stored token update storage and SDK together under one lock. Reading the
 * token has no side effects. This keeps a slow reader from applying an outdated token after the
 * stored token was replaced or removed. The repository is a singleton so the lock is process-wide.
 * A token that cannot be read is reported as a [MapboxTokenError.Storage] error, never as a
 * missing token, so the SDK token and what readers see cannot diverge.
 */
@Singleton
class MapboxTokenRepository @Inject internal constructor(
    private val localDataSource: MapboxTokenLocalDataSource,
    private val remoteDataSource: MapboxTokenRemoteDataSource,
    private val sdkDataSource: MapboxTokenSdkDataSource,
) {

    private val mutex = Mutex()

    /**
     * Hands the stored token to the Mapbox SDKs. Must be called once at start-up, before any map
     * is created or any Mapbox request is made. If the token cannot be read, the SDK token is left
     * unset and the failure is returned, so the caller can show an error instead of continuing
     * as if no token was stored.
     *
     * @return Success once the stored token, or its absence, is applied, or a failure with a
     * [MapboxTokenError.Storage] error if the token cannot be read.
     */
    suspend fun initialize(): Result<Unit> =
        try {
            mutex.withLock {
                sdkDataSource.applyToken(getToken())
            }
            Result.success(Unit)
        } catch (e: MapboxTokenError.Storage) {
            Result.failure(e)
        }

    /**
     * Observes the stored token.
     *
     * @return A flow of the stored token, or `null` while no token is stored. It fails with a
     * [MapboxTokenError.Storage] error if the token cannot be read.
     */
    fun observeToken(): Flow<String?> =
        localDataSource.observeToken().catch { e ->
            if (e !is IOException) throw e
            Logger.e(e) { "Reading the Mapbox token failed" }
            throw MapboxTokenError.Storage(e)
        }

    /**
     * Returns the stored token for callers that need it once, e.g. to authorize a request.
     *
     * @return The stored token, or `null` if no token is stored.
     * @throws MapboxTokenError.Storage If the token cannot be read.
     */
    suspend fun getToken(): String? = observeToken().first()

    /**
     * Checks the input and stores it as the new token if Mapbox confirms it as valid. Surrounding
     * whitespace is ignored. Secret tokens and other input that is not a public token are
     * rejected without contacting Mapbox.
     *
     * @param input The token the user entered.
     * @return Success once the token is stored and handed to the Mapbox SDKs, or a failure with
     * a [MapboxTokenError] that states the reason.
     */
    suspend fun setToken(input: String): Result<Unit> {
        val token = input.trim()
        return try {
            when {
                token.startsWith(SECRET_TOKEN_PREFIX) -> throw MapboxTokenError.SecretToken()
                !token.startsWith(PUBLIC_TOKEN_PREFIX) || token.length == PUBLIC_TOKEN_PREFIX.length ->
                    throw MapboxTokenError.NotPublicToken()
            }
            if (!validate(token)) throw MapboxTokenError.Invalid()
            mutex.withLock {
                store(token)
                sdkDataSource.applyToken(token)
            }
            Result.success(Unit)
        } catch (e: MapboxTokenError) {
            Logger.w { "Mapbox token rejected: ${e.message}" }
            Result.failure(e)
        }
    }

    /**
     * Removes the stored token and clears it from the Mapbox SDKs.
     *
     * @return Success, or a failure with a [MapboxTokenError.Storage] error.
     */
    suspend fun removeToken(): Result<Unit> =
        try {
            mutex.withLock {
                localDataSource.removeToken()
                sdkDataSource.applyToken(null)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Logger.e(e) { "Removing the Mapbox token failed" }
            Result.failure(MapboxTokenError.Storage(e))
        }

    private suspend fun validate(token: String): Boolean =
        try {
            remoteDataSource.validateToken(token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Logger.e(e) { "Validating the Mapbox token failed because of a network error" }
            throw MapboxTokenError.Network(e)
        } catch (e: HttpException) {
            Logger.e(e) { "Validating the Mapbox token failed with HTTP ${e.code()}" }
            throw MapboxTokenError.Unavailable(e)
        } catch (e: Exception) {
            Logger.e(e) { "Validating the Mapbox token failed with an unexpected response" }
            throw MapboxTokenError.Unavailable(e)
        }

    private suspend fun store(token: String) {
        try {
            localDataSource.setToken(token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            Logger.e(e) { "Storing the Mapbox token failed" }
            throw MapboxTokenError.Storage(e)
        }
    }
}
