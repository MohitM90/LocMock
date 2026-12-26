package de.mohit.locmock.data.mapboxtoken.datasources

import de.mohit.locmock.core.common.di.RetrofitModule
import de.mohit.locmock.data.mapboxtoken.api.MapboxTokenApi
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import retrofit2.create

class MapboxTokenRemoteDataSourceTest {

    private var lastRequest: Request? = null
    private var responseBody = ""

    private lateinit var sut: MapboxTokenRemoteDataSource

    @BeforeEach
    fun setup() {
        sut = MapboxTokenRemoteDataSource(
            RetrofitModule.provideRetrofit(
                OkHttpClient.Builder().addInterceptor(Interceptor { chain -> respond(chain) }).build(),
            ).newBuilder().baseUrl("https://api.mapbox.com/").build().create<MapboxTokenApi>(),
        )
    }

    @Test
    suspend fun `validateToken is true when Mapbox reports TokenValid`() {
        // Prepare
        responseBody = """{"code":"TokenValid","token":{"usage":"pk","user":"someone"}}"""

        // Act
        val result = sut.validateToken("pk.abc")

        // Assert
        assertTrue(result)
        assertEquals("https://api.mapbox.com/tokens/v2?access_token=pk.abc", lastRequest?.url.toString())
    }

    @Test
    suspend fun `validateToken is false for every other code`() {
        // Prepare
        val codes = listOf("TokenInvalid", "TokenMalformed", "TokenExpired", "TokenRevoked")

        // Act
        val results = codes.map { code ->
            responseBody = """{"code":"$code"}"""
            sut.validateToken("pk.abc")
        }

        // Assert
        results.forEach { assertFalse(it) }
    }

    private fun respond(chain: Interceptor.Chain): Response {
        lastRequest = chain.request()
        return Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(responseBody.toResponseBody("application/json".toMediaType()))
            .build()
    }
}
