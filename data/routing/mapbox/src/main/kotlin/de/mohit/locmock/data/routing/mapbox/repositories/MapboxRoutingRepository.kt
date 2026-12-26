package de.mohit.locmock.data.routing.mapbox.repositories

import de.mohit.locmock.core.common.di.DefaultDispatcher
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.core.common.logging.Logger
import de.mohit.locmock.data.mapboxtoken.models.MapboxTokenError
import de.mohit.locmock.data.mapboxtoken.repositories.MapboxTokenRepository
import de.mohit.locmock.data.routing.api.models.Route
import de.mohit.locmock.data.routing.api.models.RoutingError
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.data.routing.api.repositories.RoutingRepository
import de.mohit.locmock.data.routing.mapbox.models.DirectionsResponse
import de.mohit.locmock.data.routing.mapbox.datasources.DirectionsRemoteDataSource
import de.mohit.locmock.data.routing.mapbox.mappers.toRoute
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/**
 * [RoutingRepository] of the Mapbox app that computes routes with the Mapbox Directions API, using
 * the access token from [MapboxTokenRepository].
 */
class MapboxRoutingRepository @Inject internal constructor(
    private val tokenRepository: MapboxTokenRepository,
    private val remoteDataSource: DirectionsRemoteDataSource,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : RoutingRepository {

    /** Mapbox accepts at most 25 coordinates per Directions request. */
    override val maxPoints: Int = MAX_POINTS

    override suspend fun computeRoute(points: List<GeoPoint>, travelMode: TravelMode): Result<Route> {
        if (points.size !in Route.MIN_POINTS..maxPoints) {
            return failure(RoutingError.Provider("A route needs ${Route.MIN_POINTS} to $maxPoints points but had ${points.size}"))
        }
        return try {
            val token = tokenRepository.getToken() ?: return failure(RoutingError.Unauthorized())
            val response = remoteDataSource.fetchRoute(points, travelMode, token)
            val route = response.routes.firstOrNull()
            when (response.code) {
                CODE_OK if route != null -> Result.success(withContext(defaultDispatcher) { route.toRoute() })
                CODE_OK, in NO_ROUTE_CODES -> failure(RoutingError.NoRoute())
                else -> failure(RoutingError.Provider("Mapbox Directions failed with code ${response.code}: ${response.message}"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: MapboxTokenError.Storage) {
            failure(RoutingError.Provider("The Mapbox token could not be read", e))
        } catch (e: IOException) {
            failure(RoutingError.Network(e))
        } catch (e: HttpException) {
            failure(e.toRoutingError())
        } catch (e: Exception) {
            failure(RoutingError.Provider("Mapbox Directions returned an unexpected response", e))
        }
    }

    private fun HttpException.toRoutingError(): RoutingError {
        val errorCode = runCatching {
            response()?.errorBody()?.string()?.let { errorJson.decodeFromString<DirectionsResponse>(it).code }
        }.getOrNull()
        return when {
            code() == HTTP_UNAUTHORIZED || code() == HTTP_FORBIDDEN -> RoutingError.Unauthorized()
            errorCode in NO_ROUTE_CODES -> RoutingError.NoRoute()
            else -> RoutingError.Provider("Mapbox Directions failed with HTTP ${code()} and code $errorCode", this)
        }
    }

    private fun failure(error: RoutingError): Result<Route> {
        Logger.e(error) { "Computing a Mapbox route failed" }
        return Result.failure(error)
    }

    private companion object {
        const val MAX_POINTS = 25
        const val CODE_OK = "Ok"
        const val HTTP_UNAUTHORIZED = 401
        const val HTTP_FORBIDDEN = 403
        val NO_ROUTE_CODES = setOf("NoRoute", "NoSegment")
        val errorJson = Json { ignoreUnknownKeys = true }
    }
}
