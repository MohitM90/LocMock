package de.mohit.locmock.data.routing.mapbox.repositories

import de.mohit.locmock.core.common.di.RetrofitModule
import de.mohit.locmock.core.common.geo.GeoPoint
import de.mohit.locmock.data.mapboxtoken.models.MapboxTokenError
import de.mohit.locmock.data.mapboxtoken.repositories.MapboxTokenRepository
import de.mohit.locmock.data.routing.api.models.RoutingError
import de.mohit.locmock.data.routing.api.models.TravelMode
import de.mohit.locmock.data.routing.mapbox.api.DirectionsApi
import de.mohit.locmock.data.routing.mapbox.datasources.DirectionsRemoteDataSource
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.create
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MapboxRoutingRepositoryTest {

    private val dispatcher = UnconfinedTestDispatcher()

    private val tokenRepositoryMock = mockk<MapboxTokenRepository>()

    private var lastRequest: Request? = null
    private var responseCode = 200
    private var responseBody = ""
    private var networkError: IOException? = null

    private lateinit var sut: MapboxRoutingRepository

    private companion object {
        const val TOKEN = "pk.test"
        val TWO_POINTS = listOf(GeoPoint(52.520008, 13.404954), GeoPoint(52.523, 13.41))
    }

    @BeforeEach
    fun setup() {
        coEvery { tokenRepositoryMock.getToken() } returns TOKEN
        val api = RetrofitModule.provideRetrofit(
            OkHttpClient.Builder().addInterceptor(Interceptor { chain -> respond(chain) }).build(),
        ).newBuilder().baseUrl("https://api.mapbox.com/").build().create<DirectionsApi>()
        sut = MapboxRoutingRepository(tokenRepositoryMock, DirectionsRemoteDataSource(api), dispatcher)
    }

    @Test
    suspend fun `computeRoute requests the driving profile and maps the speed annotations of all legs`() {
        // Prepare
        responseBody = readFixture("driving_two_legs.json")
        val points = listOf(GeoPoint(52.520008, 13.404954), GeoPoint(52.5225, 13.4075), GeoPoint(52.5241, 13.4122))

        // Act
        val result = sut.computeRoute(points, TravelMode.DRIVING)

        // Assert
        val route = result.getOrThrow()
        assertEquals(
            listOf(
                GeoPoint(52.520008, 13.404954),
                GeoPoint(52.521, 13.406),
                GeoPoint(52.5225, 13.4075),
                GeoPoint(52.523, 13.41),
                GeoPoint(52.5241, 13.4122),
            ),
            route.points,
        )
        assertEquals(listOf(10.0, 12.5, 8.3, 15.0), route.segmentSpeeds)
        assertEquals(640.0, route.distanceMeters)
        assertEquals(60.0, route.durationSeconds)
        val url = lastRequest!!.url
        assertEquals(
            "/directions/v5/mapbox/driving/13.404954,52.520008;13.407500,52.522500;13.412200,52.524100",
            url.encodedPath,
        )
        assertEquals("polyline6", url.queryParameter("geometries"))
        assertEquals("full", url.queryParameter("overview"))
        assertEquals("speed,distance", url.queryParameter("annotations"))
        assertEquals(TOKEN, url.queryParameter("access_token"))
    }

    @Test
    suspend fun `computeRoute uses the walking profile and the leg average when speed annotations are missing`() {
        // Prepare
        responseBody = readFixture("walking_missing_speed.json")
        val points = listOf(GeoPoint(52.520008, 13.404954), GeoPoint(52.523, 13.41))

        // Act
        val result = sut.computeRoute(points, TravelMode.WALKING)

        // Assert
        val route = result.getOrThrow()
        assertEquals(4, route.points.size)
        assertEquals(listOf(1.25, 1.25, 1.25), route.segmentSpeeds)
        assertEquals("/directions/v5/mapbox/walking/13.404954,52.520008;13.410000,52.523000", lastRequest!!.url.encodedPath)
    }

    @Test
    suspend fun `computeRoute reports NoRoute`() {
        // Prepare
        responseBody = readFixture("no_route.json")

        // Act
        val result = sut.computeRoute(TWO_POINTS, TravelMode.DRIVING)

        // Assert
        assertInstanceOf(RoutingError.NoRoute::class.java, result.exceptionOrNull())
    }

    @Test
    suspend fun `computeRoute reports NoRoute when Mapbox answers NoSegment with an HTTP error`() {
        // Prepare
        responseCode = 422
        responseBody = """{"code":"NoSegment","message":"No segment"}"""

        // Act
        val result = sut.computeRoute(TWO_POINTS, TravelMode.DRIVING)

        // Assert
        assertInstanceOf(RoutingError.NoRoute::class.java, result.exceptionOrNull())
    }

    @Test
    suspend fun `computeRoute reports Unauthorized when Mapbox answers 401`() {
        // Prepare
        responseCode = 401
        responseBody = readFixture("unauthorized.json")

        // Act
        val result = sut.computeRoute(TWO_POINTS, TravelMode.DRIVING)

        // Assert
        assertInstanceOf(RoutingError.Unauthorized::class.java, result.exceptionOrNull())
    }

    @Test
    suspend fun `computeRoute reports Unauthorized without a request while no token is stored`() {
        // Prepare
        coEvery { tokenRepositoryMock.getToken() } returns null

        // Act
        val result = sut.computeRoute(TWO_POINTS, TravelMode.DRIVING)

        // Assert
        assertInstanceOf(RoutingError.Unauthorized::class.java, result.exceptionOrNull())
        assertNull(lastRequest)
    }

    @Test
    suspend fun `computeRoute reports a provider error without a request when the token cannot be read`() {
        // Prepare
        val error = MapboxTokenError.Storage(IOException("read failed"))
        coEvery { tokenRepositoryMock.getToken() } throws error

        // Act
        val result = sut.computeRoute(TWO_POINTS, TravelMode.DRIVING)

        // Assert
        val failure = result.exceptionOrNull()
        assertInstanceOf(RoutingError.Provider::class.java, failure)
        assertSame(error, failure?.cause)
        assertNull(lastRequest)
    }

    @Test
    suspend fun `computeRoute reports a network error`() {
        // Prepare
        networkError = IOException("offline")

        // Act
        val result = sut.computeRoute(TWO_POINTS, TravelMode.DRIVING)

        // Assert
        assertInstanceOf(RoutingError.Network::class.java, result.exceptionOrNull())
    }

    @Test
    suspend fun `computeRoute reports other HTTP errors as provider errors`() {
        // Prepare
        responseCode = 500
        responseBody = readFixture("unauthorized.json")

        // Act
        val result = sut.computeRoute(TWO_POINTS, TravelMode.DRIVING)

        // Assert
        assertInstanceOf(RoutingError.Provider::class.java, result.exceptionOrNull())
    }

    @Test
    suspend fun `computeRoute rejects more than maxPoints points without a request`() {
        // Prepare
        val points = List(sut.maxPoints + 1) { GeoPoint(52.5, 13.4 + it * 0.001) }

        // Act
        val result = sut.computeRoute(points, TravelMode.DRIVING)

        // Assert
        assertEquals(25, sut.maxPoints)
        assertInstanceOf(RoutingError.Provider::class.java, result.exceptionOrNull())
        assertNull(lastRequest)
    }

    private fun respond(chain: Interceptor.Chain): Response {
        lastRequest = chain.request()
        networkError?.let { throw it }
        return Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(responseCode)
            .message("Fixture")
            .body(responseBody.toResponseBody("application/json".toMediaType()))
            .build()
    }

    private fun readFixture(name: String): String =
        requireNotNull(javaClass.getResourceAsStream("/directions/$name")) { "Missing fixture $name" }
            .bufferedReader()
            .use { it.readText() }
}
